package it.corso.palestra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import it.corso.palestra.model.TipoAbbonamento;

public record AbbonamentoResponse(Long id, TipoAbbonamento tipo, BigDecimal prezzo, LocalDate scadenza,
		String iscritto) {
}
