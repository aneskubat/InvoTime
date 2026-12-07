package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Klijent;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import ba.unze.ptf.invotime.util.ValidationUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class KlijentDAO {
    private static final String COLUMNS = "klijent_id, naziv, adresa, grad, drzava, jib, pdv_broj, email, telefon, aktivan";
    private final AuthorizationService auth = new AuthorizationService();

    private void dozvola() { auth.zahtijevajPermisiju(Permisija.UPRAVLJANJE_KLIJENTIMA); }
    private Connection db() throws SQLException { return DatabaseConnection.getInstance().getConnection(); }

    public List<Klijent> dohvatiSve() throws SQLException {
        dozvola();
        List<Klijent> klijenti = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement("SELECT " + COLUMNS + " FROM klijenti ORDER BY naziv");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) klijenti.add(mapiraj(rs));
        }
        return klijenti;
    }

    public Optional<Klijent> pronadjiPoId(int id) throws SQLException {
        dozvola();
        try (PreparedStatement ps = db().prepareStatement("SELECT " + COLUMNS + " FROM klijenti WHERE klijent_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapiraj(rs)) : Optional.empty();
            }
        }
    }

    public int dodaj(Klijent k) throws SQLException {
        dozvola();
        validiraj(k);
        String sql = "INSERT INTO klijenti (naziv, adresa, grad, drzava, jib, pdv_broj, email, telefon, aktivan) VALUES (?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = db().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            postaviPolja(ps, k);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Nije vracen ID novog klijenta.");
    }

    public boolean azuriraj(Klijent k) throws SQLException {
        dozvola();
        validiraj(k);
        if (k.getKlijentId() <= 0) throw new IllegalArgumentException("Neispravan ID klijenta.");
        String sql = "UPDATE klijenti SET naziv=?, adresa=?, grad=?, drzava=?, jib=?, pdv_broj=?, email=?, telefon=?, aktivan=? WHERE klijent_id=?";
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            postaviPolja(ps, k);
            ps.setInt(10, k.getKlijentId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean deaktiviraj(int id) throws SQLException {
        dozvola();
        try (PreparedStatement ps = db().prepareStatement("UPDATE klijenti SET aktivan = FALSE WHERE klijent_id = ?")) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }
    public boolean aktiviraj(int klijentId) throws SQLException {
        String sql = """
        UPDATE klijenti
        SET aktivan = 1
        WHERE klijent_id = ?
        """;

        try (Connection conn = DatabaseConnection
                .getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, klijentId);
            return ps.executeUpdate() > 0;
        }
    }

    public static void validiraj(Klijent k) {
        if (k == null) throw new IllegalArgumentException("Klijent nije unesen.");
        if (!ValidationUtil.isPopunjeno(k.getNaziv())) throw new IllegalArgumentException("Naziv klijenta je obavezan.");
        if (!ValidationUtil.isPopunjeno(k.getDrzava())) throw new IllegalArgumentException("Drzava je obavezna.");
        if (!ValidationUtil.isValidJibOpcionalno(k.getJib())) throw new IllegalArgumentException("JIB mora imati tacno 13 cifara.");
        if (!ValidationUtil.isValidPdvOpcionalno(k.getPdvBroj())) throw new IllegalArgumentException("PDV broj mora imati tacno 12 cifara.");
        if (!ValidationUtil.isValidEmailOpcionalno(k.getEmail())) throw new IllegalArgumentException("Neispravan format e-mail adrese.");
        provjeriDuzinu(k.getNaziv(), 200, "Naziv");
        provjeriDuzinu(k.getAdresa(), 255, "Adresa");
        provjeriDuzinu(k.getGrad(), 100, "Grad");
        provjeriDuzinu(k.getDrzava(), 100, "Drzava");
        provjeriDuzinu(k.getEmail(), 150, "E-mail");
        provjeriDuzinu(k.getTelefon(), 35, "Telefon");
    }

    private static void provjeriDuzinu(String s, int max, String polje) {
        if (s != null && s.trim().length() > max) throw new IllegalArgumentException(polje + " ima vise od " + max + " znakova.");
    }

    private static String opt(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    private static void postaviPolja(PreparedStatement ps, Klijent k) throws SQLException {
        ps.setString(1, k.getNaziv().trim());
        ps.setString(2, opt(k.getAdresa()));
        ps.setString(3, opt(k.getGrad()));
        ps.setString(4, k.getDrzava().trim());
        ps.setString(5, opt(k.getJib()));
        ps.setString(6, opt(k.getPdvBroj()));
        ps.setString(7, opt(k.getEmail()));
        ps.setString(8, opt(k.getTelefon()));
        ps.setBoolean(9, k.isAktivan());
    }

    private static Klijent mapiraj(ResultSet rs) throws SQLException {
        Klijent k = new Klijent();
        k.setKlijentId(rs.getInt("klijent_id"));
        k.setNaziv(rs.getString("naziv"));
        k.setAdresa(rs.getString("adresa"));
        k.setGrad(rs.getString("grad"));
        k.setDrzava(rs.getString("drzava"));
        k.setJib(rs.getString("jib"));
        k.setPdvBroj(rs.getString("pdv_broj"));
        k.setEmail(rs.getString("email"));
        k.setTelefon(rs.getString("telefon"));
        k.setAktivan(rs.getBoolean("aktivan"));
        return k;
    }
}
