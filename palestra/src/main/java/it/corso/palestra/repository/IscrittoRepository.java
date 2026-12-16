package it.corso.palestra.repository;

import it.corso.palestra.model.Iscritto;
import it.corso.palestra.model.Livello;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository                                   // dati in memoria (database in MG6)
public class IscrittoRepository {

	// condivisa da tutte le richieste: struttura sicura per i thread
	private final Map<String, Iscritto> iscritti = new ConcurrentHashMap<>();

	public IscrittoRepository() {
		inserisci(new Iscritto("P001", "Anna Verdi", 1995, Livello.PRINCIPIANTE));
		inserisci(new Iscritto("P002", "Luca Neri", 1988, Livello.INTERMEDIO));
		inserisci(new Iscritto("P003", "Sara Blu", 2001, Livello.AVANZATO));
	}

	public List<Iscritto> trovaTutti() {
		return List.copyOf(iscritti.values());
	}

	public Optional<Iscritto> trovaPerCodice(String codice) {
		return Optional.ofNullable(iscritti.get(codice));
	}

	// true se il codice non c'era: controllo e inserimento in una sola operazione
	public boolean inserisci(Iscritto iscritto) {
		return iscritti.putIfAbsent(iscritto.codice(), iscritto) == null;
	}

	// sostituisce solo un iscritto esistente
	public boolean sostituisci(Iscritto iscritto) {
		return iscritti.replace(iscritto.codice(), iscritto) != null;
	}

	public boolean elimina(String codice) {
		return iscritti.remove(codice) != null;
	}
}
