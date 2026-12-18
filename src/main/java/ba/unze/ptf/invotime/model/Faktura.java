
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

    private String brojFiskalnogRacuna;
    private LocalDate datumIsporuke;
    private String nacinPlacanja = "VIRMAN";
    private String klijentNaziv;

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
    public String getBrojFiskalnogRacuna() {
        return brojFiskalnogRacuna;
    }

    public void setBrojFiskalnogRacuna(String brojFiskalnogRacuna) {
        this.brojFiskalnogRacuna = brojFiskalnogRacuna;
    }

    public LocalDate getDatumIsporuke() {
        return datumIsporuke;
    }

    public void setDatumIsporuke(LocalDate datumIsporuke) {
        this.datumIsporuke = datumIsporuke;
    }

    public String getNacinPlacanja() {
        return nacinPlacanja;
    }

    public void setNacinPlacanja(String nacinPlacanja) {
        this.nacinPlacanja = nacinPlacanja;
    }
    public String getPrikazniBrojFakture() {
        if (brojFakture == null ||
                !brojFakture.matches("\\d{4}-\\d{4}")) {
            return brojFakture;
        }

        String[] dijelovi = brojFakture.split("-");

        int redniBroj = Integer.parseInt(dijelovi[1]);

        String rezultat = redniBroj + "/" + dijelovi[0];

        if (brojFiskalnogRacuna != null &&
                !brojFiskalnogRacuna.isBlank()) {

            rezultat += " (BF " + brojFiskalnogRacuna + ")";
        }

        return rezultat;
    }
    public String getKlijentNaziv() {
        return klijentNaziv;
    }

    public void setKlijentNaziv(String klijentNaziv) {
        this.klijentNaziv = klijentNaziv;
    }
}
