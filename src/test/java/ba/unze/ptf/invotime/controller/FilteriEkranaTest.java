package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.*;
import ba.unze.ptf.invotime.util.TabelaFilter;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** INV-20: koja polja i filtere koristi svaki od pet ekrana (bez pokretanja JavaFX-a). */
class FilteriEkranaTest {

    private static final LocalDate DAN = LocalDate.of(2026, 12, 18);

    @Test
    void klijentPoNazivuJibuIStatusu() {
        Klijent k = new Klijent();
        k.setNaziv("Željezara Zenica");
        k.setJib("4218000000001");
        k.setAktivan(false);
        assertTrue(KlijentiController.odgovara(k, "zeljezara", TabelaFilter.SVI_STATUSI));
        assertTrue(KlijentiController.odgovara(k, "4218", TabelaFilter.NEAKTIVAN));
        assertFalse(KlijentiController.odgovara(k, "4218", TabelaFilter.AKTIVAN));
        assertFalse(KlijentiController.odgovara(k, "999", TabelaFilter.SVI_STATUSI));
    }

    @Test
    void artikalPoSifriTipuIStatusu() {
        Artikal a = new Artikal();
        a.setSifra("MK-01");
        a.setNaziv("Čelična ograda");
        a.setTip("PROIZVOD");
        assertTrue(ArtikliController.odgovara(a, "mk-01", "PROIZVOD", TabelaFilter.AKTIVAN));
        assertTrue(ArtikliController.odgovara(a, "celicna", TabelaFilter.SVI_TIPOVI, TabelaFilter.SVI_STATUSI));
        assertFalse(ArtikliController.odgovara(a, "", "USLUGA", TabelaFilter.SVI_STATUSI));
    }

    @Test
    void zaposlenikPoImenuOdjeluIStatusu() {
        Zaposlenik z = new Zaposlenik();
        z.setIme("Amir");
        z.setPrezime("Hodžić");
        z.setOdjelId(1);
        z.setOdjelNaziv("Metalne konstrukcije");
        assertTrue(ZaposleniciController.odgovara(z, "amir hodzic", odjel(1), TabelaFilter.AKTIVAN));
        assertTrue(ZaposleniciController.odgovara(z, "metalne", null, null));
        assertFalse(ZaposleniciController.odgovara(z, "", odjel(2), null));
        assertFalse(ZaposleniciController.odgovara(z, "", null, TabelaFilter.NEAKTIVAN));
    }

    @Test
    void fakturaPoBrojuJibuStatusuOdjeluIRasponu() {
        Faktura f = new Faktura();
        f.setBrojFakture("2026-0007");
        f.setKlijentNaziv("Željezara Zenica");
        f.setKlijentJib("4218000000001");
        f.setStatus("PLACENA");
        f.setOdjelId(1);
        f.setDatumIzdavanja(DAN);
        for (String upit : new String[] {"2026-0007", "7/2026", "zeljezara", "4218", "placena"}) {
            assertTrue(FaktureController.odgovara(f, upit, null, null, null, null), upit);
        }
        assertTrue(FaktureController.odgovara(f, "zeljezara", "PLACENA", odjel(1), DAN, DAN));
        assertFalse(FaktureController.odgovara(f, "", "IZDATA", null, null, null));
        assertFalse(FaktureController.odgovara(f, "", null, odjel(2), null, null));
        assertFalse(FaktureController.odgovara(f, "", null, null, DAN.plusDays(1), null));
    }

    @Test
    void smjenaPoRadnikuOdjeluStatusuIDatumu() {
        RadnaSmjena s = new RadnaSmjena();
        s.setZaposlenikId(5);
        s.setIme("Amir");
        s.setPrezime("Hodžić");
        s.setOdjelId(1);
        s.setOdjelNaziv("Metalne konstrukcije");
        s.setVrijemeDolaska(LocalDateTime.of(2026, 12, 18, 7, 0));
        s.setVrijemeOdlaska(LocalDateTime.of(2026, 12, 18, 15, 0));
        s.setStatus(RadnaSmjena.STATUS_ZATVORENA);
        Zaposlenik drugi = new Zaposlenik();
        drugi.setZaposlenikId(6);
        assertTrue(SveSmjeneController.odgovara(s, "hodzic 18.12.2026", null, odjel(1), "Zatvorena"));
        assertFalse(SveSmjeneController.odgovara(s, "", drugi, null, null));
        assertFalse(SveSmjeneController.odgovara(s, "", null, odjel(2), null));
        assertFalse(SveSmjeneController.odgovara(s, "", null, null, "Otvorena"));
    }

    @Test
    void sviEkraniImajuPoljaZaFiltere() throws Exception {
        provjeri(Ekran.KLIJENTI, "pretraga", "filterStatus");
        provjeri(Ekran.ARTIKLI, "txtPretraga", "cmbFilterTip", "cmbFilterStatus");
        provjeri(Ekran.ZAPOSLENICI, "pretraga", "filterOdjel", "filterStatus");
        provjeri(Ekran.FAKTURE, "txtPretraga", "cmbStatus", "cmbFilterOdjel", "dpDatumOd", "dpDatumDo");
        provjeri(Ekran.SVE_SMJENE, "pretraga", "filterStatus", "zaposlenik", "odjel", "datumOd", "datumDo");
    }

    private static void provjeri(Ekran ekran, String... idovi) throws Exception {
        Set<String> postojeci = ZaposleniciNfcFxmlTest.fxIdovi(ekran);
        for (String id : idovi) assertTrue(postojeci.contains(id), ekran + ": nedostaje fx:id=" + id);
    }

    private static Odjel odjel(int id) {
        Odjel o = new Odjel();
        o.setOdjelId(id);
        return o;
    }
}
