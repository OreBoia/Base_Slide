package it.corso.palestra.model;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

// Già pronta (Temi 1 e 3): non serve modificarla
@Entity
@Table(name = "abbonamenti")
public class Abbonamento {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false)
	private TipoAbbonamento tipo;

	@Column(nullable = false)
	private BigDecimal prezzo;

	@Column(nullable = false)
	private LocalDate scadenza;

	// LAZY: l'iscritto viene letto dal database solo al primo accesso
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "iscritto_id")
	private Iscritto iscritto;

	protected Abbonamento() {                 // richiesto da JPA
	}

	public Abbonamento(TipoAbbonamento tipo, BigDecimal prezzo, LocalDate scadenza) {
		this.tipo = tipo;
		this.prezzo = prezzo;
		this.scadenza = scadenza;
	}

	void setIscritto(Iscritto iscritto) {     // si passa da Iscritto.aggiungi
		this.iscritto = iscritto;
	}

	public Long getId() {
		return id;
	}

	public TipoAbbonamento getTipo() {
		return tipo;
	}

	public BigDecimal getPrezzo() {
		return prezzo;
	}

	public LocalDate getScadenza() {
		return scadenza;
	}

	public Iscritto getIscritto() {
		return iscritto;
	}
}
