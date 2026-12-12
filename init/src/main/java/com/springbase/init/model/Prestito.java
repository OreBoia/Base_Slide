public class Prestito {
    private final Libro libro;                 // campi private: nessuno li tocca da fuori
    private final String utente;
    private final LocalDate scadenza;
    private LocalDate restituzione;            // null finché il libro è fuori

    private Prestito(Libro libro, String utente, LocalDate scadenza) {   // costruttore privato
        this.libro = libro;
        this.utente = utente;
        this.scadenza = scadenza;
    }

    // Factory method: nome parlante e calcolo della scadenza in un posto solo
    public static Prestito apri(Libro libro, String utente, LocalDate oggi) {
        LocalDate scadenza = oggi.plusDays(libro.genere().giorniPrestito());
        return new Prestito(libro, utente, scadenza);
    }

    public void restituisci(LocalDate data) {
        if (restituzione != null) {                         // la regola vive dentro la classe
            throw new IllegalStateException("Prestito già restituito");
        }
        restituzione = data;
    }

    public boolean attivo() { return restituzione == null; }

    public boolean inRitardo(LocalDate oggi) {
        LocalDate riferimento = attivo() ? oggi : restituzione;
        return riferimento.isAfter(scadenza);
    }

    public Libro libro() { return libro; }
    public String utente() { return utente; }
    public LocalDate scadenza() { return scadenza; }
}

