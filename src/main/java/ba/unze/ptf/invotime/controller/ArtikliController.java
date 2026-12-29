
package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.ArtikalDAO;
import ba.unze.ptf.invotime.model.Artikal;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.TabelaFilter;
import ba.unze.ptf.invotime.util.ValidationUtil;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.math.BigDecimal;
import java.sql.SQLException;

public class ArtikliController {

    private final ArtikalDAO dao = new ArtikalDAO();
    private final AuthorizationService auth =
            new AuthorizationService();

    private final ObservableList<Artikal> artikli =
            FXCollections.observableArrayList();

    @FXML private TableView<Artikal> tabelaArtikala;
    @FXML private TableColumn<Artikal, String> colSifra;
    @FXML private TableColumn<Artikal, String> colNaziv;
    @FXML private TableColumn<Artikal, String> colTip;
    @FXML private TableColumn<Artikal, BigDecimal> colCijena;
    @FXML private TableColumn<Artikal, BigDecimal> colPdv;
    @FXML private TableColumn<Artikal, String> colStatus;
    @FXML private Button btnAktivnost;

    @FXML private TextField txtPretraga;
    @FXML private ComboBox<String> cmbFilterTip;
    @FXML private ComboBox<String> cmbFilterStatus;
    @FXML private TextField txtSifra;
    @FXML private TextField txtNaziv;
    @FXML private TextField txtJedinica;
    @FXML private TextField txtCijena;
    @FXML private TextField txtPdv;
    @FXML private TextArea txtOpis;
    @FXML private ComboBox<String> cmbTip;
    @FXML private Label lblPoruka;

    private FilteredList<Artikal> filtrirani;


