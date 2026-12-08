package ba.unze.ptf.invotime.controller;
import javafx.scene.layout.BorderPane;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.security.UiAccessControl;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.layout.BorderPane;

import java.io.IOException;

public class MainViewController {

    private static final String LOGIN_VIEW_PATH = "/view/login.fxml";

    @FXML private Label lblKorisnikInfo;
    @FXML private Label lblStatusModula;

    @FXML private Button btnMojeSmjene;
    @FXML private Button btnPostavke;

    @FXML private VBox sekcijaFakturisanje;
    @FXML private Button btnKlijenti;
    @FXML private Button btnArtikli;
    @FXML private Button btnFakture;
    @FXML private Button btnIzvjestaji;

    @FXML private VBox sekcijaAdministracija;
    @FXML private Button btnZaposlenici;
    @FXML private Button btnKorisnici;
    @FXML private Button btnNfcKartice;
    @FXML private Button btnSveSmjene;
    @FXML private Button btnBackupRestore;
    @FXML private Button btnAuditLog;

    @FXML private Button btnOdjava;

    @FXML
    private void initialize() {
        Korisnik korisnik = SessionManager.getInstance().getPrijavljeniKorisnik();
        if (korisnik == null) {
            lblKorisnikInfo.setText("Niste prijavljeni.");
        } else {
            lblKorisnikInfo.setText(
                    "Prijavljeni korisnik: " + korisnik.getPunoIme()
                            + " | Uloga: " + korisnik.getUlogaNaziv()
                            + " | Odjel: " + korisnik.getOdjelNaziv()
            );
        }

        primijeniRbacPravila();
    }

    private void primijeniRbacPravila() {
        // Osnovni moduli (RADNIK+)
        UiAccessControl.primijeniVidljivost(btnMojeSmjene, Permisija.PREGLED_VLASTITIH_SMJENA);
        UiAccessControl.primijeniVidljivost(btnPostavke, Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA);

        // Računovodstvo (RACUNOVODJA+)
        UiAccessControl.primijeniVidljivostZaBiloKoju(
                sekcijaFakturisanje,
                Permisija.UPRAVLJANJE_KLIJENTIMA,
                Permisija.UPRAVLJANJE_ARTIKLIMA,
                Permisija.UPRAVLJANJE_FAKTURAMA,
                Permisija.PREGLED_IZVJESTAJA
        );
        UiAccessControl.primijeniVidljivost(btnKlijenti, Permisija.UPRAVLJANJE_KLIJENTIMA);
        UiAccessControl.primijeniVidljivost(btnArtikli, Permisija.UPRAVLJANJE_ARTIKLIMA);
        UiAccessControl.primijeniVidljivost(btnFakture, Permisija.UPRAVLJANJE_FAKTURAMA);
        UiAccessControl.primijeniVidljivost(btnIzvjestaji, Permisija.PREGLED_IZVJESTAJA);

        // Administracija (ADMIN)
        UiAccessControl.primijeniVidljivostZaBiloKoju(
                sekcijaAdministracija,
                Permisija.UPRAVLJANJE_ZAPOSLENICIMA,
                Permisija.UPRAVLJANJE_KORISNICIMA,
                Permisija.UPRAVLJANJE_NFC_KARTICAMA,
                Permisija.PREGLED_SVIH_SMJENA,
                Permisija.BACKUP_RESTORE,
                Permisija.PREGLED_AUDIT_LOGA
        );
        UiAccessControl.primijeniVidljivost(btnZaposlenici, Permisija.UPRAVLJANJE_ZAPOSLENICIMA);
        UiAccessControl.primijeniVidljivost(btnKorisnici, Permisija.UPRAVLJANJE_KORISNICIMA);
        UiAccessControl.primijeniVidljivost(btnNfcKartice, Permisija.UPRAVLJANJE_NFC_KARTICAMA);
        UiAccessControl.primijeniVidljivost(btnSveSmjene, Permisija.PREGLED_SVIH_SMJENA);
        UiAccessControl.primijeniVidljivost(btnBackupRestore, Permisija.BACKUP_RESTORE);
        UiAccessControl.primijeniVidljivost(btnAuditLog, Permisija.PREGLED_AUDIT_LOGA);
    }

    @FXML private void handleMojeSmjene() {
        otvoriModulUzProvjeru(Permisija.PREGLED_VLASTITIH_SMJENA, "Moje smjene i radni sati");
    }

