package it.corso.palestra.model;

public enum Livello {
	PRINCIPIANTE("Principiante"),
	INTERMEDIO("Intermedio"),
	AVANZATO("Avanzato");

	private final String etichetta;

	Livello(String etichetta) {
		this.etichetta = etichetta;
	}

	// testo per chi legge; nel JSON l'enum resta il nome della costante
	public String etichetta() {
		return etichetta;
	}
}
