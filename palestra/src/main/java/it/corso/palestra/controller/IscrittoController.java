package it.corso.palestra.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import it.corso.palestra.service.IscrittoService;

@RestController                               // MG4 Tema 2 - Facile: solo HTTP, la logica è nel service
public class IscrittoController {

	private final IscrittoService service;

	public IscrittoController(IscrittoService service) {
		this.service = service;
	}

	@GetMapping("/api/iscritti/conteggio")
	public int conteggio() {
		return service.contaIscritti();
	}
}
