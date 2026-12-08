package ba.unze.ptf.invotime.model;

import ba.unze.ptf.invotime.dao.KlijentDAO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KlijentValidacijaTest {
    private Klijent primjer() {
        Klijent k = new Klijent();
        k.setNaziv("Demo klijent");
        k.setDrzava("Bosna i Hercegovina");
        return k;
    }

    @Test void prihvataKlijentaBezNeobaveznihPodataka() {
        assertDoesNotThrow(() -> KlijentDAO.validiraj(primjer()));
    }

    @Test void odbijaNeispravanJib() {
        Klijent k = primjer(); k.setJib("123");
        assertThrows(IllegalArgumentException.class, () -> KlijentDAO.validiraj(k));
    }

    @Test void odbijaNeispravanPdv() {
        Klijent k = primjer(); k.setPdvBroj("123456");
        assertThrows(IllegalArgumentException.class, () -> KlijentDAO.validiraj(k));
    }

    @Test void odbijaNeispravanEmail() {
        Klijent k = primjer(); k.setEmail("nije-email");
        assertThrows(IllegalArgumentException.class, () -> KlijentDAO.validiraj(k));
    }

    @Test void odbijaPrazanNaziv() {
        Klijent k = primjer(); k.setNaziv(" ");
        assertThrows(IllegalArgumentException.class, () -> KlijentDAO.validiraj(k));
    }
}
