
package ba.unze.ptf.invotime.model;

public class MjesecniIzvjestajRadnika {

    private final int zaposlenikId;
    private final String imePrezime;
    private final String odjel;
    private final long radniDani;
    private final long redovniMinuti;
    private final long prekovremeniMinuti;
    private final int otvoreneSmjene;

    public MjesecniIzvjestajRadnika(
            int zaposlenikId,
            String imePrezime,
            String odjel,
            long radniDani,
            long redovniMinuti,
            long prekovremeniMinuti,
            int otvoreneSmjene) {

        this.zaposlenikId = zaposlenikId;
        this.imePrezime = imePrezime;
        this.odjel = odjel;
        this.radniDani = radniDani;
        this.redovniMinuti = redovniMinuti;
        this.prekovremeniMinuti = prekovremeniMinuti;
        this.otvoreneSmjene = otvoreneSmjene;
    }

    public int getZaposlenikId() {
        return zaposlenikId;
    }

    public String getImePrezime() {
        return imePrezime;
    }

    public String getOdjel() {
        return odjel;
    }

    public long getRadniDani() {
        return radniDani;
    }

    public long getRedovniMinuti() {
        return redovniMinuti;
    }

    public long getPrekovremeniMinuti() {
        return prekovremeniMinuti;
    }

    public long getUkupnoMinuti() {
        return redovniMinuti + prekovremeniMinuti;
    }

    public int getOtvoreneSmjene() {
        return otvoreneSmjene;
    }

    public String getRedovniSati() {
        return formatiraj(redovniMinuti);
    }

    public String getPrekovremeniSati() {
        return formatiraj(prekovremeniMinuti);
    }

    public String getUkupnoSati() {
        return formatiraj(getUkupnoMinuti());
    }

    public static String formatiraj(long minuti) {
        return String.format(
                "%d h %02d min",
                minuti / 60,
                minuti % 60
        );
    }
}
