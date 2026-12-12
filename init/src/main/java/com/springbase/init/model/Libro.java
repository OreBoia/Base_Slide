public record Libro(String isbn, String titolo, int anno, Genere genere) {
    public Libro {                                    // costruttore compatto: controlla i dati
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("ISBN obbligatorio");
        }
        if (anno < 1450) {                            // prima della stampa a caratteri mobili
            throw new IllegalArgumentException("Anno non valido: " + anno);
        }
    }
}
