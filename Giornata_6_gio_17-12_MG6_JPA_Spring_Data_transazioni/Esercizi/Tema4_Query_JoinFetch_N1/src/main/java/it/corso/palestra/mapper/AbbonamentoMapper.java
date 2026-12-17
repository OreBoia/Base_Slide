package it.corso.palestra.mapper;

import org.springframework.stereotype.Component;

import it.corso.palestra.dto.AbbonamentoResponse;
import it.corso.palestra.model.Abbonamento;

// Già pronto. Attenzione a getIscritto().getNome(): è l'accesso alla relazione LAZY
@Component
public class AbbonamentoMapper {

	public AbbonamentoResponse toResponse(Abbonamento a) {
		return new AbbonamentoResponse(a.getId(), a.getTipo(), a.getPrezzo(), a.getScadenza(),
				a.getIscritto().getNome());
	}
}
