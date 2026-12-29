package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Odjel;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** INV-20: zajednicki uslovi pretrage i filtriranja (bez pokretanja JavaFX-a). */
class TabelaFilterTest {

    private static final LocalDate DAN = LocalDate.of(2026, 12, 18);

    @Test
    void prazanUpitOdgovaraSvemu() {
        assertTrue(TabelaFilter.tekst(null, "Amir"));
        assertTrue(TabelaFilter.tekst("   ", "Amir"));
        assertTrue(TabelaFilter.tekst("", (String) null));
    }

    @Test
    void pretragaNeGledaVelicinuSlovaNiDijakritike() {
        assertTrue(TabelaFilter.tekst("celik", "ČELIK d.o.o."));
        assertTrue(TabelaFilter.tekst("ĐULIĆ", "Dulic"));
        assertTrue(TabelaFilter.tekst("dulic", "Đulić"));
        assertFalse(TabelaFilter.tekst("beton", "Čelik", null));
    }

    @Test
    void sveRijeciMorajuBitiPronadjeneAliMoguUBiloKojemPolju() {
        assertTrue(TabelaFilter.tekst("hodzic amir", "Amir", "Hodžić"));
        assertFalse(TabelaFilter.tekst("hodzic emir", "Amir", "Hodžić"));
    }

    @Test
    void rasponJeUkljucujuciIMozeBitiOtvoren() {
        assertTrue(TabelaFilter.uRasponu(DAN, DAN, DAN));
        assertTrue(TabelaFilter.uRasponu(DAN, null, DAN));
        assertTrue(TabelaFilter.uRasponu(DAN, DAN, null));
        assertFalse(TabelaFilter.uRasponu(DAN, DAN.plusDays(1), null));
        assertFalse(TabelaFilter.uRasponu(DAN, null, DAN.minusDays(1)));
        assertTrue(TabelaFilter.uRasponu(null, null, null));
        assertFalse(TabelaFilter.uRasponu(null, DAN, null));
    }

    @Test
    void neispravanRasponSePrepoznaje() {
        assertTrue(TabelaFilter.neispravanRaspon(DAN, DAN.minusDays(1)));
        assertFalse(TabelaFilter.neispravanRaspon(DAN, DAN));
        assertFalse(TabelaFilter.neispravanRaspon(DAN, null));
    }

    @Test
    void stavkaSviNeFiltrira() {
        assertTrue(TabelaFilter.izbor(null, "IZDATA"));
        assertTrue(TabelaFilter.izbor(TabelaFilter.SVI_STATUSI, "IZDATA"));
        assertTrue(TabelaFilter.izbor("IZDATA", "IZDATA"));
        assertFalse(TabelaFilter.izbor("PLACENA", "IZDATA"));
    }

    @Test
    void sviOdjeliSuPrvaStavkaINeFiltriraju() {
        Odjel fitness = new Odjel();
        fitness.setOdjelId(2);
        fitness.setNaziv("Fitness");
        List<Odjel> lista = TabelaFilter.saSvimOdjelima(List.of(fitness));
        assertEquals("Svi odjeli", lista.get(0).toString());
        assertTrue(TabelaFilter.odjel(lista.get(0), 1));
        assertTrue(TabelaFilter.odjel(null, 1));
        assertTrue(TabelaFilter.odjel(lista.get(1), 2));
        assertFalse(TabelaFilter.odjel(lista.get(1), 1));
    }
}
