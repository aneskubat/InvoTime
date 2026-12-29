package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.OdjelDAO;
import ba.unze.ptf.invotime.dao.RadnaSmjenaDAO;
import ba.unze.ptf.invotime.dao.ZaposlenikDAO;
import ba.unze.ptf.invotime.model.FilterSmjena;
import ba.unze.ptf.invotime.model.KorekcijaSmjene;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatumConverter;
import ba.unze.ptf.invotime.util.TabelaFilter;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;

import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;

/**
 * Ekran "Sve smjene i korekcije" (INV-18): pregled svih prijava i odjava, indikator ko je trenutno na poslu,
 * filteri (datum, raspon, radnik, odjel, status, pretraga) i administratorska korekcija vremena uz obavezan razlog.
 */
public class SveSmjeneController {
    private static final DateTimeFormatter DATUM_VRIJEME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static final DateTimeFormatter VRIJEME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter VRIJEME_UNOS = DateTimeFormatter.ofPattern("H:mm");
    /** Podrazumijevani raspon pri otvaranju ekrana: zadnjih 7 dana. */
    private static final int DANA_UNAZAD = 6;

    /** Indikator u koloni "Stanje": ko je na poslu, ko se zaboravio odjaviti i ko je odjavljen. */
    enum Stanje {
        NA_POSLU("● Na poslu", "stanje-na-poslu", "red-na-poslu"),
        BEZ_ODJAVE("⚠ Nedostaje odjava", "stanje-bez-odjave", "red-bez-odjave"),
        ODJAVLJEN("Odjavljen", null, null);

        final String tekst;
        final String stilCelije;
        final String stilReda;

        Stanje(String tekst, String stilCelije, String stilReda) {
            this.tekst = tekst;
            this.stilCelije = stilCelije;
            this.stilReda = stilReda;
        }

        static Stanje od(RadnaSmjena s) {
            LocalDateTime sada = LocalDateTime.now();
            if (s.isZaboravljenaOdjava(sada)) return BEZ_ODJAVE;
            return s.isNaPoslu(sada) ? NA_POSLU : ODJAVLJEN;
        }
    }

    @FXML private Label naPosluBrojac, ukupno, odabranaSmjena, poruka;
    @FXML private DatePicker datumOd, datumDo, datumKorekcije;
    @FXML private ComboBox<Zaposlenik> zaposlenik;
    @FXML private ComboBox<Odjel> odjel;
    @FXML private CheckBox samoNaPoslu;
    @FXML private TextField pretraga;
    @FXML private ComboBox<String> filterStatus;
    @FXML private TableView<RadnaSmjena> tabela;
    @FXML private TableColumn<RadnaSmjena, String> colStanje, colZaposlenik, colOdjel, colNacin, colStatus;
    @FXML private TableColumn<RadnaSmjena, LocalDateTime> colDolazak, colOdlazak;
    @FXML private TableColumn<RadnaSmjena, RadnaSmjena> colTrajanje;
    @FXML private TableColumn<RadnaSmjena, Integer> colKorekcije;
    @FXML private GridPane formaKorekcije;
    @FXML private ComboBox<KorekcijaSmjene.Tip> tipKorekcije;
    @FXML private TextField vrijemeKorekcije;
    @FXML private TextArea razlog;
    @FXML private Button btnKoriguj;
    @FXML private ListView<String> historija;

    private final RadnaSmjenaDAO dao = new RadnaSmjenaDAO();
    private final ObservableList<RadnaSmjena> stavke = FXCollections.observableArrayList();
    private FilteredList<RadnaSmjena> filtrirane;
    private boolean mozeKorigovati;
    /** Dok se filteri postavljaju programski, ne ucitava se tabela za svaku promjenu posebno. */
    private boolean postavljanjeFiltera;
    private RadnaSmjena odabrana;

