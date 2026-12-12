package it.corso.palestra.service;

import org.springframework.stereotype.Component;

@Component
public class EmailPromemoriaService implements PromemoriaService {

	@Override
	public void invia(String messaggio) {
		System.out.println("📧 " + messaggio);
	}
}
