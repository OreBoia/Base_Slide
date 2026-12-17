package it.corso.palestra.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

// Gira all'avvio. Le due righe di log servono a vedere l'effetto di logging.level.it.corso
@Component
public class StampaConfigurazione implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(StampaConfigurazione.class);

	// TODO Facile: ricevere PalestraProperties dal costruttore

	@Override
	public void run(String... args) {
		log.debug("Riga di DEBUG: visibile solo con logging.level.it.corso=DEBUG");
		log.info("Riga di INFO: sparisce con logging.level.it.corso=WARN");

		// TODO Facile: stampare nome e maxIscritti con System.out.println
	}
}
