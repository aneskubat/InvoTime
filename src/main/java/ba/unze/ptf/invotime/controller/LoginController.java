package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.KorisnikDAO;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Optional;

public class LoginController {

    private static final String MAIN_VIEW_PATH = MainLayoutController.FXML_PUTANJA;
    private static final String NFC_TERMINAL_VIEW_PATH = "/view/nfc-terminal.fxml";

    @FXML
    private TextField txtKorisnickoIme;

    @FXML
    private PasswordField txtLozinka;

    @FXML
    private Label lblGreska;

    @FXML
    private Button btnPrijava;

    @FXML
    private Button btnNfcTerminal;

    private final KorisnikDAO korisnikDAO = new KorisnikDAO();

    @FXML
    private void initialize() {
        sakrijGresku();
    }

    @FXML
    private void handlePrijava() {
        sakrijGresku();

        String korisnickoIme = txtKorisnickoIme.getText() != null ? txtKorisnickoIme.getText().trim() : "";
        String lozinka = txtLozinka.getText() != null ? txtLozinka.getText() : "";

        if (korisnickoIme.isEmpty() || lozinka.isEmpty()) {
            prikaziGresku("Molimo unesite korisničko ime i lozinku.");
            return;
        }

        try {
            Optional<Korisnik> rezultat = korisnikDAO.autentificiraj(korisnickoIme, lozinka);

            if (rezultat.isEmpty()) {
                prikaziGresku("Neispravno korisničko ime, lozinka ili neaktivan korisnički nalog.");
                txtLozinka.clear();
                txtLozinka.requestFocus();
                return;
            }

            Korisnik prijavljeni = rezultat.get();
            SessionManager.getInstance().prijavi(prijavljeni);

            otvoriGlavniProzor(prijavljeni);
        } catch (SQLException e) {
            prikaziGresku("Greška pri povezivanju sa bazom podataka. Provjerite MySQL server.");
            System.err.println("SQL greška pri prijavi: " + e.getMessage());
        }
    }

    @FXML
    private void handleOtvoriNfcTerminal() {
        sakrijGresku();
        URL nfcResource = getClass().getResource(NFC_TERMINAL_VIEW_PATH);

        if (nfcResource != null) {
            try {
                Parent root = FXMLLoader.load(nfcResource);
                Stage stage = (Stage) btnNfcTerminal.getScene().getWindow();
                stage.setTitle("InvoTime — NFC Terminal (M. S. COMPANY)");
                stage.setScene(new Scene(root, 900, 600));
                stage.centerOnScreen();
            } catch (IOException e) {
                prikaziGresku("Greška pri učitavanju NFC Terminal ekrana.");
            }
            return;
        }

        // Privremeni prikaz dok se ne implementira /view/nfc-terminal.fxml u zadatku INV-17
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("NFC Terminal mod");
        alert.setHeaderText("Direktan pristup NFC Terminalu");
        alert.setContentText("NFC Terminal mod za prijavu i odjavu radnika karticom bit će povezan u sklopu zadatka INV-17.");
        alert.showAndWait();
    }

    private void otvoriGlavniProzor(Korisnik korisnik) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(MAIN_VIEW_PATH));
            Parent root = loader.load();

            Stage stage = (Stage) btnPrijava.getScene().getWindow();
            stage.setTitle("InvoTime — " + korisnik.getPunoIme() + " (" + korisnik.getUlogaNaziv() + ")");
            stage.setScene(new Scene(root, 1200, 750));
            stage.centerOnScreen();
            loader.<MainLayoutController>getController().prikaziObavijestiNakonPrijave();
        } catch (IOException e) {
            prikaziGresku("Prijava uspješna, ali nije moguće učitati glavni prozor aplikacije.");
            System.err.println("Greška pri učitavanju " + MAIN_VIEW_PATH + ": " + e.getMessage());
        }
    }

    private void prikaziGresku(String poruka) {
        lblGreska.setText(poruka);
        lblGreska.setVisible(true);
        lblGreska.setManaged(true);
    }

    private void sakrijGresku() {
        lblGreska.setText("");
        lblGreska.setVisible(false);
        lblGreska.setManaged(false);
    }
}