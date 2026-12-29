package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.NfcKarticaDAO;
import ba.unze.ptf.invotime.dao.NfcOcitanjeDAO;
import ba.unze.ptf.invotime.model.NfcEvidencijaRezultat;
import ba.unze.ptf.invotime.model.NfcKartica;
import ba.unze.ptf.invotime.model.NfcOcitanje;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.service.NfcReaderService;
import ba.unze.ptf.invotime.service.NfcTerminalService;
import ba.unze.ptf.invotime.util.NfcZvukUtil;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Kontroler za Kiosk / NFC Terminal (INV-17).
 * Povezuje {@link NfcReaderService} (javax.smartcardio), fallback rucni unos,
 * {@link NfcTerminalService} (Check-In / Check-Out logika) i zvucnu/vizuelnu potvrdu.
 */
public class NfcTerminalController implements AutoCloseable {

    private static final String LOGIN_PUTANJA = "/view/login.fxml";

    private static final DateTimeFormatter SAT_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATUM_FORMAT =
            DateTimeFormatter.ofPattern("EEEE, dd.MM.yyyy", Locale.forLanguageTag("bs-BA"));
    private static final DateTimeFormatter TABELA_VRIJEME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");
    private static final DateTimeFormatter KRATKO_VRIJEME = DateTimeFormatter.ofPattern("HH:mm");

    private static final int BROJ_ZADNJIH_OCITANJA = 25;
    private static final Duration TRAJANJE_POTVRDE = Duration.seconds(7);

    @FXML private Button btnNazadNaPrijavu;
    @FXML private Label lblSat;
    @FXML private Label lblDatum;
    @FXML private Label lblStatusCitaca;
    @FXML private Button btnOsvjeziCitac;
    @FXML private CheckBox chkZvuk;

    @FXML private VBox panelPotvrde;
    @FXML private Label lblAkcijaBedz;
    @FXML private Label lblRadnikIme;
    @FXML private Label lblDetalji;
    @FXML private Label lblTrajanje;
    @FXML private Label lblUpozorenje;

    @FXML private TextField txtUid;
    @FXML private Button btnEvidentiraj;
    @FXML private HBox sekcijaSimulacija;
    @FXML private ComboBox<NfcKartica> cmbTestKartice;
    @FXML private Button btnSimuliraj;

    @FXML private TableView<NfcOcitanje> tabelaOcitanja;
    @FXML private TableColumn<NfcOcitanje, String> colVrijeme;
    @FXML private TableColumn<NfcOcitanje, String> colRadnik;
    @FXML private TableColumn<NfcOcitanje, String> colOdjel;
    @FXML private TableColumn<NfcOcitanje, String> colUid;
    @FXML private TableColumn<NfcOcitanje, String> colRezultat;
    @FXML private TableColumn<NfcOcitanje, String> colNacin;
    @FXML private TableColumn<NfcOcitanje, String> colNapomena;

    private final AuthorizationService auth = new AuthorizationService();
    private final NfcTerminalService terminalService = new NfcTerminalService();
    private final NfcOcitanjeDAO ocitanjeDAO = new NfcOcitanjeDAO();
    private final NfcKarticaDAO karticaDAO = new NfcKarticaDAO();
    private final NfcReaderService readerService = new NfcReaderService();

    private Timeline satTimeline;
    private PauseTransition resetPanela;

    @FXML
    private void initialize() {
        podesiDugmeZaPovratak();
        podesiTabelu();
        podesiSimulaciju();
        pokreniSat();
        podesiResetPanela();
        osvjeziListuOcitanja();
        pokreniNfcCitac();

        // Zaustavi NFC citac i sat ako korisnik zatvori prozor aplikacije
        panelPotvrde.sceneProperty().addListener((obs, stara, nova) -> {
            if (nova != null) {
                nova.windowProperty().addListener((wObs, stariProzor, noviProzor) -> {
                    if (noviProzor != null) {
                        noviProzor.setOnHidden(e -> close());
                    }
                });
            }
        });
    }

