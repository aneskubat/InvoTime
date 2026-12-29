package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Artikal;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.math.BigDecimal;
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
class ArtikalDAOIntegrationTest {

    private final ArtikalDAO dao = new ArtikalDAO();
    private final List<Integer> kreiraniId = new ArrayList<>();
    private String validanTip = "USLUGA";

    @BeforeEach
    void pripremi() throws SQLException {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT tip FROM artikli LIMIT 1")) {
            if (rs.next() && rs.getString(1) != null) {
                validanTip = rs.getString(1);
            }
        }
    }

    @AfterEach
    void pocisti() throws SQLException {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM artikli WHERE artikal_id = ?")) {
            for (Integer id : kreiraniId) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
        }
        kreiraniId.clear();
    }

    private Artikal napraviArtikal(String sufiks) {
        Artikal a = new Artikal();
        a.setSifra("INV25-" + sufiks);
        a.setNaziv("Testni artikal " + sufiks);
        a.setOpis("Opis za INV-25 integracijski test");
        a.setTip(validanTip);
        a.setJedinicaMjere("kom");
        a.setCijenaBezPdv(new BigDecimal("50.00"));
        a.setPdvStopa(new BigDecimal("17.00"));
        a.setAktivan(true);
        return a;
    }

    @Test
    void dodajPronadjiIAzurirajArtikal() throws SQLException {
        String sufiks = String.valueOf(System.nanoTime() % 1_000_000);
        int id = dao.dodaj(napraviArtikal(sufiks));
        kreiraniId.add(id);

        Optional<Artikal> ucitani = dao.pronadjiPoId(id);
        assertTrue(ucitani.isPresent());
        assertEquals("INV25-" + sufiks, ucitani.get().getSifra());
        assertTrue(dao.dohvatiSve().stream().anyMatch(a -> a.getArtikalId() == id));

        Artikal zaIzmjenu = ucitani.get();
        zaIzmjenu.setNaziv("Azurirani artikal " + sufiks);
        zaIzmjenu.setCijenaBezPdv(new BigDecimal("75.50"));
        assertTrue(dao.azuriraj(zaIzmjenu));

        Artikal nakon = dao.pronadjiPoId(id).orElseThrow();
        assertEquals("Azurirani artikal " + sufiks, nakon.getNaziv());
        assertEquals(0, new BigDecimal("75.50").compareTo(nakon.getCijenaBezPdv()));
    }

    @Test
    void deaktivirajIAktivirajArtikal() throws SQLException {
        String sufiks = String.valueOf(System.nanoTime() % 1_000_000);
        int id = dao.dodaj(napraviArtikal(sufiks));
        kreiraniId.add(id);

        assertTrue(dao.deaktiviraj(id));
        assertFalse(dao.pronadjiPoId(id).orElseThrow().isAktivan());

        assertTrue(dao.aktiviraj(id));
        assertTrue(dao.pronadjiPoId(id).orElseThrow().isAktivan());
    }
}