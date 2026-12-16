package it.corso.palestra.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

// Un solo gestore per tutta l'API: la classe base copre già JSON malformato, 415, 405, URL inesistente
@RestControllerAdvice
public class GestoreErrori extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GestoreErrori.class);

	@Override                                                       // @Valid fallito: un messaggio per campo
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> campi = new LinkedHashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(e -> campi.putIfAbsent(e.getField(), e.getDefaultMessage()));

		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, "I dati inviati non sono validi");
		problema.setTitle("Dati non validi");
		problema.setProperty("campi", campi);
		return handleExceptionInternal(ex, problema, headers, status, request);
	}

	@ExceptionHandler(IscrittoNonTrovatoException.class)
	public ProblemDetail iscrittoNonTrovato(IscrittoNonTrovatoException ex, HttpServletRequest req) {
		return problema(HttpStatus.NOT_FOUND, "Iscritto non trovato", ex, req);
	}

	@ExceptionHandler(CorsoNonTrovatoException.class)
	public ProblemDetail corsoNonTrovato(CorsoNonTrovatoException ex, HttpServletRequest req) {
		return problema(HttpStatus.NOT_FOUND, "Corso non trovato", ex, req);
	}

	@ExceptionHandler(IscrittoDuplicatoException.class)
	public ProblemDetail duplicato(IscrittoDuplicatoException ex, HttpServletRequest req) {
		return problema(HttpStatus.CONFLICT, "Iscritto già presente", ex, req);
	}

	@ExceptionHandler(IscrizioneRifiutataException.class)
	public ProblemDetail rifiutata(IscrizioneRifiutataException ex, HttpServletRequest req) {
		return problema(HttpStatus.CONFLICT, "Iscrizione rifiutata", ex, req);
	}

	@ExceptionHandler(RichiestaNonValidaException.class)
	public ProblemDetail nonValida(RichiestaNonValidaException ex, HttpServletRequest req) {
		return problema(HttpStatus.BAD_REQUEST, "Richiesta non valida", ex, req);
	}

	// ultima rete: il dettaglio va nel log, al client un messaggio sobrio
	@ExceptionHandler(Exception.class)
	public ProblemDetail generico(Exception ex, HttpServletRequest req) {
		log.error("Errore non gestito su {}", req.getRequestURI(), ex);
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Errore interno, riprovare più tardi");
		problema.setInstance(URI.create(req.getRequestURI()));
		return problema;
	}

	private ProblemDetail problema(HttpStatus status, String titolo, RuntimeException ex, HttpServletRequest req) {
		ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
		problema.setTitle(titolo);
		problema.setInstance(URI.create(req.getRequestURI()));   // non dipende dalla versione di Spring
		return problema;
	}
}
