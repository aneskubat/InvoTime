package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.OdjelDAO;
import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.service.FakturaService;
import ba.unze.ptf.invotime.service.FakturaPdfService;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatumConverter;
import ba.unze.ptf.invotime.util.TabelaFilter;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

public class FaktureController {

    private final FakturaService fakturaService =
            new FakturaService();

    private final FakturaPdfService fakturaPdfService =
            new FakturaPdfService();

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
    private ComboBox<Odjel> cmbFilterOdjel;

    @FXML
    private DatePicker dpDatumOd;

    @FXML
    private DatePicker dpDatumDo;

    @FXML
    private Button btnPregled;

    @FXML
    private Button btnPdf;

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
                new PropertyValueFactory<>(
                        "prikazniBrojFakture"));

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
                TabelaFilter.SVI_STATUSI,
                "NACRT",
                "IZDATA",
                "PLACENA",
                "STORNIRANA");

        cmbStatus.setValue(TabelaFilter.SVI_STATUSI);

        dpDatumOd.setConverter(new DatumConverter());
        dpDatumDo.setConverter(new DatumConverter());

        filtriraneFakture =
                TabelaFilter.povezi(tabelaFaktura, fakture);

        txtPretraga.textProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        cmbStatus.valueProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        cmbFilterOdjel.valueProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        dpDatumOd.valueProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        dpDatumDo.valueProperty().addListener(
                (obs, stara, nova) -> filtriraj());

        TabelaFilter.naOdabir(
                tabelaFaktura, this::azurirajDugmad);

        azurirajDugmad(null);

        ucitajOdjele();

        osvjezi();
    }


    private void ucitajOdjele() {

        try {

            cmbFilterOdjel.getItems().setAll(
                    TabelaFilter.saSvimOdjelima(
                            new OdjelDAO().dohvatiZaFakturisanje()));

            cmbFilterOdjel.getSelectionModel().selectFirst();

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greška pri učitavanju odjela: "
                            + e.getMessage());
        }
    }


    @FXML
    private void osvjezi() {

        try {

            fakture.setAll(
                    fakturaService.pronadjiSveFakture());

            tabelaFaktura.getSelectionModel()
                    .clearSelection();

            filtriraj();

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greška pri učitavanju: "
                            + e.getMessage());
        }
    }


    private void filtriraj() {

        String upit = txtPretraga.getText();
        String status = cmbStatus.getValue();
        Odjel odjel = cmbFilterOdjel.getValue();
        LocalDate od = dpDatumOd.getValue();
        LocalDate doDatuma = dpDatumDo.getValue();

        TabelaFilter.primijeni(
                tabelaFaktura,
                filtriraneFakture,
                f -> odgovara(f, upit, status, odjel, od, doDatuma));

        lblPoruka.setText(
                TabelaFilter.neispravanRaspon(od, doDatuma)
                        ? "Datum \"od\" ne može biti poslije datuma \"do\"."
                        : "Prikazano faktura: "
                                + filtriraneFakture.size()
                                + " od " + fakture.size());
    }


    /** Raspon datuma se odnosi na datum izdavanja. */
    static boolean odgovara(
            Faktura f,
            String upit,
            String status,
            Odjel odjel,
            LocalDate od,
            LocalDate doDatuma) {

        return TabelaFilter.izbor(status, f.getStatus())
                && TabelaFilter.odjel(odjel, f.getOdjelId())
                && TabelaFilter.uRasponu(
                        f.getDatumIzdavanja(), od, doDatuma)
                && TabelaFilter.tekst(
                        upit,
                        f.getBrojFakture(),
                        f.getPrikazniBrojFakture(),
                        f.getKlijentNaziv(),
                        f.getKlijentJib(),
                        f.getStatus());
    }


    @FXML
    private void ponistiFiltere() {

        txtPretraga.clear();
        cmbStatus.setValue(TabelaFilter.SVI_STATUSI);
        cmbFilterOdjel.getSelectionModel().selectFirst();
        dpDatumOd.setValue(null);
        dpDatumDo.setValue(null);
    }


    private void azurirajDugmad(Faktura faktura) {

        boolean odabrana = faktura != null;

        boolean nacrt = odabrana &&
                "NACRT".equals(faktura.getStatus());

        boolean izdata = odabrana &&
                "IZDATA".equals(faktura.getStatus());

        btnPregled.setDisable(!odabrana);

        btnPdf.setDisable(!odabrana);

        btnIzmijeni.setDisable(!nacrt);

        btnIzdaj.setDisable(!nacrt);

        btnObrisi.setDisable(!nacrt);

        btnStorniraj.setDisable(!izdata);
    }


    private Faktura odabranaFaktura() {

        return tabelaFaktura.getSelectionModel()
                .getSelectedItem();
    }


    /** Odabire fakturu iz upozorenja (INV-22). */
    void odaberiFakturu(long fakturaId) {

        tabelaFaktura.getItems().stream()
                .filter(f -> f.getFakturaId() == fakturaId)
                .findFirst()
                .ifPresent(f -> {
                    tabelaFaktura.getSelectionModel().select(f);
                    tabelaFaktura.scrollTo(f);
                });
    }


    @FXML
    private void izdajFakturu() {

        Faktura faktura = odabranaFaktura();

        if (faktura == null) {
            return;
        }

        if (!potvrdi(
                "Izdavanje fakture",
                "Želite li izdati odabranu fakturu?")) {

            return;
        }

        try {

            boolean uspjeh = fakturaService.izdajFakturu(
                    faktura.getFakturaId());

            osvjezi();

            lblPoruka.setText(uspjeh
                    ? "Faktura je uspješno izdata."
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

        if (!potvrdi(
                "Storniranje fakture",
                "Želite li stornirati odabranu fakturu?")) {

            return;
        }

        try {

            boolean uspjeh =
                    fakturaService.stornirajFakturu(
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

        if (!potvrdi(
                "Brisanje nacrta",
                "Želite li trajno obrisati nacrt fakture?")) {

            return;
        }

        try {

            boolean uspjeh =
                    fakturaService.obrisiNacrt(
                            faktura.getFakturaId());

            osvjezi();

            lblPoruka.setText(uspjeh
                    ? "Nacrt je uspješno obrisan."
                    : "Nacrt nije obrisan.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }


    private boolean potvrdi(
            String naslov,
            String poruka) {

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
                        "Nova faktura je uspješno sačuvana.");
            }

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greška pri otvaranju forme: "
                            + e.getMessage());

            e.printStackTrace();
        }
    }


    @FXML
    private void pregledFakture() {

        Faktura faktura = odabranaFaktura();

        if (faktura != null) {

            otvoriPostojecuFakturu(
                    faktura,
                    true);
        }
    }


    @FXML
    private void izmijeniFakturu() {

        Faktura faktura = odabranaFaktura();

        if (faktura != null &&
                "NACRT".equals(faktura.getStatus())) {

            otvoriPostojecuFakturu(
                    faktura,
                    false);
        }
    }


    private void otvoriPostojecuFakturu(
            Faktura odabrana,
            boolean pregled) {

        try {

            Faktura faktura =
                    fakturaService.pronadjiFakturuPoId(
                            odabrana.getFakturaId());

            if (faktura == null ||
                    (!pregled &&
                            !"NACRT".equals(
                                    faktura.getStatus()))) {

                osvjezi();

                lblPoruka.setText(
                        "Faktura više nije dostupna "
                                + "ili više nije nacrt.");

                return;
            }

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/view/nova_faktura.fxml"));

            Parent root = loader.load();

            NovaFakturaController controller =
                    loader.getController();

            controller.ucitajFakturu(
                    faktura,
                    pregled);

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
                        "Faktura je uspješno izmijenjena.");
            }

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greška: " + e.getMessage());

            e.printStackTrace();
        }
    }


    // INV-16 - Generisanje i cuvanje PDF fakture

    @FXML
    private void sacuvajPdf() {

        Faktura odabrana = odabranaFaktura();

        if (odabrana == null) {

            lblPoruka.setText(
                    "Odaberite fakturu za izvoz.");

            return;
        }

        try {

            new AuthorizationService().zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_FAKTURAMA);

            FileChooser fileChooser = new FileChooser();

            fileChooser.setTitle(
                    "Sačuvaj fakturu kao PDF");

            fileChooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter(
                            "PDF dokument (*.pdf)",
                            "*.pdf"));

            fileChooser.setInitialFileName(
                    "Faktura-"
                            + odabrana.getBrojFakture()
                            + ".pdf");

            File fajl = fileChooser.showSaveDialog(
                    tabelaFaktura.getScene().getWindow());

            if (fajl == null) {
                return;
            }

            if (!fajl.getName()
                    .toLowerCase(Locale.ROOT)
                    .endsWith(".pdf")) {

                fajl = new File(
                        fajl.getAbsolutePath() + ".pdf");

                if (fajl.exists() && !potvrdi(
                        "Zamjena dokumenta",
                        "Dokument već postoji. "
                                + "Želite li ga zamijeniti?")) {

                    return;
                }
            }

            // Ucitavanje kompletne fakture sa stavkama

            Faktura faktura =
                    fakturaService.pronadjiFakturuPoId(
                            odabrana.getFakturaId());

            if (faktura == null) {

                lblPoruka.setText(
                        "Faktura nije pronađena.");

                return;
            }

            // Generisanje PDF dokumenta

            fakturaPdfService.sacuvaj(
                    faktura,
                    fajl.toPath());

            lblPoruka.setText(
                    "PDF je uspješno sačuvan: "
                            + fajl.getAbsolutePath());

            Alert alert = new Alert(
                    Alert.AlertType.INFORMATION);

            alert.setTitle("PDF faktura");

            alert.setHeaderText(
                    "Faktura je uspješno generisana.");

            alert.setContentText(
                    "Lokacija dokumenta:\n"
                            + fajl.getAbsolutePath());

            alert.showAndWait();

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greška pri generisanju PDF-a: "
                            + e.getMessage());

            Alert alert = new Alert(
                    Alert.AlertType.ERROR);

            alert.setTitle("Greška");

            alert.setHeaderText(
                    "Generisanje PDF fakture nije uspjelo.");

            alert.setContentText(e.getMessage());

            alert.showAndWait();

            e.printStackTrace();
        }
    }
}