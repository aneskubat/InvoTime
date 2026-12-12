package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Zaposlenik firme iz tabele {@code zaposlenici}.
 * Polja {@code odjelNaziv} i {@code nfcUid} nisu kolone tabele zaposlenici,
 * nego se pune JOIN-om (naziv odjela i UID trenutno aktivne NFC kartice) radi prikaza u tabeli.
 */
public class Zaposlenik {
    private int zaposlenikId;
    private int odjelId;
    private String ime;
    private String prezime;
    private String email;
    private String telefon;
    private LocalDate datumZaposlenja;
    private LocalDate datumPrestanka;
    private boolean aktivan = true;
    private String pozicija;
    private BigDecimal satnica;

    private String odjelNaziv;
    private String nfcUid;

    public int getZaposlenikId() { return zaposlenikId; }
    public void setZaposlenikId(int v) { zaposlenikId = v; }
    public int getOdjelId() { return odjelId; }
    public void setOdjelId(int v) { odjelId = v; }
    public String getIme() { return ime; }
    public void setIme(String v) { ime = v; }
    public String getPrezime() { return prezime; }
    public void setPrezime(String v) { prezime = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { email = v; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String v) { telefon = v; }
    public LocalDate getDatumZaposlenja() { return datumZaposlenja; }
    public void setDatumZaposlenja(LocalDate v) { datumZaposlenja = v; }
    public LocalDate getDatumPrestanka() { return datumPrestanka; }
    public void setDatumPrestanka(LocalDate v) { datumPrestanka = v; }
    public boolean isAktivan() { return aktivan; }
    public void setAktivan(boolean v) { aktivan = v; }
    public String getPozicija() { return pozicija; }
    public void setPozicija(String v) { pozicija = v; }
    public BigDecimal getSatnica() { return satnica; }
    public void setSatnica(BigDecimal v) { satnica = v; }
    public String getOdjelNaziv() { return odjelNaziv; }
    public void setOdjelNaziv(String v) { odjelNaziv = v; }
    public String getNfcUid() { return nfcUid; }
    public void setNfcUid(String v) { nfcUid = v; }

    public String getImePrezime() { return ime + " " + prezime; }

    /** ComboBox (npr. na ekranu NFC kartice) prikazuje ime i prezime. */
    @Override
    public String toString() { return getImePrezime(); }
}
