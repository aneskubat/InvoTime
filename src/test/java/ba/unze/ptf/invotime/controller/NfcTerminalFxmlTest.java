package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.security.Permisija;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NfcTerminalFxmlTest {

    @Test
    void ekranNfcTerminalImaFxmlIPermisiju() {
        assertEquals("/view/nfc-terminal.fxml", Ekran.NFC_TERMINAL.getFxmlPutanja());
        assertEquals(Permisija.NFC_TERMINAL_PRISTUP, Ekran.NFC_TERMINAL.getPermisija());
        assertEquals("INV-17", Ekran.NFC_TERMINAL.getZadatak());
        assertTrue(Ekran.NFC_TERMINAL.imaFxml(), "FXML fajl /view/nfc-terminal.fxml mora postojati u resources/view.");
    }
}