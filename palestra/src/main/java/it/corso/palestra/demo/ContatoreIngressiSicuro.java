package it.corso.palestra.demo;

import java.util.concurrent.atomic.AtomicInteger;

// VERSIONE CORRETTA: l'incremento diventa un'operazione atomica
public class ContatoreIngressiSicuro {

	private final AtomicInteger totale = new AtomicInteger();

	public void registraIngresso() {
		totale.incrementAndGet();
	}

	public int getTotale() {
		return totale.get();
	}
}
