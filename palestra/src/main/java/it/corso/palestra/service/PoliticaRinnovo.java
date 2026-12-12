package it.corso.palestra.service;

import java.time.LocalDate;

// Strategy: come si calcola la nuova scadenza dell'abbonamento
public interface PoliticaRinnovo {

	LocalDate nuovaScadenza();
}
