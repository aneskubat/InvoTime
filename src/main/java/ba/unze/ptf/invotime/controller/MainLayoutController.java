package ba.unze.ptf.invotime.controller;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;

/**
 * Kontroler glavnog prozora: bocni meni lijevo, a odabrani ekran se ucitava u centar.
 */
public class MainLayoutController {

    /** Glavni prozor aplikacije (prirucnik, INV-10). */
    public static final String FXML_PUTANJA = "/view/main_layout.fxml";

    private static final String AKTIVNO_DUGME = "aktivan";

    @FXML
    private VBox meni;

    @FXML
    private Label naslovEkrana;

    @FXML
    private StackPane sadrzaj;

    @FXML
    private void initialize() {
        prikazi(Ekran.pocetni());
    }

    @FXML
    private void onMeniKlik(ActionEvent event) {
        Button dugme = (Button) event.getSource();
        prikazi(Ekran.valueOf((String) dugme.getUserData()));
    }

    /** Ucitava odabrani ekran u centralni dio i oznacava njegovo dugme u meniju. */
    public void prikazi(Ekran ekran) {
        naslovEkrana.setText(ekran.getNaslov());
        sadrzaj.getChildren().setAll(ucitaj(ekran));
        oznaciAktivnoDugme(ekran);
    }

    private Node ucitaj(Ekran ekran) {
        if (!ekran.imaFxml()) {
            return poruka(ekran.porukaUIzradi());
        }
        try {
            return FXMLLoader.load(Ekran.class.getResource(ekran.getFxmlPutanja()));
        } catch (IOException e) {
            return poruka("Greska pri ucitavanju ekrana \"" + ekran.getNaslov() + "\": " + e.getMessage());
        }
    }

    private Label poruka(String tekst) {
        Label label = new Label(tekst);
        label.getStyleClass().add("poruka-u-izradi");
        return label;
    }

    private void oznaciAktivnoDugme(Ekran ekran) {
        for (Node node : meni.getChildren()) {
            if (node instanceof Button dugme && dugme.getUserData() != null) {
                dugme.getStyleClass().remove(AKTIVNO_DUGME);
                if (ekran.name().equals(dugme.getUserData())) {
                    dugme.getStyleClass().add(AKTIVNO_DUGME);
                }
            }
        }
    }
}
