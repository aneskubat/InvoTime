package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Korisnik;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthSecurityTest {

    @AfterEach
    void ocistiSesiju() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void testBcryptHashiranjeIVerifikacija() {
        String plain = "Admin123!";
        String hash = PasswordUtil.hashirajLozinku(plain);

        assertNotNull(hash);
        assertNotEquals(plain, hash);
        assertTrue(PasswordUtil.jeValidanBcryptHash(hash));
        assertTrue(PasswordUtil.provjeriLozinku(plain, hash));
        assertFalse(PasswordUtil.provjeriLozinku("PogresnaLozinka", hash));
    }

    @Test
    void testBcryptSaltJeJedinstven() {
        String hash1 = PasswordUtil.hashirajLozinku("Tajna123");
        String hash2 = PasswordUtil.hashirajLozinku("Tajna123");

        assertNotEquals(hash1, hash2);
        assertTrue(PasswordUtil.provjeriLozinku("Tajna123", hash1));
        assertTrue(PasswordUtil.provjeriLozinku("Tajna123", hash2));
    }

    @Test
    void testPlainTextLozinkaSeUvijekOdbija() {
        assertFalse(PasswordUtil.provjeriLozinku("admin123", "admin123"));
        assertFalse(PasswordUtil.provjeriLozinku("admin123", ""));
        assertFalse(PasswordUtil.provjeriLozinku("admin123", null));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashirajLozinku("   "));
    }

    @Test
    void testSessionManagerPrijavaUlogaIOdjava() {
        SessionManager session = SessionManager.getInstance();
        assertFalse(session.jePrijavljen());
        assertNull(session.getPrijavljeniKorisnik());

        Korisnik admin = new Korisnik();
        admin.setKorisnikId(1);
        admin.setKorisnickoIme("admin");
        admin.setIme("Anes");
        admin.setPrezime("Kubat");
        admin.setUlogaNaziv("ADMIN");

        session.prijavi(admin);

        assertTrue(session.jePrijavljen());
        assertEquals("admin", session.getPrijavljeniKorisnik().getKorisnickoIme());
        assertEquals("Anes Kubat", session.getPrijavljeniKorisnik().getPunoIme());
        assertTrue(session.imaUlogu("ADMIN"));
        assertTrue(session.imaUlogu("admin"));
        assertFalse(session.imaUlogu("RADNIK"));

        session.odjavi();
        assertFalse(session.jePrijavljen());
        assertNull(session.getPrijavljeniKorisnik());
    }
}