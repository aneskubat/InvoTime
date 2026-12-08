package ba.unze.ptf.invotime.security;

import javafx.scene.Node;
import javafx.scene.control.Alert;

public final class UiAccessControl {

    private static final AuthorizationService AUTH_SERVICE = new AuthorizationService();

    private UiAccessControl() {
    }

    /**
     * Skriva i uklanja element iz layouta ako prijavljeni korisnik nema traženu permisiju.
     */
    public static void primijeniVidljivost(Node node, Permisija permisija) {
        if (node == null) {
            return;
        }
        boolean dozvoljeno = AUTH_SERVICE.imaPermisiju(permisija);
        node.setVisible(dozvoljeno);
        node.setManaged(dozvoljeno);
    }

    /**
     * Prikazuje element ako korisnik ima BAREM JEDNU od navedenih permisija
     * (korisno za naslove sekcija u bočnom meniju, npr. sekcija "Fakturisanje" ili "Administracija").
     */
    public static void primijeniVidljivostZaBiloKoju(Node node, Permisija... permisije) {
        if (node == null) {
            return;
        }
        boolean dozvoljeno = AUTH_SERVICE.imaBiloKojuPermisiju(permisije);
        node.setVisible(dozvoljeno);
        node.setManaged(dozvoljeno);
    }

    /**
     * Ostavlja element vidljivim, ali ga onemogućava (disable) ako korisnik nema permisiju.
     */
    public static void primijeniAktivnost(Node node, Permisija permisija) {
        if (node == null) {
            return;
        }
        node.setDisable(!AUTH_SERVICE.imaPermisiju(permisija));
    }

    /**
     * Sigurno izvršava UI akciju uz ponovnu provjeru permisije u logici.
     */
    public static void izvrsiUzProvjeru(Permisija permisija, Runnable akcija) {
        try {
            AUTH_SERVICE.zahtijevajPermisiju(permisija);
            akcija.run();
        } catch (AccessDeniedException ex) {
            prikaziPorukuOdbijenogPristupa(ex.getMessage());
        }
    }

    public static void prikaziPorukuOdbijenogPristupa(String poruka) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Pristup odbijen");
        alert.setHeaderText("Nemate potrebne dozvole za ovu akciju");
        alert.setContentText(poruka);
        alert.showAndWait();
    }
}