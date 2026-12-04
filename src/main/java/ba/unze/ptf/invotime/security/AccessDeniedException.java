package ba.unze.ptf.invotime.security;

public class AccessDeniedException extends RuntimeException {

    private final Permisija trazenaPermisija;

    public AccessDeniedException(String poruka) {
        super(poruka);
        this.trazenaPermisija = null;
    }

    public AccessDeniedException(String poruka, Permisija trazenaPermisija) {
        super(poruka);
        this.trazenaPermisija = trazenaPermisija;
    }

    public Permisija getTrazenaPermisija() {
        return trazenaPermisija;
    }
}