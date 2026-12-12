package ba.unze.ptf.invotime.model;

/** Odjel firme iz tabele {@code odjeli} (Metalne konstrukcije, Fitness). */
public class Odjel {
    private int odjelId;
    private String naziv;
    private String opis;
    private boolean aktivan = true;

    public int getOdjelId() { return odjelId; }
    public void setOdjelId(int v) { odjelId = v; }
    public String getNaziv() { return naziv; }
    public void setNaziv(String v) { naziv = v; }
    public String getOpis() { return opis; }
    public void setOpis(String v) { opis = v; }
    public boolean isAktivan() { return aktivan; }
    public void setAktivan(boolean v) { aktivan = v; }

    /** ComboBox na ekranu prikazuje naziv odjela. */
    @Override
    public String toString() { return naziv; }
}
