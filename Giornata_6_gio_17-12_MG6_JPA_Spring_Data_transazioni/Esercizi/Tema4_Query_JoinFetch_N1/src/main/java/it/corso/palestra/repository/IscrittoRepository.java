package it.corso.palestra.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import it.corso.palestra.model.Iscritto;

public interface IscrittoRepository extends JpaRepository<Iscritto, Long> {

	// TODO Difficile: due @Query che caricano gli iscritti con i loro abbonamenti,
	// una con LEFT JOIN FETCH e una con JOIN FETCH
}
