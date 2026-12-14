package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import ba.unze.ptf.invotime.util.SessionManager;
import ba.unze.ptf.invotime.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * CRUD nad tabelom {@code zaposlenici} (INV-11).
 * Brisanje je "meko": zaposlenik se deaktivira i dobija datum prestanka, a njegove NFC kartice se gase.
 */
public class ZaposlenikDAO {

    /** Najveca satnica koju prima kolona DECIMAL(10,2). */
    private static final BigDecimal MAX_SATNICA = new BigDecimal("99999999.99");

    /** Zaposlenik + naziv odjela + UID trenutno aktivne kartice (ako je ima). */
    private static final String SELECT = """
            SELECT z.zaposlenik_id, z.odjel_id, z.ime, z.prezime, z.email, z.telefon,
                   z.datum_zaposlenja, z.datum_prestanka, z.aktivan, z.pozicija, z.satnica,
                   o.naziv AS odjel_naziv,
                   (SELECT n.uid FROM nfc_kartice n
                     WHERE n.zaposlenik_id = z.zaposlenik_id AND n.aktivna = TRUE
                     ORDER BY n.datum_dodjele DESC LIMIT 1) AS nfc_uid
            FROM zaposlenici z
            JOIN odjeli o ON o.odjel_id = z.odjel_id
            """;

    private final AuthorizationService auth = new AuthorizationService();

    private void dozvola() { auth.zahtijevajPermisiju(Permisija.UPRAVLJANJE_ZAPOSLENICIMA); }
    private Connection db() throws SQLException { return DatabaseConnection.getInstance().getConnection(); }

    public List<Zaposlenik> dohvatiSve() throws SQLException {
        dozvola();
        return ucitaj(SELECT + " ORDER BY z.prezime, z.ime");
    }

    /** Samo aktivni zaposlenici (npr. za dodjelu NFC kartice). */
    public List<Zaposlenik> dohvatiAktivne() throws SQLException {
        dozvola();
        return ucitaj(SELECT + " WHERE z.aktivan = TRUE ORDER BY z.prezime, z.ime");
    }

