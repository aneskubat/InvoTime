package ba.unze.ptf.invotime.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Jedna radna smjena iz tabele {@code radne_smjene}: dolazak (Check-In) i odlazak (Check-Out) zaposlenika.
 * Smjena bez vremena odlaska je aktivna, tj. zaposlenik je trenutno na poslu.
 */
public class RadnaSmjena {

    public static final String STATUS_OTVORENA = "OTVORENA";
    public static final String STATUS_ZATVORENA = "ZATVORENA";
    public static final String STATUS_KORIGOVANA = "KORIGOVANA";

    /**
     * Najduza moguca smjena. Smjena bez odjave starija od ovoga ne znaci da je radnik na poslu,
     * nego da je zaboravio odjavu i admin je treba korigovati.
     */
    public static final Duration MAX_TRAJANJE = Duration.ofHours(24);

    public static final String NACIN_NFC = "NFC";
    public static final String NACIN_RUCNO = "RUCNO";

    private long smjenaId;
    private int zaposlenikId;
    private String ime;
    private String prezime;
    private int odjelId;
    private String odjelNaziv;
    private LocalDateTime vrijemeDolaska;
    private LocalDateTime vrijemeOdlaska;
    private String nacinDolaska;
    private String nacinOdlaska;
    private String status;
    private int brojKorekcija;

    public long getSmjenaId() { return smjenaId; }
    public void setSmjenaId(long v) { smjenaId = v; }
    public int getZaposlenikId() { return zaposlenikId; }
    public void setZaposlenikId(int v) { zaposlenikId = v; }
    public String getIme() { return ime; }
    public void setIme(String v) { ime = v; }
    public String getPrezime() { return prezime; }
    public void setPrezime(String v) { prezime = v; }
    public int getOdjelId() { return odjelId; }
    public void setOdjelId(int v) { odjelId = v; }
    public String getOdjelNaziv() { return odjelNaziv; }
    public void setOdjelNaziv(String v) { odjelNaziv = v; }
    public LocalDateTime getVrijemeDolaska() { return vrijemeDolaska; }
    public void setVrijemeDolaska(LocalDateTime v) { vrijemeDolaska = v; }
    public LocalDateTime getVrijemeOdlaska() { return vrijemeOdlaska; }
    public void setVrijemeOdlaska(LocalDateTime v) { vrijemeOdlaska = v; }
    public String getNacinDolaska() { return nacinDolaska; }
    public void setNacinDolaska(String v) { nacinDolaska = v; }
    public String getNacinOdlaska() { return nacinOdlaska; }
    public void setNacinOdlaska(String v) { nacinOdlaska = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
    public int getBrojKorekcija() { return brojKorekcija; }
    public void setBrojKorekcija(int v) { brojKorekcija = v; }

    public String getImePrezime() { return ime + " " + prezime; }

    /** Smjena je otvorena: postoji Check-In, a jos nema Check-Out. */
    public boolean isBezOdjave() {
        return vrijemeDolaska != null && vrijemeOdlaska == null;
    }

    /** Zaposlenik je trenutno na poslu: smjena je otvorena i nije duza od {@link #MAX_TRAJANJE}. */
    public boolean isNaPoslu(LocalDateTime sada) {
        return isBezOdjave() && !isZaboravljenaOdjava(sada);
    }

    /** Otvorena smjena duza od {@link #MAX_TRAJANJE}: radnik se zaboravio odjaviti. */
    public boolean isZaboravljenaOdjava(LocalDateTime sada) {
        return isBezOdjave() && Duration.between(vrijemeDolaska, sada).compareTo(MAX_TRAJANJE) > 0;
    }

    /**
     * Trajanje smjene. Za smjenu u toku racuna se do trenutka {@code sada}, pa ekran pokazuje
     * koliko dugo je radnik vec na poslu. Zaboravljena odjava nema trajanje dok je admin ne korigira.
     */
    public Duration getTrajanje(LocalDateTime sada) {
        if (isZaboravljenaOdjava(sada)) return Duration.ZERO;
        return izracunajTrajanje(vrijemeDolaska, vrijemeOdlaska != null ? vrijemeOdlaska : sada);
    }

    /**
     * Trajanje izmedju dolaska i odlaska. Zajednicka metoda za terminal (INV-17) i korekcije (INV-18),
     * da se trajanje smjene svugdje racuna na isti nacin.
     */
    public static Duration izracunajTrajanje(LocalDateTime dolazak, LocalDateTime odlazak) {
        if (dolazak == null || odlazak == null || odlazak.isBefore(dolazak)) {
            return Duration.ZERO;
        }
        return Duration.between(dolazak, odlazak);
    }

    /** Npr. "8 h 05 min". */
    public static String formatirajTrajanje(Duration trajanje) {
        long minute = trajanje == null ? 0 : Math.max(0, trajanje.toMinutes());
        return String.format("%d h %02d min", minute / 60, minute % 60);
    }
}
