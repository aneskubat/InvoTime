package ba.unze.ptf.invotime.security;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.util.SessionManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthorizationServiceTest {

    private SessionManager sessionManager;
    private AuthorizationService authService;

    @BeforeEach
    void setUp() {
        sessionManager = SessionManager.getInstance();
        sessionManager.odjavi();
        authService = new AuthorizationService(sessionManager);
    }

    @AfterEach
    void tearDown() {
        sessionManager.odjavi();
    }

    @Test
    void neprijavljenKorisnikNemaNikakvePermisije() {
        assertFalse(authService.imaPermisiju(Permisija.PREGLED_VLASTITIH_SMJENA));
        assertFalse(authService.imaPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA));
        assertFalse(authService.imaPermisiju(Permisija.BACKUP_RESTORE));
        assertTrue(authService.getDozvoljenePermisije().isEmpty());

        assertThrows(AccessDeniedException.class, authService::zahtijevajPrijavu);
        assertThrows(AccessDeniedException.class, () -> authService.zahtijevajPermisiju(Permisija.PREGLED_VLASTITIH_SMJENA));
    }

    @Test
    void radnikImaSamoOsnovnePermisijeISvojeSmjene() {
        sessionManager.prijavi(kreirajKorisnika(10, "RADNIK", true, true));

        assertTrue(authService.imaUlogu(Uloga.RADNIK));
        assertTrue(authService.imaPermisiju(Permisija.PREGLED_VLASTITIH_SMJENA));
        assertTrue(authService.imaPermisiju(Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA));

        assertFalse(authService.imaPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA));
        assertFalse(authService.imaPermisiju(Permisija.UPRAVLJANJE_KLIJENTIMA));
        assertFalse(authService.imaPermisiju(Permisija.BACKUP_RESTORE));
        assertFalse(authService.imaPermisiju(Permisija.KOREKCIJA_SMJENA));

        assertTrue(authService.mozePristupitiSmjenamaZaposlenika(10));
        assertFalse(authService.mozePristupitiSmjenamaZaposlenika(20));

        assertThrows(AccessDeniedException.class, () -> authService.zahtijevajPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA));
        assertThrows(AccessDeniedException.class, () -> authService.zahtijevajPristupSmjenamaZaposlenika(20));
    }

    @Test
    void racunovodjaNasljedjujeRadnikaIPristupaFakturisanjuAliNeAdministraciji() {
        sessionManager.prijavi(kreirajKorisnika(15, "Računovođa", true, true));

        assertTrue(authService.imaUlogu(Uloga.RACUNOVODJA));
        assertTrue(authService.imaPermisiju(Permisija.PREGLED_VLASTITIH_SMJENA));
        assertTrue(authService.imaPermisiju(Permisija.UPRAVLJANJE_KLIJENTIMA));
        assertTrue(authService.imaPermisiju(Permisija.UPRAVLJANJE_ARTIKLIMA));
        assertTrue(authService.imaPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA));
        assertTrue(authService.imaPermisiju(Permisija.EVIDENCIJA_UPLATA));
        assertTrue(authService.imaPermisiju(Permisija.EXPORT_IZVJESTAJA));

        assertFalse(authService.imaPermisiju(Permisija.UPRAVLJANJE_KORISNICIMA));
        assertFalse(authService.imaPermisiju(Permisija.KOREKCIJA_SMJENA));
        assertFalse(authService.imaPermisiju(Permisija.BACKUP_RESTORE));
        assertFalse(authService.imaPermisiju(Permisija.PREGLED_AUDIT_LOGA));

        assertTrue(authService.mozePristupitiSmjenamaZaposlenika(15));
        assertFalse(authService.mozePristupitiSmjenamaZaposlenika(99));

        assertThrows(AccessDeniedException.class, () -> authService.zahtijevajPermisiju(Permisija.BACKUP_RESTORE));
    }

    @Test
    void adminImaSvePermisijeIPristupSvimSmjenama() {
        sessionManager.prijavi(kreirajKorisnika(1, "ADMIN", true, true));

        assertTrue(authService.imaUlogu(Uloga.ADMIN));
        for (Permisija p : Permisija.values()) {
            assertTrue(authService.imaPermisiju(p), "ADMIN bi trebao imati permisiju: " + p);
            assertDoesNotThrow(() -> authService.zahtijevajPermisiju(p));
        }

        assertTrue(authService.mozePristupitiSmjenamaZaposlenika(1));
        assertTrue(authService.mozePristupitiSmjenamaZaposlenika(999));
        assertDoesNotThrow(() -> authService.zahtijevajPristupSmjenamaZaposlenika(999));
    }

    @Test
    void neaktivanKorisnikIliZaposlenikNemaPristup() {
        sessionManager.prijavi(kreirajKorisnika(1, "ADMIN", false, true));
        assertFalse(authService.imaPermisiju(Permisija.BACKUP_RESTORE));
        assertThrows(AccessDeniedException.class, () -> authService.zahtijevajPermisiju(Permisija.BACKUP_RESTORE));

        sessionManager.prijavi(kreirajKorisnika(1, "ADMIN", true, false));
        assertFalse(authService.imaPermisiju(Permisija.PREGLED_VLASTITIH_SMJENA));
        assertThrows(AccessDeniedException.class, authService::zahtijevajPrijavu);
    }

    @Test
    void parsiranjeNazivaUlogaPodrzavaDijakritikeIAliase() {
        assertEquals(Optional.of(Uloga.ADMIN), Uloga.fromNaziv("Administrator"));
        assertEquals(Optional.of(Uloga.ADMIN), Uloga.fromNaziv(" admin "));
        assertEquals(Optional.of(Uloga.RACUNOVODJA), Uloga.fromNaziv("Računovođa"));
        assertEquals(Optional.of(Uloga.RACUNOVODJA), Uloga.fromNaziv("RACUNOVODJA"));
        assertEquals(Optional.of(Uloga.RADNIK), Uloga.fromNaziv("Korisnik"));
        assertEquals(Optional.of(Uloga.RADNIK), Uloga.fromNaziv("Zaposlenik"));
        assertEquals(Optional.empty(), Uloga.fromNaziv("GOST"));
        assertEquals(Optional.empty(), Uloga.fromNaziv(""));
        assertEquals(Optional.empty(), Uloga.fromNaziv(null));
    }

    private Korisnik kreirajKorisnika(int zaposlenikId, String ulogaNaziv, boolean aktivan, boolean zaposlenikAktivan) {
        Korisnik k = new Korisnik();
        k.setKorisnikId(zaposlenikId);
        k.setZaposlenikId(zaposlenikId);
        k.setKorisnickoIme("test_" + zaposlenikId);
        k.setUlogaNaziv(ulogaNaziv);
        k.setAktivan(aktivan);
        k.setZaposlenikAktivan(zaposlenikAktivan);
        return k;
    }
}