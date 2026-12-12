package it.corso.palestra.model;

// prezzo di listino in euro, età del cliente (serve per lo sconto over 65)
public record Abbonamento(String nome, double prezzo, int etaCliente) {
}
