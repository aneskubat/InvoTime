package ba.unze.ptf.invotime.util;

import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.stage.PopupWindow;
import javafx.stage.Window;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * Svijetla i tamna tema (INV-24). Tema se primjenjuje na sve otvorene prozore i na svaki koji se kasnije otvori
 * (glavni prozor, forma fakture, dijalozi), pa ekrani i Alert-i ne moraju sami ucitavati stilove.
 * Izbor se cuva u Java Preferences, za korisnika racunara, i vrijedi vec na ekranu za prijavu.
 */
public final class TemaManager {

    public enum Tema { LIGHT, DARK }

    static final String KLJUC = "tema";
    private static final String SVIJETLA_CSS = "/css/light-theme.css";
    /** Ucitava se preko svijetle: sadrzi samo boje, a raspored i velicine ostaju u light-theme.css. */
    private static final String TAMNA_CSS = "/css/dark-theme.css";

    private static final TemaManager INSTANCA =
            new TemaManager(Preferences.userRoot().node("ba/unze/ptf/invotime"));

    private final Preferences postavke;
    private final ChangeListener<Scene> naNovuScenu = (o, stara, nova) -> primijeni(nova);
    private Tema tema;
    private boolean pokrenut;

    TemaManager(Preferences postavke) {
        this.postavke = postavke;
        this.tema = procitaj(postavke);
    }

    public static TemaManager getInstance() {
        return INSTANCA;
    }

    public Tema getTema() {
        return tema;
    }

    /** Poziva se jednom, pri pokretanju aplikacije, na JavaFX niti. */
    public void pokreni() {
        if (pokrenut) return;
        pokrenut = true;
        Window.getWindows().forEach(this::prati);
        Window.getWindows().addListener((ListChangeListener<Window>) promjena -> {
            while (promjena.next()) {
                promjena.getRemoved().forEach(w -> w.sceneProperty().removeListener(naNovuScenu));
                promjena.getAddedSubList().forEach(this::prati);
            }
        });
    }

    /** Mijenja temu svih otvorenih prozora odmah i trajno pamti izbor. */
    public void promijeni(Tema nova) {
        tema = nova;
        postavke.put(KLJUC, nova.name());
        try {
            postavke.flush();
        } catch (BackingStoreException e) {
            System.err.println("Tema nije trajno sačuvana: " + e.getMessage());
        }
        for (Window prozor : Window.getWindows()) {
            if (!(prozor instanceof PopupWindow)) primijeni(prozor.getScene());
        }
    }

    public void primijeni(Scene scena) {
        if (scena == null) return;
        ObservableList<String> stilovi = scena.getStylesheets();
        String svijetla = url(SVIJETLA_CSS);
        String tamna = url(TAMNA_CSS);
        if (!stilovi.contains(svijetla)) stilovi.add(0, svijetla);
        if (tema == Tema.LIGHT) {
            stilovi.remove(tamna);
        } else if (!stilovi.contains(tamna)) {
            stilovi.add(tamna);
        }
    }

    /** Padajuce liste i kalendari (PopupWindow) stilove preuzimaju od prozora iz kojeg su otvoreni. */
    private void prati(Window prozor) {
        if (prozor instanceof PopupWindow) return;
        prozor.sceneProperty().removeListener(naNovuScenu);
        prozor.sceneProperty().addListener(naNovuScenu);
        primijeni(prozor.getScene());
    }

    private static Tema procitaj(Preferences postavke) {
        try {
            return Tema.valueOf(postavke.get(KLJUC, Tema.LIGHT.name()));
        } catch (IllegalArgumentException e) {
            return Tema.LIGHT;
        }
    }

    private static String url(String putanja) {
        return TemaManager.class.getResource(putanja).toExternalForm();
    }
}
