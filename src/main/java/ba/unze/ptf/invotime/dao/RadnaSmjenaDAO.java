package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.FilterSmjena;
import ba.unze.ptf.invotime.model.KorekcijaSmjene;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Pregled evidencije radnog vremena i administratorske korekcije (INV-18).
 * Cita {@code radne_smjene}, a svaka izmjena vremena se biljezi u {@code korekcije_smjena} sa razlogom.
 */
public class RadnaSmjenaDAO {

    public static final int MAX_DUZINA_RAZLOGA = 1000;

    private static final DateTimeFormatter PRIKAZ = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    /** Kraj "otvorene" smjene kod provjere preklapanja. */
    private static final LocalDateTime BESKONACNO = LocalDateTime.of(9999, 12, 31, 23, 59);

    private static final String SELECT = """
            SELECT s.smjena_id, s.zaposlenik_id, z.ime, z.prezime, z.odjel_id, o.naziv AS odjel_naziv,
                   s.vrijeme_dolaska, s.vrijeme_odlaska, s.nacin_dolaska, s.nacin_odlaska, s.status,
                   (SELECT COUNT(*) FROM korekcije_smjena k WHERE k.smjena_id = s.smjena_id) AS broj_korekcija
            FROM radne_smjene s
            JOIN zaposlenici z ON z.zaposlenik_id = s.zaposlenik_id
            JOIN odjeli o ON o.odjel_id = z.odjel_id
            """;

    private final AuthorizationService auth = new AuthorizationService();

    private Connection db() throws SQLException { return DatabaseConnection.getInstance().getConnection(); }

