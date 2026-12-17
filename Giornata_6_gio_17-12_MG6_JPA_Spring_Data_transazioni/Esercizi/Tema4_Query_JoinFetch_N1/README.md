# MG6 Tema 4: `@Query`, `JOIN FETCH` e problema N+1

Progetto da completare per i tre esercizi del Tema 4 (gestionale di una palestra).

Java 25 · Spring Boot 4.1.2 · H2 su file · Maven (wrapper incluso)

## Avvio

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Dall'IDE: importare la cartella come progetto Maven e avviare `PalestraApplication`.

H2 Console: <http://localhost:8080/h2-console>, JDBC URL `jdbc:h2:file:./data/palestra`, utente `sa`, password `corso`.

Il progetto si avvia così com'è. A ogni riavvio tabelle e dati di prova vengono ricreati.

## Cosa c'è già

- le entità `Iscritto` (1) e `Abbonamento` (N), con la relazione `LAZY`
- DTO e mapper dell'abbonamento, lo scheletro di service e controller
- tre iscritti di prova: due con abbonamenti e uno senza

Le parti da scrivere sono segnate con `TODO Facile`, `TODO Medio`, `TODO Difficile`. Le risposte scritte vanno in [`RISPOSTE.md`](RISPOSTE.md). Gli esercizi si fanno in ordine.

## Facile

Scrivere in `AbbonamentoRepository` una `@Query` JPQL con parametro per nome che restituisce gli abbonamenti di un iscritto non ancora scaduti (`scadenza >= :oggi`), ordinati per scadenza. Scriverne poi la versione in SQL e annotare almeno tre differenze di sintassi.

File: `AbbonamentoRepository`, `ProvaQuery`, `RISPOSTE.md`.

## Medio

Esporre `GET /api/abbonamenti` con il nome dell'iscritto nella risposta. Caricare 5 iscritti con abbonamenti e **contare le `SELECT`** nel log. Correggere con `JOIN FETCH` o `@EntityGraph`, ricontare e compilare la tabella «prima / dopo». Verificare che la risposta JSON non sia cambiata.

File: `AbbonamentoController`, `AbbonamentoService`, `AbbonamentoRepository`, `CaricaDati`, `RISPOSTE.md`.

```bash
curl http://localhost:8080/api/abbonamenti
```

Per contare: guardare solo le righe `Hibernate: select` comparse **dopo** la chiamata, non quelle dell'avvio.

## Difficile

1. Impostare `spring.jpa.open-in-view=false` e riprodurre la `LazyInitializationException` sull'elenco degli abbonamenti (rimettendo prima `findAll()` nel service).
2. Correggerla in due modi: la query con `JOIN FETCH` e `@Transactional(readOnly = true)` sul service. Spiegare in cinque righe quale dei due lascia il problema N+1 e quale lo risolve.
3. Verificare che gli iscritti **senza abbonamenti** restino nel risultato di un `LEFT JOIN FETCH` e spariscano con un `JOIN FETCH` semplice.

File: `application.properties`, `AbbonamentoService`, `IscrittoRepository`, `ProvaQuery`, `RISPOSTE.md`.
