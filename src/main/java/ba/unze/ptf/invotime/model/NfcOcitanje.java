package ba.unze.ptf.invotime.model;

import java.time.LocalDateTime;

/**
 * Zapis jednog pokusaja ocitavanja NFC kartice iz tabele {@code nfc_ocitanja} (INV-17).
 * Biljezi svako prislanjanje ili rucni unos — ukljucujuci odbijene pokusaje.
 */
public class NfcOcitanje {

    public static final String REZULTAT_CHECK_IN = "CHECK_IN";
    public static final String REZULTAT_CHECK_OUT = "CHECK_OUT";
    public static final String REZULTAT_ODBIJENO = "ODBIJENO";

    private long ocitanjeId;
    private Integer karticaId;
    private Integer zaposlenikId;
    private Long smjenaId;
    private Integer unosioKorisnikId;
    private String ocitaniUid;
    private LocalDateTime datumVrijeme;
    private String nacinOcitanja;
    private String rezultat;
    private String razlogOdbijanja;

    // Puni se JOIN-om za prikaz na ekranu terminala
    private String zaposlenikImePrezime;
    private String odjelNaziv;

    public long getOcitanjeId() { return ocitanjeId; }
    public void setOcitanjeId(long v) { ocitanjeId = v; }
    public Integer getKarticaId() { return karticaId; }
    public void setKarticaId(Integer v) { karticaId = v; }
    public Integer getZaposlenikId() { return zaposlenikId; }
    public void setZaposlenikId(Integer v) { zaposlenikId = v; }
    public Long getSmjenaId() { return smjenaId; }
    public void setSmjenaId(Long v) { smjenaId = v; }
    public Integer getUnosioKorisnikId() { return unosioKorisnikId; }
    public void setUnosioKorisnikId(Integer v) { unosioKorisnikId = v; }
    public String getOcitaniUid() { return ocitaniUid; }
    public void setOcitaniUid(String v) { ocitaniUid = v; }
    public LocalDateTime getDatumVrijeme() { return datumVrijeme; }
    public void setDatumVrijeme(LocalDateTime v) { datumVrijeme = v; }
    public String getNacinOcitanja() { return nacinOcitanja; }
    public void setNacinOcitanja(String v) { nacinOcitanja = v; }
    public String getRezultat() { return rezultat; }
    public void setRezultat(String v) { rezultat = v; }
    public String getRazlogOdbijanja() { return razlogOdbijanja; }
    public void setRazlogOdbijanja(String v) { razlogOdbijanja = v; }
    public String getZaposlenikImePrezime() { return zaposlenikImePrezime; }
    public void setZaposlenikImePrezime(String v) { zaposlenikImePrezime = v; }
    public String getOdjelNaziv() { return odjelNaziv; }
    public void setOdjelNaziv(String v) { odjelNaziv = v; }
}