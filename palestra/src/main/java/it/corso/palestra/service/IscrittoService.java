package it.corso.palestra.service;

import it.corso.palestra.dto.IscrittoDettaglio;
import it.corso.palestra.dto.IscrittoRequest;
import it.corso.palestra.dto.IscrittoResponse;
import it.corso.palestra.dto.IscrittoSintesi;
import it.corso.palestra.exception.IscrittoDuplicatoException;
import it.corso.palestra.exception.IscrittoNonTrovatoException;
import it.corso.palestra.exception.RichiestaNonValidaException;
import it.corso.palestra.mapper.IscrittoMapper;
import it.corso.palestra.model.Iscritto;
import it.corso.palestra.model.Livello;
import it.corso.palestra.repository.CorsoRepository;
import it.corso.palestra.repository.IscrittoRepository;
import it.corso.palestra.repository.SottoscrizioneRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Service                                      // logica di business degli iscritti: entra e esce solo DTO
public class IscrittoService {

	private final IscrittoRepository repository;
	private final SottoscrizioneRepository sottoscrizioni;
	private final CorsoRepository corsi;
	private final IscrittoMapper mapper;
	private final Clock clock;

	public IscrittoService(IscrittoRepository repository, SottoscrizioneRepository sottoscrizioni,
						   CorsoRepository corsi, IscrittoMapper mapper, Clock clock) {
		this.repository = repository;
		this.sottoscrizioni = sottoscrizioni;
		this.corsi = corsi;
		this.mapper = mapper;
		this.clock = clock;
	}

	public int contaIscritti() {
		return repository.trovaTutti().size();
	}

	public List<IscrittoSintesi> elenco(Livello livello) {
		return filtrati(livello).map(mapper::toSintesi).toList();
	}

	// usato dalla pagina Thymeleaf, che mostra anche il livello
	public List<IscrittoResponse> elencoCompleto() {
		return filtrati(null).map(mapper::toResponse).toList();
	}

	public IscrittoDettaglio dettaglio(String codice) {
		Iscritto iscritto = repository.trovaPerCodice(codice)
				.orElseThrow(() -> new IscrittoNonTrovatoException(codice));
		boolean attivo = sottoscrizioni.trovaPerIscritto(codice)
				.map(s -> !s.scadenza().isBefore(LocalDate.now(clock)))
				.orElse(false);
		return mapper.toDettaglio(iscritto, attivo);
	}

	public IscrittoResponse crea(IscrittoRequest request) {
		Iscritto iscritto = mapper.toModel(request);
		if (!repository.inserisci(iscritto)) {
			throw new IscrittoDuplicatoException(iscritto.codice());
		}
		return mapper.toResponse(iscritto);
	}

	public IscrittoResponse sostituisci(String codice, IscrittoRequest request) {
		if (!codice.equals(request.codice())) {
			throw new RichiestaNonValidaException("Il codice nell'URL e nel body deve coincidere");
		}
		Iscritto iscritto = mapper.toModel(request);
		if (!repository.sostituisci(iscritto)) {
			throw new IscrittoNonTrovatoException(codice);
		}
		return mapper.toResponse(iscritto);
	}

	public void elimina(String codice) {
		if (!repository.elimina(codice)) {
			throw new IscrittoNonTrovatoException(codice);
		}
		sottoscrizioni.elimina(codice);       // chi non c'è più non occupa posti né abbonamenti
		corsi.rimuovi(codice);
	}

	private Stream<Iscritto> filtrati(Livello livello) {
		return repository.trovaTutti().stream()
				.filter(i -> livello == null || i.livello() == livello)
				.sorted(Comparator.comparing(Iscritto::codice));
	}
}
