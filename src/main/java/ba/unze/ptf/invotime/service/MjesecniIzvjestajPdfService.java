
package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.MjesecniIzvjestajRadnika;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class MjesecniIzvjestajPdfService {

    private static final float LIJEVO = 40;
    private static final float VISINA_REDA = 22;

    private static final DateTimeFormatter DATUM =
            DateTimeFormatter.ofPattern("dd.MM.yyyy. HH:mm");

    private final AuthorizationService auth =
            new AuthorizationService();

    public void sacuvaj(
            List<MjesecniIzvjestajRadnika> radnici,
            YearMonth period,
            String nazivOdjela,
            Path cilj
    ) throws IOException {

        auth.zahtijevajPermisiju(
                Permisija.EXPORT_IZVJESTAJA
        );

        if (radnici == null || period == null || cilj == null) {
            throw new IllegalArgumentException(
                    "Nedostaju podaci za PDF izvještaj."
            );
        }

        Path apsolutnaPutanja = cilj.toAbsolutePath();

        if (apsolutnaPutanja.getParent() != null) {
            Files.createDirectories(apsolutnaPutanja.getParent());
        }

        try (PDDocument dokument = new PDDocument()) {

            PDType0Font obicni = ucitajFont(
                    dokument,
                    false
            );

            PDType0Font bold = ucitajFont(
                    dokument,
                    true
            );

            PDPageContentStream[] aktivniStream = {
                    null
            };

            float[] y = {0};

            dodajStranicu(
                    dokument,
                    aktivniStream,
                    y,
                    period,
                    nazivOdjela,
                    obicni,
                    bold
            );

            long ukupnoDana = 0;
            long ukupnoRedovnih = 0;
            long ukupnoPrekovremenih = 0;

            for (MjesecniIzvjestajRadnika r : radnici) {

                if (y[0] < 65) {

                    aktivniStream[0].close();

                    dodajStranicu(
                            dokument,
                            aktivniStream,
                            y,
                            period,
                            nazivOdjela,
                            obicni,
                            bold
                    );
                }

                float red = y[0];

                linija(
                        aktivniStream[0],
                        LIJEVO,
                        red - 5,
                        802,
                        red - 5
                );

                tekst(
                        aktivniStream[0],
                        obicni,
                        8,
                        42,
                        red,
                        skrati(r.getImePrezime(), 175, obicni, 8)
                );

                tekst(
                        aktivniStream[0],
                        obicni,
                        8,
                        222,
                        red,
                        skrati(r.getOdjel(), 150, obicni, 8)
                );

                tekst(
                        aktivniStream[0],
                        obicni,
                        8,
                        405,
                        red,
                        String.valueOf(r.getRadniDani())
                );

                tekst(
                        aktivniStream[0],
                        obicni,
                        8,
                        465,
                        red,
                        r.getRedovniSati()
                );

                tekst(
                        aktivniStream[0],
                        obicni,
                        8,
                        575,
                        red,
                        r.getPrekovremeniSati()
                );

                tekst(
                        aktivniStream[0],
                        bold,
                        8,
                        695,
                        red,
                        r.getUkupnoSati()
                );

                y[0] -= VISINA_REDA;

                ukupnoDana += r.getRadniDani();
                ukupnoRedovnih += r.getRedovniMinuti();
                ukupnoPrekovremenih += r.getPrekovremeniMinuti();
            }

            if (y[0] < 90) {

                aktivniStream[0].close();

                dodajStranicu(
                        dokument,
                        aktivniStream,
                        y,
                        period,
                        nazivOdjela,
                        obicni,
                        bold
                );
            }

            y[0] -= 5;

            linija(
                    aktivniStream[0],
                    LIJEVO,
                    y[0],
                    802,
                    y[0]
            );

            y[0] -= 25;

            tekst(
                    aktivniStream[0],
                    bold,
                    10,
                    42,
                    y[0],
                    "UKUPNO:"
            );

            tekst(
                    aktivniStream[0],
                    bold,
                    9,
                    405,
                    y[0],
                    String.valueOf(ukupnoDana)
            );

            tekst(
                    aktivniStream[0],
                    bold,
                    9,
                    465,
                    y[0],
                    MjesecniIzvjestajRadnika.formatiraj(
                            ukupnoRedovnih
                    )
            );

            tekst(
                    aktivniStream[0],
                    bold,
                    9,
                    575,
                    y[0],
                    MjesecniIzvjestajRadnika.formatiraj(
                            ukupnoPrekovremenih
                    )
            );

            tekst(
                    aktivniStream[0],
                    bold,
                    9,
                    695,
                    y[0],
                    MjesecniIzvjestajRadnika.formatiraj(
                            ukupnoRedovnih + ukupnoPrekovremenih
                    )
            );

            y[0] -= 35;

            tekst(
                    aktivniStream[0],
                    obicni,
                    8,
                    42,
                    y[0],
                    "Napomena: Redovno radno vrijeme iznosi do 8 sati dnevno."
            );

            tekst(
                    aktivniStream[0],
                    obicni,
                    8,
                    42,
                    y[0] - 13,
                    "Sati iznad 8 sati dnevno evidentiraju se kao prekovremeni."
            );

            tekst(
                    aktivniStream[0],
                    obicni,
                    8,
                    42,
                    y[0] - 26,
                    "Otvorene smjene nisu ukljucene u obracun."
            );

            tekst(
                    aktivniStream[0],
                    obicni,
                    8,
                    42,
                    30,
                    "Generisano: " + DATUM.format(LocalDateTime.now())
            );

            aktivniStream[0].close();

            dokument.save(apsolutnaPutanja.toFile());
        }
    }

    private void dodajStranicu(
            PDDocument dokument,
            PDPageContentStream[] stream,
            float[] y,
            YearMonth period,
            String nazivOdjela,
            PDType0Font obicni,
            PDType0Font bold
    ) throws IOException {

        PDPage stranica = new PDPage(
                new PDRectangle(
                        PDRectangle.A4.getHeight(),
                        PDRectangle.A4.getWidth()
                )
        );

        dokument.addPage(stranica);

        stream[0] = new PDPageContentStream(
                dokument,
                stranica
        );

        tekst(
                stream[0],
                bold,
                17,
                LIJEVO,
                550,
                "MJESECNI IZVJESTAJ RADNIH SATI"
        );

        String nazivMjeseca = period.getMonth()
                .getDisplayName(
                        java.time.format.TextStyle.FULL,
                        Locale.forLanguageTag("bs-BA")
                );

        tekst(
                stream[0],
                obicni,
                11,
                LIJEVO,
                520,
                "Period: " + nazivMjeseca + " " + period.getYear()
        );

        tekst(
                stream[0],
                obicni,
                10,
                LIJEVO,
                500,
                "Odjel: " +
                        (nazivOdjela == null || nazivOdjela.isBlank()
                                ? "Svi odjeli"
                                : nazivOdjela)
        );

        tekst(
                stream[0],
                obicni,
                9,
                LIJEVO,
                480,
                "Obracun radnog vremena za potrebe knjigovodstva"
        );

        y[0] = 445;

        linija(
                stream[0],
                LIJEVO,
                y[0] + 12,
                802,
                y[0] + 12
        );

        tekst(stream[0], bold, 8, 42, y[0], "ZAPOSLENIK");
        tekst(stream[0], bold, 8, 222, y[0], "ODJEL");
        tekst(stream[0], bold, 8, 405, y[0], "DANI");
        tekst(stream[0], bold, 8, 465, y[0], "REDOVNI");
        tekst(stream[0], bold, 8, 575, y[0], "PREKOVREMENI");
        tekst(stream[0], bold, 8, 695, y[0], "UKUPNO");

        y[0] -= 18;

        linija(
                stream[0],
                LIJEVO,
                y[0] + 5,
                802,
                y[0] + 5
        );
    }

    private PDType0Font ucitajFont(
            PDDocument dokument,
            boolean bold
    ) throws IOException {

        String windows = System.getenv()
                .getOrDefault("WINDIR", "C:/Windows");

        List<Path> fontovi = bold
                ? List.of(
                Path.of(windows, "Fonts", "arialbd.ttf"),
                Path.of(windows, "Fonts", "calibrib.ttf"),
                Path.of("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf")
        )
                : List.of(
                Path.of(windows, "Fonts", "arial.ttf"),
                Path.of(windows, "Fonts", "calibri.ttf"),
                Path.of("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf")
        );

        for (Path font : fontovi) {

            if (Files.isRegularFile(font)) {
                return PDType0Font.load(
                        dokument,
                        font.toFile()
                );
            }
        }

        throw new IOException(
                "Nije pronađen font koji podržava bosanske karaktere."
        );
    }

    private static void tekst(
            PDPageContentStream stream,
            PDType0Font font,
            float velicina,
            float x,
            float y,
            String vrijednost
    ) throws IOException {

        stream.beginText();
        stream.setFont(font, velicina);
        stream.newLineAtOffset(x, y);
        stream.showText(vrijednost == null ? "" : vrijednost);
        stream.endText();
    }

    private static void linija(
            PDPageContentStream stream,
            float x1,
            float y1,
            float x2,
            float y2
    ) throws IOException {

        stream.setLineWidth(0.5f);
        stream.moveTo(x1, y1);
        stream.lineTo(x2, y2);
        stream.stroke();
    }

    private static String skrati(
            String tekst,
            float maksimalnaSirina,
            PDType0Font font,
            float velicina
    ) throws IOException {

        if (tekst == null) {
            return "";
        }

        String rezultat = tekst;

        while (!rezultat.isEmpty()
                && font.getStringWidth(rezultat) / 1000f * velicina
                > maksimalnaSirina) {

            rezultat = rezultat.substring(
                    0,
                    rezultat.length() - 1
            );
        }

        if (!rezultat.equals(tekst) && rezultat.length() > 3) {
            rezultat = rezultat.substring(0, rezultat.length() - 3) + "...";
        }

        return rezultat;
    }
}
