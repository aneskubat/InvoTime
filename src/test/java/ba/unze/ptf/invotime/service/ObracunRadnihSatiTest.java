
package ba.unze.ptf.invotime.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ObracunRadnihSatiTest {

    @Test
    void obracunavaRedovneIPrekovremeneSate() {

        Map<LocalDate, Long> sati = new LinkedHashMap<>();

        sati.put(LocalDate.of(2026, 12, 1), 600L);
        sati.put(LocalDate.of(2026, 12, 2), 420L);
        sati.put(LocalDate.of(2026, 12, 3), 540L);

        ObracunRadnihSati.Rezultat rezultat =
                ObracunRadnihSati.obracunaj(sati);

        assertEquals(3, rezultat.radniDani());

        assertEquals(1380, rezultat.redovniMinuti());

        assertEquals(180, rezultat.prekovremeniMinuti());

        assertEquals(1560, rezultat.ukupnoMinuti());
    }

    @Test
    void danBezRadnihSatiSeNeRacuna() {

        Map<LocalDate, Long> sati = new LinkedHashMap<>();

        sati.put(LocalDate.of(2026, 12, 1), 480L);
        sati.put(LocalDate.of(2026, 12, 2), 0L);

        ObracunRadnihSati.Rezultat rezultat =
                ObracunRadnihSati.obracunaj(sati);

        assertEquals(1, rezultat.radniDani());
        assertEquals(480, rezultat.redovniMinuti());
        assertEquals(0, rezultat.prekovremeniMinuti());
    }

    @Test
    void prazanIzvjestajVracaNule() {

        ObracunRadnihSati.Rezultat rezultat =
                ObracunRadnihSati.obracunaj(Map.of());

        assertEquals(0, rezultat.radniDani());
        assertEquals(0, rezultat.redovniMinuti());
        assertEquals(0, rezultat.prekovremeniMinuti());
    }

    @Test
    void prekovremeniSeRacunajuPoSvакомDanu() {

        Map<LocalDate, Long> sati = Map.of(
                LocalDate.of(2026, 12, 1), 600L,
                LocalDate.of(2026, 12, 2), 360L
        );

        ObracunRadnihSati.Rezultat rezultat =
                ObracunRadnihSati.obracunaj(sati);

        assertEquals(840, rezultat.redovniMinuti());
        assertEquals(120, rezultat.prekovremeniMinuti());
        assertEquals(960, rezultat.ukupnoMinuti());
    }
}
