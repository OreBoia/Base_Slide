package it.corso.palestra.service;

// Strategy: una regola di sconto per ogni implementazione (MG4 Tema 3)
public interface ScontoAbbonamento {

	double applica(double prezzo);
}