    /** Smjene prema filteru; aktivne (radnik na poslu) su na vrhu, zatim najnovije. */
    public List<RadnaSmjena> pretrazi(FilterSmjena filter) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.PREGLED_SVIH_SMJENA);
        List<Object> parametri = new ArrayList<>();
        String sql = sastaviUpit(filter, parametri);
        List<RadnaSmjena> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            postaviParametre(ps, parametri);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) lista.add(mapiraj(rs));
            }
        }
        return lista;
    }

    /**
     * Broj radnika koji su trenutno na poslu, bez obzira na filter: Check-In bez Check-Out
     * u zadnjih {@link RadnaSmjena#MAX_TRAJANJE}. Starije otvorene smjene su zaboravljene odjave.
     */
    public int brojNaPoslu() throws SQLException {
        auth.zahtijevajPermisiju(Permisija.PREGLED_SVIH_SMJENA);
        try (PreparedStatement ps = db().prepareStatement(
                "SELECT COUNT(DISTINCT zaposlenik_id) FROM radne_smjene WHERE vrijeme_odlaska IS NULL AND vrijeme_dolaska >= ?")) {
            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minus(RadnaSmjena.MAX_TRAJANJE)));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Historija korekcija jedne smjene, najnovija prva. */
    public List<KorekcijaSmjene> dohvatiKorekcije(long smjenaId) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.PREGLED_SVIH_SMJENA);
        String sql = """
                SELECT k.korekcija_id, k.smjena_id, k.admin_korisnik_id, ko.korisnicko_ime, k.tip_korekcije,
                       k.staro_vrijeme, k.novo_vrijeme, k.razlog, k.datum_korekcije
                FROM korekcije_smjena k
                JOIN korisnici ko ON ko.korisnik_id = k.admin_korisnik_id
                WHERE k.smjena_id = ?
                ORDER BY k.datum_korekcije DESC, k.korekcija_id DESC
                """;
        List<KorekcijaSmjene> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setLong(1, smjenaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    KorekcijaSmjene k = new KorekcijaSmjene();
                    k.setKorekcijaId(rs.getLong("korekcija_id"));
                    k.setSmjenaId(rs.getLong("smjena_id"));
                    k.setAdminKorisnikId(rs.getInt("admin_korisnik_id"));
                    k.setAdminKorisnickoIme(rs.getString("korisnicko_ime"));
                    k.setTip(KorekcijaSmjene.Tip.valueOf(rs.getString("tip_korekcije")));
                    k.setStaroVrijeme(uVrijeme(rs.getTimestamp("staro_vrijeme")));
                    k.setNovoVrijeme(uVrijeme(rs.getTimestamp("novo_vrijeme")));
                    k.setRazlog(rs.getString("razlog"));
                    k.setDatumKorekcije(uVrijeme(rs.getTimestamp("datum_korekcije")));
                    lista.add(k);
                }
            }
        }
        return lista;
    }

    /**
     * Administratorska korekcija: naknadni upis zaboravljene odjave ili izmjena vremena dolaska/odlaska.
     * Izmjena smjene i zapis u {@code korekcije_smjena} (staro vrijeme, novo vrijeme, razlog, admin)
     * idu u jednoj transakciji. Red smjene se zakljucava, da terminal (INV-17) ne odjavi radnika u istom trenutku.
     */
    public void koriguj(long smjenaId, KorekcijaSmjene.Tip tip, LocalDateTime novoVrijeme, String razlog)
            throws SQLException {
        Korisnik admin = auth.zahtijevajPrijavu();
        auth.zahtijevajPermisiju(Permisija.KOREKCIJA_SMJENA);
        provjeriRazlog(razlog);
        LocalDateTime novo = novoVrijeme == null ? null : novoVrijeme.truncatedTo(ChronoUnit.MINUTES);

        Connection conn = db();
        conn.setAutoCommit(false);
        try {
            RadnaSmjena smjena = zakljucaj(conn, smjenaId);
            if (smjena == null) throw new IllegalArgumentException("Smjena nije pronađena.");
            validirajKorekciju(smjena, tip, novo, razlog, LocalDateTime.now());

            LocalDateTime dolazak = tip == KorekcijaSmjene.Tip.DOLAZAK ? novo : smjena.getVrijemeDolaska();
            LocalDateTime odlazak = tip == KorekcijaSmjene.Tip.ODLAZAK ? novo : smjena.getVrijemeOdlaska();
            if (imaPreklapanje(conn, smjena, dolazak, odlazak)) {
                throw new IllegalArgumentException("Novo vrijeme se preklapa sa drugom smjenom ovog radnika.");
            }

            String kolone = tip == KorekcijaSmjene.Tip.DOLAZAK
                    ? "vrijeme_dolaska = ?, nacin_dolaska = ?"
                    : "vrijeme_odlaska = ?, nacin_odlaska = ?";
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE radne_smjene SET " + kolone + ", status = ? WHERE smjena_id = ?")) {
                ps.setTimestamp(1, Timestamp.valueOf(novo));
                ps.setString(2, RadnaSmjena.NACIN_RUCNO);
                ps.setString(3, statusNakonKorekcije(odlazak));
                ps.setLong(4, smjenaId);
                ps.executeUpdate();
            }

            LocalDateTime staro = tip == KorekcijaSmjene.Tip.DOLAZAK
                    ? smjena.getVrijemeDolaska() : smjena.getVrijemeOdlaska();
            try (PreparedStatement ps = conn.prepareStatement("""
                    INSERT INTO korekcije_smjena (smjena_id, admin_korisnik_id, tip_korekcije, staro_vrijeme, novo_vrijeme, razlog)
                    VALUES (?,?,?,?,?,?)
                    """)) {
                ps.setLong(1, smjenaId);
                ps.setInt(2, admin.getKorisnikId());
                ps.setString(3, tip.name());
                ps.setTimestamp(4, staro == null ? null : Timestamp.valueOf(staro));
                ps.setTimestamp(5, Timestamp.valueOf(novo));
                ps.setString(6, razlog.trim());
                ps.executeUpdate();
            }
            conn.commit();
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /**
     * Pravila korekcije bez baze (testira se JUnit-om): obavezan razlog, vrijeme nije u buducnosti,
     * odlazak je poslije dolaska, smjena ne traje duze od {@link RadnaSmjena#MAX_TRAJANJE}.
     */
    public static void validirajKorekciju(RadnaSmjena smjena, KorekcijaSmjene.Tip tip, LocalDateTime novo,
                                          String razlog, LocalDateTime sada) {
        if (smjena == null) throw new IllegalArgumentException("Prvo odaberi smjenu.");
        if (tip == null) throw new IllegalArgumentException("Odaberi da li se koriguje dolazak ili odlazak.");
        if (novo == null) throw new IllegalArgumentException("Unesi novo vrijeme.");
        provjeriRazlog(razlog);
        if (novo.isAfter(sada)) throw new IllegalArgumentException("Vrijeme ne može biti u budućnosti.");

        LocalDateTime staro = tip == KorekcijaSmjene.Tip.DOLAZAK ? smjena.getVrijemeDolaska() : smjena.getVrijemeOdlaska();
        if (staro != null && staro.truncatedTo(ChronoUnit.MINUTES).equals(novo.truncatedTo(ChronoUnit.MINUTES))) {
            throw new IllegalArgumentException("Novo vrijeme je isto kao postojeće.");
        }

        LocalDateTime dolazak = tip == KorekcijaSmjene.Tip.DOLAZAK ? novo : smjena.getVrijemeDolaska();
        LocalDateTime odlazak = tip == KorekcijaSmjene.Tip.ODLAZAK ? novo : smjena.getVrijemeOdlaska();
        if (odlazak == null) return;
        if (!odlazak.isAfter(dolazak)) {
            throw new IllegalArgumentException(tip == KorekcijaSmjene.Tip.ODLAZAK
                    ? "Odlazak mora biti poslije dolaska (" + PRIKAZ.format(dolazak) + ")."
                    : "Dolazak mora biti prije odlaska (" + PRIKAZ.format(odlazak) + ").");
        }
        if (Duration.between(dolazak, odlazak).compareTo(RadnaSmjena.MAX_TRAJANJE) > 0) {
            throw new IllegalArgumentException("Smjena ne može trajati duže od "
                    + RadnaSmjena.MAX_TRAJANJE.toHours() + " sata.");
        }
    }

    /**
     * Smjena koja i nakon korekcije nema odlazak ostaje OTVORENA, da je terminal (INV-17) moze normalno zatvoriti.
     * Zatvorena smjena sa izmijenjenim vremenom dobija status KORIGOVANA.
     */
    public static String statusNakonKorekcije(LocalDateTime odlazakNakonKorekcije) {
        return odlazakNakonKorekcije == null ? RadnaSmjena.STATUS_OTVORENA : RadnaSmjena.STATUS_KORIGOVANA;
    }

    /** Sastavlja SELECT prema filteru i puni listu parametara redom kojim se pojavljuju upitnici. */
    static String sastaviUpit(FilterSmjena filter, List<Object> parametri) {
        FilterSmjena f = filter == null ? new FilterSmjena() : filter;
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        if (f.isSamoNaPoslu()) {
            sql.append(" AND s.vrijeme_odlaska IS NULL");
        } else {
            if (f.getDatumOd() != null && f.getDatumDo() != null && f.getDatumOd().isAfter(f.getDatumDo())) {
                throw new IllegalArgumentException("Datum \"od\" ne može biti poslije datuma \"do\".");
            }
            if (f.getDatumOd() != null) {
                sql.append(" AND s.vrijeme_dolaska >= ?");
                parametri.add(f.getDatumOd().atStartOfDay());
            }
            if (f.getDatumDo() != null) {
                sql.append(" AND s.vrijeme_dolaska < ?");
                parametri.add(f.getDatumDo().plusDays(1).atStartOfDay());
            }
        }
        if (f.getZaposlenikId() != null) {
            sql.append(" AND s.zaposlenik_id = ?");
            parametri.add(f.getZaposlenikId());
        }
        if (f.getOdjelId() != null) {
            sql.append(" AND z.odjel_id = ?");
            parametri.add(f.getOdjelId());
        }
        sql.append(" ORDER BY (s.vrijeme_odlaska IS NULL) DESC, s.vrijeme_dolaska DESC");
        return sql.toString();
    }

    private static void provjeriRazlog(String razlog) {
        if (razlog == null || razlog.isBlank()) {
            throw new IllegalArgumentException("Razlog izmjene je obavezan.");
        }
        if (razlog.trim().length() > MAX_DUZINA_RAZLOGA) {
            throw new IllegalArgumentException("Razlog ima više od " + MAX_DUZINA_RAZLOGA + " znakova.");
        }
    }

    private RadnaSmjena zakljucaj(Connection conn, long smjenaId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + " WHERE s.smjena_id = ? FOR UPDATE OF s")) {
            ps.setLong(1, smjenaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapiraj(rs) : null;
            }
        }
    }

    private boolean imaPreklapanje(Connection conn, RadnaSmjena smjena, LocalDateTime dolazak, LocalDateTime odlazak)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT COUNT(*) FROM radne_smjene
                WHERE zaposlenik_id = ? AND smjena_id <> ?
                  AND vrijeme_dolaska < ?
                  AND (vrijeme_odlaska IS NULL OR vrijeme_odlaska > ?)
                """)) {
            ps.setInt(1, smjena.getZaposlenikId());
            ps.setLong(2, smjena.getSmjenaId());
            ps.setTimestamp(3, Timestamp.valueOf(odlazak == null ? BESKONACNO : odlazak));
            ps.setTimestamp(4, Timestamp.valueOf(dolazak));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static void postaviParametre(PreparedStatement ps, List<Object> parametri) throws SQLException {
        for (int i = 0; i < parametri.size(); i++) {
            Object p = parametri.get(i);
            if (p instanceof LocalDateTime vrijeme) ps.setTimestamp(i + 1, Timestamp.valueOf(vrijeme));
            else if (p instanceof Integer broj) ps.setInt(i + 1, broj);
            else throw new IllegalStateException("Nepodrzan parametar: " + p);
        }
    }

    private static LocalDateTime uVrijeme(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }

    private static RadnaSmjena mapiraj(ResultSet rs) throws SQLException {
        RadnaSmjena s = new RadnaSmjena();
        s.setSmjenaId(rs.getLong("smjena_id"));
        s.setZaposlenikId(rs.getInt("zaposlenik_id"));
        s.setIme(rs.getString("ime"));
        s.setPrezime(rs.getString("prezime"));
        s.setOdjelId(rs.getInt("odjel_id"));
        s.setOdjelNaziv(rs.getString("odjel_naziv"));
        s.setVrijemeDolaska(uVrijeme(rs.getTimestamp("vrijeme_dolaska")));
        s.setVrijemeOdlaska(uVrijeme(rs.getTimestamp("vrijeme_odlaska")));
        s.setNacinDolaska(rs.getString("nacin_dolaska"));
        s.setNacinOdlaska(rs.getString("nacin_odlaska"));
        s.setStatus(rs.getString("status"));
        s.setBrojKorekcija(rs.getInt("broj_korekcija"));
        return s;
    }
}
