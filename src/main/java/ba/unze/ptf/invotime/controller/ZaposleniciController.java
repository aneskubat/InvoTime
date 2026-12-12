package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.OdjelDAO;
import ba.unze.ptf.invotime.dao.ZaposlenikDAO;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.ValidationUtil;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Ekran "Zaposlenici i odjeli" (INV-11): tabela radnika i forma za unos/izmjenu/deaktivaciju. */
public class ZaposleniciController {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int MYSQL_DUPLI_KLJUC = 1062;

    @FXML private TableView<Zaposlenik> tabela;
    @FXML private TableColumn<Zaposlenik, String> colIme, colPrezime, colPozicija, colSatnica, colOdjel,
            colDatumZaposlenja, colNfcUid, colStatus;
    @FXML private TextField ime, prezime, pozicija, satnica, email, telefon;
    @FXML private ComboBox<Odjel> odjel;
    @FXML private DatePicker datumZaposlenja;
    @FXML private Button btnAktivnost;
    @FXML private Label poruka;

    private final ZaposlenikDAO dao = new ZaposlenikDAO();
    private final OdjelDAO odjelDao = new OdjelDAO();
    private final ObservableList<Zaposlenik> stavke = FXCollections.observableArrayList();
    private Zaposlenik odabrani;

    @FXML
    private void initialize() {
        new AuthorizationService().zahtijevajPermisiju(Permisija.UPRAVLJANJE_ZAPOSLENICIMA);

        colIme.setCellValueFactory(new PropertyValueFactory<>("ime"));
        colPrezime.setCellValueFactory(new PropertyValueFactory<>("prezime"));
        colPozicija.setCellValueFactory(new PropertyValueFactory<>("pozicija"));
        colOdjel.setCellValueFactory(new PropertyValueFactory<>("odjelNaziv"));
        colNfcUid.setCellValueFactory(new PropertyValueFactory<>("nfcUid"));
        colSatnica.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSatnica() == null ? "" : c.getValue().getSatnica().toPlainString() + " KM"));
        colDatumZaposlenja.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getDatumZaposlenja() == null ? "" : DATUM.format(c.getValue().getDatumZaposlenja())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isAktivan() ? "Aktivan" : "Neaktivan"));
        tabela.setItems(stavke);

        btnAktivnost.setDisable(true);
        tabela.getSelectionModel().selectedItemProperty().addListener((o, stari, z) -> {
            popuni(z);
            btnAktivnost.setDisable(z == null);
            btnAktivnost.setText(z == null || z.isAktivan() ? "Deaktiviraj" : "Aktiviraj");
        });

        try {
            odjel.setItems(FXCollections.observableArrayList(odjelDao.dohvatiAktivne()));
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
        ocisti();
        osvjezi();
    }

    @FXML
    private void osvjezi() {
        try {
            stavke.setAll(dao.dohvatiSve());
            poruka.setText("Ucitano zaposlenika: " + stavke.size());
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void sacuvaj() {
        try {
            Zaposlenik z = izForme();
            if (odabrani == null) {
                dao.dodaj(z);
            } else {
                z.setZaposlenikId(odabrani.getZaposlenikId());
                if (!dao.azuriraj(z)) throw new SQLException("Zaposlenik nije pronadjen.");
            }
            stavke.setAll(dao.dohvatiSve());
            ocisti();
            poruka.setText(z.getZaposlenikId() == 0 ? "Zaposlenik dodan." : "Podaci zaposlenika su sacuvani.");
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void promijeniAktivnost() {
        Zaposlenik z = tabela.getSelectionModel().getSelectedItem();
        if (z == null) {
            poruka.setText("Prvo odaberi zaposlenika.");
            return;
        }
        boolean deaktivacija = z.isAktivan();
        String pitanje = deaktivacija
                ? "Deaktivirati zaposlenika " + z.getImePrezime() + "? Njegove NFC kartice ce biti ugasene."
                : "Ponovo aktivirati zaposlenika " + z.getImePrezime() + "?";
        Alert potvrda = new Alert(Alert.AlertType.CONFIRMATION, pitanje, ButtonType.YES, ButtonType.NO);
        if (potvrda.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

        try {
            boolean uspjeh = deaktivacija ? dao.deaktiviraj(z.getZaposlenikId()) : dao.aktiviraj(z.getZaposlenikId());
            stavke.setAll(dao.dohvatiSve());
            ocisti();
            if (!uspjeh) poruka.setText("Zaposlenik nije pronadjen.");
            else poruka.setText(deaktivacija
                    ? "Zaposlenik je deaktiviran, a njegove NFC kartice ugasene."
                    : "Zaposlenik je ponovo aktivan. Karticu mu dodijeli na ekranu NFC kartice.");
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void ocisti() {
        tabela.getSelectionModel().clearSelection();
        ocistiPolja();
    }

    private void ocistiPolja() {
        odabrani = null;
        for (TextField f : new TextField[] {ime, prezime, pozicija, satnica, email, telefon}) f.clear();
        odjel.getSelectionModel().clearSelection();
        datumZaposlenja.setValue(LocalDate.now());
    }

    /**
     * Puni formu odabranim zaposlenikom. Kad se odabir izgubi (npr. nakon Osvjezi), forma se prazni,
     * inace bi Sacuvaj dodao novog zaposlenika sa podacima koji izgledaju kao izmjena postojeceg.
     */
    private void popuni(Zaposlenik z) {
        if (z == null) {
            ocistiPolja();
            return;
        }
        odabrani = z;
        ime.setText(z.getIme());
        prezime.setText(z.getPrezime());
        pozicija.setText(z.getPozicija());
        satnica.setText(z.getSatnica() == null ? "" : z.getSatnica().toPlainString());
        email.setText(z.getEmail());
        telefon.setText(z.getTelefon());
        datumZaposlenja.setValue(z.getDatumZaposlenja());
        odjel.getSelectionModel().clearSelection();
        for (Odjel o : odjel.getItems()) {
            if (o.getOdjelId() == z.getOdjelId()) odjel.getSelectionModel().select(o);
        }
    }

    private Zaposlenik izForme() {
        BigDecimal iznos = ValidationUtil.parsirajIznos(satnica.getText());
        if (iznos == null) throw new IllegalArgumentException("Satnica mora biti broj veci ili jednak 0.");
        Zaposlenik z = new Zaposlenik();
        z.setIme(ime.getText());
        z.setPrezime(prezime.getText());
        z.setPozicija(pozicija.getText());
        z.setSatnica(iznos);
        z.setEmail(email.getText());
        z.setTelefon(telefon.getText());
        z.setDatumZaposlenja(datumZaposlenja.getValue());
        Odjel o = odjel.getValue();
        z.setOdjelId(o == null ? 0 : o.getOdjelId());
        ZaposlenikDAO.validiraj(z);
        return z;
    }

    private void greska(Exception e) {
        if (e instanceof SQLException sql && sql.getErrorCode() == MYSQL_DUPLI_KLJUC) {
            poruka.setText("E-mail vec koristi drugi zaposlenik.");
        } else if (e instanceof IllegalArgumentException) {
            poruka.setText(e.getMessage());
        } else {
            poruka.setText("Greska: " + e.getMessage());
        }
    }
}
