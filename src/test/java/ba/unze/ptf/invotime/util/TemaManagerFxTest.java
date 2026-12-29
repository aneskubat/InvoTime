package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.util.TemaManager.Tema;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** INV-24: promjena teme u otvorenim prozorima sa pravim JavaFX-om (na CI serveru bez ekrana se preskace). */
class TemaManagerFxTest {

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
        // Zatvaranje test prozora ne smije ugasiti JavaFX ostalim testovima
        Platform.setImplicitExit(false);
    }

    @Test
    void temaSeMijenjaOdmahUProzoruNovojSceniIDijalogu() throws Exception {
        Preferences postavke = Preferences.userRoot().node("ba/unze/ptf/invotime-fxtest-" + System.nanoTime());
        try {
            FutureTask<Void> zadatak = new FutureTask<>(() -> {
                TemaManager manager = new TemaManager(postavke);
                manager.pokreni();
                Label naslov = new Label("Naslov");
                naslov.getStyleClass().add("naslov-ekrana");
                Stage prozor = new Stage();
                Alert dijalog = new Alert(Alert.AlertType.INFORMATION, "Poruka");
                try {
                    prozor.setScene(new Scene(new StackPane(naslov), 200, 100));
                    prozor.show();
                    assertEquals(Color.web("#0f172a"), boja(naslov));

                    manager.promijeni(Tema.DARK);
                    assertEquals(Color.web("#f1f5f9"), boja(naslov), "Otvoren prozor se mijenja bez restarta");
                    assertEquals(Tema.DARK, new TemaManager(postavke).getTema(), "Izbor je trajno sacuvan");

                    dijalog.show();
                    assertTrue(jeTamna(dijalog.getDialogPane().getScene()), "Dijalog dobija temu sam");

                    Scene nova = new Scene(new StackPane(), 200, 100);
                    prozor.setScene(nova);
                    assertTrue(jeTamna(nova), "Nova scena (npr. nakon prijave) dobija temu");

                    manager.promijeni(Tema.LIGHT);
                    assertFalse(jeTamna(nova));
                    assertFalse(jeTamna(dijalog.getDialogPane().getScene()));
                } finally {
                    dijalog.close();
                    prozor.close();
                }
                return null;
            });
            Platform.runLater(zadatak);
            zadatak.get(30, TimeUnit.SECONDS);
        } finally {
            postavke.removeNode();
        }
    }

    private static Color boja(Label label) {
        label.getScene().getRoot().applyCss();
        return (Color) label.getTextFill();
    }

    private static boolean jeTamna(Scene scena) {
        return scena.getStylesheets().stream().anyMatch(s -> s.endsWith("dark-theme.css"));
    }
}
