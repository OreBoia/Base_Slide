package it.corso.palestra.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController                               // MG3 Tema 2 - Facile
public class OrariController {

	@GetMapping("/api/orari")                 // GET http://localhost:8080/api/orari
	public String orari() {
		return "Lun-Ven 06:00-22:00, Sab-Dom 08:00-20:00";
	}
}
