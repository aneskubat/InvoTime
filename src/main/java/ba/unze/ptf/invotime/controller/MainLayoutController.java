package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Obavijest;
import ba.unze.ptf.invotime.security.UiAccessControl;
import ba.unze.ptf.invotime.security.Uloga;
import ba.unze.ptf.invotime.service.ObavijestService;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

/**
 * Kontroler glavnog prozora: bocni meni lijevo, a odabrani ekran se ucitava u centar.
 * Stavke menija se prikazuju prema ulozi prijavljenog korisnika (RBAC iz INV-9).
 */
public class MainLayoutController {

    /** Glavni prozor aplikacije (prirucnik, INV-10). */
    public static final String FXML_PUTANJA = "/view/main_layout.fxml";

    private static final String LOGIN_PUTANJA = "/view/login.fxml";
    private static final String MENI_DUGME = ".meni-dugme";
    private static final String MENI_SEKCIJA = ".meni-sekcija";
    private static final String AKTIVNO_DUGME = "aktivan";
    private static final double SIRINA_STAVKE = 310;

    @FXML
    private VBox meni;

    @FXML
    private Label korisnikInfo;

    @FXML
    private Button btnOdjava;

    @FXML
    private Label naslovEkrana;

    @FXML
    private StackPane sadrzaj;

    @FXML
    private Label brojObavijesti;

    @FXML
    private VBox panelObavijesti;

    @FXML
    private VBox listaObavijesti;

    private final ObavijestService obavijestService = new ObavijestService();

    private AutoCloseable aktivniKontroler;
    /** Kontroler ucitanog ekrana; {@code null} ako ekran nije ucitan. */
    private Object kontrolerEkrana;

    @FXML
    private void initialize() {
        Korisnik korisnik = SessionManager.getInstance().getPrijavljeniKorisnik();
        prikaziKorisnika(korisnik);
        primijeniPravaPristupa(korisnik);
        prikazi(Ekran.pocetni());
    }

    @FXML
    private void onMeniKlik(ActionEvent event) {
        Button dugme = (Button) event.getSource();
        Ekran ekran = Ekran.valueOf((String) dugme.getUserData());
        if (ekran.getPermisija() == null) {
            prikazi(ekran);
        } else {
            // Ponovna provjera u logici, ne samo skrivanje dugmeta (INV-9)
            UiAccessControl.izvrsiUzProvjeru(ekran.getPermisija(), () -> prikazi(ekran));
        }
    }

    /** Ucitava odabrani ekran u centralni dio i oznacava njegovo dugme u meniju. */
    public void prikazi(Ekran ekran) {
        zatvoriAktivniEkran();
        naslovEkrana.setText(ekran.getNaslov());
        sadrzaj.getChildren().setAll(ucitaj(ekran));
        oznaciAktivnoDugme(ekran);
        postaviPanel(false);
        osvjeziObavijesti();
    }

    /** Odmah nakon prijave otvara listu upozorenja, ako ih ima (INV-22). */
    public void prikaziObavijestiNakonPrijave() {
        postaviPanel(brojObavijesti.isVisible());
    }

    @FXML
    private void onZvono() {
        boolean otvori = !panelObavijesti.isVisible();
        if (otvori) osvjeziObavijesti();
        postaviPanel(otvori);
    }

    @FXML
    private void onZatvoriObavijesti() {
        postaviPanel(false);
    }

    private void postaviPanel(boolean vidljiv) {
        panelObavijesti.setVisible(vidljiv);
        panelObavijesti.setManaged(vidljiv);
    }

    private void osvjeziObavijesti() {
        try {
            prikaziObavijesti(obavijestService.aktivne());
        } catch (SQLException | RuntimeException e) {
            // Upozorenja su pomocna: greska se vidi u panelu, a ostatak aplikacije radi dalje
            prikaziObavijesti(List.of());
            listaObavijesti.getChildren().setAll(tekstObavijesti("Greška pri učitavanju obavijesti: " + e.getMessage()));
        }
    }

    void prikaziObavijesti(List<Obavijest> obavijesti) {
        int broj = obavijesti.size();
        brojObavijesti.setText(broj > 99 ? "99+" : String.valueOf(broj));
        brojObavijesti.setVisible(broj > 0);
        if (obavijesti.isEmpty()) {
            listaObavijesti.getChildren().setAll(tekstObavijesti("Nema aktivnih upozorenja."));
        } else {
            listaObavijesti.getChildren().setAll(obavijesti.stream().map(this::stavkaObavijesti).toList());
        }
    }