    @FXML
    private void initialize() {
        AuthorizationService auth = new AuthorizationService();
        auth.zahtijevajPermisiju(Permisija.PREGLED_SVIH_SMJENA);
        mozeKorigovati = auth.imaPermisiju(Permisija.KOREKCIJA_SMJENA);

        postaviKolone();
        filtrirane = TabelaFilter.povezi(tabela, stavke);
        TabelaFilter.naOdabir(tabela, this::popuni);

        for (DatePicker dp : new DatePicker[] {datumOd, datumDo, datumKorekcije}) dp.setConverter(new DatumConverter());
        historija.setCellFactory(lv -> new ListCell<>() {
            {
                setWrapText(true);
                prefWidthProperty().bind(lv.widthProperty().subtract(20));
            }

            @Override
            protected void updateItem(String tekst, boolean prazno) {
                super.updateItem(tekst, prazno);
                setText(prazno ? null : tekst);
            }
        });
        tipKorekcije.setItems(FXCollections.observableArrayList(KorekcijaSmjene.Tip.values()));
        tipKorekcije.valueProperty().addListener((o, stari, tip) -> prikaziPostojeceVrijeme());

        filterStatus.getItems().setAll(TabelaFilter.SVI_STATUSI, status(RadnaSmjena.STATUS_OTVORENA),
                status(RadnaSmjena.STATUS_ZATVORENA), status(RadnaSmjena.STATUS_KORIGOVANA));
        filterStatus.setValue(TabelaFilter.SVI_STATUSI);

        ucitajListeZaFiltere();
        postavljanjeFiltera = true;
        datumOd.setValue(LocalDate.now().minusDays(DANA_UNAZAD));
        datumDo.setValue(LocalDate.now());
        postavljanjeFiltera = false;
        // Raspon datuma bira sta se ucitava iz baze; ostali filteri rade odmah nad ucitanim smjenama.
        datumOd.valueProperty().addListener((o, s, n) -> ucitajPeriod());
        datumDo.valueProperty().addListener((o, s, n) -> ucitajPeriod());
        zaposlenik.valueProperty().addListener((o, s, n) -> filtriraj());
        odjel.valueProperty().addListener((o, s, n) -> filtriraj());
        filterStatus.valueProperty().addListener((o, s, n) -> filtriraj());
        pretraga.textProperty().addListener((o, s, n) -> filtriraj());
        samoNaPoslu.selectedProperty().addListener((o, s, samo) -> {
            datumOd.setDisable(samo);
            datumDo.setDisable(samo);
            ucitajPeriod();
        });

        popuni(null);
        osvjezi();
    }

