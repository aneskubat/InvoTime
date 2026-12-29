package ba.unze.ptf.invotime.service;

import org.junit.jupiter.api.Test;

import javax.smartcardio.ResponseAPDU;

import static org.junit.jupiter.api.Assertions.*;

class NfcReaderServiceTest {

    @Test
    void pretvaraBajtoveUVelikiHexUid() {
        byte[] uidBytes = new byte[]{0x04, (byte) 0xA1, (byte) 0xB2, (byte) 0xC3};
        assertEquals("04A1B2C3", NfcReaderService.hexIzBajtova(uidBytes));
    }

    @Test
    void odbijaPrazanNizBajtova() {
        assertThrows(IllegalArgumentException.class, () -> NfcReaderService.hexIzBajtova(new byte[0]));
        assertThrows(IllegalArgumentException.class, () -> NfcReaderService.hexIzBajtova(null));
    }

    @Test
    void izdvajaUidIzIspravnogResponseApdu() {
        // 4 bajta UID + SW1=0x90, SW2=0x00
        ResponseAPDU ok = new ResponseAPDU(new byte[]{0x04, (byte) 0xDE, (byte) 0xAD, (byte) 0x01, (byte) 0x90, 0x00});
        assertEquals("04DEAD01", NfcReaderService.izdvojiUidIzOdgovora(ok));
    }

    @Test
    void bacaIzuzetakZaNeuspjesanApduStatus() {
        ResponseAPDU greska = new ResponseAPDU(new byte[]{0x63, 0x00});
        assertThrows(IllegalStateException.class, () -> NfcReaderService.izdvojiUidIzOdgovora(greska));
    }
}