    private void podesiDugmeZaPovratak() {
        if (btnNazadNaPrijavu == null) {
            return;
        }
        boolean kioskMod = SessionManager.getInstance().getPrijavljeniKorisnik() == null;
        btnNazadNaPrijavu.setVisible(kioskMod);
        btnNazadNaPrijavu.setManaged(kioskMod);
    }

    @FXML
    private void onNazadNaPrijavu() {
        close();
        try {
            Parent root = FXMLLoader.load(getClass().getResource(LOGIN_PUTANJA));
            Stage stage = (Stage) btnNazadNaPrijavu.getScene().getWindow();
            stage.setOnHidden(null);
            stage.setTitle("InvoTime — Prijava | M. S. COMPANY");
            stage.setScene(new Scene(root, 860, 540));
            stage.centerOnScreen();
        } catch (IOException e) {
            prikaziGresku("Greška pri povratku na ekran za prijavu.");
        }
    }

    @FXML
    private void onRucnoEvidentiraj() {
        String uid = txtUid.getText();
        obradiOcitanje(uid, RadnaSmjena.NACIN_RUCNO);
        txtUid.clear();
        txtUid.requestFocus();
    }

    @FXML
    private void onSimulirajKarticu() {
        NfcKartica odabrana = cmbTestKartice.getValue();
        if (odabrana == null) {
            prikaziGresku("Odaberite aktivnu NFC karticu iz liste za simulaciju.");
            return;
        }
        obradiOcitanje(odabrana.getUid(), RadnaSmjena.NACIN_RUCNO);
    }

    @FXML
    private void onOsvjeziCitac() {
        String naziv = readerService.pronadjiNazivCitaca();
        if (naziv != null) {
            azurirajStatusCitaca(true, "USB NFC čitač povezan: " + naziv);
        } else {
            azurirajStatusCitaca(false,
                    "USB NFC čitač nije priključen — aktivan je fallback režim (ručni unos / simulacija).");
        }
    }

    @FXML
    private void onOsvjeziListu() {
        osvjeziListuOcitanja();
    }

    /** Sigurno gasi hardverski citac i animacije pri napustanju ekrana ili zatvaranju prozora. */
    @Override
    public void close() {
        readerService.zaustavi();
        if (satTimeline != null) satTimeline.stop();
        if (resetPanela != null) resetPanela.stop();
    }

    private void pokreniNfcCitac() {
        readerService.pokreni(new NfcReaderService.Listener() {
            @Override
            public void onUidOcitan(String uid) {
                Platform.runLater(() -> obradiOcitanje(uid, RadnaSmjena.NACIN_NFC));
            }

            @Override
            public void onStatusCitacaPromijenjen(boolean povezan, String nazivCitaca, String poruka) {
                Platform.runLater(() -> azurirajStatusCitaca(povezan, poruka));
            }

            @Override
            public void onGreska(String poruka) {
                Platform.runLater(() -> prikaziGresku(poruka));
            }
        });
    }

    private void obradiOcitanje(String uid, String nacin) {
        try {
            NfcEvidencijaRezultat rezultat = terminalService.evidentiraj(uid, nacin);
            prikaziRezultat(rezultat);
            if (chkZvuk.isSelected()) {
                NfcZvukUtil.pustiZvuk(rezultat.getTip());
            }
            osvjeziListuOcitanja();
        } catch (AccessDeniedException e) {
            prikaziGresku(e.getMessage());
        } catch (SQLException e) {
            prikaziGresku("Greška pri komunikaciji sa bazom podataka: " + e.getMessage());
        }
    }

