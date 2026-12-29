package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.NfcEvidencijaRezultat;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.service.NfcTerminalService.Odluka;
import ba.unze.ptf.invotime.service.NfcTerminalService.PodaciKartice;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class NfcTerminalServiceTest {

    private static final Duration COOLDOWN = Duration.ofSeconds(30);
    private static final LocalDateTime SADA = LocalDateTime.of(2026, 5, 10, 16, 15, 0);

    private static PodaciKartice aktivnaKartica() {
        return new PodaciKartice(
                10, "04A1B2C3", true,
                5, "Amar", "Kovačević", true,
                1, "Metalne konstrukcije"
        );
    }

    @Test
    void odbijaNepoznatuKarticu() {
        Odluka o = NfcTerminalService.odluciAkciju(null, null, null, SADA, COOLDOWN);
        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().toLowerCase().contains("nepoznata"));
    }

    @Test
    void odbijaDeaktiviranuKarticu() {
        PodaciKartice ugasena = new PodaciKartice(
                10, "04A1B2C3", false, 5, "Amar", "Kovačević", true, 1, "Metalne konstrukcije"
        );
        Odluka o = NfcTerminalService.odluciAkciju(ugasena, null, null, SADA, COOLDOWN);
        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().toLowerCase().contains("deaktivirana"));
    }

    @Test
    void odbijaNeaktivnogZaposlenika() {
        PodaciKartice neaktivan = new PodaciKartice(
                10, "04A1B2C3", true, 5, "Amar", "Kovačević", false, 1, "Metalne konstrukcije"
        );
        Odluka o = NfcTerminalService.odluciAkciju(neaktivan, null, null, SADA, COOLDOWN);
        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().toLowerCase().contains("nije aktivan"));
    }

    @Test
    void prvoPrislanjanjeBiljeziCheckIn() {
        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), null, null, SADA, COOLDOWN);
        assertEquals(NfcEvidencijaRezultat.Tip.CHECK_IN, o.tip());
        assertEquals(SADA, o.vrijemeDolaska());
        assertNull(o.vrijemeOdlaska());
        assertEquals(RadnaSmjena.STATUS_OTVORENA, o.noviStatusSmjene());
        assertNull(o.upozorenje());
    }

    @Test
    void drugoPrislanjanjeBiljeziCheckOutIRacunaTrajanje() {
        RadnaSmjena otvorena = new RadnaSmjena();
        otvorena.setSmjenaId(42L);
        otvorena.setVrijemeDolaska(LocalDateTime.of(2026, 5, 10, 8, 0, 0));
        otvorena.setStatus(RadnaSmjena.STATUS_OTVORENA);

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), otvorena, null, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.CHECK_OUT, o.tip());
        assertEquals(42L, o.postojecaSmjenaId());
        assertEquals(Duration.ofHours(8).plusMinutes(15), o.trajanje());
        assertEquals("8 h 15 min", RadnaSmjena.formatirajTrajanje(o.trajanje()));
        assertEquals(RadnaSmjena.STATUS_ZATVORENA, o.noviStatusSmjene());
    }

    @Test
    void korigovanaOtvorenaSmjenaZadrzavaStatusKorigovanaNaOdjavi() {
        RadnaSmjena otvorena = new RadnaSmjena();
        otvorena.setSmjenaId(43L);
        otvorena.setVrijemeDolaska(LocalDateTime.of(2026, 5, 10, 8, 0, 0));
        otvorena.setBrojKorekcija(1);

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), otvorena, null, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.CHECK_OUT, o.tip());
        assertEquals(RadnaSmjena.STATUS_KORIGOVANA, o.noviStatusSmjene());
    }

    @Test
    void sprecavaDuploPrislanjanjeOdmahNakonCheckIn() {
        RadnaSmjena otvorena = new RadnaSmjena();
        otvorena.setSmjenaId(44L);
        otvorena.setVrijemeDolaska(SADA.minusSeconds(10));

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), otvorena, null, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().contains("prijavljeni"));
    }

    @Test
    void sprecavaDupluPrijavuOdmahNakonCheckOut() {
        LocalDateTime zadnjiOdlazak = SADA.minusSeconds(12);

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), null, zadnjiOdlazak, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().contains("odjavili"));
    }

    @Test
    void zaboravljenaOdjavaStarijaOd24hOtvaraNovuSmjenuUzUpozorenje() {
        RadnaSmjena stara = new RadnaSmjena();
        stara.setSmjenaId(15L);
        stara.setVrijemeDolaska(SADA.minusHours(26));

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), stara, null, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.CHECK_IN, o.tip());
        assertNull(o.postojecaSmjenaId());
        assertNotNull(o.upozorenje());
        assertTrue(o.upozorenje().contains("nije odjavljena"));
    }

    @Test
    void odbijaOdjavuAkoJeVrijemePrijeDolaska() {
        RadnaSmjena buduca = new RadnaSmjena();
        buduca.setSmjenaId(99L);
        buduca.setVrijemeDolaska(SADA.plusMinutes(5));

        Odluka o = NfcTerminalService.odluciAkciju(aktivnaKartica(), buduca, null, SADA, COOLDOWN);

        assertEquals(NfcEvidencijaRezultat.Tip.ODBIJENO, o.tip());
        assertTrue(o.poruka().toLowerCase().contains("prije vremena dolaska"));
    }
}