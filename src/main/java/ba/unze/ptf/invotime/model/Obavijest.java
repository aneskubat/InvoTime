package ba.unze.ptf.invotime.model;

/**
 * Jedno aktivno upozorenje iz liste pod ikonicom zvona (INV-22).
 * {@code referencaId} je id fakture ili smjene na koju se upozorenje odnosi.
 */
public record Obavijest(Tip tip, long referencaId, String naslov, String opis) {

    public enum Tip { DOSPJELA_FAKTURA, NEDOSTAJE_ODJAVA }
}
