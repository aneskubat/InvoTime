package ba.unze.ptf.invotime.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilTest {

    @Test
    @DisplayName("Provjera obaveznih polja")
    void testIsPopunjeno() {
        assertTrue(ValidationUtil.isPopunjeno("M. S. COMPANY"));
        assertFalse(ValidationUtil.isPopunjeno(null));
        assertFalse(ValidationUtil.isPopunjeno("   "));
    }

    @Test
    @DisplayName("Validacija 13-cifrenog JIB broja")
    void testValidJib() {
        assertTrue(ValidationUtil.isValidJib("4218026650004"));
        assertFalse(ValidationUtil.isValidJib("421802665000"));   // 12 cifara
        assertFalse(ValidationUtil.isValidJib("42180266500041")); // 14 cifara
        assertFalse(ValidationUtil.isValidJib("421802665000A"));  // slovo
        assertTrue(ValidationUtil.isValidJibOpcionalno(""));
    }

    @Test
    @DisplayName("Validacija 12-cifrenog PDV broja")
    void testValidPdv() {
        assertTrue(ValidationUtil.isValidPdv("218026650004"));
        assertFalse(ValidationUtil.isValidPdv("21802665000"));    // 11 cifara
        assertFalse(ValidationUtil.isValidPdv("2180266500049"));  // 13 cifara
        assertTrue(ValidationUtil.isValidPdvOpcionalno(null));
    }

    @Test
    @DisplayName("Validacija formata e-mail adrese")
    void testValidEmail() {
        assertTrue(ValidationUtil.isValidEmail("mszenica2009@hotmail.com"));
        assertFalse(ValidationUtil.isValidEmail("mszenica2009hotmail.com"));
        assertFalse(ValidationUtil.isValidEmail("test@domena"));
    }

    @Test
    @DisplayName("Validacija numeričkih iznosa sa tačkom i zarezom")
    void testValidNumerickiIznos() {
        assertTrue(ValidationUtil.isValidNumerickiIznos("0"));
        assertTrue(ValidationUtil.isValidNumerickiIznos("180.50"));
        assertTrue(ValidationUtil.isValidNumerickiIznos("180,50"));
        assertFalse(ValidationUtil.isValidNumerickiIznos("-10.00"));
        assertFalse(ValidationUtil.isValidNumerickiIznos("abc"));

        assertTrue(ValidationUtil.isValidPozitivanIznos("1.5"));
        assertFalse(ValidationUtil.isValidPozitivanIznos("0"));
        assertEquals(new BigDecimal("42.74"), ValidationUtil.parsirajIznos("42,74"));
    }
}