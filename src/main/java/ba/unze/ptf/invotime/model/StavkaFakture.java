
package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;

public class StavkaFakture {

    private long stavkaId;
    private long fakturaId;
    private Integer artikalId;
    private int redniBroj;

    private String sifraArtikla;
    private String nazivArtikla;
    private String opis;
    private String jedinicaMjere;

    private BigDecimal kolicina;
    private BigDecimal jedinicnaCijena;
    private BigDecimal pdvStopa = new BigDecimal("17.00");

    private BigDecimal osnovica = BigDecimal.ZERO;
    private BigDecimal pdvIznos = BigDecimal.ZERO;
    private BigDecimal ukupno = BigDecimal.ZERO;

    public long getStavkaId() {
        return stavkaId;
    }

    public void setStavkaId(long stavkaId) {
        this.stavkaId = stavkaId;
    }

    public long getFakturaId() {
        return fakturaId;
    }

    public void setFakturaId(long fakturaId) {
        this.fakturaId = fakturaId;
    }

    public Integer getArtikalId() {
        return artikalId;
    }

    public void setArtikalId(Integer artikalId) {
        this.artikalId = artikalId;
    }

    public int getRedniBroj() {
        return redniBroj;
    }

    public void setRedniBroj(int redniBroj) {
        this.redniBroj = redniBroj;
    }

    public String getSifraArtikla() {
        return sifraArtikla;
    }

    public void setSifraArtikla(String sifraArtikla) {
        this.sifraArtikla = sifraArtikla;
    }

    public String getNazivArtikla() {
        return nazivArtikla;
    }

    public void setNazivArtikla(String nazivArtikla) {
        this.nazivArtikla = nazivArtikla;
    }

    public String getOpis() {
        return opis;
    }

    public void setOpis(String opis) {
        this.opis = opis;
    }

    public String getJedinicaMjere() {
        return jedinicaMjere;
    }

    public void setJedinicaMjere(String jedinicaMjere) {
        this.jedinicaMjere = jedinicaMjere;
    }

    public BigDecimal getKolicina() {
        return kolicina;
    }

    public void setKolicina(BigDecimal kolicina) {
        this.kolicina = kolicina;
    }

    public BigDecimal getJedinicnaCijena() {
        return jedinicnaCijena;
    }

    public void setJedinicnaCijena(BigDecimal jedinicnaCijena) {
        this.jedinicnaCijena = jedinicnaCijena;
    }

    public BigDecimal getPdvStopa() {
        return pdvStopa;
    }

    public void setPdvStopa(BigDecimal pdvStopa) {
        this.pdvStopa = pdvStopa;
    }

    public BigDecimal getOsnovica() {
        return osnovica;
    }

    public void setOsnovica(BigDecimal osnovica) {
        this.osnovica = osnovica;
    }

    public BigDecimal getPdvIznos() {
        return pdvIznos;
    }

    public void setPdvIznos(BigDecimal pdvIznos) {
        this.pdvIznos = pdvIznos;
    }

    public BigDecimal getUkupno() {
        return ukupno;
    }

    public void setUkupno(BigDecimal ukupno) {
        this.ukupno = ukupno;
    }
}
