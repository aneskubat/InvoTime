package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.ArtikalDAO;
import ba.unze.ptf.invotime.dao.KlijentDAO;
import ba.unze.ptf.invotime.dao.OdjelDAO;

import ba.unze.ptf.invotime.model.Artikal;
import ba.unze.ptf.invotime.model.Klijent;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import ba.unze.ptf.invotime.service.FakturaService;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.SessionManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.function.Function;

public class NovaFakturaController {

    private final FakturaService fakturaService =
            new FakturaService();

    private final KlijentDAO klijentDAO =
            new KlijentDAO();

    private final ArtikalDAO artikalDAO =
            new ArtikalDAO();

    private final OdjelDAO odjelDAO =
            new OdjelDAO();

    private final ObservableList<StavkaFakture> stavke =
            FXCollections.observableArrayList();

    private Integer odabraniArtikalId;
    private String odabranaSifra;
    private boolean sacuvano = false;
    private Faktura postojecaFaktura;
    private boolean ucitavanje;
    private boolean samoPregled = false;

    @FXML private Label lblNaslov;

    @FXML private TextField txtBrojFakture;
    @FXML private TextField txtBf;

    @FXML private ComboBox<Klijent> cmbKlijent;
    @FXML private ComboBox<Odjel> cmbOdjel;
    @FXML private ComboBox<Artikal> cmbArtikal;
    @FXML private ComboBox<String> cmbNacinPlacanja;

    @FXML private DatePicker dpIzdavanje;
    @FXML private DatePicker dpIsporuka;
    @FXML private DatePicker dpDospijece;

    @FXML private TextField txtNazivStavke;
    @FXML private TextArea txtOpisStavke;
    @FXML private TextField txtJedinica;
    @FXML private TextField txtKolicina;
    @FXML private TextField txtCijena;
    @FXML private TextField txtPdv;

    @FXML private TextArea txtNapomena;

    @FXML private Button btnDodajStavku;
    @FXML private Button btnIzmijeniStavku;
    @FXML private Button btnUkloniStavku;
    @FXML private Button btnOcistiStavku;
    @FXML private Button btnSacuvaj;

    @FXML private Label lblOsnovica;
    @FXML private Label lblPdv;
    @FXML private Label lblUkupno;
    @FXML private Label lblPoruka;

    @FXML
    private TableView<StavkaFakture> tabelaStavki;

    @FXML
    private TableColumn<StavkaFakture, Integer> colRedniBroj;

    @FXML
    private TableColumn<StavkaFakture, String> colNaziv;

    @FXML
    private TableColumn<StavkaFakture, String> colJedinica;

    @FXML
    private TableColumn<StavkaFakture, BigDecimal> colKolicina;

    @FXML
    private TableColumn<StavkaFakture, BigDecimal> colCijena;

    @FXML
    private TableColumn<StavkaFakture, BigDecimal> colOsnovica;

    @FXML
    private TableColumn<StavkaFakture, BigDecimal> colPdv;

    @FXML
    private TableColumn<StavkaFakture, BigDecimal> colUkupno;


