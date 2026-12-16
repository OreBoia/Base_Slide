package it.corso.palestra.exception;

public class IscrittoNonTrovatoException extends RuntimeException {

	public IscrittoNonTrovatoException(String codice) {
		super("Iscritto con codice " + codice + " non trovato");
	}
}
