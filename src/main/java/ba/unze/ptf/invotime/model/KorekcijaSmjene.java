package ba.unze.ptf.invotime.model;

import java.time.LocalDateTime;

/** Administratorska korekcija vremena dolaska ili odlaska iz tabele {@code korekcije_smjena}. */
public class KorekcijaSmjene {

    /** Sta se koriguje; vrijednosti odgovaraju CHECK ogranicenju kolone {@code tip_korekcije}. */
    public enum Tip {
        DOLAZAK("Dolazak (Check-In)"),
        ODLAZAK("Odlazak (Check-Out)");

        private final String prikaz;

        Tip(String prikaz) {
            this.prikaz = prikaz;
        }

        @Override
        public String toString() { return prikaz; }
    }

    private long korekcijaId;
    private long smjenaId;
    private int adminKorisnikId;
    private String adminKorisnickoIme;
    private Tip tip;
    private LocalDateTime staroVrijeme;
    private LocalDateTime novoVrijeme;
    private String razlog;
    private LocalDateTime datumKorekcije;

    public long getKorekcijaId() { return korekcijaId; }
    public void setKorekcijaId(long v) { korekcijaId = v; }
    public long getSmjenaId() { return smjenaId; }
    public void setSmjenaId(long v) { smjenaId = v; }
    public int getAdminKorisnikId() { return adminKorisnikId; }
    public void setAdminKorisnikId(int v) { adminKorisnikId = v; }
    public String getAdminKorisnickoIme() { return adminKorisnickoIme; }
    public void setAdminKorisnickoIme(String v) { adminKorisnickoIme = v; }
    public Tip getTip() { return tip; }
    public void setTip(Tip v) { tip = v; }
    public LocalDateTime getStaroVrijeme() { return staroVrijeme; }
    public void setStaroVrijeme(LocalDateTime v) { staroVrijeme = v; }
    public LocalDateTime getNovoVrijeme() { return novoVrijeme; }
    public void setNovoVrijeme(LocalDateTime v) { novoVrijeme = v; }
    public String getRazlog() { return razlog; }
    public void setRazlog(String v) { razlog = v; }
    public LocalDateTime getDatumKorekcije() { return datumKorekcije; }
    public void setDatumKorekcije(LocalDateTime v) { datumKorekcije = v; }
}
