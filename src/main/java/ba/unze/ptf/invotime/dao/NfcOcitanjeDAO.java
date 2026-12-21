package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.NfcOcitanje;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Evidencija svih NFC ocitavanja (tabela {@code nfc_ocitanja}) za potrebe NFC terminala (INV-17).
 */
public class NfcOcitanjeDAO {

    private static final String SELECT = """
            SELECT o.ocitanje_id, o.kartica_id, o.zaposlenik_id, o.smjena_id, o.unosio_korisnik_id,
                   o.ocitani_uid, o.datum_vrijeme, o.nacin_ocitanja, o.rezultat, o.razlog_odbijanja,
                   CONCAT(z.ime, ' ', z.prezime) AS zaposlenik_ime_prezime,
                   od.naziv AS odjel_naziv
            FROM nfc_ocitanja o
            LEFT JOIN zaposlenici z ON z.zaposlenik_id = o.zaposlenik_id
            LEFT JOIN odjeli od ON od.odjel_id = z.odjel_id
            """;

    private final AuthorizationService auth;

    public NfcOcitanjeDAO() {
        this(new AuthorizationService());
    }

    public NfcOcitanjeDAO(AuthorizationService auth) {
        this.auth = auth;
    }

    private Connection db() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    /** Upisuje jedan zapis u {@code nfc_ocitanja} unutar postojece transakcije. */
    public void sacuvaj(Connection conn, NfcOcitanje ocitanje) throws SQLException {
        String sql = """
                INSERT INTO nfc_ocitanja
                    (kartica_id, zaposlenik_id, smjena_id, unosio_korisnik_id,
                     ocitani_uid, datum_vrijeme, nacin_ocitanja, rezultat, razlog_odbijanja)
                VALUES (?,?,?,?,?,?,?,?,?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            postaviIntIliNull(ps, 1, ocitanje.getKarticaId());
            postaviIntIliNull(ps, 2, ocitanje.getZaposlenikId());
            if (ocitanje.getSmjenaId() == null) ps.setNull(3, Types.BIGINT);
            else ps.setLong(3, ocitanje.getSmjenaId());
            postaviIntIliNull(ps, 4, ocitanje.getUnosioKorisnikId());
            ps.setString(5, skrati(ocitanje.getOcitaniUid(), 64));
            ps.setTimestamp(6, Timestamp.valueOf(ocitanje.getDatumVrijeme()));
            ps.setString(7, ocitanje.getNacinOcitanja());
            ps.setString(8, ocitanje.getRezultat());
            if (ocitanje.getRazlogOdbijanja() == null) ps.setNull(9, Types.VARCHAR);
            else ps.setString(9, skrati(ocitanje.getRazlogOdbijanja(), 255));
            ps.executeUpdate();
        }
    }

    /**
     * Dohvata zadnja ocitavanja za prikaz na NFC terminalu.
     * ADMIN vidi sva ocitavanja terminala, dok ostale uloge vide samo vlastita ocitavanja (INV-9).
     */
    public List<NfcOcitanje> dohvatiZadnja(int limit) throws SQLException {
        Korisnik korisnik = auth.zahtijevajPrijavu();
        auth.zahtijevajPermisiju(Permisija.NFC_TERMINAL_PRISTUP);

        int ogranicenje = Math.max(1, Math.min(limit, 100));
        boolean vidiSve = auth.imaPermisiju(korisnik, Permisija.PREGLED_SVIH_SMJENA);

        String sql = vidiSve
                ? SELECT + " ORDER BY o.datum_vrijeme DESC, o.ocitanje_id DESC LIMIT ?"
                : SELECT + " WHERE o.zaposlenik_id = ? ORDER BY o.datum_vrijeme DESC, o.ocitanje_id DESC LIMIT ?";

        List<NfcOcitanje> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            if (vidiSve) {
                ps.setInt(1, ogranicenje);
            } else {
                ps.setInt(1, korisnik.getZaposlenikId());
                ps.setInt(2, ogranicenje);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapiraj(rs));
                }
            }
        }
        return lista;
    }

    private static void postaviIntIliNull(PreparedStatement ps, int index, Integer vrijednost) throws SQLException {
        if (vrijednost == null) ps.setNull(index, Types.INTEGER);
        else ps.setInt(index, vrijednost);
    }

    private static String skrati(String tekst, int max) {
        if (tekst == null) return "";
        String cist = tekst.trim();
        return cist.length() <= max ? cist : cist.substring(0, max);
    }

    private static NfcOcitanje mapiraj(ResultSet rs) throws SQLException {
        NfcOcitanje o = new NfcOcitanje();
        o.setOcitanjeId(rs.getLong("ocitanje_id"));
        int karticaId = rs.getInt("kartica_id");
        o.setKarticaId(rs.wasNull() ? null : karticaId);
        int zapId = rs.getInt("zaposlenik_id");
        o.setZaposlenikId(rs.wasNull() ? null : zapId);
        long smjenaId = rs.getLong("smjena_id");
        o.setSmjenaId(rs.wasNull() ? null : smjenaId);
        int korId = rs.getInt("unosio_korisnik_id");
        o.setUnosioKorisnikId(rs.wasNull() ? null : korId);
        o.setOcitaniUid(rs.getString("ocitani_uid"));
        Timestamp ts = rs.getTimestamp("datum_vrijeme");
        o.setDatumVrijeme(ts == null ? null : ts.toLocalDateTime());
        o.setNacinOcitanja(rs.getString("nacin_ocitanja"));
        o.setRezultat(rs.getString("rezultat"));
        o.setRazlogOdbijanja(rs.getString("razlog_odbijanja"));
        o.setZaposlenikImePrezime(rs.getString("zaposlenik_ime_prezime"));
        o.setOdjelNaziv(rs.getString("odjel_naziv"));
        return o;
    }
}