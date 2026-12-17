package it.corso.palestra.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.corso.palestra.service.AbbonamentoService;

@RestController
@RequestMapping("/api/abbonamenti")
public class AbbonamentoController {

	private final AbbonamentoService service;

	public AbbonamentoController(AbbonamentoService service) {
		this.service = service;
	}

	// TODO Medio: esporre GET /api/abbonamenti che restituisce service.elenco()
}
