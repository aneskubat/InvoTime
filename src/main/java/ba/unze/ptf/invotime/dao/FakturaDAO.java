package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.model.StavkaFakture;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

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
                    napomena,
                    broj_fiskalnog_racuna,
                    datum_isporuke,
                    nacin_placanja
                )
                SELECT
                    ?, f.firma_id, k.klijent_id,
                    ?, ?, ?, ?, ?, ?,
                    f.naziv, f.adresa, f.jib,
                    f.pdv_broj, f.iban,
                    k.naziv, k.adresa, k.drzava,
                    k.jib, k.pdv_broj,
                    ?, ?, ?, ?, ?, ?, ?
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

                    ps.setString(12,
                            faktura.getBrojFiskalnogRacuna());

                    if (faktura.getDatumIsporuke() == null) {

                        ps.setNull(13, Types.DATE);

                    } else {

                        ps.setDate(13, Date.valueOf(
                                faktura.getDatumIsporuke()));
                    }

                    ps.setString(14, faktura.getNacinPlacanja());
                    ps.setInt(15, faktura.getFirmaId());
                    ps.setInt(16, faktura.getKlijentId());

                    if (ps.executeUpdate() != 1) {

                        throw new SQLException(
                                "Firma ili klijent nisu pronadjeni "
                                        + "ili nisu aktivni.");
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

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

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
                SELECT 1
                FROM fakture
                WHERE broj_fakture = ?
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, broj);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }


    public List<Faktura> pronadjiSveFakture()
            throws SQLException {

        String sql = """
                SELECT *
                FROM fakture
                ORDER BY datum_izdavanja DESC, faktura_id DESC
                """;

        List<Faktura> fakture = new ArrayList<>();

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                fakture.add(mapirajFakturu(rs));
            }
        }

        return fakture;
    }


    // Mapiranje podataka fakture iz baze

    private Faktura mapirajFakturu(ResultSet rs)
            throws SQLException {

        Faktura faktura = new Faktura();

        // Osnovni podaci

        faktura.setFakturaId(
                rs.getLong("faktura_id"));

        faktura.setBrojFakture(
                rs.getString("broj_fakture"));

        faktura.setFirmaId(
                rs.getInt("firma_id"));

        faktura.setKlijentId(
                rs.getInt("klijent_id"));

        faktura.setOdjelId(
                rs.getInt("odjel_id"));

        faktura.setKreiraoKorisnikId(
                rs.getInt("kreirao_korisnik_id"));

        // Podaci o izdavaocu za PDF

        faktura.setIzdavalacNaziv(
                rs.getString("izdavalac_naziv"));

        faktura.setIzdavalacAdresa(
                rs.getString("izdavalac_adresa"));

        faktura.setIzdavalacJib(
                rs.getString("izdavalac_jib"));

        faktura.setIzdavalacPdvBroj(
                rs.getString("izdavalac_pdv_broj"));

        faktura.setIzdavalacIban(
                rs.getString("izdavalac_iban"));

        // Podaci o klijentu za PDF

        faktura.setKlijentNaziv(
                rs.getString("klijent_naziv"));

        faktura.setKlijentAdresa(
                rs.getString("klijent_adresa"));

        faktura.setKlijentDrzava(
                rs.getString("klijent_drzava"));

        faktura.setKlijentJib(
                rs.getString("klijent_jib"));

        faktura.setKlijentPdvBroj(
                rs.getString("klijent_pdv_broj"));

        // Datumi

        faktura.setDatumIzdavanja(
                rs.getDate("datum_izdavanja").toLocalDate());

        faktura.setDatumDospijeca(
                rs.getDate("datum_dospijeca").toLocalDate());

        Date datumIsporuke =
                rs.getDate("datum_isporuke");

        if (datumIsporuke != null) {

            faktura.setDatumIsporuke(
                    datumIsporuke.toLocalDate());
        }

        // Placanje i status

        faktura.setValuta(
                rs.getString("valuta"));

        faktura.setStatus(
                rs.getString("status"));

        faktura.setNacinPlacanja(
                rs.getString("nacin_placanja"));

        faktura.setBrojFiskalnogRacuna(
                rs.getString("broj_fiskalnog_racuna"));

        // Finansijski podaci

        faktura.setOsnovica(
                rs.getBigDecimal("osnovica"));

        faktura.setPdvIznos(
                rs.getBigDecimal("pdv_iznos"));

        faktura.setUkupanIznos(
                rs.getBigDecimal("ukupan_iznos"));

        faktura.setNapomena(
                rs.getString("napomena"));

        return faktura;
    }


    public List<StavkaFakture> pronadjiStavkeFakture(
            long fakturaId) throws SQLException {

        String sql = """
                SELECT *
                FROM stavke_fakture
                WHERE faktura_id = ?
                ORDER BY redni_broj
                """;

        List<StavkaFakture> stavke = new ArrayList<>();

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setLong(1, fakturaId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    StavkaFakture stavka =
                            new StavkaFakture();

                    stavka.setStavkaId(
                            rs.getLong("stavka_id"));

                    stavka.setFakturaId(
                            rs.getLong("faktura_id"));

                    stavka.setArtikalId(
                            rs.getObject(
                                    "artikal_id",
                                    Integer.class));

                    stavka.setRedniBroj(
                            rs.getInt("redni_broj"));

                    stavka.setSifraArtikla(
                            rs.getString("sifra_artikla"));

                    stavka.setNazivArtikla(
                            rs.getString("naziv_artikla"));

                    stavka.setOpis(
                            rs.getString("opis"));

                    stavka.setJedinicaMjere(
                            rs.getString("jedinica_mjere"));

                    stavka.setKolicina(
                            rs.getBigDecimal("kolicina"));

                    stavka.setJedinicnaCijena(
                            rs.getBigDecimal("jedinicna_cijena"));

                    stavka.setPdvStopa(
                            rs.getBigDecimal("pdv_stopa"));

                    stavka.setOsnovica(
                            rs.getBigDecimal("osnovica"));

                    stavka.setPdvIznos(
                            rs.getBigDecimal("pdv_iznos"));

                    stavka.setUkupno(
                            rs.getBigDecimal("ukupno"));

                    stavke.add(stavka);
                }
            }
        }

        return stavke;
    }


    public Faktura pronadjiFakturuPoId(long fakturaId)
            throws SQLException {

        String sql = """
                SELECT *
                FROM fakture
                WHERE faktura_id = ?
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        Faktura faktura;

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setLong(1, fakturaId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                faktura = mapirajFakturu(rs);
            }
        }

        faktura.getStavke().clear();

        faktura.getStavke().addAll(
                pronadjiStavkeFakture(fakturaId));

        return faktura;
    }


    public boolean izdajFakturu(long fakturaId)
            throws SQLException {

        return promijeniStatus(
                fakturaId,
                "NACRT",
                "IZDATA");
    }


    public boolean stornirajFakturu(long fakturaId)
            throws SQLException {

        return promijeniStatus(
                fakturaId,
                "IZDATA",
                "STORNIRANA");
    }


    private boolean promijeniStatus(
            long fakturaId,
            String prethodniStatus,
            String noviStatus) throws SQLException {

        String sql = """
                UPDATE fakture
                SET status = ?
                WHERE faktura_id = ?
                  AND status = ?
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, noviStatus);
            ps.setLong(2, fakturaId);
            ps.setString(3, prethodniStatus);

            return ps.executeUpdate() == 1;
        }
    }


    public boolean obrisiNacrt(long fakturaId)
            throws SQLException {

        String sql = """
                DELETE FROM fakture
                WHERE faktura_id = ?
                  AND status = 'NACRT'
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setLong(1, fakturaId);

            return ps.executeUpdate() == 1;
        }
    }


    public boolean azurirajFakturu(Faktura faktura)
            throws SQLException {

        String sql = """
                UPDATE fakture f
                JOIN klijenti k
                    ON k.klijent_id = ?
                SET
                    f.broj_fakture = ?,
                    f.klijent_id = k.klijent_id,
                    f.odjel_id = ?,
                    f.datum_izdavanja = ?,
                    f.datum_dospijeca = ?,
                    f.datum_isporuke = ?,
                    f.broj_fiskalnog_racuna = ?,
                    f.nacin_placanja = ?,
                    f.klijent_naziv = k.naziv,
                    f.klijent_adresa = k.adresa,
                    f.klijent_drzava = k.drzava,
                    f.klijent_jib = k.jib,
                    f.klijent_pdv_broj = k.pdv_broj,
                    f.osnovica = ?,
                    f.pdv_iznos = ?,
                    f.ukupan_iznos = ?,
                    f.napomena = ?
                WHERE f.faktura_id = ?
                  AND f.status = 'NACRT'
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

                try (PreparedStatement ps =
                             conn.prepareStatement(sql)) {

                    ps.setInt(1, faktura.getKlijentId());

                    ps.setString(2,
                            faktura.getBrojFakture());

                    ps.setInt(3, faktura.getOdjelId());

                    ps.setDate(4, Date.valueOf(
                            faktura.getDatumIzdavanja()));

                    ps.setDate(5, Date.valueOf(
                            faktura.getDatumDospijeca()));

                    if (faktura.getDatumIsporuke() == null) {

                        ps.setNull(6, Types.DATE);

                    } else {

                        ps.setDate(6, Date.valueOf(
                                faktura.getDatumIsporuke()));
                    }

                    ps.setString(7,
                            faktura.getBrojFiskalnogRacuna());

                    ps.setString(8,
                            faktura.getNacinPlacanja());

                    ps.setBigDecimal(9,
                            faktura.getOsnovica());

                    ps.setBigDecimal(10,
                            faktura.getPdvIznos());

                    ps.setBigDecimal(11,
                            faktura.getUkupanIznos());

                    ps.setString(12,
                            faktura.getNapomena());

                    ps.setLong(13,
                            faktura.getFakturaId());

                    if (ps.executeUpdate() != 1) {

                        conn.rollback();
                        return false;
                    }
                }

                String obrisiStavke = """
                        DELETE FROM stavke_fakture
                        WHERE faktura_id = ?
                        """;

                try (PreparedStatement ps =
                             conn.prepareStatement(obrisiStavke)) {

                    ps.setLong(1, faktura.getFakturaId());

                    ps.executeUpdate();
                }

                sacuvajStavke(
                        conn,
                        faktura.getFakturaId(),
                        faktura);

                conn.commit();

                return true;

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


    public boolean postojiBrojFakture(
            String broj,
            long izuzmiFakturaId) throws SQLException {

        String sql = """
                SELECT 1
                FROM fakture
                WHERE broj_fakture = ?
                  AND faktura_id <> ?
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setString(1, broj);
            ps.setLong(2, izuzmiFakturaId);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }


    public boolean imaUplate(long fakturaId)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM uplate
                WHERE faktura_id = ?
                LIMIT 1
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql)) {

            ps.setLong(1, fakturaId);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next();
            }
        }
    }


    public int pronadjiAktivnuFirmuId()
            throws SQLException {

        String sql = """
                SELECT firma_id
                FROM podaci_firme
                WHERE aktivna = TRUE
                """;

        Connection conn = DatabaseConnection
                .getInstance().getConnection();

        try (PreparedStatement ps =
                     conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (!rs.next()) {

                throw new SQLException(
                        "Nema aktivne firme u bazi.");
            }

            int firmaId = rs.getInt("firma_id");

            if (rs.next()) {

                throw new SQLException(
                        "Postoji vise aktivnih firmi.");
            }

            return firmaId;
        }
    }
}