    @FXML
    private void initialize() {

        new AuthorizationService().zahtijevajPermisiju(
                Permisija.UPRAVLJANJE_FAKTURAMA);

        postaviTabelu();
        postaviComboBoxeve();

        LocalDate danas = LocalDate.now();

        dpIzdavanje.setValue(danas);
        dpIsporuka.setValue(danas);
        dpDospijece.setValue(danas.plusDays(7));

        cmbNacinPlacanja.getItems().addAll(
                "VIRMAN",
                "GOTOVINA",
                "KARTICA"
        );

        cmbNacinPlacanja.setValue("VIRMAN");

        cmbArtikal.valueProperty().addListener(
                (obs, stari, novi) -> {
                    if (novi != null) {
                        popuniArtikal(novi);
                    }
                });

        tabelaStavki.getSelectionModel()
                .selectedItemProperty()
                .addListener((obs, stara, nova) -> {

                    btnIzmijeniStavku.setDisable(samoPregled || nova == null);
                    btnUkloniStavku.setDisable(samoPregled || nova == null);

                    if (nova != null) {
                        popuniStavku(nova);
                    }
                });

        dpIzdavanje.valueProperty().addListener(
                (obs, stari, novi) -> {

                    if (novi == null || ucitavanje) {
                        return;
                    }

                    if (dpIsporuka.getValue() == null ||
                            dpIsporuka.getValue().equals(stari)) {
                        dpIsporuka.setValue(novi);
                    }

                    if (dpDospijece.getValue() == null ||
                            (stari != null &&
                                    dpDospijece.getValue()
                                            .equals(stari.plusDays(7)))) {

                        dpDospijece.setValue(novi.plusDays(7));
                    }

                    if (stari == null ||
                            stari.getYear() != novi.getYear()) {
                        predloziBroj();
                    }
                });

        try {

            ucitajPodatke();
            ocistiStavku();

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greska pri ucitavanju: " + e.getMessage());

            btnSacuvaj.setDisable(true);
        }
    }


    private void postaviTabelu() {

        colRedniBroj.setCellValueFactory(
                new PropertyValueFactory<>("redniBroj"));

        colNaziv.setCellValueFactory(
                new PropertyValueFactory<>("nazivArtikla"));

        colJedinica.setCellValueFactory(
                new PropertyValueFactory<>("jedinicaMjere"));

        colKolicina.setCellValueFactory(
                new PropertyValueFactory<>("kolicina"));

        colCijena.setCellValueFactory(
                new PropertyValueFactory<>("jedinicnaCijena"));

        colOsnovica.setCellValueFactory(
                new PropertyValueFactory<>("osnovica"));

        colPdv.setCellValueFactory(
                new PropertyValueFactory<>("pdvIznos"));

        colUkupno.setCellValueFactory(
                new PropertyValueFactory<>("ukupno"));

        tabelaStavki.setItems(stavke);
    }


    private void postaviComboBoxeve() {

        postaviKonverter(cmbKlijent, Klijent::getNaziv);

        postaviKonverter(cmbOdjel, Odjel::getNaziv);

        postaviKonverter(cmbArtikal,
                a -> a.getSifra() + " - " + a.getNaziv());
    }


    private <T> void postaviKonverter(
            ComboBox<T> comboBox,
            Function<T, String> prikaz) {

        comboBox.setConverter(new StringConverter<T>() {

            @Override
            public String toString(T objekat) {

                return objekat == null
                        ? ""
                        : prikaz.apply(objekat);
            }

            @Override
            public T fromString(String tekst) {
                return null;
            }
        });
    }


    private void ucitajPodatke() throws Exception {

        cmbKlijent.getItems().setAll(
                klijentDAO.dohvatiSve()
                        .stream()
                        .filter(Klijent::isAktivan)
                        .toList());

        cmbArtikal.getItems().setAll(
                artikalDAO.dohvatiSve()
                        .stream()
                        .filter(Artikal::isAktivan)
                        .toList());

        cmbOdjel.getItems().setAll(
                odjelDAO.dohvatiZaFakturisanje());
    }


    public void pripremiNovuFakturu() {
        predloziBroj();
    }

    private void predloziBroj() {

        try {

            if (dpIzdavanje.getValue() != null) {

                txtBrojFakture.setText(
                        fakturaService.predloziSljedeciBroj(
                                dpIzdavanje.getValue()));
            }

        } catch (Exception e) {

            txtBrojFakture.clear();

            lblPoruka.setText(
                    "Greska pri generisanju broja: "
                            + e.getMessage());
        }
    }


