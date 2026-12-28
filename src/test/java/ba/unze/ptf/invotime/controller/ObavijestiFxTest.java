package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.Obavijest;
import ba.unze.ptf.invotime.util.SessionManager;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** INV-22: zvono i panel u glavnom prozoru sa pravim JavaFX-om (na CI serveru bez ekrana se preskace). */
class ObavijestiFxTest {

    @BeforeAll
    static void pokreniJavaFx() {
        ZaposleniciControllerFxTest.pokreniJavaFx();
    }

    @AfterEach
    void odjava() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void panelSeOtvaraNakonPrijaveSamoAkoImaUpozorenja() throws Exception {
        Korisnik admin = new Korisnik();
        admin.setIme("Admin");
        admin.setPrezime("Test");
        admin.setUlogaNaziv("ADMIN");
        admin.setAktivan(true);
        admin.setZaposlenikAktivan(true);
        SessionManager.getInstance().prijavi(admin);

        ZaposleniciControllerFxTest.naFxNiti(() -> {
            FXMLLoader loader = new FXMLLoader(
                    MainLayoutController.class.getResource(MainLayoutController.FXML_PUTANJA));
            Parent root = loader.load();
            Scene scena = new Scene(root, 1200, 750);
            MainLayoutController kontroler = loader.getController();
            VBox panel = (VBox) loader.getNamespace().get("panelObavijesti");
            VBox lista = (VBox) loader.getNamespace().get("listaObavijesti");
            Label broj = (Label) loader.getNamespace().get("brojObavijesti");
            Label naslov = (Label) loader.getNamespace().get("naslovEkrana");
            Button zvono = (Button) loader.getNamespace().get("btnZvono");

            kontroler.prikaziObavijesti(List.of());
            kontroler.prikaziObavijestiNakonPrijave();
            assertFalse(panel.isVisible());
            assertFalse(broj.isVisible());

            kontroler.prikaziObavijesti(List.of(
                    new Obavijest(Obavijest.Tip.NEDOSTAJE_ODJAVA, 8, "Nedostaje odjava: Amir Hodžić",
                            "Metalne konstrukcije · dolazak 17.12.2026 07:00"),
                    new Obavijest(Obavijest.Tip.DOSPJELA_FAKTURA, 5, "Dospjela faktura 7/2026: Udruženje za sport i rekreaciju Željezara Zenica",
                            "Rok 15.12.2026 · kasni 3 dana · neplaćeno 1170.00 KM")));
            kontroler.prikaziObavijestiNakonPrijave();
            assertTrue(panel.isVisible());
            assertEquals("2", broj.getText());
            root.applyCss();
            root.layout();
            //SLIKA
            for (Node stavka : lista.getChildren()) {
                double visina = ((Button) stavka).getHeight();
                assertTrue(visina > 30 && visina < 90, "Stavka mora biti visoka koliko i tekst: " + visina);
            }

            ((Button) lista.getChildren().get(0)).fire();
            assertEquals(Ekran.SVE_SMJENE.getNaslov(), naslov.getText());
            assertFalse(panel.isVisible(), "Panel se zatvara kad se otvori upozorenje");

            zvono.fire();
            assertTrue(panel.isVisible());
            zvono.fire();
            assertFalse(panel.isVisible());
            return null;
        });
    }
}
