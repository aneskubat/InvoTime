package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.security.Uloga;

import java.util.Optional;

public final class SessionManager {

    private static SessionManager instance;
    private Korisnik prijavljeniKorisnik;

    private SessionManager() {
    }

    public static synchronized SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }

    public void prijavi(Korisnik korisnik) {
        if (korisnik == null) {
            throw new IllegalArgumentException("Korisnik za prijavu ne može biti null.");
        }
        this.prijavljeniKorisnik = korisnik;
    }

    public void odjavi() {
        this.prijavljeniKorisnik = null;
    }

    public Korisnik getPrijavljeniKorisnik() {
        return prijavljeniKorisnik;
    }

    public boolean jePrijavljen() {
        return prijavljeniKorisnik != null;
    }

    public boolean imaUlogu(String trazenaUloga) {
        if (!jePrijavljen() || trazenaUloga == null || prijavljeniKorisnik.getUlogaNaziv() == null) {
            return false;
        }
        return prijavljeniKorisnik.getUlogaNaziv().equalsIgnoreCase(trazenaUloga.trim());
    }

    public Optional<Uloga> getUloga() {
        if (!jePrijavljen()) {
            return Optional.empty();
        }
        return Uloga.fromNaziv(prijavljeniKorisnik.getUlogaNaziv());
    }

    public boolean imaUlogu(Uloga uloga) {
        return uloga != null && getUloga().map(u -> u == uloga).orElse(false);
    }

    public boolean imaPermisiju(Permisija permisija) {
        return new AuthorizationService(this).imaPermisiju(permisija);
    }
}