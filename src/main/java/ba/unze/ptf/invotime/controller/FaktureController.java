package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.service.FakturaService;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.stage.Modality;

public class FaktureController {

    private final FakturaService fakturaService =
            new FakturaService();

    private final ObservableList<Faktura> fakture =
            FXCollections.observableArrayList();

    private FilteredList<Faktura> filtriraneFakture;

    @FXML
    private TableView<Faktura> tabelaFaktura;

    @FXML
    private TableColumn<Faktura, String> colBroj;

    @FXML
    private TableColumn<Faktura, String> colKlijent;

    @FXML
    private TableColumn<Faktura, LocalDate> colDatum;

    @FXML
    private TableColumn<Faktura, LocalDate> colDospijece;

    @FXML
    private TableColumn<Faktura, BigDecimal> colOsnovica;

    @FXML
    private TableColumn<Faktura, BigDecimal> colPdv;

    @FXML
    private TableColumn<Faktura, BigDecimal> colUkupno;

    @FXML
    private TableColumn<Faktura, String> colStatus;

    @FXML
    private TextField txtPretraga;

    @FXML
    private ComboBox<String> cmbStatus;

    @FXML
    private Button btnPregled;

    @FXML
    private Button btnIzmijeni;

    @FXML
    private Button btnIzdaj;

    @FXML
    private Button btnStorniraj;

    @FXML
    private Button btnObrisi;

    @FXML
    private Label lblPoruka;

