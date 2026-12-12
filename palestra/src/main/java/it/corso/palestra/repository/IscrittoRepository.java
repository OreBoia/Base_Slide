package it.corso.palestra.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import it.corso.palestra.model.Iscritto;

@Repository                                   // accesso ai dati (qui: lista fissa)
public class IscrittoRepository {

	private final List<Iscritto> iscritti = List.of(
			new Iscritto(1, "Anna Verdi"),
			new Iscritto(2, "Luca Neri"),
			new Iscritto(3, "Sara Blu"));

	public List<Iscritto> trovaTutti() {
		return iscritti;
	}
}