    @FXML
    private void initialize() {

        cmbTip.getItems().addAll("PROIZVOD", "USLUGA");
        cmbTip.setValue("PROIZVOD");

        colSifra.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getSifra()));

        colNaziv.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getNaziv()));

        colTip.setCellValueFactory(c ->
                new SimpleStringProperty(c.getValue().getTip()));

        TabelaFilter.kolona(colCijena, Artikal::getCijenaBezPdv, c -> c == null ? "" : c.toPlainString());
        TabelaFilter.kolona(colPdv, Artikal::getPdvStopa, p -> p == null ? "" : p.toPlainString());

        colStatus.setCellValueFactory(c ->
                new SimpleStringProperty(
                        c.getValue().isAktivan()
                                ? "Aktivan" : "Neaktivan"
                ));

        cmbFilterTip.getItems().setAll(TabelaFilter.SVI_TIPOVI, "PROIZVOD", "USLUGA");
        cmbFilterTip.setValue(TabelaFilter.SVI_TIPOVI);
        cmbFilterStatus.getItems().setAll(
                TabelaFilter.SVI_STATUSI, TabelaFilter.AKTIVAN, TabelaFilter.NEAKTIVAN);
        cmbFilterStatus.setValue(TabelaFilter.SVI_STATUSI);

        filtrirani = TabelaFilter.povezi(tabelaArtikala, artikli);

        txtPretraga.textProperty().addListener((obs, stara, nova) -> filtriraj());
        cmbFilterTip.valueProperty().addListener((obs, stara, nova) -> filtriraj());
        cmbFilterStatus.valueProperty().addListener((obs, stara, nova) -> filtriraj());

        // Dugme je isključeno dok artikal nije odabran
        btnAktivnost.setDisable(true);

        TabelaFilter.naOdabir(tabelaArtikala, novi -> {

                    if (novi != null) {
                        popuniFormu(novi);

                        btnAktivnost.setText(
                                novi.isAktivan()
                                        ? "Deaktiviraj"
                                        : "Aktiviraj"
                        );

                        btnAktivnost.setDisable(false);

                    } else {
                        btnAktivnost.setText("Deaktiviraj");
                        btnAktivnost.setDisable(true);
                    }
                });

        osvjezi();
    }


    private void filtriraj() {
        String upit = txtPretraga.getText();
        String tip = cmbFilterTip.getValue();
        String status = cmbFilterStatus.getValue();

        TabelaFilter.primijeni(tabelaArtikala, filtrirani,
                a -> odgovara(a, upit, tip, status));
    }

    static boolean odgovara(Artikal a, String upit, String tip, String status) {
        return TabelaFilter.izbor(tip, a.getTip())
                && TabelaFilter.izbor(status, TabelaFilter.aktivnost(a.isAktivan()))
                && TabelaFilter.tekst(upit,
                        a.getSifra(), a.getNaziv(), a.getTip(), a.getOpis());
    }

    @FXML
    private void ponistiFiltere() {
        txtPretraga.clear();
        cmbFilterTip.setValue(TabelaFilter.SVI_TIPOVI);
        cmbFilterStatus.setValue(TabelaFilter.SVI_STATUSI);
    }

    @FXML
    private void osvjezi() {
        try {
            auth.zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_ARTIKLIMA
            );

            artikli.setAll(dao.dohvatiSve());
            prikaziPoruku("Artikli su uspješno učitani.");

        } catch (SQLException | RuntimeException e) {
            prikaziGresku(e.getMessage());
        }
    }

    @FXML
    private void dodaj() {
        try {
            auth.zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_ARTIKLIMA
            );

            Artikal artikal = procitajFormu();
            artikal.setAktivan(true);

            int id = dao.dodaj(artikal);

            osvjezi();
            ocistiFormu();

            prikaziPoruku("Dodan artikal ID: " + id);

        } catch (SQLException | IllegalArgumentException e) {
            prikaziGresku(e.getMessage());
        } catch (RuntimeException e) {
            prikaziGresku(e.getMessage());
        }
    }

    @FXML
    private void sacuvajIzmjene() {

        Artikal odabrani = tabelaArtikala
                .getSelectionModel().getSelectedItem();

        if (odabrani == null) {
            prikaziGresku("Prvo odaberi artikal iz tabele.");
            return;
        }

        try {
            auth.zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_ARTIKLIMA
            );

            Artikal izmijenjeni = procitajFormu();
            izmijenjeni.setArtikalId(odabrani.getArtikalId());
            izmijenjeni.setAktivan(odabrani.isAktivan());

            if (dao.azuriraj(izmijenjeni)) {
                osvjezi();
                ocistiFormu();
                prikaziPoruku("Artikal je uspješno izmijenjen.");
            } else {
                prikaziGresku("Artikal nije pronađen.");
            }

        } catch (SQLException | RuntimeException e) {
            prikaziGresku(e.getMessage());
        }
    }


    @FXML
    private void promijeniAktivnost() {

        Artikal odabrani = tabelaArtikala
                .getSelectionModel()
                .getSelectedItem();

        if (odabrani == null) {
            prikaziGresku("Prvo odaberi artikal ili uslugu.");
            return;
        }

        try {
            auth.zahtijevajPermisiju(
                    Permisija.UPRAVLJANJE_ARTIKLIMA
            );

            boolean aktivan = odabrani.isAktivan();

            String akcija = aktivan
                    ? "deaktivirati"
                    : "aktivirati";

            Alert potvrda = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Želite li " + akcija + " stavku: "
                            + odabrani.getNaziv() + "?",
                    ButtonType.YES,
                    ButtonType.NO
            );

            if (potvrda.showAndWait().orElse(ButtonType.NO)
                    != ButtonType.YES) {
                return;
            }

            boolean uspjeh;

            if (aktivan) {
                uspjeh = dao.deaktiviraj(odabrani.getArtikalId());
            } else {
                uspjeh = dao.aktiviraj(odabrani.getArtikalId());
            }

            if (uspjeh) {
                osvjezi();
                ocistiFormu();

                prikaziPoruku(
                        aktivan
                                ? "Artikal/usluga je deaktiviran."
                                : "Artikal/usluga je ponovo aktiviran."
                );
            } else {
                prikaziGresku("Artikal ili usluga nije pronađena.");
            }

        } catch (SQLException | RuntimeException e) {
            prikaziGresku(e.getMessage());
        }
    }


    private Artikal procitajFormu() {

        String sifra = txtSifra.getText().trim();
        String naziv = txtNaziv.getText().trim();
        String jedinica = txtJedinica.getText().trim();

        if (sifra.isEmpty() || naziv.isEmpty()
                || jedinica.isEmpty() || cmbTip.getValue() == null) {
            throw new IllegalArgumentException(
                    "Šifra, naziv, tip i jedinica mjere su obavezni."
            );
        }

        if (sifra.length() > 50 || naziv.length() > 200
                || jedinica.length() > 30) {
            throw new IllegalArgumentException(
                    "Unos prelazi dozvoljenu dužinu polja."
            );
        }

        if (!ValidationUtil.isValidNumerickiIznos(
                txtCijena.getText())) {
            throw new IllegalArgumentException(
                    "Cijena mora biti broj veći ili jednak nuli."
            );
        }

        BigDecimal cijena = ValidationUtil.parsirajIznos(
                txtCijena.getText()
        );

        BigDecimal pdv = ValidationUtil.parsirajIznos(
                txtPdv.getText()
        );

        if (pdv == null
                || pdv.compareTo(BigDecimal.ZERO) < 0
                || pdv.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException(
                    "PDV stopa mora biti između 0 i 100."
            );
        }

        if (cijena.scale() > 2 || cijena.precision() > 14
                || pdv.scale() > 2 || pdv.precision() > 5) {
            throw new IllegalArgumentException(
                    "Cijena i PDV smiju imati najviše dvije decimale."
            );
        }

        Artikal a = new Artikal();
        a.setSifra(sifra);
        a.setNaziv(naziv);
        a.setOpis(txtOpis.getText());
        a.setTip(cmbTip.getValue());
        a.setJedinicaMjere(jedinica);
        a.setCijenaBezPdv(cijena);
        a.setPdvStopa(pdv);

        return a;
    }

    private void popuniFormu(Artikal a) {
        txtSifra.setText(a.getSifra());
        txtNaziv.setText(a.getNaziv());
        txtOpis.setText(a.getOpis());
        cmbTip.setValue(a.getTip());
        txtJedinica.setText(a.getJedinicaMjere());
        txtCijena.setText(
                a.getCijenaBezPdv().toPlainString());
        txtPdv.setText(a.getPdvStopa().toPlainString());
    }

    @FXML
    private void ocistiFormu() {
        tabelaArtikala.getSelectionModel().clearSelection();

        txtSifra.clear();
        txtNaziv.clear();
        txtOpis.clear();
        txtJedinica.setText("kom");
        txtCijena.clear();
        txtPdv.setText("17.00");
        cmbTip.setValue("PROIZVOD");
    }

    private void prikaziPoruku(String poruka) {
        prikazi(poruka, "poruka-uspjeh");
    }

    private void prikaziGresku(String poruka) {
        prikazi("Greška: " + poruka, "poruka-greska");
    }

    private void prikazi(String tekst, String stil) {
        lblPoruka.getStyleClass().removeAll("poruka-uspjeh", "poruka-greska");
        lblPoruka.getStyleClass().add(stil);
        lblPoruka.setText(tekst);
    }
}
