package it.corso.palestra.service;

import org.springframework.stereotype.Service;

import it.corso.palestra.repository.IscrittoRepository;

@Service                                      // logica di business degli iscritti
public class IscrittoService {

	private final IscrittoRepository repository;

	public IscrittoService(IscrittoRepository repository) {
		this.repository = repository;
	}

	public int contaIscritti() {
		return repository.trovaTutti().size();
	}
}
