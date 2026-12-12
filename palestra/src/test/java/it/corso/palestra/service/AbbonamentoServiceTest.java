package it.corso.palestra.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import it.corso.palestra.model.Abbonamento;
import it.corso.palestra.repository.AbbonamentoRepository;

// Test senza Spring: la dipendenza si passa nel costruttore (MG3 Tema 3, Medio)
class AbbonamentoServiceTest {

	@Test
	void registraPromemoriaNelFinto() {
		List<String> inviati = new ArrayList<>();
		PromemoriaService finto = inviati::add;
		AbbonamentoService servizio = new AbbonamentoService(finto, new AbbonamentoRepository(),
				Map.of("scontoNessuno", new ScontoNessuno()), "scontoNessuno");

		servizio.promemoriaScadenza("Mario Rossi");

		assertEquals(1, inviati.size());
		assertEquals("L'abbonamento di Mario Rossi scade tra 7 giorni", inviati.get(0));
	}

	@Test
	void applicaSconto() {
		AbbonamentoService servizio = new AbbonamentoService(m -> { },
				new AbbonamentoRepository(),
				Map.of("scontoStudenti", new ScontoStudenti(), "scontoNessuno", new ScontoNessuno()),
				"scontoStudenti");

		// 40 € -20% = 32 €, cliente di 30 anni: nessuno sconto over 65
		assertEquals(32.0, servizio.prezzoFinale(new Abbonamento("x", 40.0, 30)), 0.001);
	}

	@Test
	void scontoOver65SiSommaAlloSconto() {
		AbbonamentoService servizio = new AbbonamentoService(m -> { },
				new AbbonamentoRepository(),
				Map.of("scontoStudenti", new ScontoStudenti()),
				"scontoStudenti");

		// 40 € -20% = 32 €, poi -10% per over 65 = 28,80 €
		assertEquals(28.8, servizio.prezzoFinale(new Abbonamento("x", 40.0, 70)), 0.001);
	}

	@Test
	void tipoSbagliatoBloccaLAvvioEElencaINomi() {
		IllegalStateException e = assertThrows(IllegalStateException.class,
				() -> new AbbonamentoService(m -> { }, new AbbonamentoRepository(),
						Map.of("scontoStudenti", new ScontoStudenti()), "scontoInesistente"));

		org.junit.jupiter.api.Assertions.assertTrue(e.getMessage().contains("scontoStudenti"));
	}
}
