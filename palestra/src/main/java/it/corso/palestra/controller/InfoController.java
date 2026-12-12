package it.corso.palestra.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController                               // MG3 Tema 2 - Medio
public class InfoController {

	private final String nome;
	private final String apertura;

	public InfoController(@Value("${palestra.nome}") String nome,
						  @Value("${palestra.apertura:07:00}") String apertura) {   // valore di riserva se manca
		this.nome = nome;
		this.apertura = apertura;
	}

	@GetMapping("/api/info")
	public String info() {
		return "Palestra " + nome + ", apertura alle " + apertura;
	}
}
