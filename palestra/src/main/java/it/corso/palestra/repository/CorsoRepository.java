package it.corso.palestra.repository;

import it.corso.palestra.model.Corso;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class CorsoRepository {

	private final Map<String, Corso> corsi = Map.of(
			"yoga", new Corso("yoga", 10),
			"pilates", new Corso("pilates", 10),
			"spinning", new Corso("spinning", 2));          // pochi posti, per provare il 409

	private final Map<String, Set<String>> iscrizioni = new ConcurrentHashMap<>();   // corso → codici iscritti

	public Optional<Corso> trovaPerCodice(String codice) {
		return Optional.ofNullable(corsi.get(codice));
	}

	public int iscritti(String corso) {
		return iscrizioni.getOrDefault(corso, Set.of()).size();
	}

	public boolean giaIscritto(String corso, String codiceIscritto) {
		return iscrizioni.getOrDefault(corso, Set.of()).contains(codiceIscritto);
	}

	public long corsiDi(String codiceIscritto) {
		return iscrizioni.values().stream().filter(i -> i.contains(codiceIscritto)).count();
	}

	public void iscrivi(String corso, String codiceIscritto) {
		iscrizioni.computeIfAbsent(corso, c -> ConcurrentHashMap.newKeySet()).add(codiceIscritto);
	}

	public void rimuovi(String codiceIscritto) {
		iscrizioni.values().forEach(i -> i.remove(codiceIscritto));
	}
}
