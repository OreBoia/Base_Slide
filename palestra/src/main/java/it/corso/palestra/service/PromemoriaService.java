package it.corso.palestra.service;

// Astrazione: AbbonamentoService dipende da questa interfaccia, non dall'implementazione (MG3, Dependency Inversion)
public interface PromemoriaService {

	void invia(String messaggio);
}
