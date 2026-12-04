package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import ba.unze.ptf.invotime.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class KorisnikDAO {

    private static final String SELECT_BASE = """
            SELECT k.korisnik_id, k.zaposlenik_id, k.uloga_id, k.korisnicko_ime,
                   k.lozinka_hash, k.aktivan, k.zadnja_prijava,
                   u.naziv AS uloga_naziv,
                   z.ime, z.prezime, z.aktivan AS zaposlenik_aktivan,
                   o.odjel_id, o.naziv AS odjel_naziv
            FROM korisnici k
            INNER JOIN uloge u ON k.uloga_id = u.uloga_id
            INNER JOIN zaposlenici z ON k.zaposlenik_id = z.zaposlenik_id
            INNER JOIN odjeli o ON z.odjel_id = o.odjel_id
            """;

    public Optional<Korisnik> pronadjiPoKorisnickomImenu(String korisnickoIme) throws SQLException {
        String sql = SELECT_BASE + " WHERE k.korisnicko_ime = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, korisnickoIme.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapirajKorisnika(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Provjerava kredencijale isključivo putem jBCrypt-a i provjerava da li su
     * i korisnički nalog i povezani zaposlenik aktivni.
     */
    public Optional<Korisnik> autentificiraj(String korisnickoIme, String plainLozinka) throws SQLException {
        Optional<Korisnik> pronadjeni = pronadjiPoKorisnickomImenu(korisnickoIme);
        if (pronadjeni.isEmpty()) {
            return Optional.empty();
        }

        Korisnik korisnik = pronadjeni.get();
        if (!korisnik.isAktivan() || !korisnik.isZaposlenikAktivan()) {
            return Optional.empty();
        }

        if (!PasswordUtil.provjeriLozinku(plainLozinka, korisnik.getLozinkaHash())) {
            return Optional.empty();
        }

        azurirajZadnjuPrijavu(korisnik.getKorisnikId());
        korisnik.setZadnjaPrijava(LocalDateTime.now());
        return Optional.of(korisnik);
    }

    public void azurirajZadnjuPrijavu(int korisnikId) throws SQLException {
        String sql = "UPDATE korisnici SET zadnja_prijava = CURRENT_TIMESTAMP WHERE korisnik_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, korisnikId);
            ps.executeUpdate();
        }
    }

    /**
     * Kreira novog korisnika sa automatskim jBCrypt hashiranjem lozinke
     * (nikada ne sprema plain-text lozinku u bazu).
     */
    public int kreirajKorisnika(int zaposlenikId, int ulogaId, String korisnickoIme, String plainLozinka)
            throws SQLException {
        String hash = PasswordUtil.hashirajLozinku(plainLozinka);
        String sql = """
                INSERT INTO korisnici (zaposlenik_id, uloga_id, korisnicko_ime, lozinka_hash, aktivan)
                VALUES (?, ?, ?, ?, TRUE)
                """;
        Connection conn = DatabaseConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, zaposlenikId);
            ps.setInt(2, ulogaId);
            ps.setString(3, korisnickoIme.trim());
            ps.setString(4, hash);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Kreiranje korisnika nije vratilo generisani korisnik_id.");
    }

    public boolean promijeniLozinku(int korisnikId, String novaPlainLozinka) throws SQLException {
        String noviHash = PasswordUtil.hashirajLozinku(novaPlainLozinka);
        String sql = "UPDATE korisnici SET lozinka_hash = ? WHERE korisnik_id = ?";
        Connection conn = DatabaseConnection.getInstance().getConnection();

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, noviHash);
            ps.setInt(2, korisnikId);
            return ps.executeUpdate() > 0;
        }
    }

    private Korisnik mapirajKorisnika(ResultSet rs) throws SQLException {
        Korisnik k = new Korisnik();
        k.setKorisnikId(rs.getInt("korisnik_id"));
        k.setZaposlenikId(rs.getInt("zaposlenik_id"));
        k.setUlogaId(rs.getInt("uloga_id"));
        k.setKorisnickoIme(rs.getString("korisnicko_ime"));
        k.setLozinkaHash(rs.getString("lozinka_hash"));
        k.setAktivan(rs.getBoolean("aktivan"));

        Timestamp ts = rs.getTimestamp("zadnja_prijava");
        if (ts != null) {
            k.setZadnjaPrijava(ts.toLocalDateTime());
        }

        k.setUlogaNaziv(rs.getString("uloga_naziv"));
        k.setIme(rs.getString("ime"));
        k.setPrezime(rs.getString("prezime"));
        k.setZaposlenikAktivan(rs.getBoolean("zaposlenik_aktivan"));
        k.setOdjelId(rs.getInt("odjel_id"));
        k.setOdjelNaziv(rs.getString("odjel_naziv"));
        return k;
    }
}