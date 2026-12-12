package it.corso.palestra.service;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RinnovoService {

	private final PoliticaRinnovo politica;

	public RinnovoService(Map<String, PoliticaRinnovo> politiche,
						  @Value("${palestra.rinnovo.tipo:rinnovoMensile}") String tipo) {
		this.politica = politiche.get(tipo);
		if (this.politica == null) {
			throw new IllegalStateException("Rinnovo '" + tipo + "' non trovato. Disponibili: " + politiche.keySet());
		}
	}

	public LocalDate nuovaScadenza() {
		return politica.nuovaScadenza();
	}
}
