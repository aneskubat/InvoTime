package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.NfcKartica;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Dodjela i deaktivacija NFC kartica (INV-11).
 * Pravila: jedan UID pripada samo jednom radniku (UNIQUE u bazi + provjera ovdje),
 * a radnik ima najvise jednu aktivnu karticu.
 */
public class NfcKarticaDAO {

    /** Ishod dodjele, da ekran zna koju poruku prikazati. */
    public enum Dodjela { NOVA, PONOVO_AKTIVIRANA }

    /** UID u bazi: samo velika hex slova i cifre, 4 do 64 znaka (kolona je VARCHAR(64)). */
    private static final Pattern UID_FORMAT = Pattern.compile("^[0-9A-F]{4,64}$");

    private static final String SELECT = """
            SELECT k.kartica_id, k.zaposlenik_id, k.uid, k.datum_dodjele, k.datum_deaktivacije, k.aktivna,
                   CONCAT(z.ime, ' ', z.prezime) AS zaposlenik_ime_prezime
            FROM nfc_kartice k
            JOIN zaposlenici z ON z.zaposlenik_id = k.zaposlenik_id
            """;

    private static final int MYSQL_DUPLI_KLJUC = 1062;

    private final AuthorizationService auth = new AuthorizationService();

    private void dozvola() { auth.zahtijevajPermisiju(Permisija.UPRAVLJANJE_NFC_KARTICAMA); }
    private Connection db() throws SQLException { return DatabaseConnection.getInstance().getConnection(); }

    public List<NfcKartica> dohvatiSve() throws SQLException {
        dozvola();
        List<NfcKartica> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(SELECT + " ORDER BY k.aktivna DESC, k.datum_dodjele DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapiraj(rs));
        }
        return lista;
    }

    /**
     * Dodjeljuje karticu sa datim UID-om zaposleniku. Prethodna aktivna kartica tog zaposlenika se gasi.
     * Sve se radi u jednoj transakciji.
     */
    public Dodjela dodijeli(int zaposlenikId, String unesenUid) throws SQLException {
        dozvola();
        String uid = normalizujUid(unesenUid);
        Connection conn = db();
        conn.setAutoCommit(false);
        try {
            provjeriAktivnogZaposlenika(conn, zaposlenikId);
            NfcKartica postojeca = pronadjiPoUid(conn, uid);
            Dodjela dodjela = odluciDodjelu(postojeca, zaposlenikId);

            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE nfc_kartice SET aktivna = FALSE, datum_deaktivacije = NOW() WHERE zaposlenik_id = ? AND aktivna = TRUE")) {
                ps.setInt(1, zaposlenikId);
                ps.executeUpdate();
            }

            if (dodjela == Dodjela.NOVA) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO nfc_kartice (zaposlenik_id, uid, aktivna) VALUES (?, ?, TRUE)")) {
                    ps.setInt(1, zaposlenikId);
                    ps.setString(2, uid);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE nfc_kartice SET aktivna = TRUE, datum_deaktivacije = NULL, datum_dodjele = NOW() WHERE kartica_id = ?")) {
                    ps.setInt(1, postojeca.getKarticaId());
                    ps.executeUpdate();
                }
            }
            conn.commit();
            return dodjela;
        } catch (SQLException e) {
            conn.rollback();
            if (e.getErrorCode() == MYSQL_DUPLI_KLJUC) {
                throw new IllegalArgumentException("UID je vec dodijeljen drugom radniku.");
            }
            throw e;
        } catch (RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Gasi karticu (npr. izgubljena). Kartica ostaje u bazi zbog istorije smjena. */
    public boolean deaktiviraj(int karticaId) throws SQLException {
        dozvola();
        try (PreparedStatement ps = db().prepareStatement(
                "UPDATE nfc_kartice SET aktivna = FALSE, datum_deaktivacije = NOW() WHERE kartica_id = ? AND aktivna = TRUE")) {
            ps.setInt(1, karticaId);
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Svodi uneseni UID na jedan oblik: bez razmaka, dvotacki i crtica, velika slova.
     * Tako se "04:a1 b2-c3" i "04A1B2C3" prepoznaju kao ista kartica.
     */
    public static String normalizujUid(String unos) {
        if (unos == null || unos.isBlank()) throw new IllegalArgumentException("UID kartice je obavezan.");
        String uid = unos.replaceAll("[\\s:-]", "").toUpperCase(Locale.ROOT);
        if (!UID_FORMAT.matcher(uid).matches()) {
            throw new IllegalArgumentException("UID smije sadrzavati samo hex znakove (0-9, A-F), 4 do 64 znaka.");
        }
        return uid;
    }

    /**
     * Odlucuje sta uraditi sa UID-om koji se dodjeljuje zaposleniku.
     *
     * @param postojeca kartica sa istim UID-om iz baze ili {@code null} ako takve nema
     */
    public static Dodjela odluciDodjelu(NfcKartica postojeca, int zaposlenikId) {
        if (postojeca == null) return Dodjela.NOVA;
        if (postojeca.getZaposlenikId() != zaposlenikId) {
            throw new IllegalArgumentException("UID je vec dodijeljen radniku " + postojeca.getZaposlenikImePrezime() + ".");
        }
        if (postojeca.isAktivna()) throw new IllegalArgumentException("Ova kartica je vec aktivna za ovog radnika.");
        return Dodjela.PONOVO_AKTIVIRANA;
    }

    private static void provjeriAktivnogZaposlenika(Connection conn, int zaposlenikId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT aktivan FROM zaposlenici WHERE zaposlenik_id = ?")) {
            ps.setInt(1, zaposlenikId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new IllegalArgumentException("Zaposlenik nije pronadjen.");
                if (!rs.getBoolean("aktivan")) {
                    throw new IllegalArgumentException("Kartica se moze dodijeliti samo aktivnom zaposleniku.");
                }
            }
        }
    }

    private static NfcKartica pronadjiPoUid(Connection conn, String uid) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE k.uid = ? FOR UPDATE")) {
            ps.setString(1, uid);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapiraj(rs) : null;
            }
        }
    }

    private static NfcKartica mapiraj(ResultSet rs) throws SQLException {
        NfcKartica k = new NfcKartica();
        k.setKarticaId(rs.getInt("kartica_id"));
        k.setZaposlenikId(rs.getInt("zaposlenik_id"));
        k.setUid(rs.getString("uid"));
        Timestamp dodjela = rs.getTimestamp("datum_dodjele");
        k.setDatumDodjele(dodjela == null ? null : dodjela.toLocalDateTime());
        Timestamp deaktivacija = rs.getTimestamp("datum_deaktivacije");
        k.setDatumDeaktivacije(deaktivacija == null ? null : deaktivacija.toLocalDateTime());
        k.setAktivna(rs.getBoolean("aktivna"));
        k.setZaposlenikImePrezime(rs.getString("zaposlenik_ime_prezime"));
        return k;
    }
}
