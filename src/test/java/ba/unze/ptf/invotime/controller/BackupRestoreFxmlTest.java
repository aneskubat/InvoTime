package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.security.Permisija;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Provjerava strukturu backup-restore.fxml i RBAC konfiguraciju ekrana bez pokretanja JavaFX-a (INV-23).
 */
class BackupRestoreFxmlTest {

    private static final String FX_NS = "http://javafx.com/fxml";
    private static Document fxml;

    @BeforeAll
    static void ucitajFxml() throws Exception {
        try (InputStream in = BackupRestoreController.class.getResourceAsStream(Ekran.BACKUP_RESTORE.getFxmlPutanja())) {
            assertNotNull(in, "Nedostaje FXML fajl " + Ekran.BACKUP_RESTORE.getFxmlPutanja());
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            fxml = factory.newDocumentBuilder().parse(in);
        }
    }

    @Test
    void ekranBackupRestoreImaFxmlIPermisiju() {
        assertEquals("/view/backup-restore.fxml", Ekran.BACKUP_RESTORE.getFxmlPutanja());
        assertEquals(Permisija.BACKUP_RESTORE, Ekran.BACKUP_RESTORE.getPermisija());
        assertEquals("INV-23", Ekran.BACKUP_RESTORE.getZadatak());
        assertTrue(Ekran.BACKUP_RESTORE.imaFxml());
    }

    @Test
    void fxmlKoristiBackupRestoreController() {
        String kontroler = fxml.getDocumentElement().getAttributeNS(FX_NS, "controller");
        assertEquals(BackupRestoreController.class.getName(), kontroler);
    }

    @Test
    void fxmlImaDugmadStatusITabeluEvidencije() {
        Set<String> fxIds = new HashSet<>();
        NodeList svi = fxml.getElementsByTagName("*");
        for (int i = 0; i < svi.getLength(); i++) {
            Node id = svi.item(i).getAttributes().getNamedItemNS(FX_NS, "id");
            if (id != null) {
                fxIds.add(id.getNodeValue());
            }
        }
        assertTrue(fxIds.contains("btnKreirajBackup"), "Nedostaje btnKreirajBackup");
        assertTrue(fxIds.contains("btnPokreniRestore"), "Nedostaje btnPokreniRestore");
        assertTrue(fxIds.contains("panelStatus"), "Nedostaje panelStatus");
        assertTrue(fxIds.contains("lblStatusPoruka"), "Nedostaje lblStatusPoruka");
        assertTrue(fxIds.contains("tabelaEvidencije"), "Nedostaje tabelaEvidencije");
    }
}