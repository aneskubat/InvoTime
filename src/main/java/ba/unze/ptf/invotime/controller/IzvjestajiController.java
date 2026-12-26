
package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.MjesecniIzvjestajDAO;
import ba.unze.ptf.invotime.model.MjesecniIzvjestajRadnika;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.service.MjesecniIzvjestajPdfService;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;
import javafx.scene.control.cell.PropertyValueFactory;

import java.io.File;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;

public class IzvjestajiController {

    @FXML private ComboBox<Month> cmbMjesec;
    @FXML private ComboBox<Integer> cmbGodina;
    @FXML private ComboBox<Odjel> cmbOdjel;

    @FXML private TableView<MjesecniIzvjestajRadnika> tabela;

    @FXML private TableColumn<MjesecniIzvjestajRadnika, String>
            colZaposlenik, colOdjel, colRedovni, colPrekovremeni, colUkupno;

    @FXML private TableColumn<MjesecniIzvjestajRadnika, Long>
            colDani;

    @FXML private Label lblStatus;

    private final MjesecniIzvjestajDAO dao =
            new MjesecniIzvjestajDAO();

    private final MjesecniIzvjestajPdfService pdfService =
            new MjesecniIzvjestajPdfService();

    @FXML
    private void initialize() {

        postaviMjesec();
        postaviGodine();
        postaviTabelu();
        ucitajOdjele();
    }

    private void postaviMjesec() {

        cmbMjesec.setItems(
                FXCollections.observableArrayList(
                        Month.values()
                )
        );

        cmbMjesec.setConverter(new StringConverter<>() {

            @Override
            public String toString(Month mjesec) {

                if (mjesec == null) {
                    return "";
                }

                String naziv = mjesec.getDisplayName(
                        TextStyle.FULL,
                        Locale.forLanguageTag("bs-BA")
                );

                return naziv.substring(0, 1).toUpperCase()
                        + naziv.substring(1);
            }

            @Override
            public Month fromString(String tekst) {
                return null;
            }
        });

        cmbMjesec.setValue(
                Month.from(YearMonth.now())
        );
    }

    private void postaviGodine() {

        int trenutnaGodina = YearMonth.now().getYear();

        for (int godina = trenutnaGodina - 5;
             godina <= trenutnaGodina + 1;
             godina++) {

            cmbGodina.getItems().add(godina);
        }

        cmbGodina.setValue(trenutnaGodina);
    }

    private void postaviTabelu() {

        colZaposlenik.setCellValueFactory(
                new PropertyValueFactory<>("imePrezime")
        );

        colOdjel.setCellValueFactory(
                new PropertyValueFactory<>("odjel")
        );

        colDani.setCellValueFactory(
                new PropertyValueFactory<>("radniDani")
        );

        colRedovni.setCellValueFactory(
                new PropertyValueFactory<>("redovniSati")
        );

        colPrekovremeni.setCellValueFactory(
                new PropertyValueFactory<>("prekovremeniSati")
        );

        colUkupno.setCellValueFactory(
                new PropertyValueFactory<>("ukupnoSati")
        );
    }

    private void ucitajOdjele() {

        try {

            cmbOdjel.setItems(
                    FXCollections.observableArrayList(
                            dao.dohvatiOdjele()
                    )
            );

            cmbOdjel.setPromptText("Svi odjeli");

        } catch (Exception e) {

            prikaziGresku(
                    "Greška pri učitavanju odjela: "
                            + e.getMessage()
            );
        }
    }

    @FXML
    private void generisi() {

        Month mjesec = cmbMjesec.getValue();
        Integer godina = cmbGodina.getValue();

        if (mjesec == null || godina == null) {

            prikaziGresku(
                    "Odaberi mjesec i godinu."
            );

            return;
        }

        try {

            Odjel odabraniOdjel =
                    cmbOdjel.getValue();

            Integer odjelId =
                    odabraniOdjel == null
                            ? null
                            : odabraniOdjel.getOdjelId();

            List<MjesecniIzvjestajRadnika> radnici =
                    dao.generisi(
                            godina,
                            mjesec.getValue(),
                            odjelId
                    );

            tabela.setItems(
                    FXCollections.observableArrayList(radnici)
            );

            int otvoreneSmjene = radnici.stream()
                    .mapToInt(
                            MjesecniIzvjestajRadnika::getOtvoreneSmjene
                    )
                    .sum();

            if (radnici.isEmpty()) {

                lblStatus.setText(
                        "Nema zaposlenika za odabrani period."
                );

            } else {

                lblStatus.setText(
                        "Učitano zaposlenika: " + radnici.size()
                                + (otvoreneSmjene > 0
                                ? " | Otvorene smjene koje nisu obračunate: "
                                + otvoreneSmjene
                                : " | Obračun je spreman.")
                );
            }

            sacuvajPdf(
                    radnici,
                    YearMonth.of(godina, mjesec),
                    odabraniOdjel == null
                            ? "Svi odjeli"
                            : odabraniOdjel.getNaziv()
            );

        } catch (Exception e) {

            prikaziGresku(
                    "Greška pri generisanju izvještaja: "
                            + e.getMessage()
            );
        }
    }

    private void sacuvajPdf(
            List<MjesecniIzvjestajRadnika> radnici,
            YearMonth period,
            String nazivOdjela
    ) throws Exception {

        FileChooser chooser = new FileChooser();

        chooser.setTitle(
                "Sačuvaj mjesečni izvještaj"
        );

        chooser.setInitialFileName(
                "Izvjestaj_radnih_sati_"
                        + period.getYear()
                        + "_"
                        + String.format(
                        "%02d",
                        period.getMonthValue()
                )
                        + ".pdf"
        );

        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(
                        "PDF dokument",
                        "*.pdf"
                )
        );

        Window prozor = tabela.getScene().getWindow();

        File fajl = chooser.showSaveDialog(prozor);

        if (fajl == null) {

            lblStatus.setText(
                    "Pregled je generisan. Čuvanje PDF-a je otkazano."
            );

            return;
        }

        String putanja = fajl.getAbsolutePath();

        if (!putanja.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            putanja += ".pdf";
        }

        pdfService.sacuvaj(
                radnici,
                period,
                nazivOdjela,
                java.nio.file.Path.of(putanja)
        );

        Alert alert = new Alert(
                Alert.AlertType.INFORMATION
        );

        alert.setTitle("InvoTime");
        alert.setHeaderText("Izvještaj je uspješno generisan.");

        alert.setContentText(
                "PDF dokument je sačuvan na lokaciji:\n"
                        + putanja
        );

        alert.showAndWait();

        lblStatus.setText(
                "PDF izvještaj je uspješno sačuvan."
        );
    }

    private void prikaziGresku(String poruka) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle("Greška");
        alert.setHeaderText("Nije moguće izvršiti operaciju.");
        alert.setContentText(poruka);

        alert.showAndWait();

        lblStatus.setText(poruka);
    }
}
