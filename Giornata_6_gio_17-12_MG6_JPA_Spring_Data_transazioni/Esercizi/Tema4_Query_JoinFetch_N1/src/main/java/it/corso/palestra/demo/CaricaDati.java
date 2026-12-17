package it.corso.palestra.demo;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import it.corso.palestra.model.Abbonamento;
import it.corso.palestra.model.Iscritto;
import it.corso.palestra.model.TipoAbbonamento;
import it.corso.palestra.repository.IscrittoRepository;

// Dati di prova. Le date partono da oggi, così restano valide anche nei prossimi mesi
@Component
@Order(1)
public class CaricaDati implements CommandLineRunner {

	private final IscrittoRepository iscritti;

	public CaricaDati(IscrittoRepository iscritti) {
		this.iscritti = iscritti;
	}

	@Override
	public void run(String... args) {
		LocalDate oggi = LocalDate.now();

		var anna = new Iscritto("Anna Verdi");
		anna.aggiungi(new Abbonamento(TipoAbbonamento.ANNUALE, new BigDecimal("400.00"), oggi.plusMonths(8)));
		anna.aggiungi(new Abbonamento(TipoAbbonamento.MENSILE, new BigDecimal("40.00"), oggi.minusMonths(5)));   // scaduto
		anna.aggiungi(new Abbonamento(TipoAbbonamento.TRIMESTRALE, new BigDecimal("110.00"), oggi));             // scade oggi
		iscritti.save(anna);                    // cascade: salva anche gli abbonamenti

		var luca = new Iscritto("Luca Neri");
		luca.aggiungi(new Abbonamento(TipoAbbonamento.MENSILE, new BigDecimal("40.00"), oggi.plusDays(12)));
		iscritti.save(luca);

		iscritti.save(new Iscritto("Sara Blu"));    // nessun abbonamento: serve per l'esercizio Difficile

		// TODO Medio: aggiungere altri iscritti fino ad averne 5 CON abbonamenti
	}
}
