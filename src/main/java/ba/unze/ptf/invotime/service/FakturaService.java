
package ba.unze.ptf.invotime.service;

import ba.unze.ptf.invotime.dao.FakturaDAO;
import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;

public class FakturaService {

    private final FakturaDAO fakturaDAO = new FakturaDAO();

    private static final BigDecimal PDV =
            new BigDecimal("0.17");

    public long kreirajFakturu(Faktura faktura)
            throws SQLException {

        if (faktura == null) {
            throw new IllegalArgumentException(
                    "Faktura nije unesena.");
        }

        if (faktura.getDatumIzdavanja() == null
                || faktura.getDatumDospijeca() == null) {

            throw new IllegalArgumentException(
                    "Datumi fakture su obavezni.");
        }

        if (faktura.getDatumDospijeca()
                .isBefore(faktura.getDatumIzdavanja())) {

            throw new IllegalArgumentException(
                    "Datum dospijeca nije ispravan.");
        }

        if (faktura.getKlijentId() <= 0
                || faktura.getFirmaId() <= 0
                || faktura.getOdjelId() <= 0
                || faktura.getKreiraoKorisnikId() <= 0) {

            throw new IllegalArgumentException(
                    "Nedostaju obavezni podaci fakture.");
        }

        if (faktura.getBrojFakture() == null
                || faktura.getBrojFakture().isBlank()) {

            faktura.setBrojFakture(
                    predloziSljedeciBroj(
                            faktura.getDatumIzdavanja()));
        }

        validirajBrojFakture(
                faktura.getBrojFakture(),
                faktura.getDatumIzdavanja());

        obracunajFakturu(faktura);

        try {
            return fakturaDAO.sacuvajFakturu(faktura);

        } catch (java.sql.SQLIntegrityConstraintViolationException e) {

            if (e.getErrorCode() == 1062
                    && fakturaDAO.postojiBrojFakture(
                    faktura.getBrojFakture())) {

                throw new IllegalArgumentException(
                        "Broj fakture vec postoji. Unesite drugi broj.",
                        e);
            }

            throw e;
        }
    }

    // Generisanje broja fakture
    public String generisiBrojFakture(int godina, int redniBroj) {

        if (godina < 1000 || godina > 9999) {
            throw new IllegalArgumentException(
                    "Neispravna godina.");
        }

        if (redniBroj < 1 || redniBroj > 9999) {
            throw new IllegalArgumentException(
                    "Neispravan redni broj fakture.");
        }

        return String.format(
                Locale.ROOT, "%04d-%04d", godina, redniBroj);
    }

    // Automatski prijedlog sljedeceg broja
    public String predloziSljedeciBroj(LocalDate datum)
            throws SQLException {

        int godina = datum.getYear();

        int najveciBroj =
                fakturaDAO.pronadjiNajveciRedniBroj(godina);

        return generisiBrojFakture(godina, najveciBroj + 1);
    }

    // Validacija automatskog ili rucno unesenog broja
    public void validirajBrojFakture(
            String broj, LocalDate datum) throws SQLException {

        if (broj == null || !broj.matches("\\d{4}-\\d{4}")) {
            throw new IllegalArgumentException(
                    "Broj fakture mora biti formata GGGG-BBBB.");
        }

        if (!broj.startsWith(datum.getYear() + "-")) {
            throw new IllegalArgumentException(
                    "Godina fakture nije ispravna.");
        }

        if (broj.endsWith("-0000")) {
            throw new IllegalArgumentException(
                    "Redni broj mora biti veci od nule.");
        }

        if (fakturaDAO.postojiBrojFakture(broj)) {
            throw new IllegalArgumentException(
                    "Faktura sa tim brojem vec postoji.");
        }
    }

    // Obracun osnovice
    public BigDecimal izracunajOsnovicu(
            BigDecimal kolicina, BigDecimal cijena) {

        if (kolicina == null || cijena == null
                || kolicina.signum() <= 0
                || cijena.signum() < 0) {

            throw new IllegalArgumentException(
                    "Neispravna kolicina ili cijena.");
        }

        return kolicina.multiply(cijena)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // Obracun PDV-a
    public BigDecimal izracunajPdv(BigDecimal osnovica) {

        if (osnovica == null || osnovica.signum() < 0) {
            throw new IllegalArgumentException(
                    "Neispravna osnovica.");
        }

        return osnovica.multiply(PDV)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // Obracun ukupnog iznosa
    public BigDecimal izracunajUkupno(BigDecimal osnovica) {

        BigDecimal pdv = izracunajPdv(osnovica);

        return osnovica.add(pdv)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public void obracunajStavku(StavkaFakture stavka) {

        if (stavka == null) {
            throw new IllegalArgumentException(
                    "Stavka fakture nije unesena.");
        }

        BigDecimal stopa = stavka.getPdvStopa();

        if (stopa == null || stopa.signum() < 0
                || stopa.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException(
                    "Neispravna stopa PDV-a.");
        }

        BigDecimal osnovica = izracunajOsnovicu(
                stavka.getKolicina(),
                stavka.getJedinicnaCijena());

        BigDecimal pdv = osnovica.multiply(stopa)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal ukupno = osnovica.add(pdv);

        stavka.setOsnovica(osnovica);
        stavka.setPdvIznos(pdv);
        stavka.setUkupno(ukupno);
    }

    public void obracunajFakturu(Faktura faktura) {

        if (faktura == null || faktura.getStavke() == null
                || faktura.getStavke().isEmpty()) {

            throw new IllegalArgumentException(
                    "Faktura mora imati najmanje jednu stavku.");
        }

        BigDecimal osnovica = new BigDecimal("0.00");
        BigDecimal pdv = new BigDecimal("0.00");
        BigDecimal ukupno = new BigDecimal("0.00");

        int redniBroj = 1;

        for (StavkaFakture stavka : faktura.getStavke()) {

            obracunajStavku(stavka);

            stavka.setRedniBroj(redniBroj++);

            osnovica = osnovica.add(stavka.getOsnovica());
            pdv = pdv.add(stavka.getPdvIznos());
            ukupno = ukupno.add(stavka.getUkupno());
        }

        faktura.setOsnovica(osnovica);
        faktura.setPdvIznos(pdv);
        faktura.setUkupanIznos(ukupno);
    }


}
