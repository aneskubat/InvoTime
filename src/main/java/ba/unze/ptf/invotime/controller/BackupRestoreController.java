package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.BackupEvidencija;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.security.UiAccessControl;
import ba.unze.ptf.invotime.service.BackupService;
import ba.unze.ptf.invotime.util.BackupUtil;
import ba.unze.ptf.invotime.util.BackupUtil.BackupRezultat;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

/**
 * Kontroler ekrana Backup / Restore MySQL baze podataka (INV-23).
 * Sve operacije baze pokrece u pozadinskoj niti ({@link Task}) uz obaveznu RBAC provjeru
 * i obavezni dijalog potvrde prije Restore operacije.
 */
public class BackupRestoreController {

    private static final DateTimeFormatter DATUM_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    @FXML private Button btnKreirajBackup;
    @FXML private Button btnPokreniRestore;
    @FXML private Button btnOsvjezi;

    @FXML private HBox panelStatus;
    @FXML private ProgressIndicator indikatorNapretka;
    @FXML private Label lblStatusPoruka;

    @FXML private TableView<BackupEvidencija> tabelaEvidencije;
    @FXML private TableColumn<BackupEvidencija, String> colDatum;
    @FXML private TableColumn<BackupEvidencija, String> colTip;
    @FXML private TableColumn<BackupEvidencija, String> colStatus;
    @FXML private TableColumn<BackupEvidencija, String> colDatoteka;
    @FXML private TableColumn<BackupEvidencija, String> colKorisnik;
    @FXML private TableColumn<BackupEvidencija, String> colDetalji;

    private final BackupService backupService = new BackupService();

    @FXML
    private void initialize() {
        podesiTabelu();
        UiAccessControl.primijeniAktivnost(btnKreirajBackup, Permisija.BACKUP_RESTORE);
        UiAccessControl.primijeniAktivnost(btnPokreniRestore, Permisija.BACKUP_RESTORE);
        osvjeziEvidenciju();
    }

    @FXML
    private void onKreirajBackup() {
        UiAccessControl.izvrsiUzProvjeru(Permisija.BACKUP_RESTORE, () -> {
            FileChooser chooser = kreirajSqlFileChooser("Sačuvaj sigurnosnu kopiju baze (Backup)");
            chooser.setInitialFileName(BackupUtil.predloziNazivFajla(LocalDateTime.now()));
            File odabrani = chooser.showSaveDialog(prozor());
            if (odabrani == null) {
                return;
            }
            pokreniBackupZadatak(odabrani.toPath());
        });
    }

    @FXML
    private void onPokreniRestore() {
        UiAccessControl.izvrsiUzProvjeru(Permisija.BACKUP_RESTORE, () -> {
            FileChooser chooser = kreirajSqlFileChooser("Odaberi .sql datoteku za oporavak baze (Restore)");
            File odabrani = chooser.showOpenDialog(prozor());
            if (odabrani == null) {
                return;
            }
            Path putanja = odabrani.toPath();
            if (!potvrdiRestore(putanja)) {
                return;
            }
            pokreniRestoreZadatak(putanja);
        });
    }

    @FXML
    private void onOsvjezi() {
        osvjeziEvidenciju();
    }

    private void pokreniBackupZadatak(Path odrediste) {
        postaviZauzeto(true, "Izrada sigurnosne kopije baze podataka u toku...");

        Task<BackupRezultat> zadatak = new Task<>() {
            @Override
            protected BackupRezultat call() throws Exception {
                return backupService.kreirajBackup(odrediste);
            }
        };

        zadatak.setOnSucceeded(e -> {
            BackupRezultat r = zadatak.getValue();
            String poruka = "Sigurnosna kopija je uspješno kreirana: "
                    + r.datoteka().toAbsolutePath()
                    + " (" + r.formatiranaVelicina() + ", " + r.mehanizam() + ").";
            postaviZauzeto(false, null);
            prikaziStatus("backup-status-uspjeh", poruka);
            osvjeziEvidenciju();
            prikaziAlert(Alert.AlertType.INFORMATION, "Backup uspješan",
                    "Sigurnosna kopija baze je sačuvana.", poruka);
        });

        zadatak.setOnFailed(e -> {
            Throwable uzrok = zadatak.getException();
            String poruka = "Greška prilikom izrade sigurnosne kopije: " + porukaGreske(uzrok);
            postaviZauzeto(false, null);
            prikaziStatus("backup-status-greska", poruka);
            osvjeziEvidenciju();
            prikaziAlert(Alert.AlertType.ERROR, "Backup nije uspio",
                    "Nije moguće kreirati sigurnosnu kopiju baze.", poruka);
        });

        pokreniNit(zadatak, "invotime-db-backup");
    }

    private void pokreniRestoreZadatak(Path sqlFajl) {
        postaviZauzeto(true, "Oporavak baze podataka iz datoteke " + sqlFajl.getFileName() + " u toku...");

        Task<BackupRezultat> zadatak = new Task<>() {
            @Override
            protected BackupRezultat call() throws Exception {
                return backupService.izvrsiRestore(sqlFajl);
            }
        };

        zadatak.setOnSucceeded(e -> {
            BackupRezultat r = zadatak.getValue();
            String poruka = "Oporavak baze podataka je uspješno izvršen iz datoteke: "
                    + r.datoteka().getFileName()
                    + " (" + r.formatiranaVelicina() + ", " + r.mehanizam() + ").";
            postaviZauzeto(false, null);
            prikaziStatus("backup-status-uspjeh", poruka);
            osvjeziEvidenciju();
            prikaziAlert(Alert.AlertType.INFORMATION, "Restore uspješan",
                    "Baza podataka je uspješno oporavljena.", poruka);
        });

        zadatak.setOnFailed(e -> {
            Throwable uzrok = zadatak.getException();
            String poruka = "Greška prilikom oporavka baze podataka: " + porukaGreske(uzrok);
            postaviZauzeto(false, null);
            prikaziStatus("backup-status-greska", poruka);
            osvjeziEvidenciju();
            prikaziAlert(Alert.AlertType.ERROR, "Restore nije uspio",
                    "Oporavak baze podataka nije izvršen.", poruka);
        });

        pokreniNit(zadatak, "invotime-db-restore");
    }

