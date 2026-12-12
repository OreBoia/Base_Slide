package it.corso.palestra.demo;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import it.corso.palestra.config.PalestraProperties;
import it.corso.palestra.service.AbbonamentoService;
import it.corso.palestra.service.RinnovoService;
import it.corso.palestra.model.Abbonamento;

// Eseguito una volta a fine avvio: serve per vedere i service girare senza HTTP
@Component
public class AvvioDemo implements CommandLineRunner {

	private final AbbonamentoService abbonamenti;
	private final RinnovoService rinnovi;
	private final PalestraProperties proprieta;

	public AvvioDemo(AbbonamentoService abbonamenti, RinnovoService rinnovi, PalestraProperties proprieta) {
		this.abbonamenti = abbonamenti;
		this.rinnovi = rinnovi;
		this.proprieta = proprieta;
	}

	@Override
	public void run(String... args) {
		System.out.println("Palestra: " + proprieta.nome() + " (max iscritti " + proprieta.maxIscritti() + ")");

		abbonamenti.promemoriaScadenza("Mario Rossi");                       // MG3 Tema 3 - Facile

		Abbonamento quaranta = new Abbonamento("Prova 40 €", 40.0, 30);
		System.out.println("Prezzo abbonamento da 40 €: " + abbonamenti.prezzoFinale(quaranta));

		System.out.println("Prossimo rinnovo: " + rinnovi.nuovaScadenza());
	}
}