    private void prikaziRezultat(NfcEvidencijaRezultat r) {
        resetPanela.stop();
        postaviStilPanela(switch (r.getTip()) {
            case CHECK_IN -> "nfc-stanje-checkin";
            case CHECK_OUT -> "nfc-stanje-checkout";
            case ODBIJENO -> "nfc-stanje-odbijeno";
        });

        String izvor = RadnaSmjena.NACIN_NFC.equals(r.getNacinOcitanja()) ? "NFC čitač" : "Ručni unos";

        switch (r.getTip()) {
            case CHECK_IN -> {
                lblAkcijaBedz.setText("CHECK-IN · DOLAZAK NA POSAO");
                lblRadnikIme.setText(r.getZaposlenikImePrezime());
                lblDetalji.setText(r.getOdjelNaziv()
                        + " · Dolazak u " + KRATKO_VRIJEME.format(r.getVrijemeDolaska())
                        + " (" + izvor + ")");
                sakrijLabel(lblTrajanje);
            }
            case CHECK_OUT -> {
                lblAkcijaBedz.setText("CHECK-OUT · ODLAZAK SA POSLA");
                lblRadnikIme.setText(r.getZaposlenikImePrezime());
                lblDetalji.setText(r.getOdjelNaziv()
                        + " · Smjena: " + KRATKO_VRIJEME.format(r.getVrijemeDolaska())
                        + " – " + KRATKO_VRIJEME.format(r.getVrijemeOdlaska())
                        + " (" + izvor + ")");
                lblTrajanje.setText("Trajanje smjene: " + r.getFormatiranoTrajanje());
                prikaziLabel(lblTrajanje);
            }
            case ODBIJENO -> {
                lblAkcijaBedz.setText("OČITAVANJE ODBIJENO");
                lblRadnikIme.setText(r.getZaposlenikImePrezime() != null
                        ? r.getZaposlenikImePrezime()
                        : "Kartica nije prihvaćena");
                lblDetalji.setText(r.getPoruka());
                sakrijLabel(lblTrajanje);
            }
        }

        if (r.getUpozorenje() != null && !r.getUpozorenje().isBlank()) {
            lblUpozorenje.setText("Upozorenje: " + r.getUpozorenje());
            prikaziLabel(lblUpozorenje);
        } else {
            sakrijLabel(lblUpozorenje);
        }

        resetPanela.playFromStart();
    }

    private void prikaziGresku(String poruka) {
        resetPanela.stop();
        postaviStilPanela("nfc-stanje-odbijeno");
        lblAkcijaBedz.setText("GREŠKA TERMINALA");
        lblRadnikIme.setText("Operacija nije izvršena");
        lblDetalji.setText(poruka);
        sakrijLabel(lblTrajanje);
        sakrijLabel(lblUpozorenje);
        if (chkZvuk != null && chkZvuk.isSelected()) {
            NfcZvukUtil.pustiZvuk(NfcEvidencijaRezultat.Tip.ODBIJENO);
        }
        resetPanela.playFromStart();
    }

    private void vratiNaIdle() {
        postaviStilPanela("nfc-stanje-idle");
        lblAkcijaBedz.setText("SPREMNO ZA OČITAVANJE");
        lblRadnikIme.setText("Prislonite NFC karticu na čitač");
        lblDetalji.setText("Prvo prislanjanje bilježi dolazak (Check-In), drugo odlazak (Check-Out).");
        sakrijLabel(lblTrajanje);
        sakrijLabel(lblUpozorenje);
    }

    private void postaviStilPanela(String aktivnaKlasa) {
        panelPotvrde.getStyleClass().removeAll(
                "nfc-stanje-idle", "nfc-stanje-checkin", "nfc-stanje-checkout", "nfc-stanje-odbijeno"
        );
        panelPotvrde.getStyleClass().add(aktivnaKlasa);
    }

    private void azurirajStatusCitaca(boolean povezan, String tekst) {
        lblStatusCitaca.setText(tekst);
        lblStatusCitaca.getStyleClass().removeAll("citac-povezan", "citac-fallback");
        lblStatusCitaca.getStyleClass().add(povezan ? "citac-povezan" : "citac-fallback");
    }

