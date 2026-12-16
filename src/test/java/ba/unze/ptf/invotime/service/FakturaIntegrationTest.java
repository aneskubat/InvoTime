
package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;
import ba.unze.ptf.invotime.util.DatabaseConnection;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
@EnabledIfSystemProperty(
        named = "integration.tests",
        matches = "true"
)

class FakturaIntegrationTest {

    private final FakturaService service =
            new FakturaService();

    private Faktura napraviFakturu(String broj) {

        Faktura faktura = new Faktura();

        faktura.setBrojFakture(broj);
        faktura.setFirmaId(1);
        faktura.setKlijentId(1);
        faktura.setOdjelId(1);
        faktura.setKreiraoKorisnikId(1);

        faktura.setDatumIzdavanja(
                LocalDate.of(2026, 12, 16));

        faktura.setDatumDospijeca(
                LocalDate.of(2026, 12, 31));

        faktura.setStatus("NACRT");
        faktura.setValuta("BAM");
        faktura.setNapomena("INV-14 integracijski test");

        StavkaFakture stavka = new StavkaFakture();

        stavka.setArtikalId(1);
        stavka.setNazivArtikla("Testni artikal");
        stavka.setJedinicaMjere("kom");

        stavka.setKolicina(new BigDecimal("2"));
        stavka.setJedinicnaCijena(
                new BigDecimal("100.00"));

        stavka.setPdvStopa(
                new BigDecimal("17.00"));

        faktura.setStavke(List.of(stavka));

        return faktura;
    }

    @Test
    void testNumerisanjeICuvanje() throws SQLException {

        LocalDate datum = LocalDate.of(2026, 12, 16);
        List<Long> testniId = new ArrayList<>();

        assertEquals("2026-0001",
                service.predloziSljedeciBroj(datum),
                "Test zahtijeva praznu numeraciju za 2026.");

        try {

            // Prva faktura
            Faktura f1 = napraviFakturu(null);
            testniId.add(service.kreirajFakturu(f1));

            assertEquals("2026-0001",
                    f1.getBrojFakture());

            // Druga faktura
            Faktura f2 = napraviFakturu(null);
            testniId.add(service.kreirajFakturu(f2));

            assertEquals("2026-0002",
                    f2.getBrojFakture());

            // Treca faktura
            Faktura f3 = napraviFakturu(null);
            testniId.add(service.kreirajFakturu(f3));

            assertEquals("2026-0003",
                    f3.getBrojFakture());

            assertEquals("2026-0004",
                    service.predloziSljedeciBroj(datum));

            // Rucna izmjena broja
            Faktura f4 = napraviFakturu("2026-0006");
            testniId.add(service.kreirajFakturu(f4));

            // Nastavak numeracije
            Faktura f5 = napraviFakturu(null);
            testniId.add(service.kreirajFakturu(f5));

            assertEquals("2026-0007",
                    f5.getBrojFakture());

            // Provjera duplikata
            Faktura duplikat =
                    napraviFakturu("2026-0006");

            assertThrows(IllegalArgumentException.class,
                    () -> service.kreirajFakturu(duplikat));

            // Provjera iznosa
            assertEquals(new BigDecimal("200.00"),
                    f5.getOsnovica());

            assertEquals(new BigDecimal("34.00"),
                    f5.getPdvIznos());

            assertEquals(new BigDecimal("234.00"),
                    f5.getUkupanIznos());

            // Provjera sacuvanih podataka u bazi
            Connection conn = DatabaseConnection
                    .getInstance().getConnection();

            String sql = """
                    SELECT f.broj_fakture,
                           f.ukupan_iznos,
                           s.ukupno
                    FROM fakture f
                    JOIN stavke_fakture s
                        ON f.faktura_id = s.faktura_id
                    WHERE f.faktura_id = ?
                    """;

            try (PreparedStatement ps =
                         conn.prepareStatement(sql)) {

                ps.setLong(1, f5.getFakturaId());

                try (ResultSet rs = ps.executeQuery()) {

                    assertTrue(rs.next());

                    assertEquals("2026-0007",
                            rs.getString("broj_fakture"));

                    assertEquals(new BigDecimal("234.00"),
                            rs.getBigDecimal("ukupan_iznos"));

                    assertEquals(new BigDecimal("234.00"),
                            rs.getBigDecimal("ukupno"));

                    assertFalse(rs.next());
                }
            }

            System.out.println(
                    "Numerisanje i cuvanje uspjesno!");

        } finally {

            // Brisanje iskljucivo faktura ovog testa
            Connection conn = DatabaseConnection
                    .getInstance().getConnection();

            try (PreparedStatement ps =
                         conn.prepareStatement(
                                 "DELETE FROM fakture WHERE faktura_id = ?")) {

                for (Long id : testniId) {
                    ps.setLong(1, id);
                    ps.addBatch();
                }

                ps.executeBatch();
            }
        }
    }

    @Test
    void testRollback() throws SQLException {

        Faktura faktura = napraviFakturu(null);

        String broj = service.predloziSljedeciBroj(
                faktura.getDatumIzdavanja());

        faktura.setBrojFakture(broj);

        // Namjerno postavljamo nepostojeci artikal
        faktura.getStavke().get(0)
                .setArtikalId(-1);

        assertThrows(SQLException.class,
                () -> service.kreirajFakturu(faktura));

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        String sql = """
            SELECT COUNT(*) FROM fakture
            WHERE broj_fakture = ?
            """;

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, broj);

            try (ResultSet rs = ps.executeQuery()) {

                assertTrue(rs.next());
                assertEquals(0, rs.getInt(1));
            }
        }

        assertEquals(broj,
                service.predloziSljedeciBroj(
                        faktura.getDatumIzdavanja()));

        System.out.println("Rollback uspjesan!");
    }

}
