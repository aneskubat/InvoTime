package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Odjel;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Zajednicka pretraga, filtriranje i sortiranje tabela (INV-20).
 * Izvorna lista je omotana u {@link FilteredList}, a ona u {@link SortedList} vezanu za zaglavlje tabele.
 */
public final class TabelaFilter {

    public static final String SVI_STATUSI = "Svi statusi";
    public static final String SVI_TIPOVI = "Svi tipovi";
    public static final String AKTIVAN = "Aktivan";
    public static final String NEAKTIVAN = "Neaktivan";

    private static final String AKCIJA_ODABIRA = "invotime.akcijaOdabira";
    private static final String FILTRIRANJE_U_TOKU = "invotime.filtriranjeUToku";

    private TabelaFilter() { }

    // ---- Povezivanje sa tabelom ----

    /** Postavlja u tabelu izvor -> FilteredList -> SortedList i vraca FilteredList za postavljanje uslova. */
    public static <T> FilteredList<T> povezi(TableView<T> tabela, ObservableList<T> izvor) {
        FilteredList<T> filtrirana = new FilteredList<>(izvor, red -> true);
        SortedList<T> sortirana = new SortedList<>(filtrirana);
        sortirana.comparatorProperty().bind(tabela.comparatorProperty());
        tabela.setItems(sortirana);
        return filtrirana;
    }

    /**
     * Reaguje na promjenu odabranog reda. Dok se filter primjenjuje, JavaFX privremeno pomjera odabir na
     * susjedne redove; te medjukorake akcija ne dobija, inace bi se nesacuvan unos u formi izgubio.
     */
    public static <T> void naOdabir(TableView<T> tabela, Consumer<T> akcija) {
        tabela.getProperties().put(AKCIJA_ODABIRA, akcija);
        tabela.getSelectionModel().selectedItemProperty().addListener((o, stari, novi) -> {
            if (!tabela.getProperties().containsKey(FILTRIRANJE_U_TOKU)) akcija.accept(novi);
        });
    }

    /**
     * Primjenjuje uslov i cuva odabrani red. Ako odabrani red vise nije vidljiv, odabir se ponistava,
     * da forma ne ostane vezana za red koji korisnik ne vidi niti predje na susjedni red.
     */
    public static <T> void primijeni(TableView<T> tabela, FilteredList<T> lista, Predicate<T> uslov) {
        T odabrani = tabela.getSelectionModel().getSelectedItem();
        tabela.getProperties().put(FILTRIRANJE_U_TOKU, true);
        try {
            lista.setPredicate(uslov);
            if (odabrani == null) return;
            tabela.getSelectionModel().clearSelection();
            if (lista.contains(odabrani)) {
                tabela.getSelectionModel().select(odabrani);
                return;
            }
        } finally {
            tabela.getProperties().remove(FILTRIRANJE_U_TOKU);
        }
        @SuppressWarnings("unchecked")
        Consumer<T> akcija = (Consumer<T>) tabela.getProperties().get(AKCIJA_ODABIRA);
        if (akcija != null) akcija.accept(null);
    }

    /** Kolona koja prikazuje formatiran tekst, a sortira se po stvarnoj vrijednosti (datum, iznos). */
    public static <T, V> void kolona(TableColumn<T, V> kolona, Function<T, V> vrijednost, Function<V, String> format) {
        kolona.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(vrijednost.apply(c.getValue())));
        kolona.setCellFactory(k -> new TableCell<>() {
            @Override
            protected void updateItem(V v, boolean prazno) {
                super.updateItem(v, prazno);
                setText(prazno ? null : format.apply(v));
            }
        });
    }

    // ---- Uslovi ----

    /**
     * Svaka rijec upita mora biti sadrzana u bar jednom polju, bez obzira na velika/mala slova i
     * dijakritike ("celik" nalazi "Čelik"). Prazan upit odgovara svemu.
     */
    public static boolean tekst(String upit, String... polja) {
        for (String rijec : normalizuj(upit).split("\\s+")) {
            boolean pronadjena = rijec.isEmpty();
            for (String polje : polja) {
                pronadjena = pronadjena || normalizuj(polje).contains(rijec);
            }
            if (!pronadjena) return false;
        }
        return true;
    }

    /** Raspon je ukljucujuci; granica {@code null} se ne provjerava. */
    public static boolean uRasponu(LocalDate datum, LocalDate od, LocalDate doDatuma) {
        if (od == null && doDatuma == null) return true;
        if (datum == null) return false;
        return (od == null || !datum.isBefore(od)) && (doDatuma == null || !datum.isAfter(doDatuma));
    }

    /** Raspon u kojem je pocetak poslije kraja. */
    public static boolean neispravanRaspon(LocalDate od, LocalDate doDatuma) {
        return od != null && doDatuma != null && od.isAfter(doDatuma);
    }

    /** Izbor iz padajuce liste; {@code null} i stavke "Svi ..." znace da se ne filtrira. */
    public static boolean izbor(String odabrano, String vrijednost) {
        return odabrano == null || SVI_STATUSI.equals(odabrano) || SVI_TIPOVI.equals(odabrano)
                || odabrano.equals(vrijednost);
    }

    /** Filter po odjelu; {@code null} i stavka "Svi odjeli" (id 0) znace da se ne filtrira. */
    public static boolean odjel(Odjel odabrani, int odjelId) {
        return odabrani == null || odabrani.getOdjelId() == 0 || odabrani.getOdjelId() == odjelId;
    }

    public static String aktivnost(boolean aktivan) {
        return aktivan ? AKTIVAN : NEAKTIVAN;
    }

    /** Lista za padajuci filter: "Svi odjeli" na pocetku, zatim odjeli iz baze. */
    public static List<Odjel> saSvimOdjelima(List<Odjel> odjeli) {
        Odjel svi = new Odjel();
        svi.setNaziv("Svi odjeli");
        List<Odjel> lista = new ArrayList<>();
        lista.add(svi);
        lista.addAll(odjeli);
        return lista;
    }

    static String normalizuj(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('đ', 'd');
    }
}
