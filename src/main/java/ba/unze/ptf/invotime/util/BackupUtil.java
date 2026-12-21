package ba.unze.ptf.invotime.util;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sigurnosno arhiviranje (Backup) i oporavak (Restore) MySQL baze podataka (INV-23).
 * Primarno koristi {@code mysqldump}/{@code mysql} CLI alate ako su dostupni,
 * a ako nisu instalirani na racunaru automatski koristi ugradjeni JDBC SQL mehanizam.
 */
public final class BackupUtil {

    private static final DateTimeFormatter NAZIV_FAJLA_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter ZAGLAVLJE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private static final Pattern JDBC_MYSQL_URL =
            Pattern.compile("^jdbc:mysql://([^/:?]+)(?::(\\d+))?/([^?]+).*$", Pattern.CASE_INSENSITIVE);

    private static final long CLI_TIMEOUT_SEKUNDI = 300L;

    private BackupUtil() {}

    /** Parametri konekcije izdvojeni iz {@code db.properties}. */
    public record DbConfig(String host, int port, String baza, String korisnik, String lozinka, String mysqlBinDir) {}

    /** Rezultat izvrsene Backup ili Restore operacije. */
    public record BackupRezultat(Path datoteka, long velicinaBajtova, String mehanizam, long trajanjeMs, String opis) {
        public String formatiranaVelicina() {
            if (velicinaBajtova < 1024) return velicinaBajtova + " B";
            double kb = velicinaBajtova / 1024.0;
            if (kb < 1024.0) return String.format(Locale.ROOT, "%.1f KB", kb);
            return String.format(Locale.ROOT, "%.2f MB", kb / 1024.0);
        }
    }

    /** Predlaze standardizovano ime backup fajla, npr. {@code invotime_backup_2026-12-21_20-30-00.sql}. */
    public static String predloziNazivFajla(LocalDateTime vrijeme) {
        LocalDateTime t = vrijeme == null ? LocalDateTime.now() : vrijeme;
        return "invotime_backup_" + NAZIV_FAJLA_FORMAT.format(t) + ".sql";
    }

    /** Ucitava i parsira MySQL parametre iz {@code src/main/resources/db.properties}. */
    public static DbConfig ucitajKonfiguraciju() throws IOException {
        Properties props = new Properties();
        try (InputStream in = BackupUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) {
                throw new IOException("Konfiguracijski fajl 'db.properties' nije pronađen u resursima.");
            }
            props.load(in);
        }
        String url = props.getProperty("db.url");
        String user = props.getProperty("db.user");
        String password = props.getProperty("db.password", "");
        String binDir = props.getProperty("db.mysql.bin");

