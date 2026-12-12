package com.springbase.init;

import java.time.LocalDate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import com.springbase.init.model.Prestito;

@SpringBootApplication
public class InitApplication {

	public static void main(String[] args) {
		ConfigurableApplicationContext ctx =
			 SpringApplication.run(InitApplication.class, args);

			 for (String nome : ctx.getBeanDefinitionNames()) {                  // tutti i nomi dei bean
            		Class<?> tipo = ctx.getType(nome);
            		if (tipo != null && tipo.getPackageName().startsWith("it.corso.biblioteca")) {   // solo i nostri
                		System.out.printf("%-24s → %s%n", nome, tipo.getName());
					}
			}
	}
}


