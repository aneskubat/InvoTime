package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Ponasanje forme na ekranu Zaposlenici sa pravim JavaFX-om.
 * Na CI serveru (Linux bez ekrana) se preskace; lokalno na Windowsu se izvrsava.
 */
class ZaposleniciControllerFxTest {

    @BeforeAll
    static void pokreniJavaFx() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        assumeTrue(os.contains("win") || os.contains("mac") || System.getenv("DISPLAY") != null,
                "Nema ekrana - JavaFX test se preskace");
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException vecPokrenut) {
            // JavaFX je vec pokrenut u ovom JVM-u
        }
    }

    @AfterEach
    void odjava() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void osvjezavanjeTabeleCistiFormuDaSaveNeNapraviDuplikat() throws Exception {
        Korisnik admin = new Korisnik();
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);

        String imeNakonOsvjezavanja = naFxNiti(() -> {
            FXMLLoader loader = new FXMLLoader(Ekran.class.getResource(Ekran.ZAPOSLENICI.getFxmlPutanja()));
            loader.load();
            @SuppressWarnings("unchecked")
            TableView<Zaposlenik> tabela = (TableView<Zaposlenik>) loader.getNamespace().get("tabela");
            TextField ime = (TextField) loader.getNamespace().get("ime");

            izvor(tabela).setAll(zaposlenik(42, "Amir"));
            tabela.getSelectionModel().select(0);
            assertEquals("Amir", ime.getText(), "Odabir reda treba popuniti formu");

            // Isto sto radi dugme Osvjezi: tabela dobija nove objekte iz baze, odabir se gubi.
            izvor(tabela).setAll(zaposlenik(42, "Amir"));
            assertNull(tabela.getSelectionModel().getSelectedItem());
            return ime.getText();
        });

        assertEquals("", imeNakonOsvjezavanja,
                "Kad se odabir izgubi, forma mora biti prazna; inace Sacuvaj doda duplikat umjesto izmjene");
    }

    /** INV-20: filter ne smije prebaciti formu na susjednog radnika niti obrisati nesacuvan unos vidljivog. */
    @Test
    void filterCuvaVidljivOdabirAPonistavaSakriven() throws Exception {
        Korisnik admin = new Korisnik();
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);

        naFxNiti(() -> {
            FXMLLoader loader = new FXMLLoader(Ekran.class.getResource(Ekran.ZAPOSLENICI.getFxmlPutanja()));
            loader.load();
            @SuppressWarnings("unchecked")
            TableView<Zaposlenik> tabela = (TableView<Zaposlenik>) loader.getNamespace().get("tabela");
            TextField ime = (TextField) loader.getNamespace().get("ime");
            TextField pretraga = (TextField) loader.getNamespace().get("pretraga");
            izvor(tabela).setAll(zaposlenik(1, "Amir"), zaposlenik(2, "Emir"), zaposlenik(3, "Senad"));

            tabela.getSelectionModel().select(1);
            ime.setText("Emir (izmjena)");
            pretraga.setText("emir");
            assertEquals(1, tabela.getItems().size());
            assertEquals(2, tabela.getSelectionModel().getSelectedItem().getZaposlenikId());
            assertEquals(0, tabela.getSelectionModel().getSelectedIndex());
            assertEquals("Emir (izmjena)", ime.getText(), "Nesacuvan unos ne smije nestati");

            pretraga.setText("senad");
            assertNull(tabela.getSelectionModel().getSelectedItem());
            assertEquals("", ime.getText());

            pretraga.clear();
            assertEquals(3, tabela.getItems().size());
            return null;
        });
    }

    /** Izvorna lista ispod SortedList i FilteredList (INV-20). */
    @SuppressWarnings("unchecked")
    static <T> ObservableList<T> izvor(TableView<T> tabela) {
        FilteredList<T> filtrirana = (FilteredList<T>) ((SortedList<T>) tabela.getItems()).getSource();
        return (ObservableList<T>) filtrirana.getSource();
    }

    private static Zaposlenik zaposlenik(int id, String ime) {
        Zaposlenik z = new Zaposlenik();
        z.setZaposlenikId(id);
        z.setIme(ime);
        z.setPrezime("Hodzic");
        z.setPozicija("Varilac");
        z.setSatnica(new BigDecimal("12.50"));
        z.setOdjelId(1);
        z.setDatumZaposlenja(LocalDate.of(2024, 3, 1));
        return z;
    }

    interface FxAkcija<T> { T izvrsi() throws Exception; }

    static <T> T naFxNiti(FxAkcija<T> akcija) throws Exception {
        CompletableFuture<T> rezultat = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                rezultat.complete(akcija.izvrsi());
            } catch (Throwable t) {
                rezultat.completeExceptionally(t);
            }
        });
        try {
            return rezultat.get(30, TimeUnit.SECONDS);
        } catch (java.util.concurrent.ExecutionException e) {
            if (e.getCause() instanceof Exception ex) throw ex;
            throw new AssertionError(e.getCause());
        }
    }
}