    private void podesiSimulaciju() {
        // Samo korisnik sa UPRAVLJANJE_NFC_KARTICAMA (ADMIN) dobija listu svih aktivnih kartica za 1-klik simulaciju
        if (!auth.imaPermisiju(Permisija.UPRAVLJANJE_NFC_KARTICAMA)) {
            return;
        }
        try {
            List<NfcKartica> aktivne = karticaDAO.dohvatiSve().stream()
                    .filter(NfcKartica::isAktivna)
                    .toList();
            cmbTestKartice.setItems(FXCollections.observableArrayList(aktivne));
            cmbTestKartice.setCellFactory(lv -> kreirajCelijuKartice());
            cmbTestKartice.setButtonCell(kreirajCelijuKartice());
            sekcijaSimulacija.setVisible(true);
            sekcijaSimulacija.setManaged(true);
        } catch (SQLException | AccessDeniedException ignored) {
            // Fallback rucni unos ostaje potpuno dostupan
        }
    }

    private static ListCell<NfcKartica> kreirajCelijuKartice() {
        return new ListCell<>() {
            @Override
            protected void updateItem(NfcKartica k, boolean empty) {
                super.updateItem(k, empty);
                setText(empty || k == null ? null : k.getZaposlenikImePrezime() + " (" + k.getUid() + ")");
            }
        };
    }

    private void podesiTabelu() {
        colVrijeme.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDatumVrijeme() == null ? "" : TABELA_VRIJEME.format(c.getValue().getDatumVrijeme())));
        colRadnik.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getZaposlenikImePrezime() == null ? "—" : c.getValue().getZaposlenikImePrezime()));
        colOdjel.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getOdjelNaziv() == null ? "—" : c.getValue().getOdjelNaziv()));
        colUid.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOcitaniUid()));
        colRezultat.setCellValueFactory(c -> new SimpleStringProperty(formatirajRezultat(c.getValue().getRezultat())));
        colNacin.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNacinOcitanja()));
        colNapomena.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getRazlogOdbijanja() == null ? "" : c.getValue().getRazlogOdbijanja()));

        colRezultat.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("rezultat-checkin", "rezultat-checkout", "rezultat-odbijeno");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(item);
                if (item.startsWith("Check-In")) getStyleClass().add("rezultat-checkin");
                else if (item.startsWith("Check-Out")) getStyleClass().add("rezultat-checkout");
                else getStyleClass().add("rezultat-odbijeno");
            }
        });
    }

    private void osvjeziListuOcitanja() {
        try {
            tabelaOcitanja.setItems(FXCollections.observableArrayList(
                    ocitanjeDAO.dohvatiZadnja(BROJ_ZADNJIH_OCITANJA)
            ));
        } catch (SQLException | AccessDeniedException ignored) {
            // Tabela ostaje prazna ako baza nije dostupna u test okruzenju
        }
    }

    private void pokreniSat() {
        azurirajSat();
        satTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> azurirajSat()));
        satTimeline.setCycleCount(Animation.INDEFINITE);
        satTimeline.play();
    }

    private void azurirajSat() {
        LocalDateTime sada = LocalDateTime.now();
        lblSat.setText(SAT_FORMAT.format(sada));
        String datum = DATUM_FORMAT.format(sada);
        lblDatum.setText(datum.substring(0, 1).toUpperCase() + datum.substring(1));
    }

    private void podesiResetPanela() {
        resetPanela = new PauseTransition(TRAJANJE_POTVRDE);
        resetPanela.setOnFinished(e -> vratiNaIdle());
    }

    private static String formatirajRezultat(String rezultat) {
        if (NfcOcitanje.REZULTAT_CHECK_IN.equals(rezultat)) return "Check-In";
        if (NfcOcitanje.REZULTAT_CHECK_OUT.equals(rezultat)) return "Check-Out";
        return "Odbijeno";
    }

    private static void prikaziLabel(Label l) {
        l.setVisible(true);
        l.setManaged(true);
    }

    private static void sakrijLabel(Label l) {
        l.setVisible(false);
        l.setManaged(false);
    }
}