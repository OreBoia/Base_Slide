package it.corso.palestra.service;

import java.util.UUID;

import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

@Component
@Scope("prototype")                           // una nuova istanza ogni volta che viene richiesta
public class BadgeIngresso {

	private final String codice = UUID.randomUUID().toString();

	public String getCodice() {
		return codice;
	}
}
