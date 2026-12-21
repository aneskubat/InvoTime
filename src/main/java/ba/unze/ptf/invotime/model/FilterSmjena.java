package ba.unze.ptf.invotime.model;

import java.time.LocalDate;

/**
 * Kriteriji pretrage evidencije radnog vremena. Polje sa vrijednoscu {@code null} se ne filtrira.
 * Jedan dan se trazi tako sto su {@code datumOd} i {@code datumDo} isti.
 */
public class FilterSmjena {
    private LocalDate datumOd;
    private LocalDate datumDo;
    private Integer zaposlenikId;
    private Integer odjelId;
    private boolean samoNaPoslu;

    public LocalDate getDatumOd() { return datumOd; }
    public void setDatumOd(LocalDate v) { datumOd = v; }
    public LocalDate getDatumDo() { return datumDo; }
    public void setDatumDo(LocalDate v) { datumDo = v; }
    public Integer getZaposlenikId() { return zaposlenikId; }
    public void setZaposlenikId(Integer v) { zaposlenikId = v; }
    public Integer getOdjelId() { return odjelId; }
    public void setOdjelId(Integer v) { odjelId = v; }

    /**
     * Samo smjene bez odjave (ko je trenutno na poslu). Tada se datum ne gleda,
     * jer radnik koji je dosao juce i jos nije odjavljen je i dalje na poslu.
     */
    public boolean isSamoNaPoslu() { return samoNaPoslu; }
    public void setSamoNaPoslu(boolean v) { samoNaPoslu = v; }
}
