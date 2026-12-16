package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.util.DatabaseConnection;
import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Date;
import java.sql.Types;

public class FakturaDAO {



    public long sacuvajFakturu(Faktura faktura)
            throws SQLException {

        String sql = """
        INSERT INTO fakture (
            broj_fakture,
            firma_id,
            klijent_id,
            odjel_id,
            kreirao_korisnik_id,
            datum_izdavanja,
            datum_dospijeca,
            valuta,
            status,
            izdavalac_naziv,
            izdavalac_adresa,
            izdavalac_jib,
            izdavalac_pdv_broj,
            izdavalac_iban,
            klijent_naziv,
            klijent_adresa,
            klijent_drzava,
            klijent_jib,
            klijent_pdv_broj,
            osnovica,
            pdv_iznos,
            ukupan_iznos,
            napomena
        )
        SELECT
            ?, f.firma_id, k.klijent_id,
            ?, ?, ?, ?, ?, ?,
            f.naziv, f.adresa, f.jib,
            f.pdv_broj, f.iban,
            k.naziv, k.adresa, k.drzava,
            k.jib, k.pdv_broj,
            ?, ?, ?, ?
        FROM podaci_firme f
        CROSS JOIN klijenti k
        WHERE f.firma_id = ?
          AND k.klijent_id = ?
          AND f.aktivna = TRUE
          AND k.aktivan = TRUE
        """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        synchronized (conn) {

            if (!conn.getAutoCommit()) {
                throw new SQLException(
                        "Konekcija vec ima aktivnu transakciju.");
            }

            conn.setAutoCommit(false);

            try {
                long fakturaId;

                try (PreparedStatement ps =
                             conn.prepareStatement(
                                     sql,
                                     Statement.RETURN_GENERATED_KEYS)) {

                    ps.setString(1, faktura.getBrojFakture());
                    ps.setInt(2, faktura.getOdjelId());
                    ps.setInt(3, faktura.getKreiraoKorisnikId());
                    ps.setDate(4, Date.valueOf(
                            faktura.getDatumIzdavanja()));
                    ps.setDate(5, Date.valueOf(
                            faktura.getDatumDospijeca()));
                    ps.setString(6, faktura.getValuta());
                    ps.setString(7, faktura.getStatus());
                    ps.setBigDecimal(8, faktura.getOsnovica());
                    ps.setBigDecimal(9, faktura.getPdvIznos());
                    ps.setBigDecimal(10, faktura.getUkupanIznos());
                    ps.setString(11, faktura.getNapomena());
                    ps.setInt(12, faktura.getFirmaId());
                    ps.setInt(13, faktura.getKlijentId());

                    if (ps.executeUpdate() != 1) {
                        throw new SQLException(
                                "Firma ili klijent nisu pronadjeni ili nisu aktivni.");
                    }

                    try (ResultSet rs = ps.getGeneratedKeys()) {

                        if (!rs.next()) {
                            throw new SQLException(
                                    "ID fakture nije generisan.");
                        }

                        fakturaId = rs.getLong(1);
                    }
                }

                sacuvajStavke(conn, fakturaId, faktura);

                conn.commit();

                faktura.setFakturaId(fakturaId);

                for (StavkaFakture stavka : faktura.getStavke()) {
                    stavka.setFakturaId(fakturaId);
                }

                return fakturaId;

            } catch (SQLException | RuntimeException e) {

                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);

                    try {
                        conn.close();
                    } catch (SQLException closeError) {
                        e.addSuppressed(closeError);
                    }
                }

                throw e;

            } finally {
                if (!conn.isClosed()) {
                    conn.setAutoCommit(true);
                }
            }
        }
    }


    public int pronadjiNajveciRedniBroj(int godina)
            throws SQLException {

        String sql = """
                SELECT COALESCE(
                    MAX(CAST(RIGHT(broj_fakture, 4) AS UNSIGNED)),
                    0
                ) AS najveci_broj
                FROM fakture
                WHERE broj_fakture LIKE ?
                """;

        Connection connection = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, godina + "-%");

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("najveci_broj");
                }
            }
        }

        return 0;
    }

    private void sacuvajStavke(
            Connection conn,
            long fakturaId,
            Faktura faktura) throws SQLException {

        String sql = """
        INSERT INTO stavke_fakture (
            faktura_id,
            artikal_id,
            redni_broj,
            sifra_artikla,
            naziv_artikla,
            opis,
            jedinica_mjere,
            kolicina,
            jedinicna_cijena,
            pdv_stopa,
            osnovica,
            pdv_iznos,
            ukupno
        )
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            for (StavkaFakture stavka : faktura.getStavke()) {

                ps.setLong(1, fakturaId);

                if (stavka.getArtikalId() == null) {
                    ps.setNull(2, Types.INTEGER);
                } else {
                    ps.setInt(2, stavka.getArtikalId());
                }

                ps.setInt(3, stavka.getRedniBroj());
                ps.setString(4, stavka.getSifraArtikla());
                ps.setString(5, stavka.getNazivArtikla());
                ps.setString(6, stavka.getOpis());
                ps.setString(7, stavka.getJedinicaMjere());
                ps.setBigDecimal(8, stavka.getKolicina());
                ps.setBigDecimal(9, stavka.getJedinicnaCijena());
                ps.setBigDecimal(10, stavka.getPdvStopa());
                ps.setBigDecimal(11, stavka.getOsnovica());
                ps.setBigDecimal(12, stavka.getPdvIznos());
                ps.setBigDecimal(13, stavka.getUkupno());

                ps.addBatch();
            }

            ps.executeBatch();
        }
    }


    public boolean postojiBrojFakture(String broj)
            throws SQLException {

        String sql = """
                SELECT 1 FROM fakture
                WHERE broj_fakture = ?
                """;

        Connection connection = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     connection.prepareStatement(sql)) {

            ps.setString(1, broj);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}