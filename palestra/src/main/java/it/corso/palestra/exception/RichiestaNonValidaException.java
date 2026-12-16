package it.corso.palestra.exception;

public class RichiestaNonValidaException extends RuntimeException {

	public RichiestaNonValidaException(String messaggio) {
		super(messaggio);
	}
}
