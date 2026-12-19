package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.FilterSmjena;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** INV-18: SQL upit filtera evidencije (datum, raspon, radnik, odjel, samo na poslu) bez baze. */
class RadnaSmjenaFilterTest {

    private static final LocalDate DAN = LocalDate.of(2026, 12, 18);

    @Test
    void bezFilteraNemaUslovaNiParametara() {
        List<Object> p = new ArrayList<>();
        String sql = RadnaSmjenaDAO.sastaviUpit(new FilterSmjena(), p);
        assertTrue(p.isEmpty());
        assertFalse(sql.contains("?"));
        assertTrue(sql.contains("ORDER BY (s.vrijeme_odlaska IS NULL) DESC"), "aktivne smjene trebaju biti na vrhu");
    }

    @Test
    void jedanDanObuhvataCijeliDan() {
        FilterSmjena f = new FilterSmjena();
        f.setDatumOd(DAN);
        f.setDatumDo(DAN);
        List<Object> p = new ArrayList<>();
        String sql = RadnaSmjenaDAO.sastaviUpit(f, p);
        assertTrue(sql.contains("s.vrijeme_dolaska >= ?") && sql.contains("s.vrijeme_dolaska < ?"));
        assertEquals(List.of(DAN.atStartOfDay(), DAN.plusDays(1).atStartOfDay()), p);
    }

    @Test
    void radnikIOdjelSeDodajuRedom() {
        FilterSmjena f = new FilterSmjena();
        f.setDatumOd(DAN.minusDays(6));
        f.setDatumDo(DAN);
        f.setZaposlenikId(5);
        f.setOdjelId(2);
        List<Object> p = new ArrayList<>();
        String sql = RadnaSmjenaDAO.sastaviUpit(f, p);
        assertTrue(sql.contains("s.zaposlenik_id = ?"));
        assertTrue(sql.contains("z.odjel_id = ?"));
        assertEquals(List.of(DAN.minusDays(6).atStartOfDay(), DAN.plusDays(1).atStartOfDay(), 5, 2), p);
        assertEquals(p.size(), sql.chars().filter(c -> c == '?').count());
    }

    @Test
    void samoNaPosluIgnoriseDatum() {
        FilterSmjena f = new FilterSmjena();
        f.setDatumOd(DAN);
        f.setDatumDo(DAN);
        f.setOdjelId(1);
        f.setSamoNaPoslu(true);
        List<Object> p = new ArrayList<>();
        String sql = RadnaSmjenaDAO.sastaviUpit(f, p);
        assertTrue(sql.contains("s.vrijeme_odlaska IS NULL"));
        assertFalse(sql.contains("s.vrijeme_dolaska >= ?"));
        assertEquals(List.of(1), p);
    }

    @Test
    void datumOdPoslijeDatumaDoSeOdbija() {
        FilterSmjena f = new FilterSmjena();
        f.setDatumOd(DAN);
        f.setDatumDo(DAN.minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> RadnaSmjenaDAO.sastaviUpit(f, new ArrayList<>()));
    }

    @Test
    void nullFilterJeKaoPrazan() {
        List<Object> p = new ArrayList<>();
        assertDoesNotThrow(() -> RadnaSmjenaDAO.sastaviUpit(null, p));
        assertTrue(p.isEmpty());
    }
}
