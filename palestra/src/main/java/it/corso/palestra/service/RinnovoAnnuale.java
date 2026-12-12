package it.corso.palestra.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

@Component                                    // nome del bean: rinnovoAnnuale
public class RinnovoAnnuale implements PoliticaRinnovo {

	private final Clock clock;

	public RinnovoAnnuale(Clock clock) {
		this.clock = clock;
	}

	@Override
	public LocalDate nuovaScadenza() {
		return LocalDate.now(clock).plusYears(1);
	}
}
