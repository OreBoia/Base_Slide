package it.corso.palestra.controller;

import it.corso.palestra.dto.IscrittoForm;
import it.corso.palestra.exception.IscrittoDuplicatoException;
import it.corso.palestra.model.Livello;
import it.corso.palestra.service.IscrittoService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

// Pagine HTML sugli stessi dati dell'API: @Controller, non @RestController
@Controller
@RequestMapping("/iscritti")
public class IscrittoPaginaController {

	private final IscrittoService service;          // lo STESSO service dell'API

	public IscrittoPaginaController(IscrittoService service) {
		this.service = service;
	}

	@ModelAttribute("livelli")                      // disponibile in tutte le viste di questo controller
	public Livello[] livelli() {
		return Livello.values();
	}

	@GetMapping
	public String elenco(Model model) {
		model.addAttribute("iscritti", service.elencoCompleto());
		return "iscritti/elenco";
	}

	@GetMapping("/nuovo")
	public String nuovo(Model model) {
		model.addAttribute("iscritto", new IscrittoForm());
		return "iscritti/form";
	}

	@PostMapping
	public String crea(@Valid @ModelAttribute("iscritto") IscrittoForm form,
					   BindingResult errori) {      // subito dopo il parametro validato
		if (errori.hasErrors()) {
			return "iscritti/form";
		}
		try {
			service.crea(form.toRequest());
		} catch (IscrittoDuplicatoException e) {
			// gestito qui: nella pagina l'errore va accanto al campo, non in un ProblemDetail
			errori.rejectValue("codice", "duplicato", e.getMessage());
			return "iscritti/form";
		}
		return "redirect:/iscritti";                // Post/Redirect/Get: F5 non ripete il salvataggio
	}
}
