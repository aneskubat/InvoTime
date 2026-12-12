package ba.unze.ptf.invotime.controller;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Provjerava FXML ekrana iz INV-11 bez pokretanja JavaFX-a (radi i na CI serveru bez ekrana).
 */
class ZaposleniciNfcFxmlTest {

    private static final String FX_NS = "http://javafx.com/fxml";

    @Test
    void ekraniZaposleniciINfcImajuFxml() {
        assertTrue(Ekran.ZAPOSLENICI.imaFxml(), "Nema " + Ekran.ZAPOSLENICI.getFxmlPutanja());
        assertTrue(Ekran.NFC_KARTICE.imaFxml(), "Nema " + Ekran.NFC_KARTICE.getFxmlPutanja());
    }

    @Test
    void nfcKarticeKoristiSvojKontroler() throws Exception {
        assertEquals(NfcKarticeController.class.getName(), kontroler(Ekran.NFC_KARTICE));
    }

    @Test
    void nfcKarticeImaSvaPolja() throws Exception {
        Set<String> ids = fxIdovi(Ekran.NFC_KARTICE);
        for (String id : new String[] {"tabela", "colUid", "colZaposlenik", "colDatumDodjele", "colStatus",
                "colDatumDeaktivacije", "zaposlenik", "uid", "btnDeaktiviraj", "poruka"}) {
            assertTrue(ids.contains(id), "Nedostaje fx:id=" + id);
        }
    }

    @Test
    void nfcKarticeNemaInlineStilova() throws Exception {
        assertNemaInlineStilova(Ekran.NFC_KARTICE);
    }

    @Test
    void zaposleniciKoristiSvojKontroler() throws Exception {
        assertEquals(ZaposleniciController.class.getName(), kontroler(Ekran.ZAPOSLENICI));
    }

    @Test
    void zaposleniciImaSvaPoljaForme() throws Exception {
        Set<String> ids = fxIdovi(Ekran.ZAPOSLENICI);
        for (String id : new String[] {"tabela", "colIme", "colPrezime", "colPozicija", "colSatnica", "colOdjel",
                "colDatumZaposlenja", "colNfcUid", "colStatus", "ime", "prezime", "pozicija", "satnica", "odjel",
                "email", "telefon", "datumZaposlenja", "btnAktivnost", "poruka"}) {
            assertTrue(ids.contains(id), "Nedostaje fx:id=" + id);
        }
    }

    @Test
    void zaposleniciNemaInlineStilova() throws Exception {
        assertNemaInlineStilova(Ekran.ZAPOSLENICI);
    }

    static Document ucitaj(Ekran ekran) throws Exception {
        try (InputStream in = Ekran.class.getResourceAsStream(ekran.getFxmlPutanja())) {
            assertNotNull(in, "Nema fajla " + ekran.getFxmlPutanja());
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            return factory.newDocumentBuilder().parse(in);
        }
    }

    static String kontroler(Ekran ekran) throws Exception {
        return ucitaj(ekran).getDocumentElement().getAttributeNS(FX_NS, "controller");
    }

    static Set<String> fxIdovi(Ekran ekran) throws Exception {
        Set<String> ids = new HashSet<>();
        NodeList svi = ucitaj(ekran).getElementsByTagName("*");
        for (int i = 0; i < svi.getLength(); i++) {
            String id = ((Element) svi.item(i)).getAttributeNS(FX_NS, "id");
            if (!id.isEmpty()) ids.add(id);
        }
        return ids;
    }

    static void assertNemaInlineStilova(Ekran ekran) throws Exception {
        NodeList svi = ucitaj(ekran).getElementsByTagName("*");
        for (int i = 0; i < svi.getLength(); i++) {
            Element e = (Element) svi.item(i);
            assertFalse(e.hasAttribute("style"), ekran + ": inline style na <" + e.getTagName() + ">, koristi CSS klasu");
        }
    }
}
