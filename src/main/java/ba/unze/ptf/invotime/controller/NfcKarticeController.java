package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.NfcKarticaDAO;
import ba.unze.ptf.invotime.dao.NfcKarticaDAO.Dodjela;
import ba.unze.ptf.invotime.dao.ZaposlenikDAO;
import ba.unze.ptf.invotime.model.NfcKartica;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Ekran "NFC kartice" (INV-11): dodjela jedinstvenog UID-a radniku i deaktivacija kartice. */
public class NfcKarticeController {
    private static final DateTimeFormatter DATUM_VRIJEME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @FXML private TableView<NfcKartica> tabela;
    @FXML private TableColumn<NfcKartica, String> colUid, colZaposlenik, colDatumDodjele, colStatus, colDatumDeaktivacije;
    @FXML private ComboBox<Zaposlenik> zaposlenik;
    @FXML private TextField uid;
    @FXML private Button btnDeaktiviraj;
    @FXML private Label poruka;

    private final NfcKarticaDAO dao = new NfcKarticaDAO();
    private final ZaposlenikDAO zaposlenikDao = new ZaposlenikDAO();
    private final ObservableList<NfcKartica> stavke = FXCollections.observableArrayList();

    @FXML
    private void initialize() {
        new AuthorizationService().zahtijevajPermisiju(Permisija.UPRAVLJANJE_NFC_KARTICAMA);

        colUid.setCellValueFactory(new PropertyValueFactory<>("uid"));
        colZaposlenik.setCellValueFactory(new PropertyValueFactory<>("zaposlenikImePrezime"));
        colDatumDodjele.setCellValueFactory(c -> new SimpleStringProperty(formatiraj(c.getValue().getDatumDodjele())));
        colDatumDeaktivacije.setCellValueFactory(c -> new SimpleStringProperty(formatiraj(c.getValue().getDatumDeaktivacije())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isAktivna() ? "Aktivna" : "Neaktivna"));
        tabela.setItems(stavke);

        btnDeaktiviraj.setDisable(true);
        tabela.getSelectionModel().selectedItemProperty().addListener(
                (o, stara, k) -> btnDeaktiviraj.setDisable(k == null || !k.isAktivna()));

        osvjezi();
    }

    @FXML
    private void osvjezi() {
        try {
            zaposlenik.setItems(FXCollections.observableArrayList(zaposlenikDao.dohvatiAktivne()));
            stavke.setAll(dao.dohvatiSve());
            poruka.setText("Ucitano kartica: " + stavke.size());
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void dodijeli() {
        Zaposlenik z = zaposlenik.getValue();
        if (z == null) {
            poruka.setText("Prvo odaberi zaposlenika.");
            return;
        }
        try {
            String noviUid = NfcKarticaDAO.normalizujUid(uid.getText());
            Dodjela dodjela = dao.dodijeli(z.getZaposlenikId(), noviUid);
            String tekst = dodjela == Dodjela.NOVA
                    ? "Kartica " + noviUid + " dodijeljena radniku " + z.getImePrezime() + "."
                    : "Stara kartica " + noviUid + " radnika " + z.getImePrezime() + " je ponovo aktivirana.";
            if (z.getNfcUid() != null && !z.getNfcUid().equals(noviUid)) {
                tekst += " Prethodna kartica " + z.getNfcUid() + " je deaktivirana.";
            }
            uid.clear();
            zaposlenik.getSelectionModel().clearSelection();
            osvjezi();
            poruka.setText(tekst);
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void deaktiviraj() {
        NfcKartica k = tabela.getSelectionModel().getSelectedItem();
        if (k == null || !k.isAktivna()) {
            poruka.setText("Odaberi aktivnu karticu.");
            return;
        }
        Alert potvrda = new Alert(Alert.AlertType.CONFIRMATION,
                "Deaktivirati karticu " + k.getUid() + " radnika " + k.getZaposlenikImePrezime() + "?",
                ButtonType.YES, ButtonType.NO);
        if (potvrda.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            boolean uspjeh = dao.deaktiviraj(k.getKarticaId());
            osvjezi();
            poruka.setText(uspjeh ? "Kartica " + k.getUid() + " je deaktivirana." : "Kartica je vec bila neaktivna.");
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    private static String formatiraj(LocalDateTime vrijeme) {
        return vrijeme == null ? "" : DATUM_VRIJEME.format(vrijeme);
    }

    private void greska(Exception e) {
        poruka.setText(e instanceof IllegalArgumentException ? e.getMessage() : "Greska: " + e.getMessage());
    }
}
