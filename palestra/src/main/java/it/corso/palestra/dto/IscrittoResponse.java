package it.corso.palestra.dto;

import it.corso.palestra.model.Livello;

// Risposta di POST e PUT e righe della pagina Thymeleaf
public record IscrittoResponse(String codice, String nome,
							   Livello livello,                 // codice, lo stesso che la Request accetta
							   String livelloEtichetta,         // testo per chi legge
							   int eta) {                       // calcolata
}