    @FXML
    private void osvjezi() {
        Long odabranaId = odabrana == null ? null : odabrana.getSmjenaId();
        try {
            stavke.setAll(dao.pretrazi(filter()));
            naPosluBrojac.setText("Trenutno na poslu: " + dao.brojNaPoslu());
            filtriraj();
            odaberi(odabranaId);
            poruka.setText("");
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void danas() {
        postavljanjeFiltera = true;
        samoNaPoslu.setSelected(false);
        datumOd.setValue(LocalDate.now());
        datumDo.setValue(LocalDate.now());
        postavljanjeFiltera = false;
        ucitajPeriod();
    }

    @FXML
    private void ponistiFiltere() {
        postavljanjeFiltera = true;
        pretraga.clear();
        filterStatus.setValue(TabelaFilter.SVI_STATUSI);
        samoNaPoslu.setSelected(false);
        zaposlenik.setValue(null);
        odjel.setValue(null);
        datumOd.setValue(LocalDate.now().minusDays(DANA_UNAZAD));
        datumDo.setValue(LocalDate.now());
        postavljanjeFiltera = false;
        ucitajPeriod();
    }

    @FXML
    private void koriguj() {
        if (odabrana == null) {
            poruka.setText("Prvo odaberi smjenu u tabeli.");
            return;
        }
        try {
            KorekcijaSmjene.Tip tip = tipKorekcije.getValue();
            LocalDateTime novo = novoVrijeme();
            RadnaSmjenaDAO.validirajKorekciju(odabrana, tip, novo, razlog.getText(), LocalDateTime.now());

            String pitanje = "Sačuvati korekciju za " + odabrana.getImePrezime() + "?\n"
                    + tip + ": " + formatiraj(staroVrijeme(odabrana, tip)) + " → " + DATUM_VRIJEME.format(novo);
            Alert potvrda = new Alert(Alert.AlertType.CONFIRMATION, pitanje, ButtonType.YES, ButtonType.NO);
            if (potvrda.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;

            dao.koriguj(odabrana.getSmjenaId(), tip, novo, razlog.getText());
            osvjezi();
            poruka.setText("Korekcija je sačuvana i zabilježena u historiji.");
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    @FXML
    private void ocisti() {
        tabela.getSelectionModel().clearSelection();
        popuni(null);
    }

    /** Trenutni filteri nad vec ucitanim smjenama, bez novog upita u bazu. */
    private void filtriraj() {
        if (postavljanjeFiltera) return;
        String upit = pretraga.getText();
        Zaposlenik z = zaposlenik.getValue();
        Odjel o = odjel.getValue();
        String status = filterStatus.getValue();
        TabelaFilter.primijeni(tabela, filtrirane, s -> odgovara(s, upit, z, o, status));
        prikaziUkupno();
    }

    static boolean odgovara(RadnaSmjena s, String upit, Zaposlenik zaposlenik, Odjel odjel, String status) {
        return (zaposlenik == null || zaposlenik.getZaposlenikId() == s.getZaposlenikId())
                && TabelaFilter.odjel(odjel, s.getOdjelId())
                && TabelaFilter.izbor(status, status(s.getStatus()))
                && TabelaFilter.tekst(upit, s.getIme(), s.getPrezime(), s.getOdjelNaziv(), status(s.getStatus()),
                        Stanje.od(s).tekst, formatiraj(s.getVrijemeDolaska()), formatiraj(s.getVrijemeOdlaska()));
    }

    /** Promjena perioda: smjene se ponovo ucitavaju iz baze. */
    private void ucitajPeriod() {
        if (postavljanjeFiltera) return;
        if (TabelaFilter.neispravanRaspon(datumOd.getValue(), datumDo.getValue())) {
            poruka.setText("Datum \"od\" ne može biti poslije datuma \"do\".");
            return;
        }
        osvjezi();
    }

    private FilterSmjena filter() {
        FilterSmjena f = new FilterSmjena();
        f.setDatumOd(datumOd.getValue());
        f.setDatumDo(datumDo.getValue());
        f.setSamoNaPoslu(samoNaPoslu.isSelected());
        return f;
    }

    private void postaviKolone() {
        colStanje.setCellValueFactory(c -> new SimpleStringProperty(Stanje.od(c.getValue()).tekst));
        colStanje.setCellFactory(k -> new TableCell<>() {
            @Override
            protected void updateItem(String tekst, boolean prazno) {
                super.updateItem(tekst, prazno);
                setText(prazno ? null : tekst);
                getStyleClass().removeAll(Stanje.NA_POSLU.stilCelije, Stanje.BEZ_ODJAVE.stilCelije);
                RadnaSmjena s = prazno ? null : getTableRow().getItem();
                if (s != null && Stanje.od(s).stilCelije != null) getStyleClass().add(Stanje.od(s).stilCelije);
            }
        });
        tabela.setRowFactory(t -> new TableRow<>() {
            @Override
            protected void updateItem(RadnaSmjena s, boolean prazno) {
                super.updateItem(s, prazno);
                getStyleClass().removeAll(Stanje.NA_POSLU.stilReda, Stanje.BEZ_ODJAVE.stilReda);
                if (!prazno && s != null && Stanje.od(s).stilReda != null) getStyleClass().add(Stanje.od(s).stilReda);
            }
        });
        colZaposlenik.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getImePrezime()));
        colOdjel.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getOdjelNaziv()));
        TabelaFilter.kolona(colDolazak, RadnaSmjena::getVrijemeDolaska, SveSmjeneController::formatiraj);
        TabelaFilter.kolona(colOdlazak, RadnaSmjena::getVrijemeOdlaska, SveSmjeneController::formatiraj);
        TabelaFilter.kolona(colTrajanje, s -> s, s -> s == null ? "" : trajanje(s));
        colTrajanje.setComparator(Comparator.comparing(s -> s.getTrajanje(LocalDateTime.now())));
        colNacin.setCellValueFactory(c -> new SimpleStringProperty(
                nacin(c.getValue().getNacinDolaska()) + " / " + nacin(c.getValue().getNacinOdlaska())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(status(c.getValue().getStatus())));
        TabelaFilter.kolona(colKorekcije, RadnaSmjena::getBrojKorekcija,
                broj -> broj == null || broj == 0 ? "" : String.valueOf(broj));
    }

    private void ucitajListeZaFiltere() {
        try {
            zaposlenik.setItems(FXCollections.observableArrayList(new ZaposlenikDAO().dohvatiSve()));
            odjel.setItems(FXCollections.observableArrayList(new OdjelDAO().dohvatiAktivne()));
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    /** Puni formu korekcije odabranom smjenom; za smjenu bez odjave odmah nudi upis odlaska. */
    private void popuni(RadnaSmjena s) {
        odabrana = s;
        razlog.clear();
        historija.getItems().clear();
        boolean bezOdabira = s == null;
        formaKorekcije.setDisable(bezOdabira || !mozeKorigovati);
        btnKoriguj.setDisable(bezOdabira || !mozeKorigovati);
        if (bezOdabira) {
            odabranaSmjena.setText(mozeKorigovati
                    ? "Odaberi smjenu u tabeli. Za radnika koji je zaboravio odjavu upiši vrijeme odlaska."
                    : "Nemate dozvolu za korekciju smjena.");
            tipKorekcije.setValue(null);
            datumKorekcije.setValue(null);
            vrijemeKorekcije.clear();
            return;
        }
        odabranaSmjena.setText(s.getImePrezime() + " · " + s.getOdjelNaziv() + " · dolazak "
                + formatiraj(s.getVrijemeDolaska()) + (s.isBezOdjave()
                ? " · još nije odjavljen" : " · odlazak " + formatiraj(s.getVrijemeOdlaska())));
        tipKorekcije.setValue(KorekcijaSmjene.Tip.ODLAZAK);
        prikaziPostojeceVrijeme();
        ucitajHistoriju(s.getSmjenaId());
    }

    /** Kad se promijeni sta se koriguje, polja pokazuju trenutno upisano vrijeme (ili datum dolaska za odjavu). */
    private void prikaziPostojeceVrijeme() {
        if (odabrana == null || tipKorekcije.getValue() == null) return;
        LocalDateTime postojece = staroVrijeme(odabrana, tipKorekcije.getValue());
        datumKorekcije.setValue((postojece != null ? postojece : odabrana.getVrijemeDolaska()).toLocalDate());
        vrijemeKorekcije.setText(postojece == null ? "" : VRIJEME.format(postojece));
    }

    private void ucitajHistoriju(long smjenaId) {
        try {
            List<KorekcijaSmjene> korekcije = dao.dohvatiKorekcije(smjenaId);
            if (korekcije.isEmpty()) {
                historija.getItems().setAll("Smjena nije korigovana.");
                return;
            }
            historija.getItems().setAll(korekcije.stream().map(k -> formatiraj(k.getDatumKorekcije())
                    + " · " + k.getAdminKorisnickoIme() + "\n" + k.getTip() + ": " + formatiraj(k.getStaroVrijeme())
                    + " → " + formatiraj(k.getNovoVrijeme()) + "\nRazlog: " + k.getRazlog()).toList());
        } catch (SQLException | RuntimeException e) {
            greska(e);
        }
    }

    /** Otvara smjenu iz upozorenja (INV-22): sve smjene bez odjave, bez obzira na datum, i odabrana trazena. */
    void odaberiBezOdjave(long smjenaId) {
        samoNaPoslu.setSelected(true);
        tabela.getItems().stream().filter(s -> s.getSmjenaId() == smjenaId).findFirst().ifPresent(s -> {
            tabela.getSelectionModel().select(s);
            tabela.scrollTo(s);
        });
    }

    private LocalDateTime novoVrijeme() {
        if (datumKorekcije.getValue() == null) throw new IllegalArgumentException("Odaberi datum.");
        String tekst = vrijemeKorekcije.getText() == null ? "" : vrijemeKorekcije.getText().trim().replace('.', ':');
        if (tekst.isEmpty()) throw new IllegalArgumentException("Unesi vrijeme u formatu HH:mm.");
        try {
            return datumKorekcije.getValue().atTime(LocalTime.parse(tekst, VRIJEME_UNOS));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Vrijeme mora biti u formatu HH:mm, npr. 16:30.");
        }
    }

    private void odaberi(Long smjenaId) {
        if (smjenaId == null) return;
        tabela.getItems().stream().filter(s -> s.getSmjenaId() == smjenaId).findFirst()
                .ifPresentOrElse(s -> tabela.getSelectionModel().select(s), () -> popuni(null));
    }

    private void prikaziUkupno() {
        LocalDateTime sada = LocalDateTime.now();
        Duration ukupnoTrajanje = filtrirane.stream().map(s -> s.getTrajanje(sada)).reduce(Duration.ZERO, Duration::plus);
        long bezOdjave = filtrirane.stream().filter(s -> s.isZaboravljenaOdjava(sada)).count();
        ukupno.setText("Prikazano smjena: " + filtrirane.size() + " · ukupno radnih sati: "
                + RadnaSmjena.formatirajTrajanje(ukupnoTrajanje)
                + (bezOdjave == 0 ? "" : " · nedostaje odjava: " + bezOdjave + " (odaberi smjenu i upiši odlazak)"));
    }

    private static LocalDateTime staroVrijeme(RadnaSmjena s, KorekcijaSmjene.Tip tip) {
        return tip == KorekcijaSmjene.Tip.DOLAZAK ? s.getVrijemeDolaska() : s.getVrijemeOdlaska();
    }

    private static String trajanje(RadnaSmjena s) {
        return switch (Stanje.od(s)) {
            case BEZ_ODJAVE -> "nema odjave";
            case NA_POSLU -> RadnaSmjena.formatirajTrajanje(s.getTrajanje(LocalDateTime.now())) + " …";
            case ODJAVLJEN -> RadnaSmjena.formatirajTrajanje(s.getTrajanje(LocalDateTime.now()));
        };
    }

    private static String formatiraj(LocalDateTime vrijeme) {
        return vrijeme == null ? "—" : DATUM_VRIJEME.format(vrijeme);
    }

    private static String nacin(String nacin) {
        if (nacin == null) return "—";
        return RadnaSmjena.NACIN_RUCNO.equals(nacin) ? "Ručno" : nacin;
    }

    private static String status(String status) {
        if (status == null) return "";
        return switch (status) {
            case RadnaSmjena.STATUS_OTVORENA -> "Otvorena";
            case RadnaSmjena.STATUS_ZATVORENA -> "Zatvorena";
            case RadnaSmjena.STATUS_KORIGOVANA -> "Korigovana";
            default -> status;
        };
    }

    private void greska(Exception e) {
        poruka.setText(e instanceof IllegalArgumentException ? e.getMessage() : "Greška: " + e.getMessage());
    }
}
