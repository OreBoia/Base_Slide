package it.corso.palestra.service;

import org.springframework.stereotype.Component;

@Component                                    // nome del bean: scontoFamiglia (aggiunta senza toccare AbbonamentoService)
public class ScontoFamiglia implements ScontoAbbonamento {

	@Override
	public double applica(double prezzo) {
		return prezzo * 0.70;                 // -30%
	}
}
