package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.util.TemaManager.Tema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** INV-24: pamcenje teme i uskladjenost stilskih fajlova (bez pokretanja JavaFX-a). */
class TemaManagerTest {

    /** Klase koje u obje teme namjerno imaju istu boju (tamni meni, dugmad sa bijelim tekstom, crvena znacka). */
    private static final Set<String> ISTE_U_OBJE_TEME = Set.of(
            "meni-logo", "meni-firma", "meni-separator", "line", "meni-dugme", "odjava", "meni-scroll", "viewport",
            "meni-korisnik", "scroll-bar", "thumb", "nfc-primarno-dugme", "backup-opasno-dugme",
            "zvono-broj", "obavijesti-scroll", "obavijest-faktura");

    private Preferences postavke;

    @BeforeEach
    void pripremi() {
        postavke = Preferences.userRoot().node("ba/unze/ptf/invotime-test-" + System.nanoTime());
    }

    @AfterEach
    void obrisi() throws BackingStoreException {
        postavke.removeNode();
    }

    @Test
    void podrazumijevanaTemaJeSvijetla() {
        assertEquals(Tema.LIGHT, new TemaManager(postavke).getTema());
    }

    @Test
    void neispravnaVrijednostSeZanemaruje() {
        postavke.put(TemaManager.KLJUC, "PLAVA");
        assertEquals(Tema.LIGHT, new TemaManager(postavke).getTema());
    }

    @Test
    void sacuvanaTemaVrijediPriSljedecemPokretanju() {
        postavke.put(TemaManager.KLJUC, Tema.DARK.name());
        assertEquals(Tema.DARK, new TemaManager(postavke).getTema());
    }

    @Test
    void svakaObojenaKlasaImaTamnuVerziju() throws IOException {
        Set<String> nedostaju = obojeneKlase("/css/light-theme.css");
        nedostaju.removeAll(obojeneKlase("/css/dark-theme.css"));
        nedostaju.removeAll(ISTE_U_OBJE_TEME);
        assertEquals(Set.of(), nedostaju, "Klase sa bojom samo u light-theme.css");
    }

    private static Set<String> obojeneKlase(String putanja) throws IOException {
        String css;
        try (InputStream in = TemaManager.class.getResourceAsStream(putanja)) {
            assertNotNull(in, "Nema " + putanja);
            css = new String(in.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?s)/\\*.*?\\*/", "");
        }
        Set<String> klase = new TreeSet<>();
        Matcher pravilo = Pattern.compile("([^{}]+)\\{([^}]*)}").matcher(css);
        while (pravilo.find()) {
            if (!pravilo.group(2).contains("#")) continue;
            Matcher klasa = Pattern.compile("\\.([a-z][a-z-]*)").matcher(pravilo.group(1));
            while (klasa.find()) klase.add(klasa.group(1));
        }
        return klase;
    }
}
