package ba.unze.ptf.invotime.model;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Rezultat obrade jednog NFC ocitavanja (ili rucnog fallback unosa) na terminalu (INV-17).
 * Koristi ga {@code NfcTerminalController} za vizuelnu i zvucnu potvrdu na ekranu.
 */
public class NfcEvidencijaRezultat {

    public enum Tip {
        CHECK_IN,
        CHECK_OUT,
        ODBIJENO
    }

    private final Tip tip;
    private final String ocitaniUid;
    private final String nacinOcitanja;
    private final LocalDateTime vrijeme;
    private final Long smjenaId;
    private final Integer zaposlenikId;
    private final String zaposlenikImePrezime;
    private final String odjelNaziv;
    private final LocalDateTime vrijemeDolaska;
    private final LocalDateTime vrijemeOdlaska;
    private final Duration trajanjeSmjene;
    private final String poruka;
    private final String upozorenje;

    public NfcEvidencijaRezultat(
            Tip tip,
            String ocitaniUid,
            String nacinOcitanja,
            LocalDateTime vrijeme,
            Long smjenaId,
            Integer zaposlenikId,
            String zaposlenikImePrezime,
            String odjelNaziv,
            LocalDateTime vrijemeDolaska,
            LocalDateTime vrijemeOdlaska,
            Duration trajanjeSmjene,
            String poruka,
            String upozorenje
    ) {
        this.tip = tip;
        this.ocitaniUid = ocitaniUid;
        this.nacinOcitanja = nacinOcitanja;
        this.vrijeme = vrijeme;
        this.smjenaId = smjenaId;
        this.zaposlenikId = zaposlenikId;
        this.zaposlenikImePrezime = zaposlenikImePrezime;
        this.odjelNaziv = odjelNaziv;
        this.vrijemeDolaska = vrijemeDolaska;
        this.vrijemeOdlaska = vrijemeOdlaska;
        this.trajanjeSmjene = trajanjeSmjene;
        this.poruka = poruka;
        this.upozorenje = upozorenje;
    }

    public static NfcEvidencijaRezultat odbijeno(
            String ocitaniUid,
            String nacinOcitanja,
            LocalDateTime vrijeme,
            Integer zaposlenikId,
            String imePrezime,
            String odjelNaziv,
            String razlog
    ) {
        return new NfcEvidencijaRezultat(
                Tip.ODBIJENO, ocitaniUid, nacinOcitanja, vrijeme,
                null, zaposlenikId, imePrezime, odjelNaziv,
                null, null, null, razlog, null
        );
    }

    public Tip getTip() { return tip; }
    public String getOcitaniUid() { return ocitaniUid; }
    public String getNacinOcitanja() { return nacinOcitanja; }
    public LocalDateTime getVrijeme() { return vrijeme; }
    public Long getSmjenaId() { return smjenaId; }
    public Integer getZaposlenikId() { return zaposlenikId; }
    public String getZaposlenikImePrezime() { return zaposlenikImePrezime; }
    public String getOdjelNaziv() { return odjelNaziv; }
    public LocalDateTime getVrijemeDolaska() { return vrijemeDolaska; }
    public LocalDateTime getVrijemeOdlaska() { return vrijemeOdlaska; }
    public Duration getTrajanjeSmjene() { return trajanjeSmjene; }
    public String getPoruka() { return poruka; }
    public String getUpozorenje() { return upozorenje; }

    public boolean isUspjesno() {
        return tip == Tip.CHECK_IN || tip == Tip.CHECK_OUT;
    }

    public String getFormatiranoTrajanje() {
        return trajanjeSmjene == null ? "" : RadnaSmjena.formatirajTrajanje(trajanjeSmjene);
    }
}