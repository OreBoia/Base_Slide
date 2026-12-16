package it.corso.palestra.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import it.corso.palestra.dto.IscrittoDettaglio;
import it.corso.palestra.dto.IscrittoRequest;
import it.corso.palestra.dto.IscrittoResponse;
import it.corso.palestra.dto.IscrittoSintesi;
import it.corso.palestra.model.Livello;
import it.corso.palestra.service.IscrittoService;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@Tag(name = "Iscritti", description = "Anagrafica degli iscritti")
@RestController                               // solo HTTP: niente regole e niente modello di dominio
@RequestMapping("/api/iscritti")
public class IscrittoController {

	private static final String PROBLEMA = "application/problem+json";

	private final IscrittoService service;

	public IscrittoController(IscrittoService service) {
		this.service = service;
	}

	@Operation(summary = "Numero di iscritti")
	@ApiResponse(responseCode = "200", description = "Conteggio")
	@GetMapping("/conteggio")                 // MG4: un percorso fisso vince su /{codice}
	public int conteggio() {
		return service.contaIscritti();
	}

	@Operation(summary = "Elenco degli iscritti", description = "Filtro facoltativo per livello")
	@ApiResponse(responseCode = "200", description = "Elenco, anche vuoto")
	@ApiResponse(responseCode = "400", description = "Livello inesistente",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping
	public List<IscrittoSintesi> elenco(@RequestParam(required = false) Livello livello) {
		return service.elenco(livello);
	}

	@Operation(summary = "Scheda di un iscritto")
	@ApiResponse(responseCode = "200", description = "Iscritto trovato")
	@ApiResponse(responseCode = "404", description = "Nessun iscritto con questo codice",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@GetMapping("/{codice}")
	public IscrittoDettaglio dettaglio(@PathVariable String codice) {
		return service.dettaglio(codice);
	}

	@Operation(summary = "Nuovo iscritto")
	@ApiResponse(responseCode = "201", description = "Creato; l'header Location indica dove")
	@ApiResponse(responseCode = "400", description = "Dati non validi",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "409", description = "Codice già presente",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@PostMapping
	public ResponseEntity<IscrittoResponse> crea(@Valid @RequestBody IscrittoRequest request) {
		IscrittoResponse creato = service.crea(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{codice}").buildAndExpand(creato.codice()).toUri();
		return ResponseEntity.created(location).body(creato);
	}

	@Operation(summary = "Sostituisce un iscritto")
	@ApiResponse(responseCode = "200", description = "Sostituito")
	@ApiResponse(responseCode = "400", description = "Dati non validi o codice diverso tra URL e body",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@ApiResponse(responseCode = "404", description = "Nessun iscritto con questo codice",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@PutMapping("/{codice}")
	public IscrittoResponse sostituisci(@PathVariable String codice, @Valid @RequestBody IscrittoRequest request) {
		return service.sostituisci(codice, request);
	}

	@Operation(summary = "Elimina un iscritto")
	@ApiResponse(responseCode = "204", description = "Eliminato")
	@ApiResponse(responseCode = "404", description = "Nessun iscritto con questo codice",
			content = @Content(mediaType = PROBLEMA, schema = @Schema(implementation = ProblemDetail.class)))
	@DeleteMapping("/{codice}")
	public ResponseEntity<Void> elimina(@PathVariable String codice) {
		service.elimina(codice);
		return ResponseEntity.noContent().build();
	}
}
