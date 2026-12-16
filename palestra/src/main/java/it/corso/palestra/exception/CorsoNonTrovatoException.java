package it.corso.palestra.exception;

public class CorsoNonTrovatoException extends RuntimeException {

	public CorsoNonTrovatoException(String corso) {
		super("Corso " + corso + " non trovato");
	}
}
