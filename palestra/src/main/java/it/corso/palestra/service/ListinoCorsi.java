package it.corso.palestra.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component                                    // singleton: una sola istanza per contesto
public class ListinoCorsi {

	private final List<String> corsi = new ArrayList<>();

	public ListinoCorsi() {
		System.out.println("creato");
	}

	@PostConstruct
	void carica() {
		corsi.addAll(List.of("yoga", "pilates", "spinning"));
		System.out.println("Corsi caricati: " + corsi.size());
	}

	@PreDestroy
	void chiudi() {
		System.out.println("chiuso");
	}

	public List<String> corsi() {
		return List.copyOf(corsi);
	}
}