    @FXML
    private void initialize() {

        new AuthorizationService().zahtijevajPermisiju(
                Permisija.UPRAVLJANJE_FAKTURAMA);

        colBroj.setCellValueFactory(
                new PropertyValueFactory<>("prikazniBrojFakture"));

        colKlijent.setCellValueFactory(
                new PropertyValueFactory<>("klijentNaziv"));

        colDatum.setCellValueFactory(
                new PropertyValueFactory<>("datumIzdavanja"));

        colDospijece.setCellValueFactory(
                new PropertyValueFactory<>("datumDospijeca"));

        colOsnovica.setCellValueFactory(
                new PropertyValueFactory<>("osnovica"));

        colPdv.setCellValueFactory(
                new PropertyValueFactory<>("pdvIznos"));

        colUkupno.setCellValueFactory(
                new PropertyValueFactory<>("ukupanIznos"));

        colStatus.setCellValueFactory(
                new PropertyValueFactory<>("status"));

        cmbStatus.getItems().addAll(
                "SVI",
                "NACRT",
                "IZDATA",
                "PLACENA",
                "STORNIRANA"
        );

        cmbStatus.setValue("SVI");

        filtriraneFakture =
                new FilteredList<>(fakture, f -> true);

        SortedList<Faktura> sortirane = new SortedList<>(filtriraneFakture);
        sortirane.comparatorProperty().bind(tabelaFaktura.comparatorProperty());
        tabelaFaktura.setItems(sortirane);

        txtPretraga.textProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        cmbStatus.valueProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        tabelaFaktura.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, stara, nova) ->
                        azurirajDugmad(nova));

        azurirajDugmad(null);

        osvjezi();
    }

    @FXML
    private void osvjezi() {

        try {

            fakture.setAll(
                    fakturaService.pronadjiSveFakture());

            tabelaFaktura.getSelectionModel()
                    .clearSelection();

            filtriraj();

            lblPoruka.setText(
                    "Broj faktura: " + fakture.size());

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greska pri ucitavanju: "
                            + e.getMessage());
        }
    }

    private void filtriraj() {

        String tekst = txtPretraga.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        String status = cmbStatus.getValue();

        filtriraneFakture.setPredicate(faktura -> {

            boolean odgovaraTekstu =
                    sadrzi(faktura.getBrojFakture(), tekst)
                            || sadrzi(
                            faktura.getPrikazniBrojFakture(),
                            tekst)
                            || sadrzi(
                            faktura.getKlijentNaziv(), tekst);

            boolean odgovaraStatusu =
                    status == null
                            || "SVI".equals(status)
                            || status.equals(faktura.getStatus());

            return odgovaraTekstu && odgovaraStatusu;
        });
    }

    private boolean sadrzi(String vrijednost, String tekst) {

        return vrijednost != null &&
                vrijednost.toLowerCase(Locale.ROOT)
                        .contains(tekst);
    }

    private void azurirajDugmad(Faktura faktura) {

        boolean odabrana = faktura != null;

        boolean nacrt = odabrana &&
                "NACRT".equals(faktura.getStatus());

        boolean izdata = odabrana &&
                "IZDATA".equals(faktura.getStatus());

        btnPregled.setDisable(!odabrana);
        btnIzmijeni.setDisable(!nacrt);
        btnIzdaj.setDisable(!nacrt);
        btnObrisi.setDisable(!nacrt);
        btnStorniraj.setDisable(!izdata);
    }

    private Faktura odabranaFaktura() {

        return tabelaFaktura.getSelectionModel()
                .getSelectedItem();
    }

    @FXML
    private void izdajFakturu() {

        Faktura faktura = odabranaFaktura();

        if (faktura == null) {
            return;
        }

        if (!potvrdi("Izdavanje fakture",
                "Zelite li izdati odabranu fakturu?")) {
            return;
        }

        try {

            boolean uspjeh = fakturaService.izdajFakturu(
                    faktura.getFakturaId());

            osvjezi();

            lblPoruka.setText(uspjeh
                    ? "Faktura je uspjesno izdata."
                    : "Faktura nije izdata.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }

    @FXML
    private void stornirajFakturu() {

        Faktura faktura = odabranaFaktura();

        if (faktura == null) {
            return;
        }

        if (!potvrdi("Storniranje fakture",
                "Zelite li stornirati odabranu fakturu?")) {
            return;
        }

        try {

            boolean uspjeh = fakturaService.stornirajFakturu(
                    faktura.getFakturaId());

            osvjezi();

            lblPoruka.setText(uspjeh
                    ? "Faktura je stornirana."
                    : "Faktura nije stornirana.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }

    @FXML
    private void obrisiNacrt() {

        Faktura faktura = odabranaFaktura();

        if (faktura == null) {
            return;
        }

        if (!potvrdi("Brisanje nacrta",
                "Zelite li trajno obrisati nacrt fakture?")) {
            return;
        }

        try {

            boolean uspjeh = fakturaService.obrisiNacrt(
                    faktura.getFakturaId());

            osvjezi();

            lblPoruka.setText(uspjeh
                    ? "Nacrt je uspjesno obrisan."
                    : "Nacrt nije obrisan.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }

    private boolean potvrdi(String naslov, String poruka) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION);

        alert.setTitle(naslov);
        alert.setHeaderText(null);
        alert.setContentText(poruka);

        return alert.showAndWait()
                .filter(ButtonType.OK::equals)
                .isPresent();
    }

    @FXML
    private void novaFaktura() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/view/nova_faktura.fxml"));

            Parent root = loader.load();

            NovaFakturaController controller =
                    loader.getController();

            controller.pripremiNovuFakturu();

            Stage stage = new Stage();

            stage.setTitle("InvoTime - Nova faktura");

            stage.initModality(Modality.WINDOW_MODAL);

            stage.initOwner(
                    tabelaFaktura.getScene().getWindow());

            Scene scene = new Scene(root, 1000, 750);

            scene.getStylesheets().add(
                    getClass().getResource(
                                    "/css/light-theme.css")
                            .toExternalForm());

            stage.setScene(scene);

            stage.setMinWidth(850);
            stage.setMinHeight(550);

            stage.showAndWait();

            if (controller.isSacuvano()) {

                osvjezi();

                lblPoruka.setText(
                        "Nova faktura je uspjesno sacuvana.");
            }

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greska pri otvaranju forme: "
                            + e.getMessage());

            e.printStackTrace();
        }
    }

    @FXML
    private void pregledFakture() {

        Faktura faktura = odabranaFaktura();

        if (faktura != null) {
            otvoriPostojecuFakturu(faktura, true);
        }
    }

    @FXML
    private void izmijeniFakturu() {

        Faktura faktura = odabranaFaktura();

        if (faktura != null &&
                "NACRT".equals(faktura.getStatus())) {

            otvoriPostojecuFakturu(faktura, false);
        }
    }
    private void otvoriPostojecuFakturu(
            Faktura odabrana, boolean pregled) {

        try {

            Faktura faktura =
                    fakturaService.pronadjiFakturuPoId(
                            odabrana.getFakturaId());

            if (faktura == null || (!pregled && !"NACRT".equals(faktura.getStatus()))) {
                osvjezi();
                lblPoruka.setText("Faktura više nije dostupna ili više nije nacrt.");
                return;
            }

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/view/nova_faktura.fxml"));

            Parent root = loader.load();

            NovaFakturaController controller =
                    loader.getController();

            controller.ucitajFakturu(faktura, pregled);

            Stage stage = new Stage();

            stage.setTitle(pregled
                    ? "InvoTime - Pregled fakture"
                    : "InvoTime - Izmjena fakture");

            stage.initModality(Modality.WINDOW_MODAL);

            stage.initOwner(
                    tabelaFaktura.getScene().getWindow());

            Scene scene = new Scene(root, 1000, 750);

            scene.getStylesheets().add(
                    getClass().getResource(
                                    "/css/light-theme.css")
                            .toExternalForm());

            stage.setScene(scene);

            stage.setMinWidth(850);
            stage.setMinHeight(550);

            stage.showAndWait();

            if (controller.isSacuvano()) {

                osvjezi();

                lblPoruka.setText(
                        "Faktura je uspjesno izmijenjena.");
            }

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greska: " + e.getMessage());

            e.printStackTrace();
        }
    }
}
