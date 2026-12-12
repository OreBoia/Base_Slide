package it.corso.palestra.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Component                                    // nome del bean: rinnovoMensile
public class RinnovoMensile implements PoliticaRinnovo {

	private final Clock clock;

	public RinnovoMensile(Clock clock) {
		this.clock = clock;
	}

	@Override
	public LocalDate nuovaScadenza() {
		return LocalDate.now(clock).plusMonths(1);
	}
}
