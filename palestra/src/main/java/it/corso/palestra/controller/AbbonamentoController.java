package it.corso.palestra.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import it.corso.palestra.dto.PrezzoAbbonamentoDto;
import it.corso.palestra.service.AbbonamentoService;

@RestController                               // MG4 Tema 2 - Medio: il controller non calcola più nulla
public class AbbonamentoController {

	private final AbbonamentoService service;

	public AbbonamentoController(AbbonamentoService service) {
		this.service = service;
	}

	@GetMapping("/api/abbonamenti")
	public List<PrezzoAbbonamentoDto> elenco() {
		return service.tutti().stream()
				.map(a -> new PrezzoAbbonamentoDto(a.nome(), service.prezzoFinale(a)))
				.toList();
	}
}
