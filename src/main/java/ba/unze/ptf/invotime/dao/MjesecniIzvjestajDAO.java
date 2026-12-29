
package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.MjesecniIzvjestajRadnika;
import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.service.ObracunRadnihSati;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MjesecniIzvjestajDAO {

    private final AuthorizationService auth =
            new AuthorizationService();

    private Connection db() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    private static class RadnikPodaci {

        int id;
        String ime;
        String prezime;
        String odjel;

        int otvoreneSmjene;

        Map<LocalDate, Long> minutePoDanu =
                new LinkedHashMap<>();

        MjesecniIzvjestajRadnika napravi() {

            ObracunRadnihSati.Rezultat r =
                    ObracunRadnihSati.obracunaj(minutePoDanu);

            return new MjesecniIzvjestajRadnika(
                    id,
                    ime + " " + prezime,
                    odjel,
                    r.radniDani(),
                    r.redovniMinuti(),
                    r.prekovremeniMinuti(),
                    otvoreneSmjene
            );
        }
    }

    public List<Odjel> dohvatiOdjele() throws SQLException {

        auth.zahtijevajPermisiju(
                Permisija.PREGLED_IZVJESTAJA
        );

        String sql = """
                SELECT odjel_id, naziv, opis, aktivan
                FROM odjeli
                ORDER BY naziv
                """;

        List<Odjel> lista = new ArrayList<>();

        try (PreparedStatement ps = db().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Odjel o = new Odjel();

                o.setOdjelId(rs.getInt("odjel_id"));
                o.setNaziv(rs.getString("naziv"));
                o.setOpis(rs.getString("opis"));
                o.setAktivan(rs.getBoolean("aktivan"));

                lista.add(o);
            }
        }

        return lista;
    }

    public List<MjesecniIzvjestajRadnika> generisi(
            int godina,
            int mjesec,
            Integer odjelId
    ) throws SQLException {

        auth.zahtijevajPermisiju(
                Permisija.PREGLED_IZVJESTAJA
        );

        if (godina < 2000 || godina > 2100) {
            throw new IllegalArgumentException(
                    "Neispravna godina."
            );
        }

        YearMonth period = YearMonth.of(godina, mjesec);

        LocalDateTime pocetak =
                period.atDay(1).atStartOfDay();

        LocalDateTime kraj =
                period.plusMonths(1).atDay(1).atStartOfDay();

        Map<Integer, RadnikPodaci> radnici =
                ucitajRadnike(pocetak, kraj, odjelId);

        ucitajSmjene(
                radnici,
                pocetak,
                kraj,
                odjelId
        );

        List<MjesecniIzvjestajRadnika> rezultat =
                new ArrayList<>();

        for (RadnikPodaci r : radnici.values()) {
            rezultat.add(r.napravi());
        }

        return rezultat;
    }

    private Map<Integer, RadnikPodaci> ucitajRadnike(
            LocalDateTime pocetak,
            LocalDateTime kraj,
            Integer odjelId
    ) throws SQLException {

        StringBuilder sql = new StringBuilder("""
                SELECT
                    z.zaposlenik_id,
                    z.ime,
                    z.prezime,
                    o.naziv AS odjel_naziv
                FROM zaposlenici z
                JOIN odjeli o ON o.odjel_id = z.odjel_id
                WHERE z.datum_zaposlenja < ?
                  AND (
                    z.datum_prestanka IS NULL
                    OR z.datum_prestanka >= ?
                  )
                """);

        if (odjelId != null) {
            sql.append(" AND z.odjel_id = ?");
        }

        sql.append(" ORDER BY z.prezime, z.ime");

        Map<Integer, RadnikPodaci> mapa =
                new LinkedHashMap<>();

        try (PreparedStatement ps =
                     db().prepareStatement(sql.toString())) {

            ps.setTimestamp(1, Timestamp.valueOf(kraj));
            ps.setTimestamp(2, Timestamp.valueOf(pocetak));

            if (odjelId != null) {
                ps.setInt(3, odjelId);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    RadnikPodaci r = new RadnikPodaci();

                    r.id = rs.getInt("zaposlenik_id");
                    r.ime = rs.getString("ime");
                    r.prezime = rs.getString("prezime");
                    r.odjel = rs.getString("odjel_naziv");

                    mapa.put(r.id, r);
                }
            }
        }

        return mapa;
    }

    private void ucitajSmjene(
            Map<Integer, RadnikPodaci> radnici,
            LocalDateTime pocetak,
            LocalDateTime kraj,
            Integer odjelId
    ) throws SQLException {

        if (radnici.isEmpty()) {
            return;
        }

        StringBuilder sql = new StringBuilder("""
                SELECT
                    s.zaposlenik_id,
                    s.vrijeme_dolaska,
                    s.vrijeme_odlaska
                FROM radne_smjene s
                JOIN zaposlenici z
                    ON z.zaposlenik_id = s.zaposlenik_id
                WHERE s.vrijeme_dolaska < ?
                  AND (
                    s.vrijeme_odlaska IS NULL
                    OR s.vrijeme_odlaska > ?
                  )
                """);

        if (odjelId != null) {
            sql.append(" AND z.odjel_id = ?");
        }

        sql.append(" ORDER BY s.vrijeme_dolaska");

        try (PreparedStatement ps =
                     db().prepareStatement(sql.toString())) {

            ps.setTimestamp(1, Timestamp.valueOf(kraj));
            ps.setTimestamp(2, Timestamp.valueOf(pocetak));

            if (odjelId != null) {
                ps.setInt(3, odjelId);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    int zaposlenikId =
                            rs.getInt("zaposlenik_id");

                    RadnikPodaci radnik =
                            radnici.get(zaposlenikId);

                    if (radnik == null) {
                        continue;
                    }

                    Timestamp dolazakTimestamp =
                            rs.getTimestamp("vrijeme_dolaska");

                    Timestamp odlazakTimestamp =
                            rs.getTimestamp("vrijeme_odlaska");

                    if (dolazakTimestamp == null) {
                        continue;
                    }

                    LocalDateTime dolazak =
                            dolazakTimestamp.toLocalDateTime();

                    if (odlazakTimestamp == null) {

                        // Otvorena smjena se ne obračunava
                        // dok zaposlenik ne evidentira odlazak.
                        radnik.otvoreneSmjene++;
                        continue;
                    }

                    LocalDateTime odlazak =
                            odlazakTimestamp.toLocalDateTime();

                    dodajSmjenu(
                            radnik,
                            dolazak,
                            odlazak,
                            pocetak,
                            kraj
                    );
                }
            }
        }
    }

    private void dodajSmjenu(
            RadnikPodaci radnik,
            LocalDateTime dolazak,
            LocalDateTime odlazak,
            LocalDateTime mjesecPocetak,
            LocalDateTime mjesecKraj
    ) {

        if (!odlazak.isAfter(dolazak)) {
            return;
        }

        LocalDateTime trenutak =
                dolazak.isBefore(mjesecPocetak)
                        ? mjesecPocetak
                        : dolazak;

        LocalDateTime zavrsetak =
                odlazak.isAfter(mjesecKraj)
                        ? mjesecKraj
                        : odlazak;

        while (trenutak.isBefore(zavrsetak)) {

            LocalDate datum = trenutak.toLocalDate();

            LocalDateTime krajDana =
                    datum.plusDays(1).atStartOfDay();

            LocalDateTime segmentKraj =
                    zavrsetak.isBefore(krajDana)
                            ? zavrsetak
                            : krajDana;

            long minute = Duration.between(
                    trenutak,
                    segmentKraj
            ).toMinutes();

            radnik.minutePoDanu.merge(
                    datum,
                    minute,
                    Long::sum
            );

            trenutak = segmentKraj;
        }
    }
}
