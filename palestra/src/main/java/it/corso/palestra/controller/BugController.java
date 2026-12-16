package it.corso.palestra.controller;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

// Bug simulato per provare il catch-all: esiste solo con il profilo dev (MG5 Tema 4 - Difficile)
@Hidden
@Profile("dev")
@RestController
public class BugController {

	@GetMapping("/api/dev/bug")
	public String bug() {
		throw new IllegalStateException("Bug simulato");
	}
}
