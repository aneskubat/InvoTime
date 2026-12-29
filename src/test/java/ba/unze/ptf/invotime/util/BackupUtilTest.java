package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.AccessDeniedException;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.service.BackupService;
import ba.unze.ptf.invotime.util.BackupUtil.DbConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BackupUtilTest {

    @AfterEach
    void ocistiSesiju() {
        SessionManager.getInstance().odjavi();
    }

    @Test
    void parsiraStandardniJdbcUrlSaPortomIParametrima() {
        String url = "jdbc:mysql://localhost:3306/invotime?useSSL=false&serverTimezone=Europe/Sarajevo";
        DbConfig cfg = BackupUtil.parsirajJdbcUrl(url, "root", "tajna", null);
        assertEquals("localhost", cfg.host());
        assertEquals(3306, cfg.port());
        assertEquals("invotime", cfg.baza());
        assertEquals("root", cfg.korisnik());
        assertEquals("tajna", cfg.lozinka());
    }

    @Test
    void parsiraJdbcUrlBezEksplicitnogPorta() {
        DbConfig cfg = BackupUtil.parsirajJdbcUrl("jdbc:mysql://127.0.0.1/invotime", "admin", "", null);
        assertEquals("127.0.0.1", cfg.host());
        assertEquals(3306, cfg.port());
        assertEquals("invotime", cfg.baza());
    }

    @Test
    void odbijaNeispravanJdbcUrl() {
        assertThrows(IllegalArgumentException.class,
                () -> BackupUtil.parsirajJdbcUrl("jdbc:postgresql://localhost/invotime", "root", "", null));
        assertThrows(IllegalArgumentException.class,
                () -> BackupUtil.parsirajJdbcUrl("", "root", "", null));
    }

    @Test
    void predlazeValidnoImeBackupFajla() {
        String naziv = BackupUtil.predloziNazivFajla(LocalDateTime.of(2026, 12, 21, 20, 35, 9));
        assertEquals("invotime_backup_2026-12-21_20-35-09.sql", naziv);
    }

    @Test
    void validirajBackupPutanjuAutomatskiDodajeSqlEkstenziju(@TempDir Path tempDir) {
        Path bezEkstenzije = tempDir.resolve("moj_backup");
        Path rezultat = BackupUtil.validirajBackupPutanju(bezEkstenzije);
        assertEquals(tempDir.resolve("moj_backup.sql"), rezultat);
    }

    @Test
    void validirajRestoreFajlPrihvataValidanSql(@TempDir Path tempDir) throws IOException {
        Path fajl = tempDir.resolve("backup.sql");
        Files.writeString(fajl, "CREATE TABLE test (id INT);\nINSERT INTO test VALUES (1);", StandardCharsets.UTF_8);
        assertDoesNotThrow(() -> BackupUtil.validirajRestoreFajl(fajl));
    }

    @Test
    void validirajRestoreFajlOdbijaPrazanPogresnuEkstenzijuINepostojeci(@TempDir Path tempDir) throws IOException {
        Path prazan = tempDir.resolve("prazan.sql");
        Files.writeString(prazan, "", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> BackupUtil.validirajRestoreFajl(prazan));

        Path pogresnaEkstenzija = tempDir.resolve("backup.txt");
        Files.writeString(pogresnaEkstenzija, "CREATE TABLE a (id INT);", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> BackupUtil.validirajRestoreFajl(pogresnaEkstenzija));

        Path nijeSql = tempDir.resolve("tekst.sql");
        Files.writeString(nijeSql, "Ovo je obican tekst bez SQL komandi;", StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> BackupUtil.validirajRestoreFajl(nijeSql));

        assertThrows(IllegalArgumentException.class,
                () -> BackupUtil.validirajRestoreFajl(tempDir.resolve("ne_postoji.sql")));
    }

    @Test
    void razdvajaSqlNaredbePostujuciKomentareIStringoveSaTackaZarezom() {
        String sql = """
                -- Linijski komentar ; koji se ignorise
                # Jos jedan komentar ;
                /* Blok komentar ; */
                SET FOREIGN_KEY_CHECKS = 0;
                INSERT INTO klijenti (naziv) VALUES ('M. S. COMPANY; Zenica');
                INSERT INTO klijenti (naziv) VALUES ('Test \\'navodnik\\'; kraj');
                SET FOREIGN_KEY_CHECKS = 1;
                """;
        List<String> naredbe = BackupUtil.razdvojiSqlNaredbe(sql);
        assertEquals(4, naredbe.size());
        assertEquals("SET FOREIGN_KEY_CHECKS = 0", naredbe.get(0));
        assertTrue(naredbe.get(1).contains("'M. S. COMPANY; Zenica'"));
        assertTrue(naredbe.get(2).contains("'Test \\'navodnik\\'; kraj'"));
        assertEquals("SET FOREIGN_KEY_CHECKS = 1", naredbe.get(3));
    }

    @Test
    void formatiraSqlVrijednostiIspravno() {
        assertEquals("NULL", BackupUtil.formatirajSqlVrijednost(null));
        assertEquals("1", BackupUtil.formatirajSqlVrijednost(true));
        assertEquals("0", BackupUtil.formatirajSqlVrijednost(false));
        assertEquals("42", BackupUtil.formatirajSqlVrijednost(42));
        assertEquals("'O\\'Brien\\nRed 2'", BackupUtil.formatirajSqlVrijednost("O'Brien\nRed 2"));
        assertEquals("X'0A1F'", BackupUtil.formatirajSqlVrijednost(new byte[]{0x0A, 0x1F}));
    }

    @Test
    void backupServiceOdbijaPristupRadnikuIRacunovodji(@TempDir Path tempDir) {
        BackupService service = new BackupService(new AuthorizationService(), new ba.unze.ptf.invotime.dao.BackupEvidencijaDAO());
        Path cilj = tempDir.resolve("test.sql");

        Korisnik radnik = korisnikSaUlogom("RADNIK");
        SessionManager.getInstance().prijavi(radnik);
        assertThrows(AccessDeniedException.class, () -> service.kreirajBackup(cilj));
        assertThrows(AccessDeniedException.class, () -> service.izvrsiRestore(cilj));

        Korisnik racunovodja = korisnikSaUlogom("RACUNOVODJA");
        SessionManager.getInstance().prijavi(racunovodja);
        assertThrows(AccessDeniedException.class, () -> service.kreirajBackup(cilj));
        assertThrows(AccessDeniedException.class, () -> service.izvrsiRestore(cilj));
    }

    private static Korisnik korisnikSaUlogom(String uloga) {
        Korisnik k = new Korisnik();
        k.setKorisnikId(1);
        k.setZaposlenikId(1);
        k.setUlogaNaziv(uloga);
        k.setAktivan(true);
        k.setZaposlenikAktivan(true);
        return k;
    }
}