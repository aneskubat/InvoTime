package ba.unze.ptf.invotime.controller;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EkranTest {

    @Test
    void dashboardJePocetniEkran() {
        assertEquals(Ekran.DASHBOARD, Ekran.pocetni());
    }

    @Test
    void meniSadrziSveGlavneModule() {
        assertNotNull(Ekran.valueOf("ZAPOSLENICI"));
        assertNotNull(Ekran.valueOf("KLIJENTI"));
        assertNotNull(Ekran.valueOf("ARTIKLI"));
        assertNotNull(Ekran.valueOf("FAKTURE"));
        assertNotNull(Ekran.valueOf("RADNO_VRIJEME"));
    }

    @Test
    void svakiEkranImaNaslovIFxmlPutanjuUView() {
        for (Ekran ekran : Ekran.values()) {
            assertFalse(ekran.getNaslov().isBlank(), ekran + " nema naslov");
            assertTrue(ekran.getFxmlPutanja().startsWith("/view/"), ekran + " nije u /view/");
            assertTrue(ekran.getFxmlPutanja().endsWith(".fxml"), ekran + " nije .fxml");
            assertTrue(ekran.getZadatak().matches("INV-[0-9]+"), ekran + " nema INV zadatak");
        }
    }

    @Test
    void fxmlPutanjeSuJedinstvene() {
        long jedinstvenih = Arrays.stream(Ekran.values()).map(Ekran::getFxmlPutanja).distinct().count();
        assertEquals(Ekran.values().length, jedinstvenih);
    }

    @Test
    void dashboardFxmlPostojiUResursima() {
        assertTrue(Ekran.DASHBOARD.imaFxml());
    }

    @Test
    void porukaZaEkranUIzradiNavodiNaslovIZadatak() {
        String poruka = Ekran.KLIJENTI.porukaUIzradi();
        assertTrue(poruka.contains("Klijenti"));
        assertTrue(poruka.contains("INV-12"));
    }
}
