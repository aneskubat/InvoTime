package ba.unze.ptf.invotime.dao;

import ba.unze.ptf.invotime.model.DospjelaFaktura;
import ba.unze.ptf.invotime.model.Faktura;
import ba.unze.ptf.invotime.security.AuthorizationService;
import ba.unze.ptf.invotime.security.Permisija;
import ba.unze.ptf.invotime.util.DatabaseConnection;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Upiti za automatska upozorenja (INV-22). Neodjavljene radnike daje {@link RadnaSmjenaDAO}. */
public class ObavijestDAO {

    private static final String DOSPJELE_FAKTURE = """
            SELECT f.faktura_id, f.broj_fakture, f.klijent_naziv, f.datum_dospijeca, f.valuta,
                   f.ukupan_iznos - COALESCE(u.uplaceno, 0) AS preostalo
            FROM fakture f
            LEFT JOIN (SELECT faktura_id, SUM(iznos) AS uplaceno FROM uplate GROUP BY faktura_id) u
                   ON u.faktura_id = f.faktura_id
            WHERE f.status = 'IZDATA' AND f.datum_dospijeca < ?
              AND f.ukupan_iznos > COALESCE(u.uplaceno, 0)
            ORDER BY f.datum_dospijeca, f.faktura_id
            """;

    private final AuthorizationService auth = new AuthorizationService();

    /** Izdate, a neplacene fakture kojima je rok placanja prosao prije dana {@code danas}; najstarije prve. */
    public List<DospjelaFaktura> dospjeleFakture(LocalDate danas) throws SQLException {
        auth.zahtijevajPermisiju(Permisija.UPRAVLJANJE_FAKTURAMA);
        List<DospjelaFaktura> lista = new ArrayList<>();
        try (PreparedStatement ps = DatabaseConnection.getInstance().getConnection()
                .prepareStatement(DOSPJELE_FAKTURE)) {
            ps.setDate(1, Date.valueOf(danas));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Faktura f = new Faktura();
                    f.setBrojFakture(rs.getString("broj_fakture"));
                    lista.add(new DospjelaFaktura(rs.getLong("faktura_id"), f.getPrikazniBrojFakture(),
                            rs.getString("klijent_naziv"), rs.getDate("datum_dospijeca").toLocalDate(),
                            rs.getBigDecimal("preostalo"), rs.getString("valuta")));
                }
            }
        }
        return lista;
    }
}