        if (url == null || url.isBlank() || user == null || user.isBlank()) {
            throw new IOException("Nedostaju 'db.url' ili 'db.user' parametri u db.properties.");
        }
        return parsirajJdbcUrl(url, user, password, binDir);
    }

    /** Parsira JDBC MySQL URL u host, port i naziv baze (testira se JUnit-om). */
    public static DbConfig parsirajJdbcUrl(String jdbcUrl, String user, String password, String mysqlBinDir) {
        if (jdbcUrl == null || jdbcUrl.isBlank()) {
            throw new IllegalArgumentException("JDBC URL ne smije biti prazan.");
        }
        Matcher m = JDBC_MYSQL_URL.matcher(jdbcUrl.trim());
        if (!m.matches()) {
            throw new IllegalArgumentException("Nepodržan format JDBC URL-a: " + jdbcUrl);
        }
        String host = m.group(1);
        int port = m.group(2) == null ? 3306 : Integer.parseInt(m.group(2));
        String baza = m.group(3);
        if (baza.isBlank()) {
            throw new IllegalArgumentException("Naziv baze podataka nije naveden u JDBC URL-u.");
        }
        return new DbConfig(host, port, baza, user, password == null ? "" : password,
                mysqlBinDir == null || mysqlBinDir.isBlank() ? null : mysqlBinDir.trim());
    }

    /** Validira odredisnu putanju za snimanje backupa i osigurava {@code .sql} ekstenziju. */
    public static Path validirajBackupPutanju(Path putanja) {
        if (putanja == null) {
            throw new IllegalArgumentException("Odaberite lokaciju za spremanje sigurnosne kopije.");
        }
        String ime = putanja.getFileName() == null ? "" : putanja.getFileName().toString().trim();
        if (ime.isEmpty()) {
            throw new IllegalArgumentException("Naziv datoteke za backup je obavezan.");
        }
        Path rezultat = ime.toLowerCase(Locale.ROOT).endsWith(".sql")
                ? putanja
                : putanja.resolveSibling(ime + ".sql");

        Path roditelj = rezultat.toAbsolutePath().getParent();
        if (roditelj != null && !Files.exists(roditelj)) {
            throw new IllegalArgumentException("Odabrani direktorij ne postoji: " + roditelj);
        }
        return rezultat;
    }

    /** Validira postojeci {@code .sql} fajl prije pokretanja Restore operacije. */
    public static void validirajRestoreFajl(Path sqlFajl) throws IOException {
        if (sqlFajl == null) {
            throw new IllegalArgumentException("Odaberite .sql datoteku za oporavak.");
        }
        if (!Files.exists(sqlFajl) || !Files.isRegularFile(sqlFajl)) {
            throw new IllegalArgumentException("Odabrana datoteka ne postoji: " + sqlFajl);
        }
        String naziv = sqlFajl.getFileName().toString().toLowerCase(Locale.ROOT);
        if (!naziv.endsWith(".sql")) {
            throw new IllegalArgumentException("Datoteka za oporavak mora imati ekstenziju .sql.");
        }
        if (Files.size(sqlFajl) == 0) {
            throw new IllegalArgumentException("Odabrana .sql datoteka je prazna.");
        }
        String sadrzaj = Files.readString(sqlFajl, StandardCharsets.UTF_8);
        List<String> naredbe = razdvojiSqlNaredbe(sadrzaj);
        if (naredbe.isEmpty()) {
            throw new IllegalArgumentException("Datoteka ne sadrži nijednu važeću SQL naredbu.");
        }
        String gornji = sadrzaj.toUpperCase(Locale.ROOT);
        boolean izgledaKaoSql = gornji.contains("CREATE TABLE")
                || gornji.contains("INSERT INTO")
                || gornji.contains("DROP TABLE")
                || gornji.contains("UPDATE ")
                || gornji.contains("ALTER TABLE");
        if (!izgledaKaoSql) {
            throw new IllegalArgumentException(
                    "Odabrana datoteka ne izgleda kao validan MySQL backup (nema CREATE/INSERT/DROP naredbi).");
        }
    }

    /**
     * Kreira kompletan {@code .sql} dump baze podataka na zadatu lokaciju.
     */
    public static BackupRezultat kreirajBackup(Path odrediste) throws IOException, SQLException {
        Path cilj = validirajBackupPutanju(odrediste);
        DbConfig cfg = ucitajKonfiguraciju();
        long pocetak = System.currentTimeMillis();

        Path mysqldump = pronadjiMySqlAlat("mysqldump", cfg.mysqlBinDir());
        if (mysqldump != null) {
            izvrsiMysqldump(mysqldump, cfg, cilj);
            long velicina = Files.size(cilj);
            if (velicina == 0) {
                throw new IOException("mysqldump je kreirao praznu datoteku.");
            }
            long trajanje = System.currentTimeMillis() - pocetak;
            return new BackupRezultat(cilj, velicina, "mysqldump", trajanje,
                    "Kreiran kompletan MySQL dump putem mysqldump alata.");
        }

        // Fallback: ugradjeni JDBC SQL dump (radi i na racunarima bez mysqldump u PATH-u)
        int brojTabela = kreirajBackupPrekoJdbc(cfg, cilj);
        long velicina = Files.size(cilj);
        long trajanje = System.currentTimeMillis() - pocetak;
        return new BackupRezultat(cilj, velicina, "JDBC SQL", trajanje,
                "Kreiran kompletan SQL dump (" + brojTabela + " tabela) putem JDBC mehanizma.");
    }

    /**
     * Izvrsava oporavak (Restore) baze podataka iz postojeceg {@code .sql} fajla.
     */
    public static BackupRezultat izvrsiRestore(Path sqlFajl) throws IOException, SQLException {
        validirajRestoreFajl(sqlFajl);
        DbConfig cfg = ucitajKonfiguraciju();
        long pocetak = System.currentTimeMillis();
        long velicina = Files.size(sqlFajl);

        Path mysqlCli = pronadjiMySqlAlat("mysql", cfg.mysqlBinDir());
        if (mysqlCli != null) {
            izvrsiMysqlRestoreCli(mysqlCli, cfg, sqlFajl);
            long trajanje = System.currentTimeMillis() - pocetak;
            return new BackupRezultat(sqlFajl, velicina, "mysql CLI", trajanje,
                    "Oporavak baze uspješno izvršen putem mysql CLI alata.");
        }

        int izvrsenih = izvrsiRestorePrekoJdbc(sqlFajl);
        long trajanje = System.currentTimeMillis() - pocetak;
        return new BackupRezultat(sqlFajl, velicina, "JDBC SQL", trajanje,
                "Oporavak baze uspješno izvršen (" + izvrsenih + " SQL naredbi) putem JDBC mehanizma.");
    }

    /**
     * Razdvaja sadrzaj {@code .sql} datoteke na pojedinacne SQL naredbe.
     * Postuje string literale ('...'), escape znakove (\'), komentare (--, #, /* ... *\/) i DELIMITER.
     */
    public static List<String> razdvojiSqlNaredbe(String sqlSadrzaj) {
        List<String> naredbe = new ArrayList<>();
        if (sqlSadrzaj == null || sqlSadrzaj.isBlank()) {
            return naredbe;
        }
        StringBuilder trenutna = new StringBuilder();
        boolean uJednostrukim = false;
        boolean uDvostrukim = false;
        boolean uBacktick = false;
        boolean uBlokKomentaru = false;
        boolean uLinijskomKomentaru = false;

        int n = sqlSadrzaj.length();
        for (int i = 0; i < n; i++) {
            char c = sqlSadrzaj.charAt(i);
            char sljedeci = i + 1 < n ? sqlSadrzaj.charAt(i + 1) : '\0';

            if (uLinijskomKomentaru) {
                if (c == '\n') {
                    uLinijskomKomentaru = false;
                    trenutna.append('\n');
                }
                continue;
            }
            if (uBlokKomentaru) {
                if (c == '*' && sljedeci == '/') {
                    uBlokKomentaru = false;
                    i++;
                }
                continue;
            }
            if (uJednostrukim) {
                trenutna.append(c);
                if (c == '\\' && i + 1 < n) {
                    trenutna.append(sljedeci);
                    i++;
                } else if (c == '\'' && sljedeci == '\'') {
                    trenutna.append(sljedeci);
                    i++;
                } else if (c == '\'') {
                    uJednostrukim = false;
                }
                continue;
            }
            if (uDvostrukim) {
                trenutna.append(c);
                if (c == '\\' && i + 1 < n) {
                    trenutna.append(sljedeci);
                    i++;
                } else if (c == '"') {
                    uDvostrukim = false;
                }
                continue;
            }
            if (uBacktick) {
                trenutna.append(c);
                if (c == '`') {
                    uBacktick = false;
                }
                continue;
            }

            // Provjera pocetka komentara izvan stringova
            if (c == '-' && sljedeci == '-' && (i + 2 >= n || Character.isWhitespace(sqlSadrzaj.charAt(i + 2)))) {
                uLinijskomKomentaru = true;
                i++;
                continue;
            }
            if (c == '#') {
                uLinijskomKomentaru = true;
                continue;
            }
            if (c == '/' && sljedeci == '*') {
                // MySQL conditional comment /*!40101 ... */ se preskace kao komentar ako ne zelimo posebnu obradu
                uBlokKomentaru = true;
                i++;
                continue;
            }

            if (c == '\'') {
                uJednostrukim = true;
                trenutna.append(c);
            } else if (c == '"') {
                uDvostrukim = true;
                trenutna.append(c);
            } else if (c == '`') {
                uBacktick = true;
                trenutna.append(c);
            } else if (c == ';') {
                String gotovo = trenutna.toString().trim();
                if (!gotovo.isEmpty()) {
                    naredbe.add(gotovo);
                }
                trenutna.setLength(0);
            } else {
                trenutna.append(c);
            }
        }

        String ostatak = trenutna.toString().trim();
        if (!ostatak.isEmpty()) {
            naredbe.add(ostatak);
        }
        return naredbe;
    }

    /** Formatira Java vrijednost u siguran MySQL SQL literal za INSERT naredbu. */
    public static String formatirajSqlVrijednost(Object vrijednost) {
        if (vrijednost == null) {
            return "NULL";
        }
        if (vrijednost instanceof Boolean b) {
            return b ? "1" : "0";
        }
        if (vrijednost instanceof Number) {
            return vrijednost.toString();
        }
        if (vrijednost instanceof byte[] bytes) {
            StringBuilder hex = new StringBuilder(bytes.length * 2 + 3);
            hex.append("X'");
            for (byte b : bytes) {
                hex.append(String.format("%02X", b & 0xFF));
            }
            hex.append('\'');
            return hex.toString();
        }
        String tekst = vrijednost.toString();
        StringBuilder sb = new StringBuilder(tekst.length() + 4);
        sb.append('\'');
        for (int i = 0; i < tekst.length(); i++) {
            char c = tekst.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '\'' -> sb.append("\\'");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\0' -> sb.append("\\0");
                case '\u001a' -> sb.append("\\Z");
                default -> sb.append(c);
            }
        }
        sb.append('\'');
        return sb.toString();
    }

    /**
     * Trazi {@code mysqldump} ili {@code mysql} izvrsni fajl: u konfigurisanom direktoriju,
     * u sistemskom PATH-u, te na tipicnim Windows/XAMPP/Linux lokacijama.
     */
    public static Path pronadjiMySqlAlat(String nazivAlata, String konfigurisaniBinDir) {
        boolean windows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        String exe = windows ? nazivAlata + ".exe" : nazivAlata;

        // 1. Eksplicitno podesen db.mysql.bin u db.properties
        if (konfigurisaniBinDir != null && !konfigurisaniBinDir.isBlank()) {
            Path kandidat = Paths.get(konfigurisaniBinDir, exe);
            if (Files.isExecutable(kandidat)) return kandidat;
        }

        // 2. Sistemski PATH
        String pathEnv = System.getenv("PATH");
        if (pathEnv != null) {
            String separator = System.getProperty("path.separator");
            for (String dir : pathEnv.split(Pattern.quote(separator))) {
                if (dir.isBlank()) continue;
                try {
                    Path kandidat = Paths.get(dir.trim(), exe);
                    if (Files.isRegularFile(kandidat) && Files.isExecutable(kandidat)) {
                        return kandidat;
                    }
                } catch (Exception ignored) {
                    // Preskoci neispravnu PATH stavku
                }
            }
        }

        // 3. Uobicajene instalacione lokacije na Windowsu (MySQL Server, XAMPP, MariaDB, WAMP)
        if (windows) {
            List<Path> tipicne = new ArrayList<>();
            tipicne.add(Paths.get("C:\\xampp\\mysql\\bin", exe));
            dodajPodfoldereBin(Paths.get("C:\\Program Files\\MySQL"), exe, tipicne);
            dodajPodfoldereBin(Paths.get("C:\\Program Files\\MariaDB"), exe, tipicne);
            dodajPodfoldereBin(Paths.get("C:\\wamp64\\bin\\mysql"), exe, tipicne);
            for (Path p : tipicne) {
                if (Files.isRegularFile(p) && Files.isExecutable(p)) {
                    return p;
                }
            }
        }

        return null;
    }

    private static void dodajPodfoldereBin(Path baza, String exe, List<Path> lista) {
        if (!Files.isDirectory(baza)) return;
        try (var stream = Files.list(baza)) {
            stream.filter(Files::isDirectory).forEach(sub -> lista.add(sub.resolve("bin").resolve(exe)));
        } catch (IOException ignored) {
            // Ignorisi ako folder nije citljiv
        }
    }

    private static void izvrsiMysqldump(Path mysqldump, DbConfig cfg, Path cilj) throws IOException {
        List<String> komanda = List.of(
                mysqldump.toString(),
                "-h", cfg.host(),
                "-P", String.valueOf(cfg.port()),
                "-u", cfg.korisnik(),
                "--single-transaction",
                "--routines",
                "--triggers",
                "--add-drop-table",
                "--default-character-set=utf8mb4",
                "--result-file=" + cilj.toAbsolutePath(),
                cfg.baza()
        );
        pokreniProces(komanda, cfg.lozinka(), null, "mysqldump");
    }

    private static void izvrsiMysqlRestoreCli(Path mysqlCli, DbConfig cfg, Path sqlFajl) throws IOException {
        List<String> komanda = List.of(
                mysqlCli.toString(),
                "-h", cfg.host(),
                "-P", String.valueOf(cfg.port()),
                "-u", cfg.korisnik(),
                "--default-character-set=utf8mb4",
                cfg.baza()
        );
        pokreniProces(komanda, cfg.lozinka(), sqlFajl, "mysql");
    }

    private static void pokreniProces(List<String> komanda, String lozinka, Path ulazniFajl, String nazivAlata)
            throws IOException {
        ProcessBuilder pb = new ProcessBuilder(komanda);
        pb.redirectErrorStream(true);
        if (lozinka != null && !lozinka.isEmpty()) {
            pb.environment().put("MYSQL_PWD", lozinka);
        }
        if (ulazniFajl != null) {
            pb.redirectInput(ulazniFajl.toFile());
        }

        Process proces = pb.start();
        StringBuilder izlaz = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(proces.getInputStream(), StandardCharsets.UTF_8))) {
            String linija;
            while ((linija = reader.readLine()) != null) {
                if (izlaz.length() < 4000) {
                    izlaz.append(linija).append('\n');
                }
            }
        }

        try {
            boolean zavrsen = proces.waitFor(CLI_TIMEOUT_SEKUNDI, TimeUnit.SECONDS);
            if (!zavrsen) {
                proces.destroyForcibly();
                throw new IOException("Proces '" + nazivAlata + "' je prekoračio dozvoljeno vrijeme izvršavanja.");
            }
            int kod = proces.exitValue();
            if (kod != 0) {
                String detalj = izlaz.toString().trim();
                throw new IOException("Alat '" + nazivAlata + "' je završio sa greškom (kod " + kod + ")"
                        + (detalj.isEmpty() ? "." : ": " + detalj));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            proces.destroyForcibly();
            throw new IOException("Operacija je prekinuta.", e);
        }
    }

    private static int kreirajBackupPrekoJdbc(DbConfig cfg, Path cilj) throws IOException, SQLException {
        Connection conn = DatabaseConnection.getInstance().getConnection();
        List<String> tabele = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SHOW FULL TABLES WHERE Table_type = 'BASE TABLE'")) {
            while (rs.next()) {
                tabele.add(rs.getString(1));
            }
        }

        try (BufferedWriter w = Files.newBufferedWriter(cilj, StandardCharsets.UTF_8)) {
            w.write("-- ============================================================\n");
            w.write("-- InvoTime MySQL sigurnosna kopija (Backup)\n");
            w.write("-- Baza: " + cfg.baza() + "\n");
            w.write("-- Datum kreiranja: " + ZAGLAVLJE_FORMAT.format(LocalDateTime.now()) + "\n");
            w.write("-- ============================================================\n\n");
            w.write("SET NAMES utf8mb4;\n");
            w.write("SET FOREIGN_KEY_CHECKS = 0;\n\n");

            for (String tabela : tabele) {
                w.write("-- Struktura i podaci tabele `" + tabela + "`\n");
                w.write("DROP TABLE IF EXISTS `" + tabela + "`;\n");

                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery("SHOW CREATE TABLE `" + tabela + "`")) {
                    if (rs.next()) {
                        w.write(rs.getString(2));
                        w.write(";\n\n");
                    }
                }

                try (Statement st = conn.createStatement();
                     ResultSet rs = st.executeQuery("SELECT * FROM `" + tabela + "`")) {
                    ResultSetMetaData meta = rs.getMetaData();
                    int brojKolona = meta.getColumnCount();
                    StringBuilder kolone = new StringBuilder();
                    for (int i = 1; i <= brojKolona; i++) {
                        if (i > 1) kolone.append(", ");
                        kolone.append('`').append(meta.getColumnName(i)).append('`');
                    }

                    while (rs.next()) {
                        w.write("INSERT INTO `" + tabela + "` (" + kolone + ") VALUES (");
                        for (int i = 1; i <= brojKolona; i++) {
                            if (i > 1) w.write(", ");
                            w.write(formatirajSqlVrijednost(rs.getObject(i)));
                        }
                        w.write(");\n");
                    }
                    w.write("\n");
                }
            }

            w.write("SET FOREIGN_KEY_CHECKS = 1;\n");
        }
        return tabele.size();
    }

    private static int izvrsiRestorePrekoJdbc(Path sqlFajl) throws IOException, SQLException {
        String sadrzaj = Files.readString(sqlFajl, StandardCharsets.UTF_8);
        List<String> naredbe = razdvojiSqlNaredbe(sadrzaj);

        Connection conn = DatabaseConnection.getInstance().getConnection();
        int izvrsenih = 0;
        try (Statement st = conn.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS = 0");
            try {
                for (String naredba : naredbe) {
                    String gornji = naredba.trim().toUpperCase(Locale.ROOT);
                    if (gornji.isEmpty() || gornji.startsWith("DELIMITER ")) {
                        continue;
                    }
                    st.execute(naredba);
                    izvrsenih++;
                }
            } finally {
                try {
                    st.execute("SET FOREIGN_KEY_CHECKS = 1");
                } catch (SQLException ignored) {
                    // Ignorisi pri zatvaranju ako je konekcija prekinuta
                }
            }
        }
        return izvrsenih;
    }
}