    private void popuniArtikal(Artikal artikal) {

        odabraniArtikalId = artikal.getArtikalId();
        odabranaSifra = artikal.getSifra();

        txtNazivStavke.setText(artikal.getNaziv());
        txtOpisStavke.setText(artikal.getOpis());
        txtJedinica.setText(artikal.getJedinicaMjere());
        txtKolicina.setText("1");

        txtCijena.setText(
                artikal.getCijenaBezPdv().toPlainString());

        txtPdv.setText(
                artikal.getPdvStopa().toPlainString());
    }


    private void popuniStavku(StavkaFakture stavka) {

        cmbArtikal.getSelectionModel().clearSelection();

        odabraniArtikalId = stavka.getArtikalId();
        odabranaSifra = stavka.getSifraArtikla();

        txtNazivStavke.setText(stavka.getNazivArtikla());
        txtOpisStavke.setText(stavka.getOpis());
        txtJedinica.setText(stavka.getJedinicaMjere());

        txtKolicina.setText(
                stavka.getKolicina().toPlainString());

        txtCijena.setText(
                stavka.getJedinicnaCijena().toPlainString());

        txtPdv.setText(
                stavka.getPdvStopa().toPlainString());
    }


    private BigDecimal procitajBroj(
            TextField polje, String naziv) {

        try {

            return new BigDecimal(
                    polje.getText().trim().replace(",", "."));

        } catch (NumberFormatException e) {

            throw new IllegalArgumentException(
                    "Neispravan unos: " + naziv);
        }
    }


    private StavkaFakture procitajStavku() {

        if (txtNazivStavke.getText().isBlank()) {
            throw new IllegalArgumentException(
                    "Naziv stavke je obavezan.");
        }

        if (txtJedinica.getText().isBlank()) {
            throw new IllegalArgumentException(
                    "Jedinica mjere je obavezna.");
        }

        if (txtNazivStavke.getText().trim().length() > 200 ||
                (txtOpisStavke.getText() != null &&
                        txtOpisStavke.getText().length() > 255) ||
                txtJedinica.getText().trim().length() > 30) {

            throw new IllegalArgumentException(
                    "Naziv, opis ili jedinica mjere su predugi.");
        }

        StavkaFakture stavka = new StavkaFakture();

        stavka.setArtikalId(odabraniArtikalId);
        stavka.setSifraArtikla(odabranaSifra);

        stavka.setNazivArtikla(
                txtNazivStavke.getText().trim());

        stavka.setOpis(txtOpisStavke.getText());

        stavka.setJedinicaMjere(
                txtJedinica.getText().trim());

        BigDecimal kolicina =
                procitajBroj(txtKolicina, "Kolicina");

        BigDecimal cijena =
                procitajBroj(txtCijena, "Cijena");

        BigDecimal pdv =
                procitajBroj(txtPdv, "PDV");

        if (kolicina.stripTrailingZeros().scale() > 3 ||
                cijena.stripTrailingZeros().scale() > 2 ||
                pdv.stripTrailingZeros().scale() > 2) {

            throw new IllegalArgumentException(
                    "Kolicina moze imati najvise 3, "
                            + "a cijena i PDV najvise 2 decimale.");
        }

        stavka.setKolicina(kolicina);
        stavka.setJedinicnaCijena(cijena);
        stavka.setPdvStopa(pdv);

        fakturaService.obracunajStavku(stavka);

        return stavka;
    }


