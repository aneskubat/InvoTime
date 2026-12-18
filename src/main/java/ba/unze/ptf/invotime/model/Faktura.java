package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class Faktura {

    // Osnovni podaci fakture

    private long fakturaId;
    private String brojFakture;
    private int firmaId;
    private int klijentId;
    private int odjelId;
    private int kreiraoKorisnikId;

    // Datumi

    private LocalDate datumIzdavanja;
    private LocalDate datumDospijeca;
    private LocalDate datumIsporuke;

    // Podaci o placanju

    private String valuta = "BAM";
    private String status = "NACRT";
    private String nacinPlacanja = "VIRMAN";
    private String brojFiskalnogRacuna;
    private String napomena;

    // Podaci o izdavaocu fakture

    private String izdavalacNaziv;
    private String izdavalacAdresa;
    private String izdavalacJib;
    private String izdavalacPdvBroj;
    private String izdavalacIban;

    // Podaci o klijentu

    private String klijentNaziv;
    private String klijentAdresa;
    private String klijentDrzava;
    private String klijentJib;
    private String klijentPdvBroj;

    // Finansijski podaci

    private BigDecimal osnovica = BigDecimal.ZERO;
    private BigDecimal pdvIznos = BigDecimal.ZERO;
    private BigDecimal ukupanIznos = BigDecimal.ZERO;

    // Stavke fakture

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


    // Datumi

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

    public LocalDate getDatumIsporuke() {
        return datumIsporuke;
    }

    public void setDatumIsporuke(LocalDate datumIsporuke) {
        this.datumIsporuke = datumIsporuke;
    }


    // Podaci o placanju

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

    public String getNacinPlacanja() {
        return nacinPlacanja;
    }

    public void setNacinPlacanja(String nacinPlacanja) {
        this.nacinPlacanja = nacinPlacanja;
    }

    public String getBrojFiskalnogRacuna() {
        return brojFiskalnogRacuna;
    }

    public void setBrojFiskalnogRacuna(
            String brojFiskalnogRacuna) {

        this.brojFiskalnogRacuna = brojFiskalnogRacuna;
    }

    public String getNapomena() {
        return napomena;
    }

    public void setNapomena(String napomena) {
        this.napomena = napomena;
    }


    // Podaci o izdavaocu

    public String getIzdavalacNaziv() {
        return izdavalacNaziv;
    }

    public void setIzdavalacNaziv(String izdavalacNaziv) {
        this.izdavalacNaziv = izdavalacNaziv;
    }

    public String getIzdavalacAdresa() {
        return izdavalacAdresa;
    }

    public void setIzdavalacAdresa(String izdavalacAdresa) {
        this.izdavalacAdresa = izdavalacAdresa;
    }

    public String getIzdavalacJib() {
        return izdavalacJib;
    }

    public void setIzdavalacJib(String izdavalacJib) {
        this.izdavalacJib = izdavalacJib;
    }

    public String getIzdavalacPdvBroj() {
        return izdavalacPdvBroj;
    }

    public void setIzdavalacPdvBroj(String izdavalacPdvBroj) {
        this.izdavalacPdvBroj = izdavalacPdvBroj;
    }

    public String getIzdavalacIban() {
        return izdavalacIban;
    }

    public void setIzdavalacIban(String izdavalacIban) {
        this.izdavalacIban = izdavalacIban;
    }


    // Podaci o klijentu

    public String getKlijentNaziv() {
        return klijentNaziv;
    }

    public void setKlijentNaziv(String klijentNaziv) {
        this.klijentNaziv = klijentNaziv;
    }

    public String getKlijentAdresa() {
        return klijentAdresa;
    }

    public void setKlijentAdresa(String klijentAdresa) {
        this.klijentAdresa = klijentAdresa;
    }

    public String getKlijentDrzava() {
        return klijentDrzava;
    }

    public void setKlijentDrzava(String klijentDrzava) {
        this.klijentDrzava = klijentDrzava;
    }

    public String getKlijentJib() {
        return klijentJib;
    }

    public void setKlijentJib(String klijentJib) {
        this.klijentJib = klijentJib;
    }

    public String getKlijentPdvBroj() {
        return klijentPdvBroj;
    }

    public void setKlijentPdvBroj(String klijentPdvBroj) {
        this.klijentPdvBroj = klijentPdvBroj;
    }


    // Finansijski podaci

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


    // Stavke fakture

    public List<StavkaFakture> getStavke() {
        return stavke;
    }

    public void setStavke(List<StavkaFakture> stavke) {
        this.stavke = stavke;
    }


    // Prikaz broja fakture na racunu
    // Primjer: 2026-0040 -> 40/2026 (BF 2369)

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
}