    @FXML private void handlePostavke() {
        otvoriModulUzProvjeru(Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA, "Korisničke postavke");
    }


    @FXML
    private void handleKlijenti() {

        UiAccessControl.izvrsiUzProvjeru(
                Permisija.UPRAVLJANJE_KLIJENTIMA,
                () -> {
                    try {
                        FXMLLoader loader = new FXMLLoader(
                                getClass().getResource("/view/klijenti.fxml")
                        );

                        Parent klijentiView = loader.load();

                        BorderPane root = (BorderPane)
                                btnKlijenti.getScene().getRoot();

                        root.setCenter(klijentiView);

                    } catch (Exception e) {
                        e.printStackTrace();

                        lblStatusModula.setText(
                                "Greška pri otvaranju klijenata: "
                                        + e.getMessage()
                        );
                    }
                }
        );
    }



    @FXML
    private void handleArtikli() {
        UiAccessControl.izvrsiUzProvjeru(
                Permisija.UPRAVLJANJE_ARTIKLIMA,
                () -> {
                    try {
                        FXMLLoader loader = new FXMLLoader(
                                getClass().getResource("/view/artikli.fxml")
                        );

                        Parent artikliView = loader.load();

                        BorderPane root = (BorderPane)
                                btnArtikli.getScene().getRoot();

                        root.setCenter(artikliView);

                    } catch (Exception e) {
                        e.printStackTrace();
                        lblStatusModula.setText(
                                "Greška pri otvaranju artikala: "
                                        + e.getMessage()
                        );
                    }
                }
        );
    }


    @FXML private void handleFakture() {
        otvoriModulUzProvjeru(Permisija.UPRAVLJANJE_FAKTURAMA, "Fakturisanje i uplate");
    }

    @FXML private void handleIzvjestaji() {
        otvoriModulUzProvjeru(Permisija.PREGLED_IZVJESTAJA, "Izvještaji i statistike");
    }

    @FXML private void handleZaposlenici() {
        otvoriModulUzProvjeru(Permisija.UPRAVLJANJE_ZAPOSLENICIMA, "Zaposlenici i odjeli");
    }

    @FXML private void handleKorisnici() {
        otvoriModulUzProvjeru(Permisija.UPRAVLJANJE_KORISNICIMA, "Korisnički nalozi i uloge");
    }

    @FXML private void handleNfcKartice() {
        otvoriModulUzProvjeru(Permisija.UPRAVLJANJE_NFC_KARTICAMA, "NFC kartice");
    }

    @FXML private void handleSveSmjene() {
        otvoriModulUzProvjeru(Permisija.PREGLED_SVIH_SMJENA, "Pregled svih smjena i korekcije");
    }

    @FXML private void handleBackupRestore() {
        otvoriModulUzProvjeru(Permisija.BACKUP_RESTORE, "Backup i restore baze podataka (INV-23)");
    }

    @FXML private void handleAuditLog() {
        otvoriModulUzProvjeru(Permisija.PREGLED_AUDIT_LOGA, "Audit log");
    }

    @FXML private void otvoriModulUzProvjeru(
            Permisija permisija, String nazivModula) {

        UiAccessControl.izvrsiUzProvjeru(
                permisija,
                () -> prikaziPocetniEkran(
                        "Modul: " + nazivModula
                                + "\nUskoro dostupno."
                )
        );
    }
    @FXML private void prikaziPocetniEkran(String poruka) {
        BorderPane root =
                (BorderPane) btnKlijenti.getScene().getRoot();

        VBox pocetniEkran = new VBox(12);
        pocetniEkran.setAlignment(
                javafx.geometry.Pos.CENTER
        );

        Label naslov = new Label("InvoTime");
        naslov.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        Label opis = new Label(poruka);

        pocetniEkran.getChildren().addAll(naslov, opis);
        root.setCenter(pocetniEkran);
    }
    @FXML
    private void handleOdjava() {
        SessionManager.getInstance().odjavi();
        try {
            Parent root = FXMLLoader.load(getClass().getResource(LOGIN_VIEW_PATH));
            Stage stage = (Stage) btnOdjava.getScene().getWindow();
            stage.setTitle("InvoTime — Prijava | M. S. COMPANY");
            stage.setScene(new Scene(root, 860, 540));
            stage.centerOnScreen();
        } catch (IOException e) {
            lblStatusModula.setText("Greška pri povratku na ekran za prijavu.");
        }
    }
}