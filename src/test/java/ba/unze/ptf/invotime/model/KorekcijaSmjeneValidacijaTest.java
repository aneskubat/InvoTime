package ba.unze.ptf.invotime.model;

import ba.unze.ptf.invotime.dao.RadnaSmjenaDAO;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static ba.unze.ptf.invotime.model.KorekcijaSmjene.Tip.DOLAZAK;
import static ba.unze.ptf.invotime.model.KorekcijaSmjene.Tip.ODLAZAK;
import static org.junit.jupiter.api.Assertions.*;

/** INV-18: pravila administratorske korekcije smjene (bez baze). */
class KorekcijaSmjeneValidacijaTest {

    private static final LocalDateTime DOLAZAK_7H = LocalDateTime.of(2026, 12, 17, 7, 0);
    private static final LocalDateTime SADA = LocalDateTime.of(2026, 12, 18, 10, 0);
    private static final String RAZLOG = "Radnik zaboravio prisloniti karticu";

    private RadnaSmjena otvorena() {
        RadnaSmjena s = new RadnaSmjena();
        s.setSmjenaId(1);
        s.setVrijemeDolaska(DOLAZAK_7H);
        return s;
    }

    private RadnaSmjena zatvorena() {
        RadnaSmjena s = otvorena();
        s.setVrijemeOdlaska(DOLAZAK_7H.plusHours(8));
        return s;
    }

    private String poruka(RadnaSmjena s, KorekcijaSmjene.Tip tip, LocalDateTime novo, String razlog) {
        return assertThrows(IllegalArgumentException.class,
                () -> RadnaSmjenaDAO.validirajKorekciju(s, tip, novo, razlog, SADA)).getMessage();
    }

    @Test void naknadniUpisZaboravljeneOdjaveJeDozvoljen() {
        assertDoesNotThrow(() -> RadnaSmjenaDAO.validirajKorekciju(
                otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(8), RAZLOG, SADA));
    }

    @Test void izmjenaVremenaDolaskaJeDozvoljena() {
        assertDoesNotThrow(() -> RadnaSmjenaDAO.validirajKorekciju(
                zatvorena(), DOLAZAK, DOLAZAK_7H.minusMinutes(30), RAZLOG, SADA));
    }

    @Test void razlogJeObavezan() {
        assertEquals("Razlog izmjene je obavezan.", poruka(otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(8), null));
        assertEquals("Razlog izmjene je obavezan.", poruka(otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(8), "   "));
    }

    @Test void predugRazlogSeOdbija() {
        String dug = "a".repeat(RadnaSmjenaDAO.MAX_DUZINA_RAZLOGA + 1);
        assertTrue(poruka(otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(8), dug).contains("znakova"));
    }

    @Test void smjenaTipIVrijemeSuObavezni() {
        assertThrows(IllegalArgumentException.class,
                () -> RadnaSmjenaDAO.validirajKorekciju(null, ODLAZAK, DOLAZAK_7H, RAZLOG, SADA));
        assertThrows(IllegalArgumentException.class,
                () -> RadnaSmjenaDAO.validirajKorekciju(otvorena(), null, DOLAZAK_7H, RAZLOG, SADA));
        assertThrows(IllegalArgumentException.class,
                () -> RadnaSmjenaDAO.validirajKorekciju(otvorena(), ODLAZAK, null, RAZLOG, SADA));
    }

    @Test void vrijemeUBuducnostiSeOdbija() {
        assertEquals("Vrijeme ne može biti u budućnosti.",
                poruka(otvorena(), ODLAZAK, SADA.plusMinutes(1), RAZLOG));
    }

    @Test void odlazakPrijeIliUIstoVrijemeKaoDolazakSeOdbija() {
        assertTrue(poruka(otvorena(), ODLAZAK, DOLAZAK_7H.minusMinutes(5), RAZLOG).startsWith("Odlazak mora biti poslije dolaska"));
        assertTrue(poruka(otvorena(), ODLAZAK, DOLAZAK_7H, RAZLOG).startsWith("Odlazak mora biti poslije dolaska"));
    }

    @Test void dolazakPoslijeOdlaskaSeOdbija() {
        assertTrue(poruka(zatvorena(), DOLAZAK, DOLAZAK_7H.plusHours(9), RAZLOG).startsWith("Dolazak mora biti prije odlaska"));
    }

    @Test void smjenaDuzaOd24SataSeOdbija() {
        assertTrue(poruka(otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(24).plusMinutes(1), RAZLOG).contains("24 sata"));
        assertDoesNotThrow(() -> RadnaSmjenaDAO.validirajKorekciju(
                otvorena(), ODLAZAK, DOLAZAK_7H.plusHours(24), RAZLOG, SADA.plusDays(1)));
    }

    @Test void istoVrijemeKaoPostojeceSeOdbija() {
        assertEquals("Novo vrijeme je isto kao postojeće.",
                poruka(zatvorena(), ODLAZAK, DOLAZAK_7H.plusHours(8), RAZLOG));
    }

    @Test void korekcijaDolaskaOtvoreneSmjeneNeTraziOdlazak() {
        assertDoesNotThrow(() -> RadnaSmjenaDAO.validirajKorekciju(
                otvorena(), DOLAZAK, DOLAZAK_7H.plusMinutes(15), RAZLOG, SADA));
    }

    @Test void smjenaKojaOstajeBezOdlaskaOstajeOtvorena() {
        assertEquals(RadnaSmjena.STATUS_OTVORENA, RadnaSmjenaDAO.statusNakonKorekcije(null));
        assertEquals(RadnaSmjena.STATUS_KORIGOVANA, RadnaSmjenaDAO.statusNakonKorekcije(DOLAZAK_7H.plusHours(8)));
    }
}
