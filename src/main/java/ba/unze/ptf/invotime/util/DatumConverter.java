package ba.unze.ptf.invotime.util;

import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/** Datum u DatePicker-u kao u tabeli (dd.MM.yyyy), neovisno o jeziku racunara. */
public final class DatumConverter extends StringConverter<LocalDate> {
    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    @Override
    public String toString(LocalDate datum) {
        return datum == null ? "" : DATUM.format(datum);
    }

    @Override
    public LocalDate fromString(String tekst) {
        if (tekst == null || tekst.isBlank()) return null;
        try {
            return LocalDate.parse(tekst.trim(), DATUM);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
