package it.corso.palestra.model;

// anno = anno di nascita
public record Iscritto(String codice, String nome, int anno, Livello livello) {

	// Invarianti del dominio (MG5 Tema 2 - Difficile): un Iscritto non valido non può esistere
	public Iscritto {
		if (codice == null || codice.isBlank()) {
			throw new IllegalArgumentException("Codice obbligatorio");
		}
		if (anno < 1900) {
			throw new IllegalArgumentException("Anno non valido: " + anno);
		}
	}
}
