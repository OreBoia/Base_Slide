package it.corso.palestra.exception;

public class IscrittoDuplicatoException extends RuntimeException {

	public IscrittoDuplicatoException(String codice) {
		super("Esiste già un iscritto con codice " + codice);
	}
}
