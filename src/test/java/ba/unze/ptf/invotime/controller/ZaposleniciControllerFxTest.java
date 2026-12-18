package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Zaposlenik;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.application.Platform;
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

            tabela.getItems().setAll(zaposlenik(42, "Amir"));
            tabela.getSelectionModel().select(0);
            assertEquals("Amir", ime.getText(), "Odabir reda treba popuniti formu");

            // Isto sto radi dugme Osvjezi: tabela dobija nove objekte iz baze, odabir se gubi.
            tabela.getItems().setAll(zaposlenik(42, "Amir"));
            assertNull(tabela.getSelectionModel().getSelectedItem());
            return ime.getText();
        });

        assertEquals("", imeNakonOsvjezavanja,
                "Kad se odabir izgubi, forma mora biti prazna; inace Sacuvaj doda duplikat umjesto izmjene");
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

    private interface FxAkcija<T> { T izvrsi() throws Exception; }

    private static <T> T naFxNiti(FxAkcija<T> akcija) throws Exception {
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
