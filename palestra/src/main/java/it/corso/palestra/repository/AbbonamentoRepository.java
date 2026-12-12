package it.corso.palestra.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import it.corso.palestra.model.Abbonamento;

@Repository                                   // dati fissi: la regola dello sconto sta nel service
public class AbbonamentoRepository {

	private final List<Abbonamento> abbonamenti = List.of(
			new Abbonamento("Mensile base", 40.0, 30),
			new Abbonamento("Annuale senior", 400.0, 70),
			new Abbonamento("Mensile giovani", 30.0, 17));

	public List<Abbonamento> trovaTutti() {
		return abbonamenti;
	}
}
