package ba.unze.ptf.invotime.controller;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Provjerava strukturu main_layout.fxml bez pokretanja JavaFX-a,
 * tako da test prolazi i na CI serveru bez ekrana.
 */
class MainLayoutFxmlTest {

    private static final String FX_NS = "http://javafx.com/fxml";
    private static Document fxml;

    @BeforeAll
    static void ucitajFxml() throws Exception {
        try (InputStream in = MainLayoutController.class.getResourceAsStream(MainLayoutController.FXML_PUTANJA)) {
            assertNotNull(in, "Nema fajla " + MainLayoutController.FXML_PUTANJA);
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            fxml = factory.newDocumentBuilder().parse(in);
        }
    }

    @Test
    void putanjaGlavnogLayoutaJeIzPrirucnika() {
        assertEquals("/view/main_layout.fxml", MainLayoutController.FXML_PUTANJA);
    }

    @Test
    void stariMainViewJeZamijenjenMainLayoutom() {
        assertNull(MainLayoutController.class.getResource("/view/main-view.fxml"),
                "main-view.fxml je zamijenjen sa main_layout.fxml (INV-10)");
    }

    @Test
    void layoutKoristiMainLayoutController() {
        String kontroler = fxml.getDocumentElement().getAttributeNS(FX_NS, "controller");
        assertEquals(MainLayoutController.class.getName(), kontroler);
    }

    @Test
    void layoutImaSadrzajINaslovEkrana() {
        Set<String> fxIds = fxIdovi();
        assertTrue(fxIds.contains("sadrzaj"), "Nedostaje fx:id=sadrzaj");
        assertTrue(fxIds.contains("naslovEkrana"), "Nedostaje fx:id=naslovEkrana");
        assertTrue(fxIds.contains("meni"), "Nedostaje fx:id=meni");
    }

    @Test
    void layoutImaPodatkeOKorisnikuIOdjavu() {
        Set<String> fxIds = fxIdovi();
        assertTrue(fxIds.contains("korisnikInfo"), "Nedostaje fx:id=korisnikInfo");
        assertTrue(fxIds.contains("btnOdjava"), "Nedostaje fx:id=btnOdjava");
    }

    /** INV-22 */
    @Test
    void zaglavljeImaZvonoIListuObavijesti() {
        Set<String> fxIds = fxIdovi();
        for (String id : new String[] {"btnZvono", "brojObavijesti", "panelObavijesti", "listaObavijesti"}) {
            assertTrue(fxIds.contains(id), "Nedostaje fx:id=" + id);
        }
    }

    @Test
    void meniImaSekcijeKaoAnesovRbacMeni() {
        Set<String> fxIds = fxIdovi();
        assertTrue(fxIds.contains("sekcijaMojProfil"));
        assertTrue(fxIds.contains("sekcijaFakturisanje"));
        assertTrue(fxIds.contains("sekcijaAdministracija"));
    }

    @Test
    void bocniMeniImaDugmeZaSvakiEkran() {
        Set<String> userData = new HashSet<>();
        NodeList dugmad = fxml.getElementsByTagName("Button");
        for (int i = 0; i < dugmad.getLength(); i++) {
            userData.add(((Element) dugmad.item(i)).getAttribute("userData"));
        }
        for (Ekran ekran : Ekran.values()) {
            assertTrue(userData.contains(ekran.name()), "Nema dugmeta za " + ekran);
        }
    }

    @Test
    void temuPostavljaTemaManagerANeLayout() {
        assertEquals("", fxml.getDocumentElement().getAttribute("stylesheets"),
                "Stil vezan za layout bi imao prednost nad tamnom temom (INV-24)");
        assertNotNull(MainLayoutController.class.getResource("/css/light-theme.css"));
        assertNotNull(MainLayoutController.class.getResource("/css/dark-theme.css"));
    }

    private Set<String> fxIdovi() {
        Set<String> ids = new HashSet<>();
        NodeList svi = fxml.getElementsByTagName("*");
        for (int i = 0; i < svi.getLength(); i++) {
            Node id = svi.item(i).getAttributes().getNamedItemNS(FX_NS, "id");
            if (id != null) {
                ids.add(id.getNodeValue());
            }
        }
        return ids;
    }
}
