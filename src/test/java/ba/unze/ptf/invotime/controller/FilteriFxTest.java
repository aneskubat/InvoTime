package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.*;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.collections.ObservableList;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/** INV-20: instant pretraga i sortiranje na ekranima sa pravim JavaFX-om (na CI serveru bez ekrana se preskace). */
class FilteriFxTest {

    @BeforeAll
    static void pokreniJavaFx() {
        ZaposleniciControllerFxTest.pokreniJavaFx();
    }

    @BeforeEach
    void prijava() {
        Korisnik admin = new Korisnik();
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);
    }

    @AfterEach
    void odjava() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void klijenti() throws Exception {
        provjeri(Ekran.KLIJENTI, "tabela", "pretraga", "zeljezara", "colNaziv",
                List.of(klijent("Željezara Zenica"), klijent("Alfa")), Klijent::getNaziv,
                List.of("Željezara Zenica"), List.of("Alfa", "Željezara Zenica"));
    }

    @Test
    void artikliSeSortirajuPoIznosu() throws Exception {
        provjeri(Ekran.ARTIKLI, "tabelaArtikala", "txtPretraga", "ograda", "colCijena",
                List.of(artikal("Ograda", "100.00"), artikal("Vrata", "9.50")), Artikal::getNaziv,
                List.of("Ograda"), List.of("Vrata", "Ograda"));
    }

    @Test
    void faktureSePretrazujuPoStatusu() throws Exception {
        provjeri(Ekran.FAKTURE, "tabelaFaktura", "txtPretraga", "placena", "colBroj",
                List.of(faktura("2026-0002", "PLACENA"), faktura("2026-0001", "IZDATA")), Faktura::getBrojFakture,
                List.of("2026-0002"), List.of("2026-0001", "2026-0002"));
    }

    @Test
    void smjeneSeSortirajuPoDatumuANeKaoTekst() throws Exception {
        provjeri(Ekran.SVE_SMJENE, "tabela", "pretraga", "amir", "colDolazak",
                List.of(smjena("Amir", LocalDateTime.of(2026, 12, 2, 7, 0)),
                        smjena("Senad", LocalDateTime.of(2026, 11, 30, 7, 0))), RadnaSmjena::getIme,
                List.of("Amir"), List.of("Senad", "Amir"));
    }

    private static <T> void provjeri(Ekran ekran, String tabelaId, String pretragaId, String upit, String kolonaId,
                                     List<T> podaci, Function<T, String> naziv,
                                     List<String> filtrirano, List<String> sortirano) throws Exception {
        ZaposleniciControllerFxTest.naFxNiti(() -> {
            FXMLLoader loader = new FXMLLoader(Ekran.class.getResource(ekran.getFxmlPutanja()));
            Parent root = loader.load();
            Scene scena = new Scene(root, 1000, 720);
            scena.getStylesheets().add(Ekran.class.getResource("/css/light-theme.css").toExternalForm());
            @SuppressWarnings("unchecked")
            TableView<T> tabela = (TableView<T>) loader.getNamespace().get(tabelaId);
            @SuppressWarnings("unchecked")
            TableColumn<T, ?> kolona = (TableColumn<T, ?>) loader.getNamespace().get(kolonaId);
            TextField pretraga = (TextField) loader.getNamespace().get(pretragaId);
            ObservableList<T> izvor = ZaposleniciControllerFxTest.izvor(tabela);
            izvor.setAll(podaci);

            pretraga.setText(upit);
            assertEquals(filtrirano, tabela.getItems().stream().map(naziv).toList());

            pretraga.clear();
            tabela.getSortOrder().add(kolona);
            assertEquals(sortirano, tabela.getItems().stream().map(naziv).toList());
            root.applyCss();
            root.layout();
            //SLIKA
            return null;
        });
    }

    private static Klijent klijent(String naziv) {
        Klijent k = new Klijent();
        k.setNaziv(naziv);
        return k;
    }

    private static Artikal artikal(String naziv, String cijena) {
        Artikal a = new Artikal();
        a.setNaziv(naziv);
        a.setTip("PROIZVOD");
        a.setCijenaBezPdv(new BigDecimal(cijena));
        a.setPdvStopa(new BigDecimal("17.00"));
        return a;
    }

    private static Faktura faktura(String broj, String status) {
        Faktura f = new Faktura();
        f.setBrojFakture(broj);
        f.setStatus(status);
        f.setDatumIzdavanja(LocalDate.of(2026, 12, 18));
        return f;
    }

    private static RadnaSmjena smjena(String ime, LocalDateTime dolazak) {
        RadnaSmjena s = new RadnaSmjena();
        s.setIme(ime);
        s.setPrezime("Hodžić");
        s.setVrijemeDolaska(dolazak);
        s.setVrijemeOdlaska(dolazak.plusHours(8));
        s.setStatus(RadnaSmjena.STATUS_ZATVORENA);
        return s;
    }
}
