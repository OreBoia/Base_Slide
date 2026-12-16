package it.corso.palestra.repository;

import it.corso.palestra.model.Sottoscrizione;
import org.springframework.stereotype.Repository;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class SottoscrizioneRepository {

	private final Map<String, Sottoscrizione> sottoscrizioni = new ConcurrentHashMap<>();

	// date relative al Clock, così i dati di esempio non "scadono" col passare del tempo
	public SottoscrizioneRepository(Clock clock) {
		LocalDate oggi = LocalDate.now(clock);
		salva(new Sottoscrizione("P001", oggi.plusMonths(1)));      // attivo
		salva(new Sottoscrizione("P002", oggi.minusDays(10)));      // scaduto
	}

	public Optional<Sottoscrizione> trovaPerIscritto(String codice) {
		return Optional.ofNullable(sottoscrizioni.get(codice));
	}

	public void salva(Sottoscrizione sottoscrizione) {
		sottoscrizioni.put(sottoscrizione.codiceIscritto(), sottoscrizione);
	}

	public void elimina(String codice) {
		sottoscrizioni.remove(codice);
	}
}
