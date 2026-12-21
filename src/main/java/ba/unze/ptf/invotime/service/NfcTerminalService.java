package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.dao.NfcKarticaDAO;
import ba.unze.ptf.invotime.dao.NfcOcitanjeDAO;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.model.NfcEvidencijaRezultat;
import ba.unze.ptf.invotime.model.NfcOcitanje;
import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Poslovna logika NFC terminala za automatsku prijavu (Check-In) i odjavu (Check-Out) (INV-17).
 * Uskladjena sa pravilima iz INV-9 (RBAC), INV-11 (NFC kartice) i INV-18 (MAX_TRAJANJE = 24h i korekcije).
 */
public class NfcTerminalService {

    /** Zastita od slucajnog duplog prislanjanja kartice u kratkom razmaku. */
    public static final Duration ZADANI_MIN_INTERVAL = Duration.ofSeconds(30);

    private static final DateTimeFormatter PRIKAZ_VREMENA = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final AuthorizationService auth;
    private final NfcOcitanjeDAO ocitanjeDAO;
    private final Duration minInterval;

    public NfcTerminalService() {
        this(new AuthorizationService(), new NfcOcitanjeDAO(), ZADANI_MIN_INTERVAL);
    }

    public NfcTerminalService(AuthorizationService auth, NfcOcitanjeDAO ocitanjeDAO, Duration minInterval) {
        this.auth = auth;
        this.ocitanjeDAO = ocitanjeDAO;
        this.minInterval = minInterval == null ? ZADANI_MIN_INTERVAL : minInterval;
    }

    /** Podaci o pronadjenoj kartici i njenom vlasniku (koristi se i u unit testovima). */
    public record PodaciKartice(
            int karticaId,
            String uid,
            boolean karticaAktivna,
            int zaposlenikId,
            String ime,
            String prezime,
            boolean zaposlenikAktivan,
            int odjelId,
            String odjelNaziv
    ) {
        public String imePrezime() {
            return ime + " " + prezime;
        }
    }

    /** Rezultat ciste odluke poslovne logike prije upisa u bazu (testabilno bez MySQL-a). */
    public record Odluka(
            NfcEvidencijaRezultat.Tip tip,
            Long postojecaSmjenaId,
            LocalDateTime vrijemeDolaska,
            LocalDateTime vrijemeOdlaska,
            Duration trajanje,
            String noviStatusSmjene,
            String poruka,
            String upozorenje
    ) {}

