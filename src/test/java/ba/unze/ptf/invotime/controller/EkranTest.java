package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EkranTest {

    @Test
    void dashboardJePocetniEkranIDostupanSvima() {
        assertEquals(Ekran.DASHBOARD, Ekran.pocetni());
        assertNull(Ekran.DASHBOARD.getPermisija());
    }

    @Test
    void svakiEkranImaNaslovIFxmlPutanjuUView() {
        for (Ekran ekran : Ekran.values()) {
            assertFalse(ekran.getNaslov().isBlank(), ekran + " nema naslov");
            assertTrue(ekran.getFxmlPutanja().startsWith("/view/"), ekran + " nije u /view/");
            assertTrue(ekran.getFxmlPutanja().endsWith(".fxml"), ekran + " nije .fxml");
            assertTrue(ekran.getZadatak() == null || ekran.getZadatak().matches("INV-[0-9]+"),
                    ekran + " ima neispravan INV zadatak");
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

    /** INV-24 */
    @Test
    void postavkeImajuFxmlSaPrekidacemTeme() throws Exception {
        assertTrue(ZaposleniciNfcFxmlTest.fxIdovi(Ekran.POSTAVKE).contains("prekidacTeme"));
        assertEquals(PostavkeController.class.getName(), ZaposleniciNfcFxmlTest.kontroler(Ekran.POSTAVKE));
    }

    @Test
    void porukaZaEkranUIzradiNavodiNaslovIZadatak() {
        String poruka = Ekran.KLIJENTI.porukaUIzradi();
        assertTrue(poruka.contains("Klijenti"));
        assertTrue(poruka.contains("INV-12"));
    }

    @Test
    void porukaZaEkranBezZadatkaNemaZagrade() {
        assertEquals("Ekran \"Audit log\" je u izradi.", Ekran.AUDIT_LOG.porukaUIzradi());
    }

    @Test
    void radnikVidiSamoSvojProfil() {
        assertEquals(EnumSet.of(Ekran.DASHBOARD, Ekran.NFC_TERMINAL, Ekran.MOJE_SMJENE, Ekran.POSTAVKE),
                dostupniZa("RADNIK"));
    }

    @Test
    void racunovodjaVidiProfilIFakturisanjeAliNeAdministraciju() {
        assertEquals(EnumSet.of(Ekran.DASHBOARD, Ekran.NFC_TERMINAL, Ekran.MOJE_SMJENE, Ekran.POSTAVKE,
                        Ekran.KLIJENTI, Ekran.ARTIKLI, Ekran.FAKTURE, Ekran.IZVJESTAJI),
                dostupniZa("RACUNOVODJA"));
    }

    @Test
    void adminVidiSveEkrane() {
        assertEquals(EnumSet.allOf(Ekran.class), dostupniZa("ADMIN"));
    }

    @Test
    void neaktivanKorisnikVidiSamoDashboard() {
        Korisnik korisnik = korisnik("ADMIN");
        korisnik.setAktivan(false);
        assertEquals(EnumSet.of(Ekran.DASHBOARD), dostupniZa(korisnik));
    }

    private static Set<Ekran> dostupniZa(String uloga) {
        return dostupniZa(korisnik(uloga));
    }

    private static Set<Ekran> dostupniZa(Korisnik korisnik) {
        return Arrays.stream(Ekran.values())
                .filter(ekran -> ekran.jeDostupan(korisnik))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Ekran.class)));
    }

    private static Korisnik korisnik(String uloga) {
        Korisnik korisnik = new Korisnik();
        korisnik.setUlogaNaziv(uloga);
        korisnik.setAktivan(true);
        korisnik.setZaposlenikAktivan(true);
        return korisnik;
    }
}