package ba.unze.ptf.invotime.model;

import ba.unze.ptf.invotime.dao.ZaposlenikDAO;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.util.SessionManager;
import ba.unze.ptf.invotime.util.ValidationUtil;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ZaposlenikValidacijaTest {

    private Zaposlenik primjer() {
        Zaposlenik z = new Zaposlenik();
        z.setIme("Amir");
        z.setPrezime("Hodzic");
        z.setPozicija("Varilac");
        z.setSatnica(new BigDecimal("12.50"));
        z.setOdjelId(1);
        z.setDatumZaposlenja(LocalDate.of(2024, 3, 1));
        return z;
    }

    private void odbija(Zaposlenik z) {
        assertThrows(IllegalArgumentException.class, () -> ZaposlenikDAO.validiraj(z));
    }

    @Test void prihvataIspravnogZaposlenika() {
        assertDoesNotThrow(() -> ZaposlenikDAO.validiraj(primjer()));
    }

    @Test void odbijaPraznoIme() {
        Zaposlenik z = primjer(); z.setIme(" ");
        odbija(z);
    }

    @Test void odbijaPraznoPrezime() {
        Zaposlenik z = primjer(); z.setPrezime(" ");
        odbija(z);
    }

    @Test void odbijaPraznuPoziciju() {
        Zaposlenik z = primjer(); z.setPozicija(" ");
        odbija(z);
    }

    @Test void odbijaPredugoIme() {
        Zaposlenik z = primjer(); z.setIme("a".repeat(81));
        odbija(z);
    }

    @Test void odbijaPredugoPoziciju() {
        Zaposlenik z = primjer(); z.setPozicija("a".repeat(101));
        odbija(z);
    }

    @Test void odbijaNegativnuSatnicu() {
        Zaposlenik z = primjer(); z.setSatnica(new BigDecimal("-0.01"));
        odbija(z);
    }

    @Test void odbijaSatnicuBezVrijednosti() {
        Zaposlenik z = primjer(); z.setSatnica(null);
        odbija(z);
    }

    @Test void odbijaSatnicuPrekoLimitaKolone() {
        Zaposlenik z = primjer(); z.setSatnica(new BigDecimal("100000000.00"));
        odbija(z);
    }

    @Test void prihvataSatnicuNula() {
        Zaposlenik z = primjer(); z.setSatnica(BigDecimal.ZERO);
        assertDoesNotThrow(() -> ZaposlenikDAO.validiraj(z));
    }

    @Test void satnicaSaZarezomSeParsira() {
        assertEquals(new BigDecimal("12.50"), ValidationUtil.parsirajIznos("12,50"));
        assertNull(ValidationUtil.parsirajIznos("abc"));
    }

    @Test void odbijaBezOdjela() {
        Zaposlenik z = primjer(); z.setOdjelId(0);
        odbija(z);
    }

    @Test void odbijaBezDatumaZaposlenja() {
        Zaposlenik z = primjer(); z.setDatumZaposlenja(null);
        odbija(z);
    }

    @Test void odbijaNeispravanEmail() {
        Zaposlenik z = primjer(); z.setEmail("nije-email");
        odbija(z);
    }

    @Test void zabranjenoDeaktiviratiSebe() {
        Korisnik k = new Korisnik();
        k.setZaposlenikId(5);
        assertThrows(IllegalArgumentException.class, () -> ZaposlenikDAO.provjeriDaNijeSam(5, k));
        assertDoesNotThrow(() -> ZaposlenikDAO.provjeriDaNijeSam(6, k));
        assertDoesNotThrow(() -> ZaposlenikDAO.provjeriDaNijeSam(5, null));
    }

    @Test void daoTraziPrijavu() {
        SessionManager.getInstance().odjavi();
        assertThrows(AccessDeniedException.class, () -> new ZaposlenikDAO().dohvatiSve());
    }
}
