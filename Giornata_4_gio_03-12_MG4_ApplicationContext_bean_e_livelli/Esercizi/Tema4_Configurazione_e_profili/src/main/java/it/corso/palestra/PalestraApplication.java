package it.corso.palestra;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// TODO Facile: registrare i record di configurazione con @ConfigurationPropertiesScan
@SpringBootApplication
public class PalestraApplication {

	public static void main(String[] args) {
		SpringApplication.run(PalestraApplication.class, args);
	}
}
