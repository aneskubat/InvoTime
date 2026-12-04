package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Korisnik;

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
}