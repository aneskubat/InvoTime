package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.Odjel;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Citanje odjela za padajucu listu na ekranu Zaposlenici. */
public class OdjelDAO {
    private final AuthorizationService auth = new AuthorizationService();

    public List<Odjel> dohvatiAktivne() throws SQLException {
        auth.zahtijevajPermisiju(Permisija.UPRAVLJANJE_ZAPOSLENICIMA);
        String sql = "SELECT odjel_id, naziv, opis, aktivan FROM odjeli WHERE aktivan = TRUE ORDER BY naziv";
        List<Odjel> odjeli = new ArrayList<>();
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Odjel o = new Odjel();
                o.setOdjelId(rs.getInt("odjel_id"));
                o.setNaziv(rs.getString("naziv"));
                o.setOpis(rs.getString("opis"));
                o.setAktivan(rs.getBoolean("aktivan"));
                odjeli.add(o);
            }
        }
        return odjeli;
    }
    public List<Odjel> dohvatiZaFakturisanje()
            throws SQLException {

        auth.zahtijevajPermisiju(
                Permisija.UPRAVLJANJE_FAKTURAMA);

        String sql = """
            SELECT odjel_id, naziv, opis, aktivan
            FROM odjeli
            WHERE aktivan = TRUE
            ORDER BY naziv
            """;

        List<Odjel> odjeli = new ArrayList<>();

        try (PreparedStatement ps = DatabaseConnection
                .getInstance().getConnection()
                .prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                Odjel o = new Odjel();

                o.setOdjelId(rs.getInt("odjel_id"));
                o.setNaziv(rs.getString("naziv"));
                o.setOpis(rs.getString("opis"));
                o.setAktivan(rs.getBoolean("aktivan"));

                odjeli.add(o);
            }
        }

        return odjeli;
    }
}
