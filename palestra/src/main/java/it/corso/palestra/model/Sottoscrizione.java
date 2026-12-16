package it.corso.palestra.model;

import java.time.LocalDate;

// Abbonamento sottoscritto da un iscritto: è attivo fino alla scadenza compresa
public record Sottoscrizione(String codiceIscritto, LocalDate scadenza) {
}
