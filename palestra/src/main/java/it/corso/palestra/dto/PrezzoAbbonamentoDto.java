package it.corso.palestra.dto;

// Risposta esterna: solo nome e prezzo finale, non l'intera entità
public record PrezzoAbbonamentoDto(String nome, double prezzoFinale) {
}
