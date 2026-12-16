package it.corso.palestra.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.corso.palestra.dto.IscrizioneRequest;
import it.corso.palestra.dto.IscrizioneResponse;
import it.corso.palestra.facade.IscrizioneCorsoFacade;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Iscrizioni", description = "Iscrizione ai corsi")
@RestController
@RequestMapping("/api/iscrizioni")
public class IscrizioneCorsoController {

	private final IscrizioneCorsoFacade facade;          // una sola dipendenza

	public IscrizioneCorsoController(IscrizioneCorsoFacade facade) {
		this.facade = facade;
	}

	@Operation(summary = "Iscrive un iscritto a un corso")
	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public IscrizioneResponse iscrivi(@Valid @RequestBody IscrizioneRequest request) {
		return facade.iscrivi(request);
	}
}
