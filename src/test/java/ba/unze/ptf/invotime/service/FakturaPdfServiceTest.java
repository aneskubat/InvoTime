package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class FakturaPdfServiceTest {

    private final FakturaPdfService pdfService =
            new FakturaPdfService();

    @TempDir
    Path privremeniFolder;


    private Faktura kreirajTestnuFakturu() {

        Faktura faktura = new Faktura();

        faktura.setFakturaId(1);

        faktura.setBrojFakture("2026-0040");

        faktura.setBrojFiskalnogRacuna("2369");

        faktura.setDatumIzdavanja(
                LocalDate.of(2026, 12, 18));

        faktura.setDatumIsporuke(
                LocalDate.of(2026, 12, 18));

        faktura.setDatumDospijeca(
                LocalDate.of(2026, 12, 25));

        faktura.setStatus("IZDATA");

        faktura.setValuta("BAM");

        faktura.setNacinPlacanja("VIRMAN");

        faktura.setNapomena(
                "Testna faktura za provjeru PDF dokumenta.");

        // Testni podaci izdavaoca

        faktura.setIzdavalacNaziv(
                "TEST COMPANY d.o.o. Zenica");

        faktura.setIzdavalacAdresa(
                "Testna ulica 15, Zenica");

        faktura.setIzdavalacJib(
                "0000000000001");

        faktura.setIzdavalacPdvBroj(
                "000000000001");

        faktura.setIzdavalacIban(
                "0000000000000001");

        // Testni podaci klijenta

        faktura.setKlijentNaziv(
                "Test Klijent d.o.o.");

        faktura.setKlijentAdresa(
                "Testna adresa 10, Sarajevo");

        faktura.setKlijentDrzava(
                "Bosna i Hercegovina");

        faktura.setKlijentJib(
                "0000000000002");

        faktura.setKlijentPdvBroj(
                "000000000002");

        // Prva stavka

        StavkaFakture stavka = new StavkaFakture();

        stavka.setRedniBroj(1);

        stavka.setNazivArtikla(
                "Izrada web stranice");

        stavka.setOpis(
                "Razvoj i implementacija web stranice");

        stavka.setJedinicaMjere("kom");

        stavka.setKolicina(
                new BigDecimal("1"));

        stavka.setJedinicnaCijena(
                new BigDecimal("500.00"));

        stavka.setPdvStopa(
                new BigDecimal("17.00"));

        stavka.setOsnovica(
                new BigDecimal("500.00"));

        stavka.setPdvIznos(
                new BigDecimal("85.00"));

        stavka.setUkupno(
                new BigDecimal("585.00"));

        faktura.getStavke().add(stavka);

        faktura.setOsnovica(
                new BigDecimal("500.00"));

        faktura.setPdvIznos(
                new BigDecimal("85.00"));

        faktura.setUkupanIznos(
                new BigDecimal("585.00"));

        return faktura;
    }


    @Test
    void testGenerisanjePdfDokumenta()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        Path fajl = privremeniFolder.resolve(
                "test-faktura.pdf");

        pdfService.sacuvaj(faktura, fajl);

        assertTrue(Files.exists(fajl));

        assertTrue(Files.size(fajl) > 0);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            assertEquals(
                    1,
                    dokument.getNumberOfPages());
        }
    }


    @Test
    void testBrojFakture()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        Path fajl = privremeniFolder.resolve(
                "broj-fakture.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(
                    tekst.contains("40/2026 (BF 2369)"));
        }
    }


    @Test
    void testPodaciIzdavaoca()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        Path fajl = privremeniFolder.resolve(
                "izdavalac.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains(
                    "TEST COMPANY d.o.o. Zenica"));

            assertTrue(tekst.contains(
                    "Testna ulica 15, Zenica"));

            assertTrue(tekst.contains(
                    "0000000000001"));
        }
    }


    @Test
    void testPodaciKlijenta()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        Path fajl = privremeniFolder.resolve(
                "klijent.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains(
                    "Test Klijent d.o.o."));

            assertTrue(tekst.contains(
                    "Testna adresa 10, Sarajevo"));

            assertTrue(tekst.contains(
                    "Bosna i Hercegovina"));
        }
    }


    @Test
    void testFinansijskiIznosi()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        Path fajl = privremeniFolder.resolve(
                "iznosi.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains("500,00 KM"));

            assertTrue(tekst.contains("85,00 KM"));

            assertTrue(tekst.contains("585,00 KM"));
        }
    }


    @Test
    void testBosanskiKarakteri()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        faktura.setNapomena(
                "ČĆŽŠĐ čćžšđ");

        Path fajl = privremeniFolder.resolve(
                "karakteri.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains("ČĆŽŠĐ"));

            assertTrue(tekst.contains("čćžšđ"));
        }
    }


    @Test
    void testFakturaBezFiskalnogBroja()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        faktura.setBrojFiskalnogRacuna(null);

        Path fajl = privremeniFolder.resolve(
                "bez-bf.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains("40/2026"));

            assertFalse(tekst.contains("(BF"));
        }
    }


    @Test
    void testPraznaFaktura() {

        Faktura faktura = new Faktura();

        Path fajl = privremeniFolder.resolve(
                "prazna.pdf");

        assertThrows(
                IllegalArgumentException.class,
                () -> pdfService.sacuvaj(
                        faktura,
                        fajl));

        assertFalse(Files.exists(fajl));
    }


    @Test
    void testNullFaktura() {

        Path fajl = privremeniFolder.resolve(
                "null-faktura.pdf");

        assertThrows(
                IllegalArgumentException.class,
                () -> pdfService.sacuvaj(
                        null,
                        fajl));
    }


    @Test
    void testViseStranica()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        faktura.getStavke().clear();

        for (int i = 1; i <= 50; i++) {

            StavkaFakture stavka =
                    new StavkaFakture();

            stavka.setRedniBroj(i);

            stavka.setNazivArtikla(
                    "Testna usluga " + i);

            stavka.setJedinicaMjere("kom");

            stavka.setKolicina(
                    BigDecimal.ONE);

            stavka.setJedinicnaCijena(
                    new BigDecimal("10.00"));

            stavka.setPdvStopa(
                    new BigDecimal("17.00"));

            stavka.setOsnovica(
                    new BigDecimal("10.00"));

            stavka.setPdvIznos(
                    new BigDecimal("1.70"));

            stavka.setUkupno(
                    new BigDecimal("11.70"));

            faktura.getStavke().add(stavka);
        }

        faktura.setOsnovica(
                new BigDecimal("500.00"));

        faktura.setPdvIznos(
                new BigDecimal("85.00"));

        faktura.setUkupanIznos(
                new BigDecimal("585.00"));

        Path fajl = privremeniFolder.resolve(
                "vise-stranica.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            assertTrue(
                    dokument.getNumberOfPages() > 1);

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains(
                    "Testna usluga 50"));

            assertTrue(tekst.contains(
                    "585,00 KM"));
        }
    }


    @Test
    void testStatusFakture()
            throws Exception {

        Faktura faktura = kreirajTestnuFakturu();

        faktura.setStatus("STORNIRANA");

        Path fajl = privremeniFolder.resolve(
                "stornirana.pdf");

        pdfService.sacuvaj(faktura, fajl);

        try (PDDocument dokument =
                     Loader.loadPDF(fajl.toFile())) {

            String tekst = new PDFTextStripper()
                    .getText(dokument);

            assertTrue(tekst.contains(
                    "STORNIRANA"));
        }
    }
}