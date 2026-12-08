
package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Artikal;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ArtikalDAO {

    private Connection konekcija() throws SQLException {
        return DatabaseConnection
                .getInstance()
                .getConnection();
    }

    // SELECT - svi artikli
    public List<Artikal> dohvatiSve() throws SQLException {
        List<Artikal> artikli = new ArrayList<>();

        String sql = """
            SELECT * FROM artikli
            ORDER BY naziv
            """;

        try (PreparedStatement ps =
                     konekcija().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                artikli.add(mapiraj(rs));
            }
        }

        return artikli;
    }

    // SELECT - jedan artikal
    public Optional<Artikal> pronadjiPoId(int id)
            throws SQLException {

        String sql =
                "SELECT * FROM artikli WHERE artikal_id = ?";

        try (PreparedStatement ps =
                     konekcija().prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapiraj(rs));
                }
            }
        }

        return Optional.empty();
    }

    // INSERT - novi artikal
    public int dodaj(Artikal a) throws SQLException {
        String sql = """
            INSERT INTO artikli
            (sifra, naziv, opis, tip, jedinica_mjere,
             cijena_bez_pdv, pdv_stopa, aktivan)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                     konekcija().prepareStatement(
                             sql, Statement.RETURN_GENERATED_KEYS)) {

            postaviParametre(ps, a);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }

        throw new SQLException(
                "Nije moguce dobiti ID novog artikla."
        );
    }

    // UPDATE - izmjena artikla
    public boolean azuriraj(Artikal a) throws SQLException {
        String sql = """
            UPDATE artikli SET
                sifra = ?,
                naziv = ?,
                opis = ?,
                tip = ?,
                jedinica_mjere = ?,
                cijena_bez_pdv = ?,
                pdv_stopa = ?,
                aktivan = ?
            WHERE artikal_id = ?
            """;

        try (PreparedStatement ps =
                     konekcija().prepareStatement(sql)) {

            postaviParametre(ps, a);
            ps.setInt(9, a.getArtikalId());

            return ps.executeUpdate() > 0;
        }
    }

    // Soft delete - deaktivacija bez brisanja
    public boolean deaktiviraj(int id) throws SQLException {
        String sql = """
            UPDATE artikli
            SET aktivan = 0
            WHERE artikal_id = ?
            """;

        try (PreparedStatement ps =
                     konekcija().prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean aktiviraj(int id) throws SQLException {
        String sql = """
        UPDATE artikli
        SET aktivan = 1
        WHERE artikal_id = ?
        """;

        try (PreparedStatement ps =
                     konekcija().prepareStatement(sql)) {

            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }


    private void postaviParametre(
            PreparedStatement ps, Artikal a)
            throws SQLException {

        ps.setString(1, a.getSifra());
        ps.setString(2, a.getNaziv());
        ps.setString(3, a.getOpis());
        ps.setString(4, a.getTip());
        ps.setString(5, a.getJedinicaMjere());
        ps.setBigDecimal(6, a.getCijenaBezPdv());
        ps.setBigDecimal(7, a.getPdvStopa());
        ps.setBoolean(8, a.isAktivan());
    }

    private Artikal mapiraj(ResultSet rs)
            throws SQLException {

        Artikal a = new Artikal();

        a.setArtikalId(rs.getInt("artikal_id"));
        a.setSifra(rs.getString("sifra"));
        a.setNaziv(rs.getString("naziv"));
        a.setOpis(rs.getString("opis"));
        a.setTip(rs.getString("tip"));
        a.setJedinicaMjere(
                rs.getString("jedinica_mjere"));
        a.setCijenaBezPdv(
                rs.getBigDecimal("cijena_bez_pdv"));
        a.setPdvStopa(
                rs.getBigDecimal("pdv_stopa"));
        a.setAktivan(rs.getBoolean("aktivan"));

        return a;
    }
}
