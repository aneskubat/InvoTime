package ba.unze.ptf.invotime.model;

import ba.unze.ptf.invotime.dao.NfcKarticaDAO;
import ba.unze.ptf.invotime.dao.NfcKarticaDAO.Dodjela;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.util.SessionManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NfcKarticaTest {

    private NfcKartica kartica(int zaposlenikId, String imePrezime, boolean aktivna) {
        NfcKartica k = new NfcKartica();
        k.setZaposlenikId(zaposlenikId);
        k.setZaposlenikImePrezime(imePrezime);
        k.setUid("04A1B2C3");
        k.setAktivna(aktivna);
        return k;
    }

    @Test void normalizujeRazmakeDvotackeIMalaSlova() {
        assertEquals("04A1B2C3", NfcKarticaDAO.normalizujUid(" 04:a1 b2-c3 "));
    }

    @Test void odbijaNeHexZnakove() {
        assertThrows(IllegalArgumentException.class, () -> NfcKarticaDAO.normalizujUid("04G1"));
    }

    @Test void odbijaPrazanUid() {
        assertThrows(IllegalArgumentException.class, () -> NfcKarticaDAO.normalizujUid("  "));
        assertThrows(IllegalArgumentException.class, () -> NfcKarticaDAO.normalizujUid(null));
    }

    @Test void odbijaPrekratakUid() {
        assertThrows(IllegalArgumentException.class, () -> NfcKarticaDAO.normalizujUid("0A1"));
    }

    @Test void odbijaPredugUid() {
        assertThrows(IllegalArgumentException.class, () -> NfcKarticaDAO.normalizujUid("A".repeat(65)));
    }

    @Test void prihvataUidOd64Znaka() {
        assertEquals("A".repeat(64), NfcKarticaDAO.normalizujUid("a".repeat(64)));
    }

    @Test void novaKarticaKadUidNePostoji() {
        assertEquals(Dodjela.NOVA, NfcKarticaDAO.odluciDodjelu(null, 3));
    }

    @Test void odbijaUidDrugogRadnika() {
        NfcKartica postojeca = kartica(7, "Emina Mujic", false);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> NfcKarticaDAO.odluciDodjelu(postojeca, 3));
        assertTrue(e.getMessage().contains("Emina Mujic"), e.getMessage());
    }

    @Test void odbijaVecAktivnuKarticuIstogRadnika() {
        assertThrows(IllegalArgumentException.class,
                () -> NfcKarticaDAO.odluciDodjelu(kartica(3, "Amir Hodzic", true), 3));
    }

    @Test void ponovoAktiviraStaruKarticuIstogRadnika() {
        assertEquals(Dodjela.PONOVO_AKTIVIRANA,
                NfcKarticaDAO.odluciDodjelu(kartica(3, "Amir Hodzic", false), 3));
    }

    @Test void daoTraziPrijavu() {
        SessionManager.getInstance().odjavi();
        assertThrows(AccessDeniedException.class, () -> new NfcKarticaDAO().dohvatiSve());
    }
}
