package ba.unze.ptf.invotime.controller;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Provjerava FXML ekrana iz INV-18 bez pokretanja JavaFX-a (radi i na CI serveru bez ekrana). */
class SveSmjeneFxmlTest {

    @Test
    void ekranSveSmjeneImaFxml() {
        assertTrue(Ekran.SVE_SMJENE.imaFxml(), "Nema " + Ekran.SVE_SMJENE.getFxmlPutanja());
    }

    @Test
    void koristiSvojKontroler() throws Exception {
        assertEquals(SveSmjeneController.class.getName(), ZaposleniciNfcFxmlTest.kontroler(Ekran.SVE_SMJENE));
    }

    @Test
    void imaTabeluFiltereIFormuKorekcije() throws Exception {
        Set<String> ids = ZaposleniciNfcFxmlTest.fxIdovi(Ekran.SVE_SMJENE);
        for (String id : new String[] {"naPosluBrojac", "datumOd", "datumDo", "zaposlenik", "odjel", "samoNaPoslu",
                "tabela", "colStanje", "colZaposlenik", "colOdjel", "colDolazak", "colOdlazak", "colTrajanje",
                "colNacin", "colStatus", "colKorekcije", "ukupno", "odabranaSmjena", "formaKorekcije",
                "tipKorekcije", "datumKorekcije", "vrijemeKorekcije", "razlog", "btnKoriguj", "historija", "poruka"}) {
            assertTrue(ids.contains(id), "Nedostaje fx:id=" + id);
        }
    }

    @Test
    void nemaInlineStilova() throws Exception {
        ZaposleniciNfcFxmlTest.assertNemaInlineStilova(Ekran.SVE_SMJENE);
    }
}