    private Node stavkaObavijesti(Obavijest o) {
        Label naslov = new Label(o.naslov());
        naslov.getStyleClass().add("obavijest-naslov");
        naslov.setWrapText(true);
        Button stavka = new Button();
        Label opis = tekstObavijesti(o.opis());
        // Dugme ne prenosi svoju sirinu na sadrzaj, pa se visina prelomljenog teksta racuna iz zadane sirine
        VBox tekst = new VBox(2, naslov, opis) {
            @Override
            protected double computePrefHeight(double sirina) {
                return super.computePrefHeight(SIRINA_STAVKE);
            }
        };
        tekst.setPrefWidth(SIRINA_STAVKE);
        stavka.setGraphic(tekst);
        stavka.setMaxWidth(Double.MAX_VALUE);
        stavka.getStyleClass().addAll("obavijest-stavka",
                o.tip() == Obavijest.Tip.DOSPJELA_FAKTURA ? "obavijest-faktura" : "obavijest-smjena");
        stavka.setOnAction(e -> otvori(o));
        return stavka;
    }

    private static Label tekstObavijesti(String tekst) {
        Label label = new Label(tekst);
        label.getStyleClass().add("obavijest-opis");
        label.setWrapText(true);
        return label;
    }

    /** Vodi na ekran gdje se upozorenje rjesava i odabire tu fakturu, odnosno smjenu. */
    private void otvori(Obavijest o) {
        Ekran ekran = o.tip() == Obavijest.Tip.DOSPJELA_FAKTURA ? Ekran.FAKTURE : Ekran.SVE_SMJENE;
        UiAccessControl.izvrsiUzProvjeru(ekran.getPermisija(), () -> {
            prikazi(ekran);
            if (kontrolerEkrana instanceof FaktureController fakture) fakture.odaberiFakturu(o.referencaId());
            if (kontrolerEkrana instanceof SveSmjeneController smjene) smjene.odaberiBezOdjave(o.referencaId());
        });
    }

    @FXML
    private void onOdjava() {
        zatvoriAktivniEkran();
        SessionManager.getInstance().odjavi();
        try {
            Parent root = FXMLLoader.load(MainLayoutController.class.getResource(LOGIN_PUTANJA));
            Stage stage = (Stage) btnOdjava.getScene().getWindow();
            stage.setTitle("InvoTime — Prijava | M. S. COMPANY");
            stage.setScene(new Scene(root, 860, 540));
            stage.centerOnScreen();
        } catch (IOException e) {
            sadrzaj.getChildren().setAll(poruka("Greška pri povratku na ekran za prijavu."));
        }
    }

    private void prikaziKorisnika(Korisnik korisnik) {
        if (korisnik == null) {
            korisnikInfo.setText("Niste prijavljeni.");
        } else {
            String uloga = Uloga.fromNaziv(korisnik.getUlogaNaziv())
                    .map(Uloga::getPrikazniNaziv)
                    .orElse(korisnik.getUlogaNaziv());
            korisnikInfo.setText(korisnik.getPunoIme() + "\n" + uloga + " · " + korisnik.getOdjelNaziv());
        }
    }

    /** Skriva stavke za koje korisnik nema permisiju, a zatim i prazne sekcije menija. */
    private void primijeniPravaPristupa(Korisnik korisnik) {
        for (Button dugme : meniDugmad()) {
            boolean dozvoljeno = Ekran.valueOf((String) dugme.getUserData()).jeDostupan(korisnik);
            dugme.setVisible(dozvoljeno);
            dugme.setManaged(dozvoljeno);
        }
        for (Node sekcija : meni.lookupAll(MENI_SEKCIJA)) {
            boolean imaVidljivuStavku = sekcija.lookupAll(MENI_DUGME).stream().anyMatch(Node::isVisible);
            sekcija.setVisible(imaVidljivuStavku);
            sekcija.setManaged(imaVidljivuStavku);
        }
    }

    private Node ucitaj(Ekran ekran) {
        kontrolerEkrana = null;
        if (!ekran.imaFxml()) {
            return poruka(ekran.porukaUIzradi());
        }
        try {
            FXMLLoader loader = new FXMLLoader(Ekran.class.getResource(ekran.getFxmlPutanja()));
            Node view = loader.load();
            kontrolerEkrana = loader.getController();
            if (kontrolerEkrana instanceof AutoCloseable closeable) {
                aktivniKontroler = closeable;
            }
            return view;
        } catch (IOException e) {
            return poruka("Greška pri učitavanju ekrana \"" + ekran.getNaslov() + "\": " + e.getMessage());
        }
    }

    private void zatvoriAktivniEkran() {
        if (aktivniKontroler != null) {
            try {
                aktivniKontroler.close();
            } catch (Exception ignored) {
                // Sigurno zatvaranje resursa ekrana (npr. NFC citac i animacije)
            } finally {
                aktivniKontroler = null;
            }
        }
    }

    private Label poruka(String tekst) {
        Label label = new Label(tekst);
        label.getStyleClass().add("poruka-u-izradi");
        return label;
    }

    private void oznaciAktivnoDugme(Ekran ekran) {
        for (Button dugme : meniDugmad()) {
            dugme.getStyleClass().remove(AKTIVNO_DUGME);
            if (ekran.name().equals(dugme.getUserData())) {
                dugme.getStyleClass().add(AKTIVNO_DUGME);
            }
        }
    }

    private List<Button> meniDugmad() {
        return meni.lookupAll(MENI_DUGME).stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .toList();
    }
}