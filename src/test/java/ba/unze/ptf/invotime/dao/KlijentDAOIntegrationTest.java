package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Klijent;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import ba.unze.ptf.invotime.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "integration.tests", matches = "true")
class KlijentDAOIntegrationTest {

    private final KlijentDAO dao = new KlijentDAO();
    private final List<Integer> kreiraniId = new ArrayList<>();
    private Connection conn;

    @BeforeEach
    void pripremi() throws SQLException {
        conn = DatabaseConnection.getInstance().getConnection();
        Korisnik admin = new Korisnik();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("""
                     SELECT k.korisnik_id, k.zaposlenik_id FROM korisnici k JOIN uloge u ON u.uloga_id = k.uloga_id
                     WHERE u.naziv = 'ADMIN' AND k.aktivan = TRUE LIMIT 1""")) {
            assertTrue(rs.next(), "U lokalnoj bazi treba postojati aktivan ADMIN korisnik.");
            admin.setKorisnikId(rs.getInt(1));
            admin.setZaposlenikId(rs.getInt(2));
        }
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);
    }

    @AfterEach
    void pocisti() throws SQLException {
        Connection c = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM klijenti WHERE klijent_id = ?")) {
            for (Integer id : kreiraniId) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
        kreiraniId.clear();
        SessionManager.getInstance().odjavi();
    }

    private Klijent napraviKlijenta(String naziv) {
        Klijent k = new Klijent();
        k.setNaziv(naziv);
        k.setAdresa("Testna ulica 10");
        k.setGrad("Zenica");
        k.setDrzava("BiH");
        k.setJib("4200000000099");
        k.setPdvBroj("200000000099");
        k.setEmail("inv25.klijent@example.com");
        k.setTelefon("+387 32 000 000");
        k.setAktivan(true);
        return k;
    }

    @Test
    void dodajPronadjiIAzurirajKlijenta() throws SQLException {
        Klijent novi = napraviKlijenta("INV25 Test Klijent d.o.o.");
        int id = dao.dodaj(novi);
        kreiraniId.add(id);

        Optional<Klijent> ucitani = dao.pronadjiPoId(id);
        assertTrue(ucitani.isPresent());
        assertEquals("INV25 Test Klijent d.o.o.", ucitani.get().getNaziv());
        assertTrue(dao.dohvatiSve().stream().anyMatch(k -> k.getKlijentId() == id));

        Klijent zaIzmjenu = ucitani.get();
        zaIzmjenu.setNaziv("INV25 Azurirani Klijent d.o.o.");
        zaIzmjenu.setGrad("Sarajevo");
        assertTrue(dao.azuriraj(zaIzmjenu));

        Klijent nakonIzmjene = dao.pronadjiPoId(id).orElseThrow();
        assertEquals("INV25 Azurirani Klijent d.o.o.", nakonIzmjene.getNaziv());
        assertEquals("Sarajevo", nakonIzmjene.getGrad());
    }

    @Test
    void deaktivirajIAktivirajKlijenta() throws SQLException {
        int id = dao.dodaj(napraviKlijenta("INV25 Aktivacija Test"));
        kreiraniId.add(id);

        assertTrue(dao.deaktiviraj(id));
        assertFalse(dao.pronadjiPoId(id).orElseThrow().isAktivan());

        assertTrue(dao.aktiviraj(id));
        assertTrue(dao.pronadjiPoId(id).orElseThrow().isAktivan());
    }

    @Test
    void pristupBezPrijaveBacaAccessDenied() {
        SessionManager.getInstance().odjavi();
        assertThrows(AccessDeniedException.class, dao::dohvatiSve);
    }
}