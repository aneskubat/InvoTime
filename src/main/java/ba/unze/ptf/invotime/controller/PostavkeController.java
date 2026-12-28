package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.TemaManager;
import ba.unze.ptf.invotime.util.TemaManager.Tema;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;

/** Ekran "Postavke" (INV-24): prekidac za svijetlu i tamnu temu. */
public class PostavkeController {

    @FXML private ToggleButton prekidacTeme;
    @FXML private Label trenutnaTema;

    private final TemaManager temaManager = TemaManager.getInstance();

    @FXML
    private void initialize() {
        new AuthorizationService().zahtijevajPermisiju(Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA);
        prikazi();
    }

    @FXML
    private void onPromjenaTeme() {
        temaManager.promijeni(prekidacTeme.isSelected() ? Tema.DARK : Tema.LIGHT);
        prikazi();
    }

    private void prikazi() {
        boolean tamna = temaManager.getTema() == Tema.DARK;
        prekidacTeme.setSelected(tamna);
        prekidacTeme.setText(tamna ? "Uključi svijetlu temu" : "Uključi tamnu temu");
        trenutnaTema.setText("Trenutna tema: " + (tamna ? "tamna" : "svijetla"));
    }
}
