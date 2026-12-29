package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "integration.tests", matches = "true")
class KorisnikDAOIntegrationTest {

    private final KorisnikDAO dao = new KorisnikDAO();
    private Connection conn;
    private int zaposlenikId;
    private int ulogaId;
    private Integer kreiraniKorisnikId;
    private String testUsername;

    @BeforeEach
    void pripremi() throws SQLException {
        conn = DatabaseConnection.getInstance().getConnection();
        int odjelId;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT MIN(odjel_id) FROM odjeli")) {
            assertTrue(rs.next(), "Baza mora imati bar jedan odjel.");
            odjelId = rs.getInt(1);
        }
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT MIN(uloga_id) FROM uloge")) {
            assertTrue(rs.next(), "Baza mora imati bar jednu ulogu.");
            ulogaId = rs.getInt(1);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO zaposlenici (odjel_id, ime, prezime, datum_zaposlenja) VALUES (?, 'Test', 'INV25Korisnik', CURDATE())",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, odjelId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                zaposlenikId = rs.getInt(1);
            }
        }
        testUsername = "inv25_user_" + System.nanoTime() % 1_000_000;
    }

    @AfterEach
    void pocisti() throws SQLException {
        if (kreiraniKorisnikId != null) {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM korisnici WHERE korisnik_id = ?")) {
                ps.setInt(1, kreiraniKorisnikId);
                ps.executeUpdate();
            }
        }
        if (zaposlenikId > 0) {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM zaposlenici WHERE zaposlenik_id = ?")) {
                ps.setInt(1, zaposlenikId);
                ps.executeUpdate();
            }
        }
    }

    @Test
    void kreiranjeIAutentifikacijaKoristiBCryptHash() throws SQLException {
        kreiraniKorisnikId = dao.kreirajKorisnika(zaposlenikId, ulogaId, testUsername, "TajnaLozinka123!");

        Optional<Korisnik> pronadjeni = dao.pronadjiPoKorisnickomImenu(testUsername);
        assertTrue(pronadjeni.isPresent());
        assertNotEquals("TajnaLozinka123!", pronadjeni.get().getLozinkaHash());
        assertTrue(pronadjeni.get().getLozinkaHash().startsWith("$2"));

        Optional<Korisnik> prijava = dao.autentificiraj(testUsername, "TajnaLozinka123!");
        assertTrue(prijava.isPresent());
        assertNotNull(prijava.get().getZadnjaPrijava());

        assertTrue(dao.autentificiraj(testUsername, "PogresnaLozinka").isEmpty());
    }

    @Test
    void neaktivanKorisnikSeNeMozeAutentificirati() throws SQLException {
        kreiraniKorisnikId = dao.kreirajKorisnika(zaposlenikId, ulogaId, testUsername, "TajnaLozinka123!");

        try (PreparedStatement ps = conn.prepareStatement("UPDATE korisnici SET aktivan = FALSE WHERE korisnik_id = ?")) {
            ps.setInt(1, kreiraniKorisnikId);
            ps.executeUpdate();
        }

        assertTrue(dao.autentificiraj(testUsername, "TajnaLozinka123!").isEmpty());
    }

    @Test
    void promjenaLozinkeAzuriraHashIPrijavu() throws SQLException {
        kreiraniKorisnikId = dao.kreirajKorisnika(zaposlenikId, ulogaId, testUsername, "StaraLozinka1!");

        assertTrue(dao.promijeniLozinku(kreiraniKorisnikId, "NovaLozinka2!"));
        assertTrue(dao.autentificiraj(testUsername, "StaraLozinka1!").isEmpty());
        assertTrue(dao.autentificiraj(testUsername, "NovaLozinka2!").isPresent());
    }
}