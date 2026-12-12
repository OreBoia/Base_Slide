package it.corso.palestra;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.ConfigurableApplicationContext;

import it.corso.palestra.service.BadgeIngresso;
import it.corso.palestra.service.ListinoCorsi;

@SpringBootApplication                    // classe principale nel package radice
@ConfigurationPropertiesScan              // registra i record @ConfigurationProperties (MG4 Tema 4)
public class PalestraApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext ctx = SpringApplication.run(PalestraApplication.class, args);

		// MG4 Tema 1 - Medio: singleton vs prototype
		ListinoCorsi l1 = ctx.getBean(ListinoCorsi.class);
		ListinoCorsi l2 = ctx.getBean(ListinoCorsi.class);
		System.out.println("ListinoCorsi (singleton) stessa istanza? " + (l1 == l2));       // true

		BadgeIngresso b1 = ctx.getBean(BadgeIngresso.class);
		BadgeIngresso b2 = ctx.getBean(BadgeIngresso.class);
		System.out.println("BadgeIngresso (prototype) stessa istanza? " + (b1 == b2));      // false

		// Nomi dei bean del nostro package
		for (String nome : ctx.getBeanDefinitionNames()) {
			Class<?> tipo = ctx.getType(nome);
			if (tipo != null && tipo.getPackageName().startsWith("it.corso.palestra")) {
				System.out.printf("%-28s → %s%n", nome, tipo.getName());
			}
		}
	}
}
