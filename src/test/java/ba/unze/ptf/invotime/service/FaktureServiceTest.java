
package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FakturaServiceTest {

    private final FakturaService service =
            new FakturaService();

    @Test
    void testGenerisanjeBrojaFakture() {

        assertEquals("2026-0001",
                service.generisiBrojFakture(2026, 1));

        assertEquals("2026-0007",
                service.generisiBrojFakture(2026, 7));
    }

    @Test
    void testNovaGodina() {

        assertEquals("2027-0001",
                service.generisiBrojFakture(2027, 1));
    }

    @Test
    void testNeispravanRedniBroj() {

        assertThrows(IllegalArgumentException.class,
                () -> service.generisiBrojFakture(2026, 0));

        assertThrows(IllegalArgumentException.class,
                () -> service.generisiBrojFakture(2026, 10000));
    }

    @Test
    void testObracunOsnovice() {

        BigDecimal rezultat = service.izracunajOsnovicu(
                new BigDecimal("5"),
                new BigDecimal("100.00"));

        assertEquals(new BigDecimal("500.00"), rezultat);
    }

    @Test
    void testObracunPdv() {

        BigDecimal rezultat = service.izracunajPdv(
                new BigDecimal("500.00"));

        assertEquals(new BigDecimal("85.00"), rezultat);
    }

    @Test
    void testUkupanIznos() {

        BigDecimal rezultat = service.izracunajUkupno(
                new BigDecimal("500.00"));

        assertEquals(new BigDecimal("585.00"), rezultat);
    }

    @Test
    void testNegativnaCijena() {

        assertThrows(IllegalArgumentException.class,
                () -> service.izracunajOsnovicu(
                        new BigDecimal("5"),
                        new BigDecimal("-10")));
    }

    @Test
    void testNeispravnaKolicina() {

        assertThrows(IllegalArgumentException.class,
                () -> service.izracunajOsnovicu(
                        BigDecimal.ZERO,
                        new BigDecimal("100")));
    }

    @Test
    void testObracunViseStavki() {

        StavkaFakture stavka1 = new StavkaFakture();
        stavka1.setKolicina(new BigDecimal("10"));
        stavka1.setJedinicnaCijena(new BigDecimal("25.00"));

        StavkaFakture stavka2 = new StavkaFakture();
        stavka2.setKolicina(new BigDecimal("2"));
        stavka2.setJedinicnaCijena(new BigDecimal("50.00"));

        Faktura faktura = new Faktura();
        faktura.setStavke(List.of(stavka1, stavka2));

        service.obracunajFakturu(faktura);

        assertEquals(new BigDecimal("350.00"),
                faktura.getOsnovica());

        assertEquals(new BigDecimal("59.50"),
                faktura.getPdvIznos());

        assertEquals(new BigDecimal("409.50"),
                faktura.getUkupanIznos());

        assertEquals(1, stavka1.getRedniBroj());
        assertEquals(2, stavka2.getRedniBroj());
    }

    @Test
    void testPraznaFaktura() {

        Faktura faktura = new Faktura();

        assertThrows(IllegalArgumentException.class,
                () -> service.obracunajFakturu(faktura));
    }

    @Test
    void testZaokruzivanjePdv() {

        BigDecimal rezultat = service.izracunajPdv(
                new BigDecimal("19.99"));

        assertEquals(new BigDecimal("3.40"), rezultat);
    }

    @Test
    void testStavkaBezPdv() {

        StavkaFakture stavka = new StavkaFakture();

        stavka.setKolicina(new BigDecimal("2"));
        stavka.setJedinicnaCijena(new BigDecimal("50.00"));
        stavka.setPdvStopa(BigDecimal.ZERO);

        service.obracunajStavku(stavka);

        assertEquals(new BigDecimal("100.00"),
                stavka.getUkupno());

        assertEquals(new BigDecimal("0.00"),
                stavka.getPdvIznos());
    }
}
