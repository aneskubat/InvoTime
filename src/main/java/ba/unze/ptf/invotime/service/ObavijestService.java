package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.dao.ObavijestDAO;
import ba.unze.ptf.invotime.dao.RadnaSmjenaDAO;
import ba.unze.ptf.invotime.model.DospjelaFaktura;
import ba.unze.ptf.invotime.model.FilterSmjena;
import ba.unze.ptf.invotime.model.Obavijest;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Aktivna upozorenja prijavljenog korisnika (INV-22). Racunaju se iz trenutnog stanja baze, pa upozorenje
 * samo nestane kad se faktura plati ili smjena koriguje. Korisnik dobija samo ono sto smije rijesiti:
 * dospjele fakture Racunovodja i Admin, a neodjavljene radnike samo Admin.
 */
public class ObavijestService {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATUM_VRIJEME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final AuthorizationService auth;
    private final ObavijestDAO obavijestDAO;
    private final RadnaSmjenaDAO smjenaDAO;

    public ObavijestService() {
        this(new AuthorizationService(), new ObavijestDAO(), new RadnaSmjenaDAO());
    }

    ObavijestService(AuthorizationService auth, ObavijestDAO obavijestDAO, RadnaSmjenaDAO smjenaDAO) {
        this.auth = auth;
        this.obavijestDAO = obavijestDAO;
        this.smjenaDAO = smjenaDAO;
    }

    public List<Obavijest> aktivne() throws SQLException {
        return aktivne(LocalDate.now());
    }

    List<Obavijest> aktivne(LocalDate danas) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.PREGLED_OBAVIJESTI);
        List<Obavijest> lista = new ArrayList<>();
        if (auth.imaPermisiju(Permisija.KOREKCIJA_SMJENA)) {
            FilterSmjena bezOdjave = new FilterSmjena();
            bezOdjave.setSamoNaPoslu(true);
            for (RadnaSmjena s : smjenaDAO.pretrazi(bezOdjave)) {
                if (jeNeodjavljenaOdRanije(s, danas)) lista.add(zaSmjenu(s));
            }
        }
        if (auth.imaPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA)) {
            for (DospjelaFaktura f : obavijestDAO.dospjeleFakture(danas)) lista.add(zaFakturu(f, danas));
        }
        return lista;
    }

    /** Dolazak je bio juce ili ranije, a odjave jos nema. Smjena zapoceta danas je radnik na poslu. */
    static boolean jeNeodjavljenaOdRanije(RadnaSmjena s, LocalDate danas) {
        return s.isBezOdjave() && s.getVrijemeDolaska().toLocalDate().isBefore(danas);
    }

    static Obavijest zaSmjenu(RadnaSmjena s) {
        return new Obavijest(Obavijest.Tip.NEDOSTAJE_ODJAVA, s.getSmjenaId(),
                "Nedostaje odjava: " + s.getImePrezime(),
                s.getOdjelNaziv() + " · dolazak " + DATUM_VRIJEME.format(s.getVrijemeDolaska()));
    }

    static Obavijest zaFakturu(DospjelaFaktura f, LocalDate danas) {
        long dana = ChronoUnit.DAYS.between(f.datumDospijeca(), danas);
        String valuta = "BAM".equals(f.valuta()) ? "KM" : f.valuta();
        return new Obavijest(Obavijest.Tip.DOSPJELA_FAKTURA, f.fakturaId(),
                "Dospjela faktura " + f.broj() + ": " + f.klijent(),
                "Rok " + DATUM.format(f.datumDospijeca()) + " · kasni " + dana + (dana % 10 == 1 && dana % 100 != 11
                        ? " dan" : " dana") + " · neplaćeno " + f.preostalo().toPlainString() + " " + valuta);
    }
}
