
package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;

public class Artikal {

    private int artikalId;
    private String sifra;
    private String naziv;
    private String opis;
    private String tip;
    private String jedinicaMjere;
    private BigDecimal cijenaBezPdv;
    private BigDecimal pdvStopa;
    private boolean aktivan = true;

    public int getArtikalId() {
        return artikalId;
    }

    public void setArtikalId(int artikalId) {
        this.artikalId = artikalId;
    }

    public String getSifra() {
        return sifra;
    }

    public void setSifra(String sifra) {
        this.sifra = sifra;
    }

    public String getNaziv() {
        return naziv;
    }

    public void setNaziv(String naziv) {
        this.naziv = naziv;
    }

    public String getOpis() {
        return opis;
    }

    public void setOpis(String opis) {
        this.opis = opis;
    }

    public String getTip() {
        return tip;
    }

    public void setTip(String tip) {
        this.tip = tip;
    }

    public String getJedinicaMjere() {
        return jedinicaMjere;
    }

    public void setJedinicaMjere(String jedinicaMjere) {
        this.jedinicaMjere = jedinicaMjere;
    }

    public BigDecimal getCijenaBezPdv() {
        return cijenaBezPdv;
    }

    public void setCijenaBezPdv(BigDecimal cijenaBezPdv) {
        this.cijenaBezPdv = cijenaBezPdv;
    }

    public BigDecimal getPdvStopa() {
        return pdvStopa;
    }

    public void setPdvStopa(BigDecimal pdvStopa) {
        this.pdvStopa = pdvStopa;
    }

    public boolean isAktivan() {
        return aktivan;
    }

    public void setAktivan(boolean aktivan) {
        this.aktivan = aktivan;
    }
}