    public int dodaj(Zaposlenik z) throws SQLException {
        dozvola();
        validiraj(z);
        String sql = "INSERT INTO zaposlenici (odjel_id, ime, prezime, email, telefon, datum_zaposlenja, pozicija, satnica, aktivan) "
                + "VALUES (?,?,?,?,?,?,?,?,TRUE)";
        try (PreparedStatement ps = db().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            postaviPolja(ps, z);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Nije vracen ID novog zaposlenika.");
    }

    /** Mijenja podatke zaposlenika; status (aktivan, datum prestanka) se mijenja samo preko deaktiviraj/aktiviraj. */
    public boolean azuriraj(Zaposlenik z) throws SQLException {
        dozvola();
        validiraj(z);
        if (z.getZaposlenikId() <= 0) throw new IllegalArgumentException("Neispravan ID zaposlenika.");
        String sql = "UPDATE zaposlenici SET odjel_id=?, ime=?, prezime=?, email=?, telefon=?, datum_zaposlenja=?, pozicija=?, satnica=? "
                + "WHERE zaposlenik_id=?";
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            postaviPolja(ps, z);
            ps.setInt(9, z.getZaposlenikId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Meko brisanje: zaposlenik postaje neaktivan sa danasnjim datumom prestanka,
     * a sve njegove aktivne NFC kartice se deaktiviraju. Oba UPDATE-a su u jednoj transakciji.
     */
    public boolean deaktiviraj(int zaposlenikId) throws SQLException {
        dozvola();
        provjeriDaNijeSam(zaposlenikId, SessionManager.getInstance().getPrijavljeniKorisnik());
        Connection conn = db();
        conn.setAutoCommit(false);
        try {
            int promijenjeno;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE zaposlenici SET aktivan = FALSE, datum_prestanka = CURDATE() WHERE zaposlenik_id = ?")) {
                ps.setInt(1, zaposlenikId);
                promijenjeno = ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE nfc_kartice SET aktivna = FALSE, datum_deaktivacije = NOW() WHERE zaposlenik_id = ? AND aktivna = TRUE")) {
                ps.setInt(1, zaposlenikId);
                ps.executeUpdate();
            }
            conn.commit();
            return promijenjeno > 0;
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /** Ponovno aktiviranje; stare kartice ostaju ugasene i dodjeljuju se ponovo na ekranu NFC kartice. */
    public boolean aktiviraj(int zaposlenikId) throws SQLException {
        dozvola();
        try (PreparedStatement ps = db().prepareStatement(
                "UPDATE zaposlenici SET aktivan = TRUE, datum_prestanka = NULL WHERE zaposlenik_id = ?")) {
            ps.setInt(1, zaposlenikId);
            return ps.executeUpdate() > 0;
        }
    }

    public static void validiraj(Zaposlenik z) {
        if (z == null) throw new IllegalArgumentException("Zaposlenik nije unesen.");
        if (!ValidationUtil.isPopunjeno(z.getIme())) throw new IllegalArgumentException("Ime je obavezno.");
        if (!ValidationUtil.isPopunjeno(z.getPrezime())) throw new IllegalArgumentException("Prezime je obavezno.");
        if (!ValidationUtil.isPopunjeno(z.getPozicija())) throw new IllegalArgumentException("Pozicija je obavezna.");
        if (z.getSatnica() == null) throw new IllegalArgumentException("Satnica je obavezna.");
        if (z.getSatnica().compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Satnica ne smije biti negativna.");
        if (z.getSatnica().compareTo(MAX_SATNICA) > 0) throw new IllegalArgumentException("Satnica je prevelika.");
        if (z.getOdjelId() <= 0) throw new IllegalArgumentException("Odjel je obavezan.");
        if (z.getDatumZaposlenja() == null) throw new IllegalArgumentException("Datum zaposlenja je obavezan.");
        if (!ValidationUtil.isValidEmailOpcionalno(z.getEmail())) throw new IllegalArgumentException("Neispravan format e-mail adrese.");
        provjeriDuzinu(z.getIme(), 80, "Ime");
        provjeriDuzinu(z.getPrezime(), 80, "Prezime");
        provjeriDuzinu(z.getPozicija(), 100, "Pozicija");
        provjeriDuzinu(z.getEmail(), 150, "E-mail");
        provjeriDuzinu(z.getTelefon(), 35, "Telefon");
    }

    /** Admin ne smije deaktivirati vlastiti profil, jer se poslije ne bi mogao prijaviti. */
    public static void provjeriDaNijeSam(int zaposlenikId, Korisnik prijavljeni) {
        if (prijavljeni != null && prijavljeni.getZaposlenikId() == zaposlenikId) {
            throw new IllegalArgumentException("Ne mozete deaktivirati vlastiti profil.");
        }
    }

    private static void provjeriDuzinu(String s, int max, String polje) {
        if (s != null && s.trim().length() > max) throw new IllegalArgumentException(polje + " ima vise od " + max + " znakova.");
    }

    private static String opt(String s) { return s == null || s.isBlank() ? null : s.trim(); }

    private static void postaviPolja(PreparedStatement ps, Zaposlenik z) throws SQLException {
        ps.setInt(1, z.getOdjelId());
        ps.setString(2, z.getIme().trim());
        ps.setString(3, z.getPrezime().trim());
        ps.setString(4, opt(z.getEmail()));
        ps.setString(5, opt(z.getTelefon()));
        ps.setDate(6, Date.valueOf(z.getDatumZaposlenja()));
        ps.setString(7, z.getPozicija().trim());
        ps.setBigDecimal(8, z.getSatnica());
    }

    private List<Zaposlenik> ucitaj(String sql) throws SQLException {
        List<Zaposlenik> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) lista.add(mapiraj(rs));
        }
        return lista;
    }

    private static Zaposlenik mapiraj(ResultSet rs) throws SQLException {
        Zaposlenik z = new Zaposlenik();
        z.setZaposlenikId(rs.getInt("zaposlenik_id"));
        z.setOdjelId(rs.getInt("odjel_id"));
        z.setIme(rs.getString("ime"));
        z.setPrezime(rs.getString("prezime"));
        z.setEmail(rs.getString("email"));
        z.setTelefon(rs.getString("telefon"));
        z.setDatumZaposlenja(rs.getDate("datum_zaposlenja").toLocalDate());
        Date prestanak = rs.getDate("datum_prestanka");
        z.setDatumPrestanka(prestanak == null ? null : prestanak.toLocalDate());
        z.setAktivan(rs.getBoolean("aktivan"));
        z.setPozicija(rs.getString("pozicija"));
        z.setSatnica(rs.getBigDecimal("satnica"));
        z.setOdjelNaziv(rs.getString("odjel_naziv"));
        z.setNfcUid(rs.getString("nfc_uid"));
        return z;
    }
}
