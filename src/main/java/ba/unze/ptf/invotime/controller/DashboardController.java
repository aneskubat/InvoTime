package ba.unze.ptf.invotime.controller;

import ba.unze.ptf.invotime.dao.DashboardDAO;
import ba.unze.ptf.invotime.dao.DashboardDAO.MjesecniPrihod;
import ba.unze.ptf.invotime.dao.DashboardDAO.SatiOdjela;
import ba.unze.ptf.invotime.dao.DashboardDAO.SatiZaposlenika;

import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.text.NumberFormat;
import java.util.Locale;

public class DashboardController {

    @FXML private Label brojFaktura;
    @FXML private Label brojNeplacenih;
    @FXML private Label brojPrisutnih;
    @FXML private Label radniSati;

    @FXML private Label mjesecniPrihod;

    @FXML private BarChart<String, Number> grafikonPrihoda;
    @FXML private BarChart<String, Number> grafikonOdjela;
    @FXML private BarChart<String, Number> grafikonZaposlenika;

    private final DashboardDAO dashboardDAO = new DashboardDAO();

    @FXML
    private void initialize() {
        ucitajDashboard();
    }

    private void ucitajDashboard() {
        try {
            DashboardDAO.PodaciDashboard podaci =
                    dashboardDAO.ucitajPodatke();

            prikaziKpi(podaci);
            prikaziPrihode(podaci.prihodi());
            prikaziOdjele(podaci.satiOdjela());
            prikaziZaposlenike(podaci.satiZaposlenika());

        } catch (Exception e) {
            e.printStackTrace();

            brojFaktura.setText("Greška");
            brojNeplacenih.setText("—");
            brojPrisutnih.setText("—");
            radniSati.setText("—");
            mjesecniPrihod.setText("Nije moguće učitati podatke");
        }
    }

    private void prikaziKpi(DashboardDAO.PodaciDashboard podaci) {
        NumberFormat format = NumberFormat.getNumberInstance(
                Locale.forLanguageTag("bs-BA")
        );

        try {
            brojFaktura.setText(
                    String.valueOf(dashboardDAO.brojFakturaMjesec())
            );
        } catch (Exception e) {
            brojFaktura.setText("—");
        }
        brojNeplacenih.setText(
                String.valueOf(podaci.brojNeplacenih())
        );

        brojPrisutnih.setText(
                String.valueOf(podaci.brojPrisutnih())
        );

        radniSati.setText(
                String.format(Locale.US, "%.1f h", podaci.ukupnoSati())
        );

        mjesecniPrihod.setText(
                "Naplaćeno ovaj mjesec: "
                        + format.format(podaci.mjesecniPrihod())
                        + " KM"
        );
    }

    private void prikaziPrihode(
            java.util.List<MjesecniPrihod> podaci
    ) {
        grafikonPrihoda.getData().clear();

        XYChart.Series<String, Number> izdato = new XYChart.Series<>();
        izdato.setName("Izdato");

        XYChart.Series<String, Number> naplaceno = new XYChart.Series<>();
        naplaceno.setName("Naplaćeno");

        for (MjesecniPrihod p : podaci) {
            String oznaka = oznakaMjeseca(p.mjesec());

            izdato.getData().add(
                    new XYChart.Data<>(oznaka, p.izdato().doubleValue())
            );

            naplaceno.getData().add(
                    new XYChart.Data<>(oznaka, p.naplaceno().doubleValue())
            );
        }

        grafikonPrihoda.getData().addAll(izdato, naplaceno);
    }

    private void prikaziOdjele(
            java.util.List<SatiOdjela> podaci
    ) {
        grafikonOdjela.getData().clear();

        XYChart.Series<String, Number> serija = new XYChart.Series<>();
        serija.setName("Radni sati");

        for (SatiOdjela p : podaci) {
            serija.getData().add(
                    new XYChart.Data<>(
                            p.odjel(),
                            Math.round(p.sati() * 10.0) / 10.0
                    )
            );
        }

        grafikonOdjela.getData().add(serija);
    }

    private void prikaziZaposlenike(
            java.util.List<SatiZaposlenika> podaci
    ) {
        grafikonZaposlenika.getData().clear();

        XYChart.Series<String, Number> serija = new XYChart.Series<>();
        serija.setName("Radni sati");

        for (SatiZaposlenika p : podaci) {
            serija.getData().add(
                    new XYChart.Data<>(
                            p.zaposlenik(),
                            Math.round(p.sati() * 10.0) / 10.0
                    )
            );
        }

        grafikonZaposlenika.getData().add(serija);
    }

    private String oznakaMjeseca(String mjesec) {
        String[] dijelovi = mjesec.split("-");
        return dijelovi[1] + "/" + dijelovi[0].substring(2);
    }
}