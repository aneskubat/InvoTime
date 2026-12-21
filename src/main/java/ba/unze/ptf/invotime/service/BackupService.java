package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.dao.BackupEvidencijaDAO;
import ba.unze.ptf.invotime.model.BackupEvidencija;
import ba.unze.ptf.invotime.model.Korisnik;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.BackupUtil;
import ba.unze.ptf.invotime.util.BackupUtil.BackupRezultat;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

/**
 * Poslovni servis za Backup i Restore MySQL baze podataka (INV-23).
 * Provjerava RBAC dozvolu ({@link Permisija#BACKUP_RESTORE}), pokrece {@link BackupUtil}
 * i biljezi ishod svake operacije u {@code backup_evidencija}.
 */
public class BackupService {

    private final AuthorizationService auth;
    private final BackupEvidencijaDAO evidencijaDAO;

    public BackupService() {
        this(new AuthorizationService(), new BackupEvidencijaDAO());
    }

    public BackupService(AuthorizationService auth, BackupEvidencijaDAO evidencijaDAO) {
        this.auth = auth;
        this.evidencijaDAO = evidencijaDAO;
    }

    public BackupRezultat kreirajBackup(Path odrediste) throws IOException, SQLException {
        Korisnik admin = auth.zahtijevajPrijavu();
        auth.zahtijevajPermisiju(Permisija.BACKUP_RESTORE);

        try {
            BackupRezultat rezultat = BackupUtil.kreirajBackup(odrediste);
            zabiljezi(admin.getKorisnikId(), BackupEvidencija.TIP_BACKUP,
                    rezultat.datoteka(), BackupEvidencija.STATUS_USPJESNO,
                    rezultat.opis() + " Veličina: " + rezultat.formatiranaVelicina()
                            + " | Putanja: " + rezultat.datoteka().toAbsolutePath());
            return rezultat;
        } catch (IOException | SQLException | RuntimeException e) {
            zabiljezi(admin.getKorisnikId(), BackupEvidencija.TIP_BACKUP,
                    odrediste, BackupEvidencija.STATUS_NEUSPJESNO, e.getMessage());
            throw e;
        }
    }

    public BackupRezultat izvrsiRestore(Path sqlFajl) throws IOException, SQLException {
        Korisnik admin = auth.zahtijevajPrijavu();
        auth.zahtijevajPermisiju(Permisija.BACKUP_RESTORE);

        try {
            BackupRezultat rezultat = BackupUtil.izvrsiRestore(sqlFajl);
            // Osvjezi konekciju da svi naredni upiti citaju obnovljeno stanje baze
            DatabaseConnection.getInstance().zatvoriKonekciju();
            zabiljezi(admin.getKorisnikId(), BackupEvidencija.TIP_RESTORE,
                    rezultat.datoteka(), BackupEvidencija.STATUS_USPJESNO,
                    rezultat.opis() + " Veličina: " + rezultat.formatiranaVelicina()
                            + " | Izvor: " + rezultat.datoteka().toAbsolutePath());
            return rezultat;
        } catch (IOException | SQLException | RuntimeException e) {
            zabiljezi(admin.getKorisnikId(), BackupEvidencija.TIP_RESTORE,
                    sqlFajl, BackupEvidencija.STATUS_NEUSPJESNO, e.getMessage());
            throw e;
        }
    }

    public List<BackupEvidencija> dohvatiEvidenciju() throws SQLException {
        auth.zahtijevajPermisiju(Permisija.BACKUP_RESTORE);
        return evidencijaDAO.dohvatiZadnje(50);
    }

    private void zabiljezi(int korisnikId, String tip, Path putanja, String status, String detalji) {
        try {
            BackupEvidencija zapis = new BackupEvidencija();
            zapis.setKorisnikId(korisnikId);
            zapis.setTipOperacije(tip);
            String naziv = putanja != null && putanja.getFileName() != null
                    ? putanja.getFileName().toString()
                    : "nepoznato.sql";
            zapis.setNazivDatoteke(naziv);
            zapis.setStatus(status);
            zapis.setDetalji(detalji);
            evidencijaDAO.sacuvaj(zapis);
        } catch (SQLException ignored) {
            // Upis u evidenciju ne smije sakriti originalnu poruku uspjeha ili greske
        }
    }
}