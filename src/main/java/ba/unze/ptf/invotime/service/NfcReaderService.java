package ba.unze.ptf.invotime.service;

import javax.smartcardio.Card;
import javax.smartcardio.CardChannel;
import javax.smartcardio.CardException;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.CardTerminals;
import javax.smartcardio.CommandAPDU;
import javax.smartcardio.ResponseAPDU;
import javax.smartcardio.TerminalFactory;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Integracija sa USB NFC citacem putem {@code javax.smartcardio} API-ja (INV-17).
 * Ako citac nije prikljucen ili PC/SC servis nije dostupan, sistem bez greske ostaje
 * u fallback rezimu (rucni unos / simulacija UID-a).
 */
public class NfcReaderService implements AutoCloseable {

    /** Standardna PC/SC komanda "Get Data (UID)" za beskontaktne NFC kartice. */
    public static final byte[] GET_UID_APDU = new byte[]{
            (byte) 0xFF, (byte) 0xCA, 0x00, 0x00, 0x00
    };

    public static final int SW_OK = 0x9000;

    private static final long POLL_TIMEOUT_MS = 500L;
    private static final long RECONNECT_PAUSE_MS = 2000L;

    public interface Listener {
        void onUidOcitan(String uid);
        void onStatusCitacaPromijenjen(boolean povezan, String nazivCitaca, String poruka);
        void onGreska(String poruka);
    }

    private final AtomicBoolean aktivan = new AtomicBoolean(false);
    private volatile Thread pollingNit;
    private volatile Listener listener;
    private volatile boolean zadnjiStatusPovezan;
    private volatile String zadnjiNazivCitaca;

    /**
     * Pokrece pozadinsku daemon nit koja prati prikljucene PC/SC NFC citace i prislanjanje kartica.
     */
    public synchronized void pokreni(Listener listener) {
        Objects.requireNonNull(listener, "Listener ne smije biti null.");
        this.listener = listener;
        if (aktivan.get()) {
            return;
        }
        aktivan.set(true);
        zadnjiStatusPovezan = false;
        zadnjiNazivCitaca = null;

        Thread nit = new Thread(this::petljaOcitavanja, "invotime-nfc-reader");
        nit.setDaemon(true);
        pollingNit = nit;
        nit.start();
    }

    /** Zaustavlja pozadinsku nit za ocitavanje kartica. */
    public synchronized void zaustavi() {
        aktivan.set(false);
        Thread nit = pollingNit;
        pollingNit = null;
        if (nit != null) {
            nit.interrupt();
        }
    }

    @Override
    public void close() {
        zaustavi();
    }

    /** Trenutna provjera dostupnog citaca (koristi se i za dugme "Osvjezi citac"). */
    public String pronadjiNazivCitaca() {
        CardTerminal terminal = pronadjiPrviTerminal();
        return terminal == null ? null : terminal.getName();
    }

    /** Pretvara niz bajtova iz APDU odgovora u standardizovani HEX UID (velika slova, bez razmaka). */
    public static String hexIzBajtova(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Prazan UID odgovor sa NFC kartice.");
        }
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02X", b & 0xFF));
        }
        return sb.toString();
    }

    /** Izdvaja UID iz PC/SC {@link ResponseAPDU} odgovora. */
    public static String izdvojiUidIzOdgovora(ResponseAPDU odgovor) {
        if (odgovor == null) {
            throw new IllegalArgumentException("NFC citac nije vratio odgovor.");
        }
        if (odgovor.getSW() != SW_OK) {
            throw new IllegalStateException(
                    String.format("Neuspjesno ocitavanje UID-a (APDU status: 0x%04X).", odgovor.getSW())
            );
        }
        return hexIzBajtova(odgovor.getData());
    }

    private void petljaOcitavanja() {
        obavijestiStatus(false, null, "Tražim USB NFC čitač...");

        while (aktivan.get()) {
            CardTerminal terminal = pronadjiPrviTerminal();
            if (terminal == null) {
                obavijestiStatus(false, null,
                        "USB NFC čitač nije priključen — aktivan je fallback režim (ručni unos / simulacija).");
                spavaj(RECONNECT_PAUSE_MS);
                continue;
            }

            obavijestiStatus(true, terminal.getName(), "USB NFC čitač povezan: " + terminal.getName());

            try {
                if (terminal.waitForCardPresent(POLL_TIMEOUT_MS)) {
                    if (!aktivan.get()) {
                        break;
                    }
                    try {
                        String uid = procitajUidSaTerminala(terminal);
                        Listener l = listener;
                        if (l != null && aktivan.get()) {
                            l.onUidOcitan(uid);
                        }
                    } catch (Exception e) {
                        Listener l = listener;
                        if (l != null && aktivan.get()) {
                            l.onGreska("Greška pri čitanju kartice: " + e.getMessage());
                        }
                    }
                    // Cekaj da radnik skloni karticu sa citaca kako bi se izbjeglo visestruko okidanje
                    while (aktivan.get() && !terminal.waitForCardAbsent(POLL_TIMEOUT_MS)) {
                        // Cekamo uklanjanje kartice
                    }
                }
            } catch (CardException e) {
                // Citac je odspojen tokom rada — vrati se u fallback rezim i nastavi cekati ponovno spajanje
                obavijestiStatus(false, null,
                        "Veza sa NFC čitačem je prekinuta — aktivan je fallback režim.");
                spavaj(RECONNECT_PAUSE_MS);
            }
        }
    }

    private String procitajUidSaTerminala(CardTerminal terminal) throws CardException {
        Card kartica = terminal.connect("*");
        try {
            CardChannel kanal = kartica.getBasicChannel();
            ResponseAPDU odgovor = kanal.transmit(new CommandAPDU(GET_UID_APDU));
            return izdvojiUidIzOdgovora(odgovor);
        } finally {
            try {
                kartica.disconnect(false);
            } catch (CardException ignored) {
                // Ignorisi ako je kartica vec uklonjena tokom odspajanja
            }
        }
    }

    private CardTerminal pronadjiPrviTerminal() {
        try {
            TerminalFactory factory = TerminalFactory.getDefault();
            CardTerminals terminali = factory.terminals();
            if (terminali == null) {
                return null;
            }
            List<CardTerminal> lista = terminali.list();
            if (lista == null || lista.isEmpty()) {
                return null;
            }
            // Preferiraj beskontaktni (PICC / NFC / ACR) citac ako ih ima vise
            for (CardTerminal t : lista) {
                String ime = t.getName() == null ? "" : t.getName().toUpperCase();
                if (ime.contains("PICC") || ime.contains("NFC") || ime.contains("CL") || ime.contains("ACR122")) {
                    return t;
                }
            }
            return lista.get(0);
        } catch (Throwable e) {
            // SCARD_E_NO_READERS_AVAILABLE, SCARD_E_NO_SERVICE ili sistem bez PC/SC biblioteke
            return null;
        }
    }

    private void obavijestiStatus(boolean povezan, String naziv, String poruka) {
        if (povezan == zadnjiStatusPovezan && Objects.equals(naziv, zadnjiNazivCitaca) && zadnjiNazivCitaca != null) {
            return;
        }
        boolean promjena = (povezan != zadnjiStatusPovezan) || !Objects.equals(naziv, zadnjiNazivCitaca);
        zadnjiStatusPovezan = povezan;
        zadnjiNazivCitaca = naziv;
        Listener l = listener;
        if (l != null && (promjena || !povezan)) {
            l.onStatusCitacaPromijenjen(povezan, naziv, poruka);
        }
    }

    private static void spavaj(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}