package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.BackupEvidencija;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Evidencija Backup/Restore operacija u tabeli {@code backup_evidencija} (INV-23).
 * Pristup dozvoljen iskljucivo korisnicima sa permisijom {@link Permisija#BACKUP_RESTORE} (ADMIN).
 */
public class BackupEvidencijaDAO {

    private final AuthorizationService auth;

    public BackupEvidencijaDAO() {
        this(new AuthorizationService());
    }

    public BackupEvidencijaDAO(AuthorizationService auth) {
        this.auth = auth;
    }

    private Connection db() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public void sacuvaj(BackupEvidencija zapis) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.BACKUP_RESTORE);
        String sql = """
                INSERT INTO backup_evidencija (korisnik_id, tip_operacije, naziv_datoteke, status, detalji)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setInt(1, zapis.getKorisnikId());
            ps.setString(2, zapis.getTipOperacije());
            ps.setString(3, skrati(zapis.getNazivDatoteke(), 255));
            ps.setString(4, zapis.getStatus());
            ps.setString(5, zapis.getDetalji());
            ps.executeUpdate();
        }
    }

    public List<BackupEvidencija> dohvatiZadnje(int limit) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.BACKUP_RESTORE);
        int ogranicenje = Math.max(1, Math.min(limit, 100));
        String sql = """
                SELECT b.backup_id, b.korisnik_id, k.korisnicko_ime,
                       b.tip_operacije, b.naziv_datoteke, b.status, b.datum_operacije, b.detalji
                FROM backup_evidencija b
                JOIN korisnici k ON k.korisnik_id = b.korisnik_id
                ORDER BY b.datum_operacije DESC, b.backup_id DESC
                LIMIT ?
                """;
        List<BackupEvidencija> lista = new ArrayList<>();
        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setInt(1, ogranicenje);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BackupEvidencija b = new BackupEvidencija();
                    b.setBackupId(rs.getLong("backup_id"));
                    b.setKorisnikId(rs.getInt("korisnik_id"));
                    b.setKorisnickoIme(rs.getString("korisnicko_ime"));
                    b.setTipOperacije(rs.getString("tip_operacije"));
                    b.setNazivDatoteke(rs.getString("naziv_datoteke"));
                    b.setStatus(rs.getString("status"));
                    Timestamp ts = rs.getTimestamp("datum_operacije");
                    b.setDatumOperacije(ts == null ? null : ts.toLocalDateTime());
                    b.setDetalji(rs.getString("detalji"));
                    lista.add(b);
                }
            }
        }
        return lista;
    }

    private static String skrati(String tekst, int max) {
        if (tekst == null) return "";
        String cist = tekst.trim();
        return cist.length() <= max ? cist : cist.substring(0, max);
    }
}