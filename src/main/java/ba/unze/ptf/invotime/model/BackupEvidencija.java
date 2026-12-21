package ba.unze.ptf.invotime.model;

import java.time.LocalDateTime;

/**
 * Zapis jedne operacije sigurnosnog arhiviranja ili oporavka iz tabele {@code backup_evidencija} (INV-23).
 */
public class BackupEvidencija {

    public static final String TIP_BACKUP = "BACKUP";
    public static final String TIP_RESTORE = "RESTORE";

    public static final String STATUS_USPJESNO = "USPJESNO";
    public static final String STATUS_NEUSPJESNO = "NEUSPJESNO";

    private long backupId;
    private int korisnikId;
    private String korisnickoIme;
    private String tipOperacije;
    private String nazivDatoteke;
    private String status;
    private LocalDateTime datumOperacije;
    private String detalji;

    public long getBackupId() { return backupId; }
    public void setBackupId(long v) { backupId = v; }
    public int getKorisnikId() { return korisnikId; }
    public void setKorisnikId(int v) { korisnikId = v; }
    public String getKorisnickoIme() { return korisnickoIme; }
    public void setKorisnickoIme(String v) { korisnickoIme = v; }
    public String getTipOperacije() { return tipOperacije; }
    public void setTipOperacije(String v) { tipOperacije = v; }
    public String getNazivDatoteke() { return nazivDatoteke; }
    public void setNazivDatoteke(String v) { nazivDatoteke = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
    public LocalDateTime getDatumOperacije() { return datumOperacije; }
    public void setDatumOperacije(LocalDateTime v) { datumOperacije = v; }
    public String getDetalji() { return detalji; }
    public void setDetalji(String v) { detalji = v; }
}