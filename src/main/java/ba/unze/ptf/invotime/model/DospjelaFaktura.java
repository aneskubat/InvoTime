package ba.unze.ptf.invotime.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Izdata faktura kojoj je prosao rok placanja; {@code preostalo} je iznos umanjen za evidentirane uplate. */
public record DospjelaFaktura(long fakturaId, String broj, String klijent, LocalDate datumDospijeca,
                              BigDecimal preostalo, String valuta) { }
