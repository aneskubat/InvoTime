package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "integration.tests", matches = "true")
class FakturaDAOIntegrationTest {

    private final FakturaDAO dao = new FakturaDAO();
    private final List<Long> kreiraneFakture = new ArrayList<>();

    private int firmaId;
    private int klijentId;
    private int odjelId;
    private int korisnikId;
    private int artikalId;

    @BeforeEach
    void pripremi() throws SQLException {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        firmaId = dao.pronadjiAktivnuFirmuId();
        klijentId = prviId(conn, "SELECT klijent_id FROM klijenti WHERE aktivan = TRUE LIMIT 1");
        odjelId = prviId(conn, "SELECT odjel_id FROM odjeli LIMIT 1");
        korisnikId = prviId(conn, "SELECT korisnik_id FROM korisnici WHERE aktivan = TRUE LIMIT 1");
        artikalId = prviId(conn, "SELECT artikal_id FROM artikli WHERE aktivan = TRUE LIMIT 1");
    }

    @AfterEach
    void pocisti() throws SQLException {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        for (String sql : new String[] {
                "DELETE FROM stavke_fakture WHERE faktura_id = ?",
                "DELETE FROM fakture WHERE faktura_id = ?"
        }) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (Long id : kreiraneFakture) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }
            }
        }
        kreiraneFakture.clear();
    }

    private int prviId(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            assertTrue(rs.next(), "Nedostaje testni zapis za upit: " + sql);
            return rs.getInt(1);
        }
    }

    private Faktura napraviNacrt(String broj, BigDecimal kolicina, BigDecimal cijena) {
        BigDecimal osnovica = kolicina.multiply(cijena).setScale(2);
        BigDecimal pdv = osnovica.multiply(new BigDecimal("0.17")).setScale(2);
        BigDecimal ukupno = osnovica.add(pdv);

        Faktura f = new Faktura();
        f.setBrojFakture(broj);
        f.setFirmaId(firmaId);
        f.setKlijentId(klijentId);
        f.setOdjelId(odjelId);
        f.setKreiraoKorisnikId(korisnikId);
        f.setDatumIzdavanja(LocalDate.of(2099, 1, 15));
        f.setDatumDospijeca(LocalDate.of(2099, 1, 30));
        f.setValuta("BAM");
        f.setStatus("NACRT");
        f.setNacinPlacanja("VIRMAN");
        f.setOsnovica(osnovica);
        f.setPdvIznos(pdv);
        f.setUkupanIznos(ukupno);
        f.setNapomena("INV-25 DAO test");

        StavkaFakture s = new StavkaFakture();
        s.setArtikalId(artikalId);
        s.setRedniBroj(1);
        s.setSifraArtikla("TST-1");
        s.setNazivArtikla("Test stavka");
        s.setJedinicaMjere("kom");
        s.setKolicina(kolicina);
        s.setJedinicnaCijena(cijena);
        s.setPdvStopa(new BigDecimal("17.00"));
        s.setOsnovica(osnovica);
        s.setPdvIznos(pdv);
        s.setUkupno(ukupno);

        f.setStavke(new ArrayList<>(List.of(s)));
        return f;
    }

    @Test
    void zivotniCiklusFaktureNacrtIzdataStornirana() throws SQLException {
        Faktura nacrt = napraviNacrt("2099-9001", new BigDecimal("2"), new BigDecimal("100.00"));
        long id = dao.sacuvajFakturu(nacrt);
        kreiraneFakture.add(id);

        assertTrue(dao.postojiBrojFakture("2099-9001"));
        assertFalse(dao.postojiBrojFakture("2099-9001", id));

        Faktura ucitana = dao.pronadjiFakturuPoId(id);
        assertNotNull(ucitana);
        assertNotNull(ucitana.getIzdavalacNaziv());
        assertNotNull(ucitana.getKlijentNaziv());
        assertEquals(1, ucitana.getStavke().size());
        assertEquals(0, new BigDecimal("234.00").compareTo(ucitana.getUkupanIznos()));

        // Izmjena nacrta (nova kolicina: 3 x 100 = 300 + 51 PDV = 351)
        Faktura izmijenjena = napraviNacrt("2099-9001", new BigDecimal("3"), new BigDecimal("100.00"));
        izmijenjena.setFakturaId(id);
        assertTrue(dao.azurirajFakturu(izmijenjena));
        assertEquals(0, new BigDecimal("351.00").compareTo(dao.pronadjiFakturuPoId(id).getUkupanIznos()));

        // Izdavanje: NACRT -> IZDATA
        assertTrue(dao.izdajFakturu(id));
        assertEquals("IZDATA", dao.pronadjiFakturuPoId(id).getStatus());

        // Izdata faktura se ne smije mijenjati ni brisati kao nacrt
        assertFalse(dao.azurirajFakturu(izmijenjena));
        assertFalse(dao.obrisiNacrt(id));

        // Storniranje: IZDATA -> STORNIRANA
        assertTrue(dao.stornirajFakturu(id));
        assertEquals("STORNIRANA", dao.pronadjiFakturuPoId(id).getStatus());
        assertFalse(dao.imaUplate(id));
    }

    @Test
    void obrisiNacrtUklanjaFakturuUStatusuNacrt() throws SQLException {
        Faktura nacrt = napraviNacrt("2099-9002", new BigDecimal("1"), new BigDecimal("50.00"));
        long id = dao.sacuvajFakturu(nacrt);
        kreiraneFakture.add(id);

        assertTrue(dao.obrisiNacrt(id));
        assertNull(dao.pronadjiFakturuPoId(id));
    }
}