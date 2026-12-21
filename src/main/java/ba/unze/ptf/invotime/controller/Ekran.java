package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;

/**
 * Ekrani koji se iz bocnog menija ucitavaju u centralni dio glavnog prozora (main_layout.fxml).
 * Svaki ekran zna svoj naslov, FXML fajl, permisiju potrebnu za pristup (RBAC iz INV-9)
 * i YouTrack zadatak u kojem se izradjuje.
 */
public enum Ekran {

    // MOJ PROFIL
    DASHBOARD("Dashboard", "/view/dashboard.fxml", null, "INV-10"),
    NFC_TERMINAL("NFC Terminal", "/view/nfc-terminal.fxml", Permisija.NFC_TERMINAL_PRISTUP, "INV-17"),
    MOJE_SMJENE("Moje smjene", "/view/moje-smjene.fxml", Permisija.PREGLED_VLASTITIH_SMJENA, null),
    POSTAVKE("Postavke", "/view/postavke.fxml", Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA, "INV-24"),

    // FAKTURISANJE
    KLIJENTI("Klijenti", "/view/klijenti.fxml", Permisija.UPRAVLJANJE_KLIJENTIMA, "INV-12"),
    ARTIKLI("Artikli i usluge", "/view/artikli.fxml", Permisija.UPRAVLJANJE_ARTIKLIMA, "INV-13"),
    FAKTURE("Fakture i uplate", "/view/fakture.fxml", Permisija.UPRAVLJANJE_FAKTURAMA, "INV-15"),
    IZVJESTAJI("Izvještaji", "/view/izvjestaji.fxml", Permisija.PREGLED_IZVJESTAJA, "INV-19"),

    // ADMINISTRACIJA
    ZAPOSLENICI("Zaposlenici i odjeli", "/view/zaposlenici.fxml", Permisija.UPRAVLJANJE_ZAPOSLENICIMA, "INV-11"),
    KORISNICI("Korisnici i uloge", "/view/korisnici.fxml", Permisija.UPRAVLJANJE_KORISNICIMA, null),
    NFC_KARTICE("NFC kartice", "/view/nfc-kartice.fxml", Permisija.UPRAVLJANJE_NFC_KARTICAMA, "INV-11"),
    SVE_SMJENE("Sve smjene i korekcije", "/view/sve-smjene.fxml", Permisija.PREGLED_SVIH_SMJENA, "INV-18"),
    BACKUP_RESTORE("Backup / Restore", "/view/backup-restore.fxml", Permisija.BACKUP_RESTORE, "INV-23"),
    AUDIT_LOG("Audit log", "/view/audit-log.fxml", Permisija.PREGLED_AUDIT_LOGA, null);

    private static final AuthorizationService AUTH_SERVICE = new AuthorizationService();

    private final String naslov;
    private final String fxmlPutanja;
    private final Permisija permisija;
    private final String zadatak;

    Ekran(String naslov, String fxmlPutanja, Permisija permisija, String zadatak) {
        this.naslov = naslov;
        this.fxmlPutanja = fxmlPutanja;
        this.permisija = permisija;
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

    /** Permisija potrebna za ekran; {@code null} znaci da ga vidi svaki korisnik. */
    public Permisija getPermisija() {
        return permisija;
    }

    /** YouTrack zadatak u kojem se ekran izradjuje; {@code null} ako jos nije dodijeljen. */
    public String getZadatak() {
        return zadatak;
    }

    /** Da li korisnik smije vidjeti ovaj ekran u meniju (prema matrici permisija iz INV-9). */
    public boolean jeDostupan(Korisnik korisnik) {
        return permisija == null || AUTH_SERVICE.imaPermisiju(korisnik, permisija);
    }

    /** Da li je FXML ovog ekrana vec dodan u projekat. */
    public boolean imaFxml() {
        return Ekran.class.getResource(fxmlPutanja) != null;
    }

    public String porukaUIzradi() {
        String poruka = "Ekran \"" + naslov + "\" je u izradi";
        return zadatak == null ? poruka + "." : poruka + " (" + zadatak + ").";
    }
}