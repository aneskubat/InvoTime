package ba.unze.ptf.invotime.model;

import java.time.LocalDateTime;

/**
 * NFC kartica/tag iz tabele {@code nfc_kartice}.
 * {@code zaposlenikImePrezime} nije kolona tabele, puni se JOIN-om radi prikaza.
 */
public class NfcKartica {
    private int karticaId;
    private int zaposlenikId;
    private String uid;
    private LocalDateTime datumDodjele;
    private LocalDateTime datumDeaktivacije;
    private boolean aktivna = true;

    private String zaposlenikImePrezime;

    public int getKarticaId() { return karticaId; }
    public void setKarticaId(int v) { karticaId = v; }
    public int getZaposlenikId() { return zaposlenikId; }
    public void setZaposlenikId(int v) { zaposlenikId = v; }
    public String getUid() { return uid; }
    public void setUid(String v) { uid = v; }
    public LocalDateTime getDatumDodjele() { return datumDodjele; }
    public void setDatumDodjele(LocalDateTime v) { datumDodjele = v; }
    public LocalDateTime getDatumDeaktivacije() { return datumDeaktivacije; }
    public void setDatumDeaktivacije(LocalDateTime v) { datumDeaktivacije = v; }
    public boolean isAktivna() { return aktivna; }
    public void setAktivna(boolean v) { aktivna = v; }
    public String getZaposlenikImePrezime() { return zaposlenikImePrezime; }
    public void setZaposlenikImePrezime(String v) { zaposlenikImePrezime = v; }
}
