package it.corso.palestra.mapper;

import it.corso.palestra.dto.IscrittoDettaglio;
import it.corso.palestra.dto.IscrittoRequest;
import it.corso.palestra.dto.IscrittoResponse;
import it.corso.palestra.dto.IscrittoSintesi;
import it.corso.palestra.model.Iscritto;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

// Tutte le conversioni tra modello e DTO stanno qui
@Component
public class IscrittoMapper {

	private final Clock clock;

	public IscrittoMapper(Clock clock) {
		this.clock = clock;
	}

	public Iscritto toModel(IscrittoRequest request) {
		return new Iscritto(request.codice(), request.nome(), request.anno(), request.livello());
	}

	public IscrittoResponse toResponse(Iscritto i) {
		return new IscrittoResponse(i.codice(), i.nome(), i.livello(), i.livello().etichetta(), eta(i));
	}

	public IscrittoSintesi toSintesi(Iscritto i) {
		return new IscrittoSintesi(i.codice(), i.nome());
	}

	public IscrittoDettaglio toDettaglio(Iscritto i, boolean abbonamentoAttivo) {
		return new IscrittoDettaglio(i.codice(), i.nome(), i.livello(), i.livello().etichetta(), eta(i),
				abbonamentoAttivo);
	}

	// età compiuta nell'anno in corso: del modello conosciamo solo l'anno di nascita
	private int eta(Iscritto i) {
		return LocalDate.now(clock).getYear() - i.anno();
	}
}
