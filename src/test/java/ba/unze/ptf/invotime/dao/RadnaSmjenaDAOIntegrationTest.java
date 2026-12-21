package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.FilterSmjena;
import ba.unze.ptf.invotime.model.KorekcijaSmjene;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.RadnaSmjena;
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
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * INV-18 nad pravom MySQL bazom: pretraga, indikator "na poslu" i korekcija sa zapisom razloga.
 * Pokrece se samo lokalno: {@code mvn test -Dintegration.tests=true} (na CI nema baze).
 * Pravi svog testnog radnika i sve iza sebe brise.
 */
@EnabledIfSystemProperty(named = "integration.tests", matches = "true")
class RadnaSmjenaDAOIntegrationTest {

    private static final String RAZLOG = "INV-18 test: zaboravljena odjava";

    private final RadnaSmjenaDAO dao = new RadnaSmjenaDAO();
    private Connection conn;
    private int zaposlenikId;
    private int odjelId;
    private LocalDateTime jucer7h;

    @BeforeEach
    void pripremi() throws SQLException {
        conn = DatabaseConnection.getInstance().getConnection();
        Korisnik admin = new Korisnik();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("""
                     SELECT k.korisnik_id, k.zaposlenik_id FROM korisnici k JOIN uloge u ON u.uloga_id = k.uloga_id
                     WHERE u.naziv = 'ADMIN' AND k.aktivan = TRUE LIMIT 1""")) {
            assertTrue(rs.next(), "U lokalnoj bazi treba postojati aktivan ADMIN korisnik");
            admin.setKorisnikId(rs.getInt(1));
            admin.setZaposlenikId(rs.getInt(2));
        }
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);

        try (Statement st = conn.createStatement(); ResultSet rs = st.executeQuery("SELECT MIN(odjel_id) FROM odjeli")) {
            rs.next();
            odjelId = rs.getInt(1);
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO zaposlenici (odjel_id, ime, prezime, datum_zaposlenja) VALUES (?, 'Test', 'INV18', CURDATE())",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, odjelId);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                zaposlenikId = rs.getInt(1);
            }
        }
        jucer7h = LocalDate.now().minusDays(1).atTime(7, 0);
    }

    @AfterEach
    void pocisti() throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "DELETE k FROM korekcije_smjena k JOIN radne_smjene s ON s.smjena_id = k.smjena_id WHERE s.zaposlenik_id = ?")) {
            ps.setInt(1, zaposlenikId);
            ps.executeUpdate();
        }
        for (String sql : new String[] {"DELETE FROM radne_smjene WHERE zaposlenik_id = ?",
                "DELETE FROM zaposlenici WHERE zaposlenik_id = ?"}) {
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, zaposlenikId);
                ps.executeUpdate();
            }
        }
        SessionManager.getInstance().odjavi();
    }

    private long dodajSmjenu(LocalDateTime dolazak, LocalDateTime odlazak) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO radne_smjene (zaposlenik_id, vrijeme_dolaska, vrijeme_odlaska, nacin_odlaska, status) VALUES (?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, zaposlenikId);
            ps.setTimestamp(2, Timestamp.valueOf(dolazak));
            ps.setTimestamp(3, odlazak == null ? null : Timestamp.valueOf(odlazak));
            ps.setString(4, odlazak == null ? null : "NFC");
            ps.setString(5, odlazak == null ? "OTVORENA" : "ZATVORENA");
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private RadnaSmjena nadji(long smjenaId) throws SQLException {
        FilterSmjena f = new FilterSmjena();
        f.setZaposlenikId(zaposlenikId);
        return dao.pretrazi(f).stream().filter(s -> s.getSmjenaId() == smjenaId).findFirst().orElseThrow();
    }

    @Test
    void filtriranjePoRadnikuOdjeluIDatumu() throws SQLException {
        long jucer = dodajSmjenu(jucer7h, jucer7h.plusHours(8));
        long prijeSedmicu = dodajSmjenu(jucer7h.minusDays(10), jucer7h.minusDays(10).plusHours(8));

        FilterSmjena f = new FilterSmjena();
        f.setZaposlenikId(zaposlenikId);
        f.setOdjelId(odjelId);
        f.setDatumOd(jucer7h.toLocalDate());
        f.setDatumDo(jucer7h.toLocalDate());
        List<RadnaSmjena> rezultat = dao.pretrazi(f);
        assertEquals(List.of(jucer), rezultat.stream().map(RadnaSmjena::getSmjenaId).toList());

        f.setDatumOd(null);
        f.setDatumDo(null);
        assertEquals(2, dao.pretrazi(f).size());
        assertTrue(dao.pretrazi(f).stream().anyMatch(s -> s.getSmjenaId() == prijeSedmicu));
    }

    @Test
    void otvorenaSmjenaJeNaPosluINaVrhu() throws SQLException {
        int prije = dao.brojNaPoslu();
        dodajSmjenu(jucer7h.minusDays(1), jucer7h.minusDays(1).plusHours(8));
        LocalDateTime prijeDvaSata = LocalDateTime.now().withNano(0).minusHours(2);
        long otvorena = dodajSmjenu(prijeDvaSata, null);

        assertEquals(prije + 1, dao.brojNaPoslu());
        FilterSmjena f = new FilterSmjena();
        f.setZaposlenikId(zaposlenikId);
        RadnaSmjena prva = dao.pretrazi(f).get(0);
        assertEquals(otvorena, prva.getSmjenaId());
        assertTrue(prva.isNaPoslu(LocalDateTime.now()));

        f.setSamoNaPoslu(true);
        assertEquals(List.of(otvorena), dao.pretrazi(f).stream().map(RadnaSmjena::getSmjenaId).toList());
    }

    @Test
    void zaboravljenaOdjavaSeNeBrojiKaoNaPoslu() throws SQLException {
        int prije = dao.brojNaPoslu();
        long stara = dodajSmjenu(LocalDateTime.now().withNano(0).minusHours(30), null);

        assertEquals(prije, dao.brojNaPoslu(), "otvorena smjena starija od 24 h je zaboravljena odjava");
        assertTrue(nadji(stara).isZaboravljenaOdjava(LocalDateTime.now()));

        FilterSmjena f = new FilterSmjena();
        f.setZaposlenikId(zaposlenikId);
        f.setSamoNaPoslu(true);
        assertEquals(List.of(stara), dao.pretrazi(f).stream().map(RadnaSmjena::getSmjenaId).toList(),
                "filter 'Samo bez odjave' prikazuje i zaboravljene odjave da ih admin moze korigovati");
    }

    @Test
    void naknadniUpisOdjaveZatvaraSmjenuIBiljeziRazlog() throws SQLException {
        long id = dodajSmjenu(jucer7h, null);
        dao.koriguj(id, KorekcijaSmjene.Tip.ODLAZAK, jucer7h.plusHours(8).plusMinutes(30), "  " + RAZLOG + "  ");

        RadnaSmjena s = nadji(id);
        assertFalse(s.isBezOdjave());
        assertEquals(jucer7h.plusHours(8).plusMinutes(30), s.getVrijemeOdlaska());
        assertEquals(RadnaSmjena.STATUS_KORIGOVANA, s.getStatus());
        assertEquals(RadnaSmjena.NACIN_RUCNO, s.getNacinOdlaska());
        assertEquals(1, s.getBrojKorekcija());

        KorekcijaSmjene k = dao.dohvatiKorekcije(id).get(0);
        assertEquals(KorekcijaSmjene.Tip.ODLAZAK, k.getTip());
        assertNull(k.getStaroVrijeme());
        assertEquals(jucer7h.plusHours(8).plusMinutes(30), k.getNovoVrijeme());
        assertEquals(RAZLOG, k.getRazlog());
        assertEquals(SessionManager.getInstance().getPrijavljeniKorisnik().getKorisnikId(), k.getAdminKorisnikId());
    }

    @Test
    void izmjenaDolaskaPamtiStaroVrijeme() throws SQLException {
        long id = dodajSmjenu(jucer7h, jucer7h.plusHours(8));
        dao.koriguj(id, KorekcijaSmjene.Tip.DOLAZAK, jucer7h.minusMinutes(45), RAZLOG);

        assertEquals(jucer7h.minusMinutes(45), nadji(id).getVrijemeDolaska());
        assertEquals(jucer7h, dao.dohvatiKorekcije(id).get(0).getStaroVrijeme());
    }

    @Test
    void korekcijaDolaskaOtvoreneSmjeneJeOstavljaOtvorenom() throws SQLException {
        long id = dodajSmjenu(jucer7h, null);
        dao.koriguj(id, KorekcijaSmjene.Tip.DOLAZAK, jucer7h.plusMinutes(10), RAZLOG);

        RadnaSmjena s = nadji(id);
        assertTrue(s.isBezOdjave());
        assertEquals(RadnaSmjena.STATUS_OTVORENA, s.getStatus());
    }

    @Test
    void preklapanjeSaDrugomSmjenomSeOdbijaIBazaOstajeIsta() throws SQLException {
        // prva smjena pocinje u 03:00 bez odjave, druga traje 07:00-15:00; odjava prve u 08:00 bi ih preklopila
        long prva = dodajSmjenu(jucer7h.minusHours(4), null);
        dodajSmjenu(jucer7h, jucer7h.plusHours(8));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> dao.koriguj(prva, KorekcijaSmjene.Tip.ODLAZAK, jucer7h.plusHours(1), RAZLOG));
        assertTrue(e.getMessage().contains("preklapa"));
        assertTrue(nadji(prva).isBezOdjave());
        assertTrue(dao.dohvatiKorekcije(prva).isEmpty());
    }

    @Test
    void korekcijaBezRazlogaSeOdbija() throws SQLException {
        long id = dodajSmjenu(jucer7h, null);
        assertThrows(IllegalArgumentException.class,
                () -> dao.koriguj(id, KorekcijaSmjene.Tip.ODLAZAK, jucer7h.plusHours(8), " "));
        assertTrue(nadji(id).isBezOdjave());
    }
}
