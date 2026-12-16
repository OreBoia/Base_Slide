package it.corso.palestra.dto;

import it.corso.palestra.model.Livello;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// DTO della pagina: classe con getter e setter, perché th:field lega i campi per nome.
// Le regole sono le stesse di IscrittoRequest: se ne cambia una, vanno cambiate in entrambi
public class IscrittoForm {

	@NotBlank(message = "Il codice è obbligatorio")
	private String codice;

	@NotBlank(message = "Il nome è obbligatorio")
	@Size(min = 3, max = 60, message = "Il nome deve avere tra 3 e 60 caratteri")
	private String nome;

	@NotNull(message = "L'anno è obbligatorio")
	@Min(value = 1920, message = "L'anno non può essere precedente al 1920")
	@Max(value = 2015, message = "L'anno non può essere successivo al 2015")
	private Integer anno;

	@NotNull(message = "Il livello è obbligatorio")
	private Livello livello;

	public IscrittoRequest toRequest() {
		return new IscrittoRequest(codice, nome, anno, livello);
	}

	public String getCodice() { return codice; }
	public void setCodice(String codice) { this.codice = codice; }
	public String getNome() { return nome; }
	public void setNome(String nome) { this.nome = nome; }
	public Integer getAnno() { return anno; }
	public void setAnno(Integer anno) { this.anno = anno; }
	public Livello getLivello() { return livello; }
	public void setLivello(Livello livello) { this.livello = livello; }
}
