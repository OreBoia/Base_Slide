package it.corso.palestra.demo;

// Programma senza Spring: due thread, 10.000 ingressi ciascuno
public class ContatoreIngressiDemo {

	public static void main(String[] args) throws InterruptedException {
		ContatoreIngressi semplice = new ContatoreIngressi();
		esegui("Int semplice", semplice::registraIngresso, semplice::getTotale);

		ContatoreIngressiSicuro sicuro = new ContatoreIngressiSicuro();
		esegui("AtomicInteger", sicuro::registraIngresso, sicuro::getTotale);
	}

	private static void esegui(String nome, Runnable ingresso, java.util.function.IntSupplier totale)
			throws InterruptedException {
		Thread t1 = new Thread(() -> ripeti(ingresso));
		Thread t2 = new Thread(() -> ripeti(ingresso));
		t1.start();
		t2.start();
		t1.join();
		t2.join();
		System.out.println(nome + ": " + totale.getAsInt() + " (atteso 20000)");
	}

	private static void ripeti(Runnable ingresso) {
		for (int i = 0; i < 10_000; i++) {
			ingresso.run();
		}
	}
}
