package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.RadnaSmjena;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class DashboardDAO {

    public record MjesecniPrihod(
            String mjesec,
            BigDecimal izdato,
            BigDecimal naplaceno
    ) {}

    public record SatiOdjela(
            String odjel,
            double sati
    ) {}

    public record SatiZaposlenika(
            String zaposlenik,
            double sati
    ) {}

    public record PodaciDashboard(
            BigDecimal mjesecniPrihod,
            int brojNeplacenih,
            int brojPrisutnih,
            double ukupnoSati,
            List<MjesecniPrihod> prihodi,
            List<SatiOdjela> satiOdjela,
            List<SatiZaposlenika> satiZaposlenika
    ) {}

    private Connection db() throws SQLException {
        return DatabaseConnection.getInstance().getConnection();
    }

    public PodaciDashboard ucitajPodatke() throws SQLException {
        LocalDate danas = LocalDate.now();
        LocalDate pocetak = danas.withDayOfMonth(1);
        LocalDate kraj = pocetak.plusMonths(1);

        return new PodaciDashboard(
                ukupniPrihod(pocetak, kraj),
                brojNeplacenih(),
                brojPrisutnih(),
                ukupnoRadnihSati(pocetak, kraj),
                mjesecniPrihodi(),
                satiPoOdjelima(pocetak, kraj),
                satiPoZaposlenicima(pocetak, kraj)
        );
    }

    private BigDecimal ukupniPrihod(
            LocalDate pocetak,
            LocalDate kraj
    ) throws SQLException {

        String sql = """
                SELECT COALESCE(SUM(iznos), 0)
                FROM uplate
                WHERE datum_uplate >= ?
                  AND datum_uplate < ?
                """;

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(pocetak));
            ps.setDate(2, Date.valueOf(kraj));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    private int brojNeplacenih() throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM fakture f
                WHERE f.status = 'IZDATA'
                  AND f.ukupan_iznos >
                      COALESCE((
                          SELECT SUM(u.iznos)
                          FROM uplate u
                          WHERE u.faktura_id = f.faktura_id
                      ), 0)
                """;

        try (PreparedStatement ps = db().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private int brojPrisutnih() throws SQLException {

        String sql = """
                SELECT COUNT(DISTINCT zaposlenik_id)
                FROM radne_smjene
                WHERE vrijeme_odlaska IS NULL
                  AND vrijeme_dolaska >= ?
                """;

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setTimestamp(
                    1,
                    Timestamp.valueOf(
                            LocalDateTime.now().minus(RadnaSmjena.MAX_TRAJANJE)
                    )
            );

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<MjesecniPrihod> mjesecniPrihodi()
            throws SQLException {

        List<MjesecniPrihod> rezultat = new ArrayList<>();
        YearMonth trenutni = YearMonth.now();

        String sqlIzdato = """
                SELECT COALESCE(SUM(ukupan_iznos), 0)
                FROM fakture
                WHERE datum_izdavanja >= ?
                  AND datum_izdavanja < ?
                  AND status <> 'NACRT'
                  AND status <> 'STORNIRANA'
                """;

        String sqlNaplaceno = """
                SELECT COALESCE(SUM(iznos), 0)
                FROM uplate
                WHERE datum_uplate >= ?
                  AND datum_uplate < ?
                """;

        try (PreparedStatement izdato = db().prepareStatement(sqlIzdato);
             PreparedStatement naplaceno = db().prepareStatement(sqlNaplaceno)) {

            for (int i = 5; i >= 0; i--) {
                YearMonth mjesec = trenutni.minusMonths(i);
                LocalDate pocetak = mjesec.atDay(1);
                LocalDate kraj = mjesec.plusMonths(1).atDay(1);

                izdato.setDate(1, Date.valueOf(pocetak));
                izdato.setDate(2, Date.valueOf(kraj));

                naplaceno.setDate(1, Date.valueOf(pocetak));
                naplaceno.setDate(2, Date.valueOf(kraj));

                BigDecimal iznosIzdato = BigDecimal.ZERO;
                BigDecimal iznosNaplaceno = BigDecimal.ZERO;

                try (ResultSet rs = izdato.executeQuery()) {
                    if (rs.next()) {
                        iznosIzdato = rs.getBigDecimal(1);
                    }
                }

                try (ResultSet rs = naplaceno.executeQuery()) {
                    if (rs.next()) {
                        iznosNaplaceno = rs.getBigDecimal(1);
                    }
                }

                rezultat.add(new MjesecniPrihod(
                        mjesec.toString(),
                        iznosIzdato,
                        iznosNaplaceno
                ));
            }
        }

        return rezultat;
    }

    private double ukupnoRadnihSati(
            LocalDate pocetak,
            LocalDate kraj
    ) throws SQLException {

        String sql = """
                SELECT COALESCE(SUM(
                    TIMESTAMPDIFF(
                        MINUTE,
                        GREATEST(vrijeme_dolaska, ?),
                        LEAST(vrijeme_odlaska, ?)
                    )
                ), 0) / 60.0
                FROM radne_smjene
                WHERE vrijeme_odlaska IS NOT NULL
                  AND vrijeme_dolaska < ?
                  AND vrijeme_odlaska > ?
                """;

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(pocetak.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(kraj.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(kraj.atStartOfDay()));
            ps.setTimestamp(4, Timestamp.valueOf(pocetak.atStartOfDay()));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble(1) : 0;
            }
        }
    }

    private List<SatiOdjela> satiPoOdjelima(
            LocalDate pocetak,
            LocalDate kraj
    ) throws SQLException {

        String sql = """
                SELECT
                    o.naziv,
                    COALESCE(SUM(
                        TIMESTAMPDIFF(
                            MINUTE,
                            GREATEST(s.vrijeme_dolaska, ?),
                            LEAST(s.vrijeme_odlaska, ?)
                        )
                    ), 0) / 60.0 AS sati
                FROM odjeli o
                LEFT JOIN zaposlenici z
                    ON z.odjel_id = o.odjel_id
                LEFT JOIN radne_smjene s
                    ON s.zaposlenik_id = z.zaposlenik_id
                   AND s.vrijeme_odlaska IS NOT NULL
                   AND s.vrijeme_dolaska < ?
                   AND s.vrijeme_odlaska > ?
                GROUP BY o.odjel_id, o.naziv
                ORDER BY o.naziv
                """;

        List<SatiOdjela> rezultat = new ArrayList<>();

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            postaviPeriod(ps, pocetak, kraj);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rezultat.add(new SatiOdjela(
                            rs.getString("naziv"),
                            rs.getDouble("sati")
                    ));
                }
            }
        }

        return rezultat;
    }

    private List<SatiZaposlenika> satiPoZaposlenicima(
            LocalDate pocetak,
            LocalDate kraj
    ) throws SQLException {

        String sql = """
                SELECT
                    CONCAT(z.ime, ' ', z.prezime) AS zaposlenik,
                    COALESCE(SUM(
                        TIMESTAMPDIFF(
                            MINUTE,
                            GREATEST(s.vrijeme_dolaska, ?),
                            LEAST(s.vrijeme_odlaska, ?)
                        )
                    ), 0) / 60.0 AS sati
                FROM zaposlenici z
                LEFT JOIN radne_smjene s
                    ON s.zaposlenik_id = z.zaposlenik_id
                   AND s.vrijeme_odlaska IS NOT NULL
                   AND s.vrijeme_dolaska < ?
                   AND s.vrijeme_odlaska > ?
                GROUP BY z.zaposlenik_id, z.ime, z.prezime
                HAVING sati > 0
                ORDER BY sati DESC
                LIMIT 10
                """;

        List<SatiZaposlenika> rezultat = new ArrayList<>();

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            postaviPeriod(ps, pocetak, kraj);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rezultat.add(new SatiZaposlenika(
                            rs.getString("zaposlenik"),
                            rs.getDouble("sati")
                    ));
                }
            }
        }

        return rezultat;
    }

    private void postaviPeriod(
            PreparedStatement ps,
            LocalDate pocetak,
            LocalDate kraj
    ) throws SQLException {

        ps.setTimestamp(1, Timestamp.valueOf(pocetak.atStartOfDay()));
        ps.setTimestamp(2, Timestamp.valueOf(kraj.atStartOfDay()));
        ps.setTimestamp(3, Timestamp.valueOf(kraj.atStartOfDay()));
        ps.setTimestamp(4, Timestamp.valueOf(pocetak.atStartOfDay()));
    }
    public int brojFakturaMjesec() throws SQLException {
        LocalDate pocetak = LocalDate.now().withDayOfMonth(1);
        LocalDate kraj = pocetak.plusMonths(1);

        String sql = """
            SELECT COUNT(*)
            FROM fakture
            WHERE datum_izdavanja >= ?
              AND datum_izdavanja < ?
              AND status <> 'NACRT'
              AND status <> 'STORNIRANA'
            """;

        try (PreparedStatement ps = db().prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(pocetak));
            ps.setDate(2, Date.valueOf(kraj));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }
}