package ba.unze.ptf.invotime.model;

import java.time.LocalDateTime;

public class Korisnik {

    private int korisnikId;
    private int zaposlenikId;
    private int ulogaId;
    private String korisnickoIme;
    private String lozinkaHash;
    private boolean aktivan;
    private LocalDateTime zadnjaPrijava;

    // Povezani podaci iz tabela uloge, zaposlenici i odjeli (koriste se u sesiji, RBAC-u i UI-u)
    private String ulogaNaziv;
    private String ime;
    private String prezime;
    private boolean zaposlenikAktivan;
    private int odjelId;
    private String odjelNaziv;

    public Korisnik() {
    }

    public int getKorisnikId() {
        return korisnikId;
    }

    public void setKorisnikId(int korisnikId) {
        this.korisnikId = korisnikId;
    }

    public int getZaposlenikId() {
        return zaposlenikId;
    }

    public void setZaposlenikId(int zaposlenikId) {
        this.zaposlenikId = zaposlenikId;
    }

    public int getUlogaId() {
        return ulogaId;
    }

    public void setUlogaId(int ulogaId) {
        this.ulogaId = ulogaId;
    }

    public String getKorisnickoIme() {
        return korisnickoIme;
    }

    public void setKorisnickoIme(String korisnickoIme) {
        this.korisnickoIme = korisnickoIme;
    }

    public String getLozinkaHash() {
        return lozinkaHash;
    }

    public void setLozinkaHash(String lozinkaHash) {
        this.lozinkaHash = lozinkaHash;
    }

    public boolean isAktivan() {
        return aktivan;
    }

    public void setAktivan(boolean aktivan) {
        this.aktivan = aktivan;
    }

    public LocalDateTime getZadnjaPrijava() {
        return zadnjaPrijava;
    }

    public void setZadnjaPrijava(LocalDateTime zadnjaPrijava) {
        this.zadnjaPrijava = zadnjaPrijava;
    }

    public String getUlogaNaziv() {
        return ulogaNaziv;
    }

    public void setUlogaNaziv(String ulogaNaziv) {
        this.ulogaNaziv = ulogaNaziv;
    }

    public String getIme() {
        return ime;
    }

    public void setIme(String ime) {
        this.ime = ime;
    }

    public String getPrezime() {
        return prezime;
    }

    public void setPrezime(String prezime) {
        this.prezime = prezime;
    }

    public String getPunoIme() {
        String i = ime != null ? ime : "";
        String p = prezime != null ? prezime : "";
        return (i + " " + p).trim();
    }

    public boolean isZaposlenikAktivan() {
        return zaposlenikAktivan;
    }

    public void setZaposlenikAktivan(boolean zaposlenikAktivan) {
        this.zaposlenikAktivan = zaposlenikAktivan;
    }

    public int getOdjelId() {
        return odjelId;
    }

    public void setOdjelId(int odjelId) {
        this.odjelId = odjelId;
    }

    public String getOdjelNaziv() {
        return odjelNaziv;
    }

    public void setOdjelNaziv(String odjelNaziv) {
        this.odjelNaziv = odjelNaziv;
    }

    @Override
    public String toString() {
        return getPunoIme() + " (" + korisnickoIme + " - " + ulogaNaziv + ")";
    }
}