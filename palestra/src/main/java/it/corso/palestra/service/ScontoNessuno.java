package it.corso.palestra.service;

import org.springframework.stereotype.Component;

@Component                                    // nome del bean: scontoNessuno
public class ScontoNessuno implements ScontoAbbonamento {

	@Override
	public double applica(double prezzo) {
		return prezzo;                        // prezzo invariato
	}
}
