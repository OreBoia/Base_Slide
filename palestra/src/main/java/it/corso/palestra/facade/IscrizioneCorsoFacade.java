package it.corso.palestra.facade;

import it.corso.palestra.config.PalestraProperties;
import it.corso.palestra.dto.IscrizioneRequest;
import it.corso.palestra.dto.IscrizioneResponse;
import it.corso.palestra.exception.CorsoNonTrovatoException;
import it.corso.palestra.exception.IscrittoNonTrovatoException;
import it.corso.palestra.exception.IscrizioneRifiutataException;
import it.corso.palestra.model.Corso;
import it.corso.palestra.repository.CorsoRepository;
import it.corso.palestra.repository.IscrittoRepository;
import it.corso.palestra.service.PromemoriaService;
import org.springframework.stereotype.Service;

// Il caso d'uso «iscrivi a un corso»: coordina più classi dietro un solo metodo
@Service
public class IscrizioneCorsoFacade {

	private final CorsoRepository corsi;
	private final IscrittoRepository iscritti;
	private final PromemoriaService promemoria;
	private final int maxCorsi;

	public IscrizioneCorsoFacade(CorsoRepository corsi, IscrittoRepository iscritti,
								 PromemoriaService promemoria, PalestraProperties proprieta) {
		this.corsi = corsi;
		this.iscritti = iscritti;
		this.promemoria = promemoria;
		this.maxCorsi = proprieta.maxCorsiPerIscritto();
	}

	// synchronized: controlli e iscrizione insieme, o due richieste prenderebbero l'ultimo posto (MG1)
	public synchronized IscrizioneResponse iscrivi(IscrizioneRequest request) {
		String codice = request.codiceIscritto();
		Corso corso = corsi.trovaPerCodice(request.corso())
				.orElseThrow(() -> new CorsoNonTrovatoException(request.corso()));
		if (iscritti.trovaPerCodice(codice).isEmpty()) {
			throw new IscrittoNonTrovatoException(codice);
		}
		if (corsi.giaIscritto(corso.codice(), codice)) {
			throw new IscrizioneRifiutataException("Iscritto già presente nel corso " + corso.codice());
		}
		if (corsi.corsiDi(codice) >= maxCorsi) {
			throw new IscrizioneRifiutataException("Limite di " + maxCorsi + " corsi per iscritto raggiunto");
		}
		if (corsi.iscritti(corso.codice()) >= corso.posti()) {
			throw new IscrizioneRifiutataException("Nessun posto disponibile nel corso " + corso.codice());
		}
		corsi.iscrivi(corso.codice(), codice);
		promemoria.invia("Iscrizione di " + codice + " al corso " + corso.codice());
		return new IscrizioneResponse(codice, corso.codice(), corso.posti() - corsi.iscritti(corso.codice()));
	}
}