    @FXML
    private void dodajStavku() {

        try {

            StavkaFakture stavka = procitajStavku();

            stavke.add(stavka);

            osvjeziObracun();
            ocistiStavku();

            lblPoruka.setText("Stavka je dodana.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }


    @FXML
    private void izmijeniStavku() {

        int indeks = tabelaStavki.getSelectionModel()
                .getSelectedIndex();

        if (indeks < 0) {
            return;
        }

        try {

            StavkaFakture stavka = procitajStavku();

            stavke.set(indeks, stavka);

            osvjeziObracun();
            ocistiStavku();

            lblPoruka.setText("Stavka je izmijenjena.");

        } catch (Exception e) {

            lblPoruka.setText(e.getMessage());
        }
    }


    @FXML
    private void ukloniStavku() {

        StavkaFakture stavka = tabelaStavki
                .getSelectionModel().getSelectedItem();

        if (stavka == null) {
            return;
        }

        stavke.remove(stavka);

        osvjeziObracun();
        ocistiStavku();

        lblPoruka.setText("Stavka je uklonjena.");
    }


    @FXML
    private void ocistiStavku() {

        tabelaStavki.getSelectionModel().clearSelection();

        cmbArtikal.getSelectionModel().clearSelection();

        odabraniArtikalId = null;
        odabranaSifra = null;

        txtNazivStavke.clear();
        txtOpisStavke.clear();

        txtJedinica.setText("kom");
        txtKolicina.setText("1");
        txtCijena.clear();
        txtPdv.setText("17.00");

        btnIzmijeniStavku.setDisable(true);
        btnUkloniStavku.setDisable(true);
    }


    private void osvjeziObracun() {

        if (stavke.isEmpty()) {

            lblOsnovica.setText("0.00 KM");
            lblPdv.setText("0.00 KM");
            lblUkupno.setText("0.00 KM");

            return;
        }

        Faktura privremena = new Faktura();

        privremena.getStavke().addAll(stavke);

        fakturaService.obracunajFakturu(privremena);

        lblOsnovica.setText(
                privremena.getOsnovica().toPlainString() + " KM");

        lblPdv.setText(
                privremena.getPdvIznos().toPlainString() + " KM");

        lblUkupno.setText(
                privremena.getUkupanIznos().toPlainString() + " KM");

        tabelaStavki.refresh();
    }


    @FXML
    private void sacuvajFakturu() {

        if (sacuvano || samoPregled) {
            return;
        }

        try {

            if (cmbKlijent.getValue() == null) {

                throw new IllegalArgumentException(
                        "Odaberite klijenta.");
            }

            if (cmbOdjel.getValue() == null) {

                throw new IllegalArgumentException(
                        "Odaberite odjel.");
            }

            if (stavke.isEmpty()) {

                throw new IllegalArgumentException(
                        "Dodajte najmanje jednu stavku.");
            }

            Faktura faktura = new Faktura();

            faktura.setBrojFakture(
                    txtBrojFakture.getText().trim());

            faktura.setBrojFiskalnogRacuna(
                    java.util.Objects.toString(txtBf.getText(), "").trim());

            faktura.setKlijentId(
                    cmbKlijent.getValue().getKlijentId());

            faktura.setOdjelId(
                    cmbOdjel.getValue().getOdjelId());

            faktura.setDatumIzdavanja(
                    dpIzdavanje.getValue());

            faktura.setDatumIsporuke(
                    dpIsporuka.getValue());

            faktura.setDatumDospijeca(
                    dpDospijece.getValue());

            faktura.setNacinPlacanja(
                    cmbNacinPlacanja.getValue());

            faktura.setValuta(postojecaFaktura == null ? "BAM" : postojecaFaktura.getValuta());
            faktura.setStatus("NACRT");

            faktura.setNapomena(
                    txtNapomena.getText());

            faktura.getStavke().addAll(stavke);

            if (postojecaFaktura == null) {

                faktura.setFirmaId(
                        fakturaService.pronadjiAktivnuFirmuId());

                faktura.setKreiraoKorisnikId(
                        SessionManager.getInstance()
                                .getPrijavljeniKorisnik()
                                .getKorisnikId());

                fakturaService.kreirajFakturu(faktura);

            } else {

                faktura.setFakturaId(
                        postojecaFaktura.getFakturaId());

                faktura.setFirmaId(
                        postojecaFaktura.getFirmaId());

                faktura.setKreiraoKorisnikId(
                        postojecaFaktura.getKreiraoKorisnikId());

                boolean uspjeh =
                        fakturaService.azurirajFakturu(faktura);

                if (!uspjeh) {
                    throw new IllegalStateException(
                            "Faktura nije uspjesno izmijenjena.");
                }
            }

            sacuvano = true;

            zatvoriProzor();

        } catch (Exception e) {

            lblPoruka.setText(
                    "Greska: " + e.getMessage());
        }
    }


    public boolean isSacuvano() {
        return sacuvano;
    }


    @FXML
    private void odustani() {

        zatvoriProzor();
    }


    private void zatvoriProzor() {

        Stage stage = (Stage) txtBrojFakture
                .getScene().getWindow();

        stage.close();
    }
    public void ucitajFakturu(Faktura faktura, boolean pregled) {

        this.postojecaFaktura = faktura;
        this.samoPregled = pregled;

        ucitavanje = true;
        try {
            dpIzdavanje.setValue(faktura.getDatumIzdavanja());
            dpIsporuka.setValue(faktura.getDatumIsporuke());
            dpDospijece.setValue(faktura.getDatumDospijeca());

            txtBrojFakture.setText(faktura.getBrojFakture());
            txtBf.setText(faktura.getBrojFiskalnogRacuna());

            cmbNacinPlacanja.setValue(faktura.getNacinPlacanja());

            txtNapomena.setText(faktura.getNapomena());
        } finally {
            ucitavanje = false;
        }

        cmbKlijent.getItems().stream()
                .filter(k -> k.getKlijentId() ==
                        faktura.getKlijentId())
                .findFirst()
                .ifPresent(cmbKlijent::setValue);

        cmbOdjel.getItems().stream()
                .filter(o -> o.getOdjelId() ==
                        faktura.getOdjelId())
                .findFirst()
                .ifPresent(cmbOdjel::setValue);

        stavke.setAll(faktura.getStavke());
        ocistiStavku();

        if (pregled) {

            lblNaslov.setText("Pregled fakture - "
                    + faktura.getPrikazniBrojFakture());

            String valuta = "BAM".equals(faktura.getValuta()) ? "KM" : faktura.getValuta();
            lblOsnovica.setText(faktura.getOsnovica().toPlainString() + " " + valuta);
            lblPdv.setText(faktura.getPdvIznos().toPlainString() + " " + valuta);
            lblUkupno.setText(faktura.getUkupanIznos().toPlainString() + " " + valuta);
            if (faktura.getKlijentNaziv() != null && !faktura.getKlijentNaziv().isBlank()) {
                cmbKlijent.setButtonCell(new ListCell<Klijent>() {
                    @Override
                    protected void updateItem(Klijent item, boolean empty) {
                        super.updateItem(item, empty);
                        setText(faktura.getKlijentNaziv());
                    }
                });
                cmbKlijent.setPromptText(faktura.getKlijentNaziv());
            }
            zakljucajFormu();
        } else {
            osvjeziObracun();

            lblNaslov.setText("Izmjena fakture - "
                    + faktura.getPrikazniBrojFakture());

            btnSacuvaj.setText("Sačuvaj izmjene");
        }
    }
    private void zakljucajFormu() {

        txtBrojFakture.setEditable(false);
        txtBf.setEditable(false);

        cmbKlijent.setDisable(true);
        cmbOdjel.setDisable(true);
        cmbArtikal.setDisable(true);
        cmbNacinPlacanja.setDisable(true);

        dpIzdavanje.setDisable(true);
        dpIsporuka.setDisable(true);
        dpDospijece.setDisable(true);

        txtNazivStavke.setEditable(false);
        txtOpisStavke.setEditable(false);
        txtJedinica.setEditable(false);
        txtKolicina.setEditable(false);
        txtCijena.setEditable(false);
        txtPdv.setEditable(false);
        txtNapomena.setEditable(false);

        btnDodajStavku.setDisable(true);
        btnIzmijeniStavku.setDisable(true);
        btnUkloniStavku.setDisable(true);
        btnOcistiStavku.setDisable(true);

        btnSacuvaj.setVisible(false);
        btnSacuvaj.setManaged(false);
    }
}
