package it.corso.palestra.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import it.corso.palestra.model.Abbonamento;
import it.corso.palestra.repository.AbbonamentoRepository;

@Service
public class AbbonamentoService {

	private final PromemoriaService promemoria;
	private final AbbonamentoRepository repository;
	private final Map<String, ScontoAbbonamento> sconti;   // Spring inietta TUTTE le implementazioni, chiavi = nomi dei bean
	private final String tipoSconto;

	public AbbonamentoService(PromemoriaService promemoria,
							  AbbonamentoRepository repository,
							  Map<String, ScontoAbbonamento> sconti,
							  @Value("${palestra.sconto.tipo:scontoNessuno}") String tipoSconto) {
		this.promemoria = promemoria;
		this.repository = repository;
		this.sconti = sconti;
		this.tipoSconto = tipoSconto;

		// Fail-fast: un nome sbagliato in palestra.sconto.tipo blocca l'avvio ed elenca i nomi disponibili
		if (!sconti.containsKey(tipoSconto)) {
			throw new IllegalStateException("Sconto '" + tipoSconto + "' non trovato. Disponibili: " + sconti.keySet());
		}
	}

	public void promemoriaScadenza(String cliente) {
		promemoria.invia("L'abbonamento di " + cliente + " scade tra 7 giorni");
	}

	public List<Abbonamento> tutti() {
		return repository.trovaTutti();
	}

	// Regola dello sconto: sconto scelto dalla proprietà, poi -10% per chi ha più di 65 anni
	public double prezzoFinale(Abbonamento abbonamento) {
		double prezzo = sconti.get(tipoSconto).applica(abbonamento.prezzo());
		if (abbonamento.etaCliente() > 65) {
			prezzo = prezzo * 0.90;
		}
		return prezzo;
	}
}
