package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class FakturaPdfService {

    public void sacuvaj(Faktura faktura, Path cilj)
            throws IOException {

        if (faktura == null ||
                faktura.getStavke() == null ||
                faktura.getStavke().isEmpty()) {

            throw new IllegalArgumentException(
                    "Faktura mora imati najmanje jednu stavku.");
        }

        Path privremeniFajl = Files.createTempFile(
                cilj.toAbsolutePath().getParent(),
                "invotime-",
                ".tmp");

        try {

            try (PDDocument dokument = new PDDocument()) {

                try (Ispis ispis =
                             new Ispis(dokument, faktura)) {

                    ispis.nacrtaj();
                }

                dokument.save(privremeniFajl.toFile());
            }

            Files.move(
                    privremeniFajl,
                    cilj,
                    StandardCopyOption.REPLACE_EXISTING);

        } finally {

            Files.deleteIfExists(privremeniFajl);
        }
    }


    private static String tekst(String vrijednost) {

        return vrijednost == null
                ? ""
                : vrijednost.replaceAll("\\s+", " ").trim();
    }


    private static String datum(LocalDate datum) {

        if (datum == null) {
            return "-";
        }

        return datum.format(
                DateTimeFormatter.ofPattern("dd.MM.yyyy."));
    }


    private static String broj(BigDecimal vrijednost) {

        if (vrijednost == null) {
            return "0,00";
        }

        return vrijednost.toPlainString()
                .replace('.', ',');
    }


    private static class Ispis implements AutoCloseable {

        private final PDDocument dokument;

        private final Faktura faktura;

        private final PDType0Font obicniFont;

        private final PDType0Font podebljaniFont;

        private final String valuta;

        private PDPageContentStream stream;

        private int brojStranice = 0;

        private float y;

        private static final float LIJEVO = 40;

        private static final float DESNO = 555;

        private static final float SIRINA = 515;

        private static final int[] KOLONE = {
                40, 72, 296, 342, 395, 463, 555
        };

        private static final String MS_COMPANY_JIB =
                "4218680510008";


        public Ispis(
                PDDocument dokument,
                Faktura faktura) throws IOException {

            this.dokument = dokument;

            this.faktura = faktura;

            this.valuta =
                    "BAM".equals(faktura.getValuta())
                            ? "KM"
                            : tekst(faktura.getValuta());

            this.obicniFont = ucitajFont(false);

            this.podebljaniFont = ucitajFont(true);
        }


        private PDType0Font ucitajFont(boolean bold)
                throws IOException {

            String windows = System.getenv()
                    .getOrDefault("WINDIR", "C:/Windows");

            List<Path> fontovi = List.of(

                    Path.of(
                            windows,
                            "Fonts",
                            bold ? "timesbd.ttf" : "times.ttf"),

                    Path.of(
                            windows,
                            "Fonts",
                            bold ? "arialbd.ttf" : "arial.ttf"),

                    Path.of(
                            "/usr/share/fonts/truetype/dejavu/"
                                    + "DejaVuSerif"
                                    + (bold ? "-Bold" : "")
                                    + ".ttf")
            );

            for (Path putanja : fontovi) {

                if (Files.isRegularFile(putanja)) {

                    return PDType0Font.load(
                            dokument,
                            putanja.toFile());
                }
            }

            throw new IOException(
                    "Nije pronadjen odgovarajuci font.");
        }


        private void upisiTekst(
                String sadrzaj,
                float x,
                float visina,
                float sirina,
                float velicina,
                boolean bold,
                int poravnanje) throws IOException {

            sadrzaj = tekst(sadrzaj);

            if (sadrzaj.isEmpty()) {
                return;
            }

            PDType0Font font =
                    bold ? podebljaniFont : obicniFont;

            float sirinaTeksta =
                    font.getStringWidth(sadrzaj) / 1000f;

            if (sirinaTeksta > 0) {

                velicina = Math.min(
                        velicina,
                        sirina / sirinaTeksta);
            }

            float pomak =
                    (sirina - sirinaTeksta * velicina)
                            * poravnanje / 2;

            stream.beginText();

            stream.setFont(font, velicina);

            stream.newLineAtOffset(
                    x + pomak,
                    visina);

            stream.showText(sadrzaj);

            stream.endText();
        }


        private void linija(
                float x1,
                float y1,
                float x2,
                float y2) throws IOException {

            stream.moveTo(x1, y1);

            stream.lineTo(x2, y2);

            stream.stroke();
        }


        private void pravougaonik(
                float x,
                float y,
                float sirina,
                float visina) throws IOException {

            stream.addRect(x, y, sirina, visina);

            stream.stroke();
        }


        private boolean jeMsCompany() {

            return MS_COMPANY_JIB.equals(
                    tekst(faktura.getIzdavalacJib()));
        }


        private String podatak(
                String naziv,
                String vrijednost) {

            if (vrijednost == null ||
                    vrijednost.isBlank()) {

                return "";
            }

            return naziv + vrijednost;
        }


        // ZAGLAVLJE FIRME

        private void nacrtajZaglavlje()
                throws IOException {

            if (jeMsCompany()) {

                upisiTekst(
                        "DRUŠTVO ZA PROIZVODNJU,",
                        40, 797, 515,
                        16, false, 1);

                upisiTekst(
                        "TRGOVINU I USLUGE",
                        40, 778, 515,
                        16, false, 1);

                upisiTekst(
                        "\"M.S.COMPANY\" D.O.O. ZENICA",
                        40, 754, 515,
                        20, true, 1);

                upisiTekst(
                        faktura.getIzdavalacAdresa(),
                        40, 733, 515,
                        13, false, 0);

                upisiTekst(
                        "Transakcijski račun: "
                                + tekst(faktura.getIzdavalacIban()),
                        40, 713, 310,
                        12, false, 0);

                upisiTekst(
                        "Raiffeisen bank",
                        360, 713, 195,
                        12, false, 1);

                upisiTekst(
                        "Ident. br. "
                                + tekst(faktura.getIzdavalacJib()),
                        40, 694, 180,
                        10, false, 0);

                upisiTekst(
                        "Tel. 061/584-051",
                        225, 694, 110,
                        10, false, 0);

                upisiTekst(
                        "Upis u registar: Općinski sud u Zenici",
                        335, 694, 220,
                        10, false, 1);

                upisiTekst(
                        "Broj PDV: "
                                + tekst(faktura.getIzdavalacPdvBroj()),
                        40, 677, 260,
                        10, false, 0);

                upisiTekst(
                        "Broj rješenja: 043-0-Reg-09-000796",
                        310, 677, 245,
                        10, false, 1);

            } else {

                upisiTekst(
                        faktura.getIzdavalacNaziv(),
                        40, 780, 515,
                        21, true, 1);

                upisiTekst(
                        faktura.getIzdavalacAdresa(),
                        40, 754, 515,
                        13, false, 1);

                upisiTekst(
                        podatak(
                                "Transakcijski račun: ",
                                faktura.getIzdavalacIban()),
                        40, 728, 515,
                        12, false, 1);

                upisiTekst(
                        podatak(
                                "Identifikacioni broj: ",
                                faktura.getIzdavalacJib()),
                        40, 705, 250,
                        11, false, 0);

                upisiTekst(
                        podatak(
                                "PDV broj: ",
                                faktura.getIzdavalacPdvBroj()),
                        300, 705, 255,
                        11, false, 2);
            }

            linija(LIJEVO, 661, DESNO, 661);
        }


        // PODACI O KUPCU

        private void nacrtajKupca()
                throws IOException {

            pravougaonik(
                    40, 550,
                    295, 92);

            upisiTekst(
                    faktura.getKlijentNaziv(),
                    48, 621, 279,
                    13, true, 1);

            upisiTekst(
                    faktura.getKlijentAdresa(),
                    48, 602, 279,
                    11, false, 1);

            upisiTekst(
                    faktura.getKlijentDrzava(),
                    48, 585, 279,
                    10, false, 1);

            upisiTekst(
                    podatak(
                            "ID BR. ",
                            faktura.getKlijentJib()),
                    48, 568, 279,
                    11, true, 1);

            upisiTekst(
                    podatak(
                            "PDV BR. ",
                            faktura.getKlijentPdvBroj()),
                    48, 555, 279,
                    9, false, 1);

            upisiTekst(
                    jeMsCompany()
                            ? "Zenica, "
                            : "Datum izdavanja: ",
                    347, 620, 113,
                    11, true, 0);

            upisiTekst(
                    datum(faktura.getDatumIzdavanja()),
                    462, 620, 93,
                    11, true, 2);

            upisiTekst(
                    "Datum isporuke:",
                    347, 598, 113,
                    10, false, 0);

            upisiTekst(
                    datum(faktura.getDatumIsporuke()),
                    462, 598, 93,
                    10, false, 2);

            upisiTekst(
                    "Datum dospijeća:",
                    347, 576, 113,
                    10, false, 0);

            upisiTekst(
                    datum(faktura.getDatumDospijeca()),
                    462, 576, 93,
                    10, false, 2);
        }


        // BROJ RACUNA

        private void nacrtajBrojRacuna()
                throws IOException {

            upisiTekst(
                    "RAČUN - broj:",
                    40, 524, 125,
                    15, true, 0);

            upisiTekst(
                    faktura.getPrikazniBrojFakture(),
                    170, 524, 250,
                    15, true, 0);

            upisiTekst(
                    faktura.getStatus(),
                    425, 524, 130,
                    11, true, 2);
        }


        // ZAGLAVLJE TABELE

        private void nacrtajZaglavljeTabele()
                throws IOException {

            float vrh = 508;

            float dno = 460;

            linija(LIJEVO, vrh, DESNO, vrh);

            linija(LIJEVO, dno, DESNO, dno);

            for (int x : KOLONE) {

                linija(x, vrh, x, dno);
            }

            upisiTekst(
                    "Red.",
                    42, 486, 28,
                    9, true, 1);

            upisiTekst(
                    "broj",
                    42, 474, 28,
                    9, true, 1);

            upisiTekst(
                    "NAZIV PROIZVODA / USLUGE",
                    75, 481, 218,
                    10, true, 1);

            upisiTekst(
                    "Jed.",
                    298, 486, 42,
                    9, true, 1);

            upisiTekst(
                    "mjere",
                    298, 474, 42,
                    9, true, 1);

            upisiTekst(
                    "Količina",
                    344, 481, 49,
                    9, true, 1);

            upisiTekst(
                    "Cijena",
                    397, 481, 64,
                    10, true, 1);

            upisiTekst(
                    "Vrijednost",
                    465, 491, 88,
                    9, true, 1);

            upisiTekst(
                    "bez PDV-a",
                    465, 479, 88,
                    9, true, 1);

            upisiTekst(
                    valuta,
                    465, 467, 88,
                    9, true, 1);

            y = dno;
        }


        // KREIRANJE NOVE STRANICE

        private void novaStranica()
                throws IOException {

            close();

            PDPage stranica =
                    new PDPage(PDRectangle.A4);

            dokument.addPage(stranica);

            stream = new PDPageContentStream(
                    dokument,
                    stranica);

            stream.setLineWidth(0.7f);

            brojStranice++;

            nacrtajZaglavlje();

            nacrtajKupca();

            nacrtajBrojRacuna();

            nacrtajZaglavljeTabele();

            upisiTekst(
                    "Stranica " + brojStranice,
                    40, 24, 515,
                    9, false, 2);
        }


        // PRELAMANJE DUGOG TEKSTA

        private List<String> prelomiTekst(
                String sadrzaj,
                float maksimalnaSirina)
                throws IOException {

            List<String> linije =
                    new ArrayList<>();

            String red = "";

            for (String rijec : tekst(sadrzaj).split(" ")) {

                String noviRed = red.isEmpty()
                        ? rijec
                        : red + " " + rijec;

                float sirina =
                        obicniFont.getStringWidth(noviRed)
                                * 0.01f;

                if (!red.isEmpty() &&
                        sirina > maksimalnaSirina) {

                    linije.add(red);

                    red = rijec;

                } else {

                    red = noviRed;
                }
            }

            if (!red.isEmpty()) {

                linije.add(red);
            }

            return linije;
        }


        // CRTANJE VERTIKALNIH LINIJA TABELE

        private void nacrtajKolone(
                float vrh,
                float dno) throws IOException {

            for (int x : KOLONE) {

                linija(x, vrh, x, dno);
            }
        }


        // STAVKE FAKTURE

        private void nacrtajStavke()
                throws IOException {

            for (StavkaFakture stavka :
                    faktura.getStavke()) {

                List<String> opis = prelomiTekst(
                        stavka.getNazivArtikla(),
                        214);

                opis.addAll(
                        prelomiTekst(
                                stavka.getOpis(),
                                214));

                if (opis.isEmpty()) {
                    opis.add("-");
                }

                float visinaReda =
                        Math.max(
                                28,
                                12 + opis.size() * 13);

                if (y - visinaReda < 250) {

                    nacrtajKolone(y, 250);

                    linija(
                            LIJEVO, 250,
                            DESNO, 250);

                    upisiTekst(
                            "Nastavak na sljedećoj stranici",
                            40, 230, 515,
                            10, false, 2);

                    novaStranica();
                }

                if (y - visinaReda < 250) {

                    throw new IOException(
                            "Predugačak opis stavke "
                                    + stavka.getRedniBroj());
                }

                float vrh = y;

                float dno = y - visinaReda;

                nacrtajKolone(vrh, dno);

                upisiTekst(
                        String.valueOf(
                                stavka.getRedniBroj()),
                        42, vrh - 17, 28,
                        10, false, 1);

                for (int i = 0; i < opis.size(); i++) {

                    upisiTekst(
                            opis.get(i),
                            76,
                            vrh - 17 - i * 13,
                            216,
                            10,
                            false,
                            0);
                }

                upisiTekst(
                        stavka.getJedinicaMjere(),
                        298, vrh - 17, 42,
                        10, false, 1);

                upisiTekst(
                        broj(stavka.getKolicina()
                                .stripTrailingZeros()),
                        344, vrh - 17, 49,
                        10, false, 1);

                upisiTekst(
                        broj(stavka.getJedinicnaCijena()),
                        398, vrh - 17, 61,
                        10, false, 2);

                upisiTekst(
                        broj(stavka.getOsnovica()),
                        467, vrh - 17, 83,
                        10, true, 2);

                y = dno;
            }

            // Popunjavanje praznog prostora tabele
            // kako bi faktura zadrzala svoj izgled

            if (y > 250) {

                nacrtajKolone(y, 250);
            }

            linija(
                    LIJEVO, 250,
                    DESNO, 250);

            y = 250;
        }


        // PROVJERA JEDINSTVENE STOPE PDV-a

        private String prikaziPdvStopu() {

            BigDecimal prvaStopa = faktura
                    .getStavke()
                    .get(0)
                    .getPdvStopa();

            if (prvaStopa == null) {
                return "";
            }

            for (StavkaFakture stavka :
                    faktura.getStavke()) {

                if (stavka.getPdvStopa() == null ||
                        stavka.getPdvStopa()
                                .compareTo(prvaStopa) != 0) {

                    return "";
                }
            }

            return broj(
                    prvaStopa.stripTrailingZeros()) + "%";
        }


        // UKUPNI IZNOSI

        private void nacrtajObracun()
                throws IOException {

            // Vanjske linije obracuna

            linija(40, 250, 40, 178);

            linija(296, 250, 296, 178);

            linija(463, 250, 463, 178);

            linija(555, 250, 555, 178);

            linija(296, 226, 555, 226);

            linija(40, 202, 555, 202);

            linija(40, 178, 555, 178);

            // Osnovica

            upisiTekst(
                    "Ukupan iznos bez PDV-a:",
                    300, 234, 157,
                    10, false, 1);

            upisiTekst(
                    broj(faktura.getOsnovica())
                            + " " + valuta,
                    466, 234, 85,
                    10, true, 2);

            // PDV

            upisiTekst(
                    "PDV",
                    302, 210, 75,
                    11, false, 0);

            upisiTekst(
                    prikaziPdvStopu(),
                    385, 210, 72,
                    10, false, 2);

            upisiTekst(
                    broj(faktura.getPdvIznos())
                            + " " + valuta,
                    466, 210, 85,
                    10, true, 2);

            // Ukupno sa PDV-om

            upisiTekst(
                    "UKUPNO SA PDV-om",
                    300, 186, 157,
                    11, true, 1);

            upisiTekst(
                    broj(faktura.getUkupanIznos())
                            + " " + valuta,
                    466, 186, 85,
                    11, true, 2);

            y = 178;
        }


        // ROK I NACIN PLACANJA

        private void nacrtajPlacanje()
                throws IOException {

            upisiTekst(
                    "ROK PLAĆANJA: "
                            + datum(faktura.getDatumDospijeca()),
                    40, 159, 515,
                    11, true, 0);

            upisiTekst(
                    "Plaćanje: "
                            + tekst(faktura.getNacinPlacanja()),
                    40, 141, 515,
                    11, false, 0);

            y = 124;
        }


        // NAPOMENA

        private void nacrtajNapomenu()
                throws IOException {

            if (tekst(faktura.getNapomena()).isEmpty()) {
                return;
            }

            List<String> napomene = prelomiTekst(
                    "Napomena: "
                            + faktura.getNapomena(),
                    510);

            for (String dio : napomene) {

                if (y < 94) {

                    novaStranicaNapomene();
                }

                upisiTekst(
                        dio,
                        40, y, 515,
                        10, false, 0);

                y -= 13;
            }
        }


        private void novaStranicaNapomene()
                throws IOException {

            close();

            PDPage stranica =
                    new PDPage(PDRectangle.A4);

            dokument.addPage(stranica);

            stream = new PDPageContentStream(
                    dokument,
                    stranica);

            stream.setLineWidth(0.7f);

            brojStranice++;

            nacrtajZaglavlje();

            upisiTekst(
                    "RAČUN - broj: "
                            + faktura.getPrikazniBrojFakture(),
                    40, 635, 390,
                    14, true, 0);

            upisiTekst(
                    faktura.getStatus(),
                    435, 635, 120,
                    11, true, 2);

            upisiTekst(
                    "Nastavak napomene",
                    40, 608, 515,
                    11, true, 0);

            upisiTekst(
                    "Stranica " + brojStranice,
                    40, 24, 515,
                    9, false, 2);

            y = 585;
        }


        // POTPISI

        private void nacrtajPotpise()
                throws IOException {

            float visinaPotpisa = 65;

            linija(
                    40, visinaPotpisa,
                    205, visinaPotpisa);

            linija(
                    390, visinaPotpisa,
                    555, visinaPotpisa);

            upisiTekst(
                    "(Odgovorno lice)",
                    40,
                    visinaPotpisa - 15,
                    165,
                    10,
                    false,
                    1);

            upisiTekst(
                    "(Primio)",
                    390,
                    visinaPotpisa - 15,
                    165,
                    10,
                    false,
                    1);
        }


        // GENERISANJE KOMPLETNE FAKTURE

        public void nacrtaj() throws IOException {

            novaStranica();

            nacrtajStavke();

            nacrtajObracun();

            nacrtajPlacanje();

            nacrtajNapomenu();

            nacrtajPotpise();
        }


        @Override
        public void close() throws IOException {

            if (stream != null) {

                stream.close();

                stream = null;
            }
        }
    }
}