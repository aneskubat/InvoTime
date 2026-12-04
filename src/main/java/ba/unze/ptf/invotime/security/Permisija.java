package ba.unze.ptf.invotime.security;

public enum Permisija {
    // Osnovne permisije (RADNIK / svi prijavljeni korisnici)
    NFC_TERMINAL_PRISTUP("Pristup NFC terminalu"),
    PREGLED_VLASTITIH_SMJENA("Pregled vlastitih smjena i radnih sati"),
    PREGLED_OBAVIJESTI("Pregled vlastitih obavijesti"),
    UPRAVLJANJE_VLASTITIM_POSTAVKAMA("Upravljanje vlastitim postavkama i lozinkom"),

    // Računovodstvo i fakturisanje (RACUNOVODJA+)
    UPRAVLJANJE_KLIJENTIMA("Upravljanje klijentima"),
    UPRAVLJANJE_ARTIKLIMA("Upravljanje artiklima i uslugama"),
    UPRAVLJANJE_FAKTURAMA("Kreiranje, izmjena i izdavanje faktura"),
    EVIDENCIJA_UPLATA("Evidencija uplata i praćenje naplate"),
    GENERISANJE_PDF_FAKTURE("Generisanje PDF faktura"),
    PREGLED_IZVJESTAJA("Pregled izvještaja i statistika"),
    EXPORT_IZVJESTAJA("Export izvještaja u PDF/CSV"),

    // Administracija sistema (ADMIN)
    UPRAVLJANJE_ZAPOSLENICIMA("Upravljanje zaposlenicima i odjelima"),
    UPRAVLJANJE_KORISNICIMA("Upravljanje korisničkim nalozima i ulogama"),
    UPRAVLJANJE_NFC_KARTICAMA("Dodjela i deaktivacija NFC kartica"),
    PREGLED_SVIH_SMJENA("Pregled smjena svih zaposlenika"),
    KOREKCIJA_SMJENA("Ručna korekcija radnih smjena"),
    PODESAVANJE_FIRME("Podešavanje podataka firme i postavki"),
    BACKUP_RESTORE("Backup i restore baze podataka"),
    PREGLED_AUDIT_LOGA("Pregled audit loga");

    private final String opis;

    Permisija(String opis) {
        this.opis = opis;
    }

    public String getOpis() {
        return opis;
    }
}