package it.corso.palestra.dto;

import it.corso.palestra.model.Livello;

// Scheda del singolo iscritto (MG5 Tema 3 - Medio)
public record IscrittoDettaglio(String codice, String nome, Livello livello, String livelloEtichetta,
								int eta, boolean abbonamentoAttivo) {
}
