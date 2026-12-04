package ba.unze.ptf.invotime.controller;

/**
 * Ekrani koji se iz bocnog menija ucitavaju u centralni dio glavnog prozora (main_layout.fxml).
 * Svaki ekran zna svoj naslov, FXML fajl i YouTrack zadatak u kojem se izradjuje.
 */
public enum Ekran {

    DASHBOARD("Dashboard", "/view/dashboard.fxml", "INV-10"),
    ZAPOSLENICI("Zaposlenici", "/view/zaposlenici.fxml", "INV-11"),
    KLIJENTI("Klijenti", "/view/klijenti.fxml", "INV-12"),
    ARTIKLI("Artikli i usluge", "/view/artikli.fxml", "INV-13"),
    FAKTURE("Fakture", "/view/fakture.fxml", "INV-15"),
    RADNO_VRIJEME("Radno vrijeme", "/view/radno_vrijeme.fxml", "INV-18");

    private final String naslov;
    private final String fxmlPutanja;
    private final String zadatak;

    Ekran(String naslov, String fxmlPutanja, String zadatak) {
        this.naslov = naslov;
        this.fxmlPutanja = fxmlPutanja;
        this.zadatak = zadatak;
    }

    public static Ekran pocetni() {
        return DASHBOARD;
    }

    public String getNaslov() {
        return naslov;
    }

    public String getFxmlPutanja() {
        return fxmlPutanja;
    }

    public String getZadatak() {
        return zadatak;
    }

    /** Da li je FXML ovog ekrana vec dodan u projekat. */
    public boolean imaFxml() {
        return Ekran.class.getResource(fxmlPutanja) != null;
    }

    public String porukaUIzradi() {
        return "Ekran \"" + naslov + "\" je u izradi (" + zadatak + ").";
    }
}
