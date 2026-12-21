package ba.unze.ptf.invotime.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** INV-18: stanje "na poslu" i racunanje trajanja smjene. */
class RadnaSmjenaTest {

    private static final LocalDateTime DOLAZAK = LocalDateTime.of(2026, 12, 18, 7, 0);

    private RadnaSmjena smjena(LocalDateTime odlazak) {
        RadnaSmjena s = new RadnaSmjena();
        s.setVrijemeDolaska(DOLAZAK);
        s.setVrijemeOdlaska(odlazak);
        return s;
    }

    @Test void smjenaBezOdlaskaZnaciDaJeRadnikNaPoslu() {
        RadnaSmjena s = smjena(null);
        assertTrue(s.isBezOdjave());
        assertTrue(s.isNaPoslu(DOLAZAK.plusHours(3)));
        assertFalse(s.isZaboravljenaOdjava(DOLAZAK.plusHours(3)));
    }

    @Test void zatvorenaSmjenaNijeNaPoslu() {
        RadnaSmjena s = smjena(DOLAZAK.plusHours(8));
        assertFalse(s.isBezOdjave());
        assertFalse(s.isNaPoslu(DOLAZAK.plusHours(3)));
        assertFalse(s.isZaboravljenaOdjava(DOLAZAK.plusDays(3)));
    }

    @Test void otvorenaSmjenaStarijaOd24SataJeZaboravljenaOdjava() {
        RadnaSmjena s = smjena(null);
        assertTrue(s.isNaPoslu(DOLAZAK.plusHours(24)), "tacno 24 h je jos uvijek smjena u toku");
        LocalDateTime sutra = DOLAZAK.plusHours(24).plusMinutes(1);
        assertTrue(s.isZaboravljenaOdjava(sutra));
        assertFalse(s.isNaPoslu(sutra));
        assertTrue(s.isBezOdjave());
    }

    @Test void zaboravljenaOdjavaNemaTrajanje() {
        assertEquals(Duration.ZERO, smjena(null).getTrajanje(DOLAZAK.plusDays(2)));
    }

    @Test void trajanjeZatvoreneSmjeneJeOdDolaskaDoOdlaska() {
        RadnaSmjena s = smjena(DOLAZAK.plusHours(8).plusMinutes(5));
        assertEquals(Duration.ofMinutes(8 * 60 + 5), s.getTrajanje(DOLAZAK.plusDays(3)));
    }

    @Test void trajanjeAktivneSmjeneSeRacunaDoSada() {
        assertEquals(Duration.ofHours(3), smjena(null).getTrajanje(DOLAZAK.plusHours(3)));
    }

    @Test void odlazakPrijeDolaskaDajeNulaTrajanje() {
        assertEquals(Duration.ZERO, RadnaSmjena.izracunajTrajanje(DOLAZAK, DOLAZAK.minusMinutes(1)));
        assertEquals(Duration.ZERO, RadnaSmjena.izracunajTrajanje(null, DOLAZAK));
    }

    @Test void formatTrajanja() {
        assertEquals("8 h 05 min", RadnaSmjena.formatirajTrajanje(Duration.ofMinutes(485)));
        assertEquals("0 h 00 min", RadnaSmjena.formatirajTrajanje(null));
        assertEquals("27 h 30 min", RadnaSmjena.formatirajTrajanje(Duration.ofMinutes(27 * 60 + 30)));
    }

    @Test void imePrezime() {
        RadnaSmjena s = new RadnaSmjena();
        s.setIme("Amir");
        s.setPrezime("Hodzic");
        assertEquals("Amir Hodzic", s.getImePrezime());
    }
}
