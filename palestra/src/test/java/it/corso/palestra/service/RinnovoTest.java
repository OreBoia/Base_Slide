package it.corso.palestra.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Scadenze senza Spring, con un orologio fermo (MG4 Tema 3 - Difficile)
class RinnovoTest {

	private final Clock fermo = Clock.fixed(Instant.parse("2027-01-31T10:00:00Z"), ZoneOffset.UTC);

	@Test
	void mensileDaFineGennaioArrivaAFineFebbraio() {
		assertEquals(LocalDate.of(2027, 2, 28), new RinnovoMensile(fermo).nuovaScadenza());
	}

	@Test
	void annualeAggiungeUnAnno() {
		assertEquals(LocalDate.of(2028, 1, 31), new RinnovoAnnuale(fermo).nuovaScadenza());
	}

	@Test
	void ilServiceUsaLaPoliticaScelta() {
		RinnovoService servizio = new RinnovoService(
				Map.of("rinnovoMensile", new RinnovoMensile(fermo), "rinnovoAnnuale", new RinnovoAnnuale(fermo)),
				"rinnovoAnnuale");

		assertEquals(LocalDate.of(2028, 1, 31), servizio.nuovaScadenza());
	}
}
