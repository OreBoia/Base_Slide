package it.corso.palestra.model;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

// Già pronta (Temi 1 e 3): non serve modificarla
@Entity
@Table(name = "iscritti")
public class Iscritto {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 60)
	private String nome;

	// lato NON proprietario: la chiave esterna sta nella tabella abbonamenti
	@OneToMany(mappedBy = "iscritto", cascade = CascadeType.ALL)
	private List<Abbonamento> abbonamenti = new ArrayList<>();

	protected Iscritto() {                    // richiesto da JPA
	}

	public Iscritto(String nome) {
		this.nome = nome;
	}

	// tiene allineati i due lati della relazione
	public void aggiungi(Abbonamento abbonamento) {
		abbonamenti.add(abbonamento);
		abbonamento.setIscritto(this);
	}

	public Long getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public List<Abbonamento> getAbbonamenti() {
		return abbonamenti;
	}
}
