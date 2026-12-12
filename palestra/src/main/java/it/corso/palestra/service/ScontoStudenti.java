package it.corso.palestra.service;

import org.springframework.stereotype.Component;

@Component                                    // nome del bean: scontoStudenti
public class ScontoStudenti implements ScontoAbbonamento {

	@Override
	public double applica(double prezzo) {
		return prezzo * 0.80;                 // -20%
	}
}
