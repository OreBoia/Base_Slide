package it.corso.palestra.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import it.corso.palestra.model.Abbonamento;

public interface AbbonamentoRepository extends JpaRepository<Abbonamento, Long> {

	// TODO Facile: @Query JPQL con parametri per nome che restituisce gli abbonamenti
	// di un iscritto non ancora scaduti (scadenza >= :oggi), ordinati per scadenza.
	// Firma suggerita:
	//     List<Abbonamento> attiviDiIscritto(Long iscrittoId, LocalDate oggi);
	// (togliere il commento solo insieme alla @Query: senza, l'avvio fallisce)

	// TODO Medio: un metodo che carica gli abbonamenti INSIEME all'iscritto
	// (JOIN FETCH oppure @EntityGraph)
}
