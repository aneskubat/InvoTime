package ba.unze.ptf.invotime.util;

import ba.unze.ptf.invotime.model.NfcEvidencijaRezultat;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Zvucna potvrda za NFC terminal (INV-17).
 * Reprodukuje kratke raspoznatljive tonove za Check-In, Check-Out i Odbijeno u pozadinskoj niti.
 */
public final class NfcZvukUtil {

    private static final float SAMPLE_RATE = 44100f;

    private NfcZvukUtil() {}

    public static void pustiZvuk(NfcEvidencijaRezultat.Tip tip) {
        if (tip == null) return;
        Thread nit = new Thread(() -> {
            switch (tip) {
                case CHECK_IN -> pustiSekvencu(new int[][]{{880, 95}, {1175, 130}});
                case CHECK_OUT -> pustiSekvencu(new int[][]{{1046, 100}, {784, 140}});
                case ODBIJENO -> pustiSekvencu(new int[][]{{310, 140}, {240, 180}});
            }
        }, "invotime-nfc-zvuk");
        nit.setDaemon(true);
        nit.start();
    }

    private static void pustiSekvencu(int[][] tonovi) {
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 8, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format);
            line.start();
            for (int[] ton : tonovi) {
                svirajTon(line, ton[0], ton[1]);
                pauza(line, 35);
            }
            line.drain();
        } catch (Throwable ignored) {
            // Sistem bez audio uredjaja (npr. CI server) — tiho nastavi bez greske
        }
    }

    private static void svirajTon(SourceDataLine line, int frekvencijaHz, int trajanjeMs) {
        int uzoraka = (int) (SAMPLE_RATE * trajanjeMs / 1000.0);
        byte[] buffer = new byte[uzoraka];
        for (int i = 0; i < uzoraka; i++) {
            double ugao = 2.0 * Math.PI * i * frekvencijaHz / SAMPLE_RATE;
            // Blagi fade-in/fade-out radi uklanjanja klika
            double omotac = 1.0;
            int rub = Math.min(200, uzoraka / 4);
            if (i < rub) omotac = (double) i / rub;
            else if (i > uzoraka - rub) omotac = (double) (uzoraka - i) / rub;
            buffer[i] = (byte) (Math.sin(ugao) * 70.0 * omotac);
        }
        line.write(buffer, 0, buffer.length);
    }

    private static void pauza(SourceDataLine line, int ms) {
        int uzoraka = (int) (SAMPLE_RATE * ms / 1000.0);
        line.write(new byte[uzoraka], 0, uzoraka);
    }
}