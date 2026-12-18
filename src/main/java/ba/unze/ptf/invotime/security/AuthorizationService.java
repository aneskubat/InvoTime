package ba.unze.ptf.invotime.security;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.util.SessionManager;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;

public class AuthorizationService {

    private static final Map<Uloga, Set<Permisija>> MATRICA_PERMISIJA = new EnumMap<>(Uloga.class);

    static {
        EnumSet<Permisija> radnik = EnumSet.of(
                Permisija.NFC_TERMINAL_PRISTUP,
                Permisija.PREGLED_VLASTITIH_SMJENA,
                Permisija.PREGLED_OBAVIJESTI,
                Permisija.UPRAVLJANJE_VLASTITIM_POSTAVKAMA
        );

        EnumSet<Permisija> racunovodja = EnumSet.copyOf(radnik);
        racunovodja.addAll(EnumSet.of(
                Permisija.UPRAVLJANJE_KLIJENTIMA,
                Permisija.UPRAVLJANJE_ARTIKLIMA,
                Permisija.UPRAVLJANJE_FAKTURAMA,
                Permisija.EVIDENCIJA_UPLATA,
                Permisija.GENERISANJE_PDF_FAKTURE,
                Permisija.PREGLED_IZVJESTAJA,
                Permisija.EXPORT_IZVJESTAJA
        ));

        EnumSet<Permisija> admin = EnumSet.copyOf(racunovodja);
        admin.addAll(EnumSet.of(
                Permisija.UPRAVLJANJE_ZAPOSLENICIMA,
                Permisija.UPRAVLJANJE_KORISNICIMA,
                Permisija.UPRAVLJANJE_NFC_KARTICAMA,
                Permisija.PREGLED_SVIH_SMJENA,
                Permisija.KOREKCIJA_SMJENA,
                Permisija.PODESAVANJE_FIRME,
                Permisija.BACKUP_RESTORE,
                Permisija.PREGLED_AUDIT_LOGA
        ));

        MATRICA_PERMISIJA.put(Uloga.RADNIK, Collections.unmodifiableSet(radnik));
        MATRICA_PERMISIJA.put(Uloga.RACUNOVODJA, Collections.unmodifiableSet(racunovodja));
        MATRICA_PERMISIJA.put(Uloga.ADMIN, Collections.unmodifiableSet(admin));
    }

    private final SessionManager sessionManager;

    public AuthorizationService() {
        this(SessionManager.getInstance());
    }

    public AuthorizationService(SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    public Optional<Uloga> getTrenutnaUloga() {
        Korisnik korisnik = sessionManager.getPrijavljeniKorisnik();
        if (!jeAktivanKorisnik(korisnik)) {
            return Optional.empty();
        }
        return Uloga.fromNaziv(korisnik.getUlogaNaziv());
    }

    public boolean imaUlogu(Uloga uloga) {
        if (uloga == null) {
            return false;
        }
        return getTrenutnaUloga().map(u -> u == uloga).orElse(false);
    }

    public boolean imaBiloKojuUlogu(Uloga... uloge) {
        if (uloge == null || uloge.length == 0) {
            return false;
        }
        Optional<Uloga> trenutna = getTrenutnaUloga();
        return trenutna.isPresent() && Arrays.asList(uloge).contains(trenutna.get());
    }

    public boolean imaPermisiju(Permisija permisija) {
        return imaPermisiju(sessionManager.getPrijavljeniKorisnik(), permisija);
    }

    public boolean imaPermisiju(Korisnik korisnik, Permisija permisija) {
        if (permisija == null || !jeAktivanKorisnik(korisnik)) {
            return false;
        }
        return Uloga.fromNaziv(korisnik.getUlogaNaziv())
                .map(uloga -> MATRICA_PERMISIJA.getOrDefault(uloga, Set.of()).contains(permisija))
                .orElse(false);
    }

    public boolean imaSvePermisije(Permisija... permisije) {
        if (permisije == null || permisije.length == 0) {
            return false;
        }
        for (Permisija p : permisije) {
            if (!imaPermisiju(p)) {
                return false;
            }
        }
        return true;
    }

    public boolean imaBiloKojuPermisiju(Permisija... permisije) {
        if (permisije == null || permisije.length == 0) {
            return false;
        }
        for (Permisija p : permisije) {
            if (imaPermisiju(p)) {
                return true;
            }
        }
        return false;
    }

    public Set<Permisija> getDozvoljenePermisije() {
        return getTrenutnaUloga()
                .map(uloga -> MATRICA_PERMISIJA.getOrDefault(uloga, Set.of()))
                .orElse(Set.of());
    }

    public Korisnik zahtijevajPrijavu() {
        Korisnik korisnik = sessionManager.getPrijavljeniKorisnik();
        if (korisnik == null) {
            throw new AccessDeniedException("Pristup odbijen: korisnik nije prijavljen u sistem.");
        }
        if (!korisnik.isAktivan() || !korisnik.isZaposlenikAktivan()) {
            throw new AccessDeniedException("Pristup odbijen: korisnički nalog ili profil zaposlenika nije aktivan.");
        }
        return korisnik;
    }

    public void zahtijevajPermisiju(Permisija permisija) {
        Korisnik korisnik = zahtijevajPrijavu();
        if (!imaPermisiju(korisnik, permisija)) {
            String opis = permisija != null ? permisija.getOpis() : "nepoznata akcija";
            throw new AccessDeniedException(
                    "Pristup odbijen: uloga '" + korisnik.getUlogaNaziv() + "' nema dozvolu za akciju (" + opis + ").",
                    permisija
            );
        }
    }

    public void zahtijevajUlogu(Uloga... dozvoljeneUloge) {
        Korisnik korisnik = zahtijevajPrijavu();
        if (!imaBiloKojuUlogu(dozvoljeneUloge)) {
            throw new AccessDeniedException(
                    "Pristup odbijen: uloga '" + korisnik.getUlogaNaziv() + "' nema pravo pristupa ovom modulu."
            );
        }
    }

    /**
     * Provjera na nivou zapisa (row-level):
     * ADMIN vidi smjene svih zaposlenika, dok ostale uloge smiju vidjeti samo vlastite smjene.
     */
    public boolean mozePristupitiSmjenamaZaposlenika(int trazeniZaposlenikId) {
        Korisnik korisnik = sessionManager.getPrijavljeniKorisnik();
        if (!jeAktivanKorisnik(korisnik)) {
            return false;
        }
        if (imaPermisiju(korisnik, Permisija.PREGLED_SVIH_SMJENA)) {
            return true;
        }
        return imaPermisiju(korisnik, Permisija.PREGLED_VLASTITIH_SMJENA)
                && korisnik.getZaposlenikId() == trazeniZaposlenikId;
    }

    public void zahtijevajPristupSmjenamaZaposlenika(int trazeniZaposlenikId) {
        zahtijevajPrijavu();
        if (!mozePristupitiSmjenamaZaposlenika(trazeniZaposlenikId)) {
            throw new AccessDeniedException(
                    "Pristup odbijen: nemate dozvolu za pregled smjena drugog zaposlenika.",
                    Permisija.PREGLED_SVIH_SMJENA
            );
        }
    }

    private boolean jeAktivanKorisnik(Korisnik korisnik) {
        return korisnik != null && korisnik.isAktivan() && korisnik.isZaposlenikAktivan();
    }
}