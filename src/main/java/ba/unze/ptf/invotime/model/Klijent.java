package ba.unze.ptf.invotime.model;

public class Klijent {
    private int klijentId;
    private String naziv, adresa, grad, drzava = "Bosna i Hercegovina", jib, pdvBroj, email, telefon;
    private boolean aktivan = true;

    public int getKlijentId() { return klijentId; }
    public void setKlijentId(int v) { klijentId = v; }
    public String getNaziv() { return naziv; }
    public void setNaziv(String v) { naziv = v; }
    public String getAdresa() { return adresa; }
    public void setAdresa(String v) { adresa = v; }
    public String getGrad() { return grad; }
    public void setGrad(String v) { grad = v; }
    public String getDrzava() { return drzava; }
    public void setDrzava(String v) { drzava = v; }
    public String getJib() { return jib; }
    public void setJib(String v) { jib = v; }
    public String getPdvBroj() { return pdvBroj; }
    public void setPdvBroj(String v) { pdvBroj = v; }
    public String getEmail() { return email; }
    public void setEmail(String v) { email = v; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String v) { telefon = v; }
    public boolean isAktivan() { return aktivan; }
    public void setAktivan(boolean v) { aktivan = v; }
}