    /** Obavezni dijalog potvrde za administratora prije vracanja baze (INV-23). */
    private boolean potvrdiRestore(Path sqlFajl) {
        String velicinaTekst;
        try {
            long b = Files.size(sqlFajl);
            velicinaTekst = b < 1024 ? b + " B" : String.format(Locale.ROOT, "%.1f KB", b / 1024.0);
        } catch (IOException e) {
            velicinaTekst = "nepoznato";
        }

        ButtonType btnPotvrdi = new ButtonType("Potvrdi oporavak (Restore)", ButtonBar.ButtonData.OK_DONE);
        ButtonType btnOdustani = new ButtonType("Odustani", ButtonBar.ButtonData.CANCEL_CLOSE);

        Alert dijalog = new Alert(Alert.AlertType.CONFIRMATION);
        dijalog.initOwner(prozor());
        dijalog.setTitle("Potvrda oporavka baze podataka");
        dijalog.setHeaderText("Jeste li sigurni da želite vratiti bazu podataka iz ove kopije?");
        dijalog.setContentText(
                "Datoteka: " + sqlFajl.getFileName() + "\n"
                        + "Putanja: " + sqlFajl.toAbsolutePath() + "\n"
                        + "Veličina: " + velicinaTekst + "\n\n"
                        + "UPOZORENJE: Ova operacija će prepisati trenutne podatke u MySQL bazi. "
                        + "Preporučuje se da prvo napravite svježu sigurnosnu kopiju."
        );
        dijalog.getButtonTypes().setAll(btnOdustani, btnPotvrdi);

        Optional<ButtonType> izbor = dijalog.showAndWait();
        return izbor.isPresent() && izbor.get() == btnPotvrdi;
    }

    private void podesiTabelu() {
        colDatum.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDatumOperacije() == null ? "" : DATUM_FORMAT.format(c.getValue().getDatumOperacije())));
        colTip.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipOperacije()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        colDatoteka.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNazivDatoteke()));
        colKorisnik.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getKorisnickoIme()));
        colDetalji.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDetalji() == null ? "" : c.getValue().getDetalji()));

        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("backup-celija-uspjesno", "backup-celija-neuspjesno");
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                setText(BackupEvidencija.STATUS_USPJESNO.equals(item) ? "Uspješno" : "Neuspješno");
                getStyleClass().add(BackupEvidencija.STATUS_USPJESNO.equals(item)
                        ? "backup-celija-uspjesno"
                        : "backup-celija-neuspjesno");
            }
        });
    }

    private void osvjeziEvidenciju() {
        try {
            tabelaEvidencije.setItems(FXCollections.observableArrayList(backupService.dohvatiEvidenciju()));
        } catch (SQLException | AccessDeniedException ignored) {
            // Tabela ostaje prazna ako baza nije dostupna ili korisnik nema dozvolu
        }
    }

    private void postaviZauzeto(boolean zauzeto, String poruka) {
        btnKreirajBackup.setDisable(zauzeto);
        btnPokreniRestore.setDisable(zauzeto);
        btnOsvjezi.setDisable(zauzeto);
        indikatorNapretka.setVisible(zauzeto);
        indikatorNapretka.setManaged(zauzeto);
        if (zauzeto && poruka != null) {
            prikaziStatus("backup-status-info", poruka);
        }
    }

    private void prikaziStatus(String stilKlasa, String poruka) {
        panelStatus.getStyleClass().removeAll("backup-status-info", "backup-status-uspjeh", "backup-status-greska");
        panelStatus.getStyleClass().add(stilKlasa);
        lblStatusPoruka.setText(poruka);
        panelStatus.setVisible(true);
        panelStatus.setManaged(true);
    }

    private void prikaziAlert(Alert.AlertType tip, String naslov, String zaglavlje, String sadrzaj) {
        Alert alert = new Alert(tip);
        alert.initOwner(prozor());
        alert.setTitle(naslov);
        alert.setHeaderText(zaglavlje);
        alert.setContentText(sadrzaj);
        alert.showAndWait();
    }

    private static FileChooser kreirajSqlFileChooser(String naslov) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(naslov);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL datoteke (*.sql)", "*.sql"));
        return chooser;
    }

    private Window prozor() {
        return btnKreirajBackup.getScene() == null ? null : btnKreirajBackup.getScene().getWindow();
    }

    private static void pokreniNit(Task<?> zadatak, String naziv) {
        Thread nit = new Thread(zadatak, naziv);
        nit.setDaemon(true);
        nit.start();
    }

    private static String porukaGreske(Throwable t) {
        if (t == null) return "Nepoznata greška.";
        return t.getMessage() != null && !t.getMessage().isBlank() ? t.getMessage() : t.getClass().getSimpleName();
    }
}