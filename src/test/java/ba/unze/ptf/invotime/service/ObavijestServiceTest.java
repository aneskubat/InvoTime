package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.dao.ObavijestDAO;
import ba.unze.ptf.invotime.dao.RadnaSmjenaDAO;
import ba.unze.ptf.invotime.model.DospjelaFaktura;
import ba.unze.ptf.invotime.model.FilterSmjena;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Obavijest;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** INV-22: ko dobija koja upozorenja i kada se smjena smatra neodjavljenom (bez baze). */
class ObavijestServiceTest {

    private static final LocalDate DANAS = LocalDate.of(2026, 12, 18);

    private final ObavijestService servis = new ObavijestService(new AuthorizationService(),
            new ObavijestDAO() {
                @Override
                public List<DospjelaFaktura> dospjeleFakture(LocalDate danas) {
                    return List.of(faktura(danas.minusDays(3)));
                }
            },
            new RadnaSmjenaDAO() {
                @Override
                public List<RadnaSmjena> pretrazi(FilterSmjena filter) {
                    assertTrue(filter.isSamoNaPoslu());
                    return List.of(smjena(7, DANAS.atTime(6, 0)), smjena(8, DANAS.minusDays(1).atTime(7, 0)));
                }
            });

    @AfterEach
    void odjava() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void adminVidiNeodjavljeneIDospjeleFakture() throws SQLException {
        prijavi("ADMIN");
        List<Obavijest> lista = servis.aktivne(DANAS);
        assertEquals(List.of(Obavijest.Tip.NEDOSTAJE_ODJAVA, Obavijest.Tip.DOSPJELA_FAKTURA),
                lista.stream().map(Obavijest::tip).toList());
        assertEquals(8, lista.get(0).referencaId(), "Danasnja otvorena smjena nije propust");
    }

    @Test
    void racunovodjaVidiSamoFakture() throws SQLException {
        prijavi("RACUNOVODJA");
        assertEquals(List.of(Obavijest.Tip.DOSPJELA_FAKTURA),
                servis.aktivne(DANAS).stream().map(Obavijest::tip).toList());
    }

    @Test
    void radnikNemaUpozorenja() throws SQLException {
        prijavi("RADNIK");
        assertTrue(servis.aktivne(DANAS).isEmpty());
    }

    @Test
    void bezPrijaveJePristupOdbijen() {
        assertThrows(AccessDeniedException.class, () -> servis.aktivne(DANAS));
    }

    @Test
    void odjavljenaSmjenaNijePropust() {
        RadnaSmjena s = smjena(1, DANAS.minusDays(1).atTime(7, 0));
        assertTrue(ObavijestService.jeNeodjavljenaOdRanije(s, DANAS));
        s.setVrijemeOdlaska(DANAS.minusDays(1).atTime(15, 0));
        assertFalse(ObavijestService.jeNeodjavljenaOdRanije(s, DANAS));
    }

    @Test
    void tekstFaktureImaRokKasnjenjeIIznos() {
        Obavijest o = ObavijestService.zaFakturu(faktura(DANAS.minusDays(1)), DANAS);
        assertEquals("Dospjela faktura 7/2026: Željezara", o.naslov());
        assertEquals("Rok 17.12.2026 · kasni 1 dan · neplaćeno 117.00 KM", o.opis());
        assertTrue(ObavijestService.zaFakturu(faktura(DANAS.minusDays(11)), DANAS).opis().contains("11 dana"));
        assertTrue(ObavijestService.zaFakturu(faktura(DANAS.minusDays(21)), DANAS).opis().contains("21 dan ·"));
    }

    private static DospjelaFaktura faktura(LocalDate rok) {
        return new DospjelaFaktura(5, "7/2026", "Željezara", rok, new BigDecimal("117.00"), "BAM");
    }

    private static RadnaSmjena smjena(long id, LocalDateTime dolazak) {
        RadnaSmjena s = new RadnaSmjena();
        s.setSmjenaId(id);
        s.setIme("Amir");
        s.setPrezime("Hodžić");
        s.setOdjelNaziv("Fitness");
        s.setVrijemeDolaska(dolazak);
        return s;
    }

    private static void prijavi(String uloga) {
        Korisnik k = new Korisnik();
        k.setUlogaNaziv(uloga);
        k.setAktivan(true);
        k.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(k);
    }
}