    /**
     * Obradjuje jedno ocitavanje sa fizickog NFC citaca ({@code nacin = "NFC"}) ili fallback unosa ({@code "RUCNO"}).
     */
    public NfcEvidencijaRezultat evidentiraj(String unesenUid, String nacinOcitanja) throws SQLException {
        return evidentiraj(unesenUid, nacinOcitanja, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS));
    }

    /** Preopterecena metoda sa eksplicitnim vremenom (pogodna za deterministicke integracijske testove). */
    public NfcEvidencijaRezultat evidentiraj(String unesenUid, String nacinOcitanja, LocalDateTime sada) throws SQLException {
        Korisnik prijavljeni = auth.zahtijevajPrijavu();
        auth.zahtijevajPermisiju(Permisija.NFC_TERMINAL_PRISTUP);

        String nacin = normalizujNacin(nacinOcitanja);
        LocalDateTime vrijeme = (sada == null ? LocalDateTime.now() : sada).truncatedTo(ChronoUnit.SECONDS);

        String uid;
        try {
            uid = NfcKarticaDAO.normalizujUid(unesenUid);
        } catch (IllegalArgumentException e) {
            String sirovi = unesenUid == null ? "" : unesenUid.trim();
            if (!sirovi.isEmpty()) {
                sacuvajOdbijenoVanTransakcije(sirovi, nacin, vrijeme, prijavljeni.getKorisnikId(), null, null, e.getMessage());
            }
            return NfcEvidencijaRezultat.odbijeno(sirovi, nacin, vrijeme, null, null, null, e.getMessage());
        }

        Connection conn = DatabaseConnection.getInstance().getConnection();
        conn.setAutoCommit(false);
        try {
            PodaciKartice kartica = pronadjiKarticu(conn, uid);
            RadnaSmjena otvorena = null;
            LocalDateTime zadnjiOdlazak = null;

            if (kartica != null && kartica.karticaAktivna() && kartica.zaposlenikAktivan()) {
                otvorena = pronadjiZadnjuOtvorenuSmjenuZaIzmjenu(conn, kartica.zaposlenikId());
                zadnjiOdlazak = pronadjiZadnjiOdlazak(conn, kartica.zaposlenikId());
            }

            Odluka odluka = odluciAkciju(kartica, otvorena, zadnjiOdlazak, vrijeme, minInterval);
            Long smjenaId = odluka.postojecaSmjenaId();

            if (odluka.tip() == NfcEvidencijaRezultat.Tip.CHECK_IN) {
                smjenaId = kreirajSmjenu(conn, kartica.zaposlenikId(), kartica.karticaId(), vrijeme, nacin);
            } else if (odluka.tip() == NfcEvidencijaRezultat.Tip.CHECK_OUT) {
                zatvoriSmjenu(conn, smjenaId, kartica.karticaId(), vrijeme, nacin, odluka.noviStatusSmjene());
            }

            NfcOcitanje zapis = new NfcOcitanje();
            zapis.setKarticaId(kartica == null ? null : kartica.karticaId());
            zapis.setZaposlenikId(kartica == null ? null : kartica.zaposlenikId());
            zapis.setSmjenaId(smjenaId);
            zapis.setUnosioKorisnikId(prijavljeni.getKorisnikId());
            zapis.setOcitaniUid(uid);
            zapis.setDatumVrijeme(vrijeme);
            zapis.setNacinOcitanja(nacin);
            zapis.setRezultat(odluka.tip().name());
            zapis.setRazlogOdbijanja(odluka.tip() == NfcEvidencijaRezultat.Tip.ODBIJENO ? odluka.poruka() : null);
            ocitanjeDAO.sacuvaj(conn, zapis);

            conn.commit();

            return new NfcEvidencijaRezultat(
                    odluka.tip(),
                    uid,
                    nacin,
                    vrijeme,
                    smjenaId,
                    kartica == null ? null : kartica.zaposlenikId(),
                    kartica == null ? null : kartica.imePrezime(),
                    kartica == null ? null : kartica.odjelNaziv(),
                    odluka.vrijemeDolaska(),
                    odluka.vrijemeOdlaska(),
                    odluka.trajanje(),
                    odluka.poruka(),
                    odluka.upozorenje()
            );
        } catch (SQLException | RuntimeException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }

    /**
     * Cista poslovna logika odluke Check-In / Check-Out / Odbijeno (bez zavisnosti od baze).
     * Pokrivena JUnit 5 testovima u {@code NfcTerminalServiceTest}.
     */
    public static Odluka odluciAkciju(
            PodaciKartice kartica,
            RadnaSmjena zadnjaOtvorenaSmjena,
            LocalDateTime zadnjiOdlazak,
            LocalDateTime sada,
            Duration minInterval
    ) {
        if (kartica == null) {
            return odbij("Nepoznata NFC kartica — UID nije dodijeljen nijednom zaposleniku.");
        }
        if (!kartica.karticaAktivna()) {
            return odbij("NFC kartica je deaktivirana. Obratite se administratoru.");
        }
        if (!kartica.zaposlenikAktivan()) {
            return odbij("Profil zaposlenika " + kartica.imePrezime() + " nije aktivan.");
        }

        Duration interval = minInterval == null ? Duration.ZERO : minInterval;

        // Ako postoji otvorena smjena (Check-In bez Check-Out)
        if (zadnjaOtvorenaSmjena != null && zadnjaOtvorenaSmjena.isBezOdjave()) {
            LocalDateTime dolazak = zadnjaOtvorenaSmjena.getVrijemeDolaska();

            if (sada.isBefore(dolazak)) {
                return odbij("Neispravno vrijeme odjave: sistemsko vrijeme je prije vremena dolaska ("
                        + PRIKAZ_VREMENA.format(dolazak) + ").");
            }

            // Smjena starija od MAX_TRAJANJE (24h) je zaboravljena odjava (INV-18)
            if (zadnjaOtvorenaSmjena.isZaboravljenaOdjava(sada)) {
                String upozorenje = "Prethodna smjena od " + PRIKAZ_VREMENA.format(dolazak)
                        + " nije odjavljena (starija od 24 h) — prijavite administratoru radi korekcije.";
                return new Odluka(
                        NfcEvidencijaRezultat.Tip.CHECK_IN,
                        null,
                        sada,
                        null,
                        null,
                        RadnaSmjena.STATUS_OTVORENA,
                        "Dobrodošli, " + kartica.imePrezime() + "! Dolazak je uspješno evidentiran.",
                        upozorenje
                );
            }

            // Zastita od duplog prislanjanja odmah nakon prijave
            Duration protekloOdDolaska = Duration.between(dolazak, sada);
            if (!interval.isZero() && protekloOdDolaska.compareTo(interval) < 0) {
                long preostaloSek = Math.max(1, interval.minus(protekloOdDolaska).toSeconds());
                return odbij("Već ste prijavljeni prije " + protekloOdDolaska.toSeconds()
                        + " s. Sačekajte još " + preostaloSek + " s prije odjave.");
            }

            // Validan Check-Out
            Duration trajanje = RadnaSmjena.izracunajTrajanje(dolazak, sada);
            String noviStatus = zadnjaOtvorenaSmjena.getBrojKorekcija() > 0
                    ? RadnaSmjena.STATUS_KORIGOVANA
                    : RadnaSmjena.STATUS_ZATVORENA;

            return new Odluka(
                    NfcEvidencijaRezultat.Tip.CHECK_OUT,
                    zadnjaOtvorenaSmjena.getSmjenaId(),
                    dolazak,
                    sada,
                    trajanje,
                    noviStatus,
                    "Doviđenja, " + kartica.imePrezime() + "! Odlazak evidentiran ("
                            + RadnaSmjena.formatirajTrajanje(trajanje) + ").",
                    null
            );
        }

        // Nema otvorene smjene — provjeri cooldown od zadnje odjave (zastita od duple prijave odmah nakon odjave)
        if (zadnjiOdlazak != null && !sada.isBefore(zadnjiOdlazak)) {
            Duration protekloOdOdlaska = Duration.between(zadnjiOdlazak, sada);
            if (!interval.isZero() && protekloOdOdlaska.compareTo(interval) < 0) {
                long preostaloSek = Math.max(1, interval.minus(protekloOdOdlaska).toSeconds());
                return odbij("Upravo ste se odjavili prije " + protekloOdOdlaska.toSeconds()
                        + " s. Sačekajte još " + preostaloSek + " s prije nove prijave.");
            }
        }

        // Validan Check-In
        return new Odluka(
                NfcEvidencijaRezultat.Tip.CHECK_IN,
                null,
                sada,
                null,
                null,
                RadnaSmjena.STATUS_OTVORENA,
                "Dobrodošli, " + kartica.imePrezime() + "! Dolazak je uspješno evidentiran.",
                null
        );
    }

    public static String normalizujNacin(String nacin) {
        if (RadnaSmjena.NACIN_NFC.equalsIgnoreCase(nacin)) {
            return RadnaSmjena.NACIN_NFC;
        }
        return RadnaSmjena.NACIN_RUCNO;
    }

    private static Odluka odbij(String razlog) {
        return new Odluka(NfcEvidencijaRezultat.Tip.ODBIJENO, null, null, null, null, null, razlog, null);
    }

    private PodaciKartice pronadjiKarticu(Connection conn, String uid) throws SQLException {
        String sql = """
                SELECT k.kartica_id, k.uid, k.aktivna AS kartica_aktivna,
                       z.zaposlenik_id, z.ime, z.prezime, z.aktivan AS zaposlenik_aktivan,
                       o.odjel_id, o.naziv AS odjel_naziv
                FROM nfc_kartice k
                JOIN zaposlenici z ON z.zaposlenik_id = k.zaposlenik_id
                JOIN odjeli o ON o.odjel_id = z.odjel_id
                WHERE k.uid = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uid);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return new PodaciKartice(
                        rs.getInt("kartica_id"),
                        rs.getString("uid"),
                        rs.getBoolean("kartica_aktivna"),
                        rs.getInt("zaposlenik_id"),
                        rs.getString("ime"),
                        rs.getString("prezime"),
                        rs.getBoolean("zaposlenik_aktivan"),
                        rs.getInt("odjel_id"),
                        rs.getString("odjel_naziv")
                );
            }
        }
    }

    /** Zakljucava zadnju otvorenu smjenu (FOR UPDATE) radi sigurnosti u odnosu na INV-18 korekcije. */
    private RadnaSmjena pronadjiZadnjuOtvorenuSmjenuZaIzmjenu(Connection conn, int zaposlenikId) throws SQLException {
        String sql = """
                SELECT s.smjena_id, s.zaposlenik_id, s.vrijeme_dolaska, s.vrijeme_odlaska,
                       s.nacin_dolaska, s.nacin_odlaska, s.status,
                       (SELECT COUNT(*) FROM korekcije_smjena k WHERE k.smjena_id = s.smjena_id) AS broj_korekcija
                FROM radne_smjene s
                WHERE s.zaposlenik_id = ? AND s.vrijeme_odlaska IS NULL
                ORDER BY s.vrijeme_dolaska DESC, s.smjena_id DESC
                LIMIT 1
                FOR UPDATE
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, zaposlenikId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                RadnaSmjena s = new RadnaSmjena();
                s.setSmjenaId(rs.getLong("smjena_id"));
                s.setZaposlenikId(rs.getInt("zaposlenik_id"));
                s.setVrijemeDolaska(rs.getTimestamp("vrijeme_dolaska").toLocalDateTime());
                Timestamp odlazak = rs.getTimestamp("vrijeme_odlaska");
                s.setVrijemeOdlaska(odlazak == null ? null : odlazak.toLocalDateTime());
                s.setNacinDolaska(rs.getString("nacin_dolaska"));
                s.setNacinOdlaska(rs.getString("nacin_odlaska"));
                s.setStatus(rs.getString("status"));
                s.setBrojKorekcija(rs.getInt("broj_korekcija"));
                return s;
            }
        }
    }

    private LocalDateTime pronadjiZadnjiOdlazak(Connection conn, int zaposlenikId) throws SQLException {
        String sql = """
                SELECT MAX(vrijeme_odlaska) AS zadnji_odlazak
                FROM radne_smjene
                WHERE zaposlenik_id = ? AND vrijeme_odlaska IS NOT NULL
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, zaposlenikId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Timestamp ts = rs.getTimestamp("zadnji_odlazak");
                return ts == null ? null : ts.toLocalDateTime();
            }
        }
    }

    private long kreirajSmjenu(Connection conn, int zaposlenikId, int karticaId, LocalDateTime dolazak, String nacin)
            throws SQLException {
        String sql = """
                INSERT INTO radne_smjene (zaposlenik_id, kartica_dolazak_id, vrijeme_dolaska, nacin_dolaska, status)
                VALUES (?,?,?,?,?)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, zaposlenikId);
            ps.setInt(2, karticaId);
            ps.setTimestamp(3, Timestamp.valueOf(dolazak));
            ps.setString(4, nacin);
            ps.setString(5, RadnaSmjena.STATUS_OTVORENA);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        throw new SQLException("Nije vraćen ID nove radne smjene.");
    }

    private void zatvoriSmjenu(Connection conn, long smjenaId, int karticaId, LocalDateTime odlazak,
                               String nacin, String status) throws SQLException {
        String sql = """
                UPDATE radne_smjene
                SET kartica_odlazak_id = ?, vrijeme_odlaska = ?, nacin_odlaska = ?, status = ?
                WHERE smjena_id = ?
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, karticaId);
            ps.setTimestamp(2, Timestamp.valueOf(odlazak));
            ps.setString(3, nacin);
            ps.setString(4, status);
            ps.setLong(5, smjenaId);
            ps.executeUpdate();
        }
    }

    private void sacuvajOdbijenoVanTransakcije(String siroviUid, String nacin, LocalDateTime vrijeme,
                                               int korisnikId, Integer karticaId, Integer zapId, String razlog) {
        try {
            NfcOcitanje zapis = new NfcOcitanje();
            zapis.setKarticaId(karticaId);
            zapis.setZaposlenikId(zapId);
            zapis.setUnosioKorisnikId(korisnikId);
            zapis.setOcitaniUid(siroviUid);
            zapis.setDatumVrijeme(vrijeme);
            zapis.setNacinOcitanja(nacin);
            zapis.setRezultat(NfcOcitanje.REZULTAT_ODBIJENO);
            zapis.setRazlogOdbijanja(razlog);
            ocitanjeDAO.sacuvaj(DatabaseConnection.getInstance().getConnection(), zapis);
        } catch (SQLException ignored) {
            // Ne prekida prikaz poruke korisniku ako audit upis neispravnog formata ne uspije
        }
    }
}