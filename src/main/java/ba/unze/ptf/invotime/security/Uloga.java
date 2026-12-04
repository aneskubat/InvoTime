package ba.unze.ptf.invotime.security;

import java.util.Locale;
import java.util.Optional;

public enum Uloga {
    ADMIN("Administrator"),
    RACUNOVODJA("Računovođa"),
    RADNIK("Radnik");

    private final String prikazniNaziv;

    Uloga(String prikazniNaziv) {
        this.prikazniNaziv = prikazniNaziv;
    }

    public String getPrikazniNaziv() {
        return prikazniNaziv;
    }

    /**
     * Mapira naziv uloge iz tabele `uloge.naziv` u tipizirani enum,
     * otporno na mala/velika slova i dijakritike (č, ć, đ, š, ž).
     */
    public static Optional<Uloga> fromNaziv(String naziv) {
        if (naziv == null || naziv.isBlank()) {
            return Optional.empty();
        }

        String normalizovano = normalizuj(naziv);
        return switch (normalizovano) {
            case "ADMIN", "ADMINISTRATOR" -> Optional.of(ADMIN);
            case "RACUNOVODJA", "ACCOUNTANT" -> Optional.of(RACUNOVODJA);
            case "RADNIK", "KORISNIK", "ZAPOSLENIK", "USER", "EMPLOYEE" -> Optional.of(RADNIK);
            default -> Optional.empty();
        };
    }

    private static String normalizuj(String tekst) {
        return tekst.trim()
                .toUpperCase(Locale.ROOT)
                .replace("Č", "C")
                .replace("Ć", "C")
                .replace("Đ", "DJ")
                .replace("Š", "S")
                .replace("Ž", "Z");
    }
}