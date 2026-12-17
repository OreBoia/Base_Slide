package it.corso.palestra.service;

import java.util.List;

import org.springframework.stereotype.Service;

import it.corso.palestra.dto.AbbonamentoResponse;
import it.corso.palestra.mapper.AbbonamentoMapper;
import it.corso.palestra.repository.AbbonamentoRepository;

// Il mapping avviene qui, nel service, non nel controller
@Service
public class AbbonamentoService {

	private final AbbonamentoRepository repository;
	private final AbbonamentoMapper mapper;

	public AbbonamentoService(AbbonamentoRepository repository, AbbonamentoMapper mapper) {
		this.repository = repository;
		this.mapper = mapper;
	}

	public List<AbbonamentoResponse> elenco() {
		// TODO Medio, passo 1: leggere tutti gli abbonamenti con findAll() e mapparli
		// TODO Medio, passo 2 (dopo aver contato le SELECT): usare il metodo che carica anche l'iscritto
		// TODO Difficile: provare la seconda correzione con @Transactional(readOnly = true)
		return List.of();
	}
}
