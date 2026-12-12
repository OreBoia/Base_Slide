package it.corso.palestra.demo;

// VERSIONE SBAGLIATA di proposito (MG4 Tema 1 - Difficile): campo int condiviso, nessuna sincronizzazione
public class ContatoreIngressi {

	private int totale;

	public void registraIngresso() {
		totale++;                             // non atomico: due thread possono perdere un incremento
	}

	public int getTotale() {
		return totale;
	}
}
