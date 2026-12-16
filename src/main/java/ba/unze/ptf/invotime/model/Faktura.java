
package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Faktura {

    private long fakturaId;
    private String brojFakture;
    private int firmaId;
    private int klijentId;
    private int odjelId;
    private int kreiraoKorisnikId;

    private LocalDate datumIzdavanja;
    private LocalDate datumDospijeca;

    private String valuta = "BAM";
    private String status = "NACRT";
    private String napomena;

    private BigDecimal osnovica = BigDecimal.ZERO;
    private BigDecimal pdvIznos = BigDecimal.ZERO;
    private BigDecimal ukupanIznos = BigDecimal.ZERO;

    private List<StavkaFakture> stavke = new ArrayList<>();

    public long getFakturaId() {
        return fakturaId;
    }

    public void setFakturaId(long fakturaId) {
        this.fakturaId = fakturaId;
    }

    public String getBrojFakture() {
        return brojFakture;
    }

    public void setBrojFakture(String brojFakture) {
        this.brojFakture = brojFakture;
    }

    public int getFirmaId() {
        return firmaId;
    }

    public void setFirmaId(int firmaId) {
        this.firmaId = firmaId;
    }

    public int getKlijentId() {
        return klijentId;
    }

    public void setKlijentId(int klijentId) {
        this.klijentId = klijentId;
    }

    public int getOdjelId() {
        return odjelId;
    }

    public void setOdjelId(int odjelId) {
        this.odjelId = odjelId;
    }

    public int getKreiraoKorisnikId() {
        return kreiraoKorisnikId;
    }

    public void setKreiraoKorisnikId(int kreiraoKorisnikId) {
        this.kreiraoKorisnikId = kreiraoKorisnikId;
    }

    public LocalDate getDatumIzdavanja() {
        return datumIzdavanja;
    }

    public void setDatumIzdavanja(LocalDate datumIzdavanja) {
        this.datumIzdavanja = datumIzdavanja;
    }

    public LocalDate getDatumDospijeca() {
        return datumDospijeca;
    }

    public void setDatumDospijeca(LocalDate datumDospijeca) {
        this.datumDospijeca = datumDospijeca;
    }

    public String getValuta() {
        return valuta;
    }

    public void setValuta(String valuta) {
        this.valuta = valuta;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNapomena() {
        return napomena;
    }

    public void setNapomena(String napomena) {
        this.napomena = napomena;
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

    public BigDecimal getUkupanIznos() {
        return ukupanIznos;
    }

    public void setUkupanIznos(BigDecimal ukupanIznos) {
        this.ukupanIznos = ukupanIznos;
    }

    public List<StavkaFakture> getStavke() {
        return stavke;
    }

    public void setStavke(List<StavkaFakture> stavke) {
        this.stavke = stavke;
    }
}
