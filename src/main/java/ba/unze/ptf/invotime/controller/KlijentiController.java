package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.KlijentDAO;
import ba.unze.ptf.invotime.model.Klijent;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.TabelaFilter;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class KlijentiController {
    @FXML private TableView<Klijent> tabela;
    @FXML private TableColumn<Klijent, Integer> colId;
    @FXML private TableColumn<Klijent, String> colNaziv, colGrad, colDrzava, colJib, colPdv, colEmail;
    @FXML private TableColumn<Klijent, String> colStatus;
    @FXML private TextField pretraga, naziv, adresa, grad, drzava, jib, pdv, email, telefon;
    @FXML private ComboBox<String> filterStatus;
    @FXML private Label poruka;
    @FXML private Button btnAktivnost;
    private final KlijentDAO dao = new KlijentDAO();
    private final ObservableList<Klijent> stavke = FXCollections.observableArrayList();
    private FilteredList<Klijent> filtrirane;
    private Klijent odabrani;


    @FXML
    private void initialize() {
        new AuthorizationService().zahtijevajPermisiju(
                Permisija.UPRAVLJANJE_KLIJENTIMA
        );

        colId.setCellValueFactory(new PropertyValueFactory<>("klijentId"));
        colNaziv.setCellValueFactory(new PropertyValueFactory<>("naziv"));
        colGrad.setCellValueFactory(new PropertyValueFactory<>("grad"));
        colDrzava.setCellValueFactory(new PropertyValueFactory<>("drzava"));
        colJib.setCellValueFactory(new PropertyValueFactory<>("jib"));
        colPdv.setCellValueFactory(new PropertyValueFactory<>("pdvBroj"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));

        colStatus.setCellValueFactory(c ->
                new javafx.beans.property.SimpleStringProperty(
                        c.getValue().isAktivan() ? "Aktivan" : "Neaktivan"
                )
        );

        filterStatus.getItems().setAll(TabelaFilter.SVI_STATUSI, TabelaFilter.AKTIVAN, TabelaFilter.NEAKTIVAN);
        filterStatus.setValue(TabelaFilter.SVI_STATUSI);

        filtrirane = TabelaFilter.povezi(tabela, stavke);
        pretraga.textProperty().addListener((o, old, value) -> filtriraj());
        filterStatus.valueProperty().addListener((o, old, value) -> filtriraj());

        // Dugme je onemogućeno dok klijent nije odabran
        btnAktivnost.setDisable(true);

        TabelaFilter.naOdabir(tabela, value -> {

                    // Postojeća funkcionalnost popunjavanja forme
                    popuni(value);

                    if (value != null) {
                        btnAktivnost.setText(
                                value.isAktivan()
                                        ? "Deaktiviraj"
                                        : "Aktiviraj"
                        );

                        btnAktivnost.setDisable(false);
                    } else {
                        btnAktivnost.setText("Deaktiviraj");
                        btnAktivnost.setDisable(true);
                    }
                });

        ocisti();
        osvjezi();
    }


    private void filtriraj() {
        String upit = pretraga.getText();
        String status = filterStatus.getValue();
        TabelaFilter.primijeni(tabela, filtrirane, k -> odgovara(k, upit, status));
    }

    static boolean odgovara(Klijent k, String upit, String status) {
        return TabelaFilter.izbor(status, TabelaFilter.aktivnost(k.isAktivan()))
                && TabelaFilter.tekst(upit, k.getNaziv(), k.getGrad(), k.getJib(), k.getPdvBroj(), k.getEmail());
    }

    @FXML private void ponistiFiltere() {
        pretraga.clear();
        filterStatus.setValue(TabelaFilter.SVI_STATUSI);
    }

    @FXML private void osvjezi() {
        try {
            stavke.setAll(dao.dohvatiSve());
            poruka.setText("Ucitano klijenata: " + stavke.size());
        } catch (SQLException | RuntimeException e) { greska(e); }
    }

    @FXML private void sacuvaj() {
        try {
            Klijent k = izForme();
            if (odabrani == null) {
                dao.dodaj(k);
                poruka.setText("Klijent dodat.");
            } else {
                k.setKlijentId(odabrani.getKlijentId());
                k.setAktivan(odabrani.isAktivan());
                if (!dao.azuriraj(k)) throw new SQLException("Klijent nije pronadjen.");
                poruka.setText("Klijent azuriran.");
            }
            stavke.setAll(dao.dohvatiSve());
            ocisti();
            poruka.setText("Podaci su sacuvani.");
        } catch (IllegalArgumentException e) { poruka.setText(e.getMessage()); }
          catch (SQLException e) { greska(e); }
    }




    @FXML
    private void promijeniAktivnost() {

        Klijent k = tabela.getSelectionModel().getSelectedItem();

        if (k == null) {
            poruka.setText("Prvo odaberi klijenta.");
            return;
        }

        try {
            new AuthorizationService().zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_KLIJENTIMA
            );

            boolean aktivan = k.isAktivan();

            String akcija = aktivan
                    ? "deaktivirati"
                    : "aktivirati";

            Alert potvrda = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Želite li " + akcija + " klijenta: "
                            + k.getNaziv() + "?",
                    ButtonType.YES,
                    ButtonType.NO
            );

            if (potvrda.showAndWait().orElse(ButtonType.NO)
                    != ButtonType.YES) {
                return;
            }

            boolean uspjeh;

            if (aktivan) {
                uspjeh = dao.deaktiviraj(k.getKlijentId());
            } else {
                uspjeh = dao.aktiviraj(k.getKlijentId());
            }

            if (uspjeh) {
                stavke.setAll(dao.dohvatiSve());
                ocisti();

                poruka.setText(
                        aktivan
                                ? "Klijent je deaktiviran."
                                : "Klijent je ponovo aktiviran."
                );
            } else {
                poruka.setText("Klijent nije pronađen.");
            }

        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }


    @FXML private void ocisti() {
        tabela.getSelectionModel().clearSelection();
        ocistiPolja();
    }

    private void ocistiPolja() {
        odabrani = null;
        for (TextField f : new TextField[] {naziv, adresa, grad, jib, pdv, email, telefon}) f.clear();
        drzava.setText("Bosna i Hercegovina");
    }

    private void popuni(Klijent k) {
        // Kad se odabir izgubi (npr. filter sakrije red), forma se prazni da Sacuvaj ne doda duplikat
        if (k == null) {
            ocistiPolja();
            return;
        }
        odabrani = k;
        naziv.setText(k.getNaziv()); adresa.setText(k.getAdresa()); grad.setText(k.getGrad());
        drzava.setText(k.getDrzava()); jib.setText(k.getJib()); pdv.setText(k.getPdvBroj());
        email.setText(k.getEmail()); telefon.setText(k.getTelefon());
    }

    private Klijent izForme() {
        Klijent k = new Klijent();
        k.setNaziv(naziv.getText()); k.setAdresa(adresa.getText()); k.setGrad(grad.getText());
        k.setDrzava(drzava.getText()); k.setJib(jib.getText()); k.setPdvBroj(pdv.getText());
        k.setEmail(email.getText()); k.setTelefon(telefon.getText());
        KlijentDAO.validiraj(k);
        return k;
    }

    private void greska(Exception e) {
        if (e instanceof SQLException sql && sql.getErrorCode() == 1062) {
            poruka.setText("JIB ili PDV broj vec postoji u bazi.");
        } else {
            poruka.setText("Greska: " + e.getMessage());
        }
    }
}
