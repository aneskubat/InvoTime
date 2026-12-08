package ba.unze.ptf.invotime.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class ValidationUtil {

    private static final Pattern JIB_PATTERN = Pattern.compile("^\\d{13}$");
    private static final Pattern PDV_PATTERN = Pattern.compile("^\\d{12}$");
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
        // Pomoćna klasa - nije dozvoljeno instanciranje
    }

    /**
     * Provjerava da li je obavezno tekstualno polje popunjeno.
     */
    public static boolean isPopunjeno(String vrijednost) {
        return vrijednost != null && !vrijednost.trim().isEmpty();
    }

    /**
     * Provjerava da li je JIB tačno 13 cifara (obavezno polje).
     */
    public static boolean isValidJib(String jib) {
        return isPopunjeno(jib) && JIB_PATTERN.matcher(jib.trim()).matches();
    }

    /**
     * Provjerava JIB ako je unesen (dozvoljava prazno jer je u bazi NULL).
     */
    public static boolean isValidJibOpcionalno(String jib) {
        return !isPopunjeno(jib) || isValidJib(jib);
    }

    /**
     * Provjerava da li je PDV broj tačno 12 cifara (obavezno polje).
     */
    public static boolean isValidPdv(String pdv) {
        return isPopunjeno(pdv) && PDV_PATTERN.matcher(pdv.trim()).matches();
    }

    /**
     * Provjerava PDV broj ako je unesen (klijent ne mora biti PDV obveznik).
     */
    public static boolean isValidPdvOpcionalno(String pdv) {
        return !isPopunjeno(pdv) || isValidPdv(pdv);
    }

    /**
     * Provjerava ispravnost formata e-mail adrese.
     */
    public static boolean isValidEmail(String email) {
        return isPopunjeno(email) && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /**
     * Provjerava e-mail ako je unesen.
     */
    public static boolean isValidEmailOpcionalno(String email) {
        return !isPopunjeno(email) || isValidEmail(email);
    }

    /**
     * Provjerava da li je tekst ispravan nenegativan numerički iznos (>= 0).
     * Podržava i tačku i zarez kao decimalni separator.
     */
    public static boolean isValidNumerickiIznos(String tekst) {
        BigDecimal iznos = parsirajIznos(tekst);
        return iznos != null && iznos.compareTo(BigDecimal.ZERO) >= 0;
    }

    /**
     * Provjerava da li je tekst ispravan strogo pozitivan numerički iznos (> 0),
     * npr. za količinu na fakturi ili iznos uplate.
     */
    public static boolean isValidPozitivanIznos(String tekst) {
        BigDecimal iznos = parsirajIznos(tekst);
        return iznos != null && iznos.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Pretvara korisnički unos (sa tačkom ili zarezom) u BigDecimal,
     * ili vraća null ako unos nije validan broj.
     */
    public static BigDecimal parsirajIznos(String tekst) {
        if (!isPopunjeno(tekst)) {
            return null;
        }
        try {
            String normalizovano = tekst.trim().replace(",", ".");
            return new BigDecimal(normalizovano);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}