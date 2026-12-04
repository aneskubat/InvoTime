package ba.unze.ptf.invotime.util;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordUtil {

    private static final int BCRYPT_COST = 12;

    private PasswordUtil() {
    }

    public static String hashirajLozinku(String plainLozinka) {
        if (plainLozinka == null || plainLozinka.isBlank()) {
            throw new IllegalArgumentException("Lozinka ne smije biti prazna.");
        }
        return BCrypt.hashpw(plainLozinka, BCrypt.gensalt(BCRYPT_COST));
    }

    public static boolean provjeriLozinku(String plainLozinka, String pohranjeniHash) {
        if (plainLozinka == null || plainLozinka.isEmpty()
                || pohranjeniHash == null || !jeValidanBcryptHash(pohranjeniHash)) {
            return false;
        }
        try {
            return BCrypt.checkpw(plainLozinka, pohranjeniHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean jeValidanBcryptHash(String hash) {
        return hash != null
                && hash.length() == 60
                && (hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
    }
}