
package ba.unze.ptf.invotime.service;

import java.time.LocalDate;
import java.util.Map;

public final class ObracunRadnihSati {

    public static final long REDOVNI_MINUTI_DNEVNO = 8 * 60;

    private ObracunRadnihSati() {
    }

    public record Rezultat(
            long radniDani,
            long redovniMinuti,
            long prekovremeniMinuti
    ) {
        public long ukupnoMinuti() {
            return redovniMinuti + prekovremeniMinuti;
        }
    }

    public static Rezultat obracunaj(
            Map<LocalDate, Long> minutePoDanu) {

        if (minutePoDanu == null || minutePoDanu.isEmpty()) {
            return new Rezultat(0, 0, 0);
        }

        long radniDani = 0;
        long redovni = 0;
        long prekovremeni = 0;

        for (long minute : minutePoDanu.values()) {

            if (minute <= 0) {
                continue;
            }

            radniDani++;

            redovni += Math.min(
                    minute,
                    REDOVNI_MINUTI_DNEVNO
            );

            prekovremeni += Math.max(
                    0,
                    minute - REDOVNI_MINUTI_DNEVNO
            );
        }

        return new Rezultat(
                radniDani,
                redovni,
                prekovremeni
        );
    }
}
