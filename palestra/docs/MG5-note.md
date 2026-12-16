# Palestra · note sugli esercizi MG5

Risposte alle parti scritte degli esercizi. Le richieste da eseguire sono in [`richieste/`](../richieste/).

## Tema 1 — HTTP e REST

**Status e `Content-Type` delle letture**

| Richiesta | Status | `Content-Type` |
| --- | --- | --- |
| `GET /api/iscritti` | 200 | `application/json` |
| `GET /api/iscritti?livello=AVANZATO` | 200 | `application/json` |
| `GET /api/iscritti/P001` | 200 | `application/json` |
| `GET /api/iscritti/X999` | 404 | `application/problem+json` |

**Idempotenza**

| Richiesta ripetuta | Prima volta | Seconda volta | Idempotente |
| --- | --- | --- | --- |
| `PUT /api/iscritti/P001` | 200 | 200 | sì: stesso stato |
| `POST /api/iscritti` | 201 | 409 | no |
| `DELETE /api/iscritti/P004` | 204 | 404 | sì: lo stato resta «P004 non c'è», anche se lo status cambia |

**Errori che Spring riconosce da solo**

| Caso | Status | Eccezione (log con `logging.level.org.springframework.web=DEBUG`) |
| --- | --- | --- |
| JSON malformato | 400 | `HttpMessageNotReadableException` |
| `Content-Type` sbagliato | 415 | `HttpMediaTypeNotSupportedException` |
| Metodo non previsto | 405 | `HttpRequestMethodNotSupportedException` |
| `livello` inesistente | 400 | `MethodArgumentTypeMismatchException` |
| URL inesistente | 404 | `NoResourceFoundException` |

Il corpo oggi è un `ProblemDetail`, perché c'è `GestoreErrori` (Tema 4). Senza, Spring Boot risponde con il suo errore standard (`timestamp`, `status`, `error`, `path`).

Il `PUT` con un codice diverso tra URL e body dà 400 perché la richiesta si contraddice: il server non può sapere quale dei due iscritti si voleva modificare.

## Tema 2 — JSON

`demo/ProvaJson` stampa i JSON all'avvio. I tre casi del record `Iscritto` sono in `JsonTest`.

| JSON | Cosa fa Jackson | Se l'API leggesse direttamente `Iscritto` |
| --- | --- | --- |
| valido | crea il record | 2xx |
| con un campo in più | lo ignora | 2xx |
| con `codice` vuoto | il costruttore lancia l'eccezione, la lettura fallisce | 400 |

La regola del record non basta al front-end: il 400 non dice quale campo è sbagliato e si ferma al primo errore. Per questo l'API legge `IscrittoRequest`, con Bean Validation e `campi`.

## Tema 3 — DTO e Facade

`abbonamentoAttivo: true` inviato in un `POST` viene ignorato: in `IscrittoRequest` il campo non esiste, quindi il client non può attribuirsi un abbonamento (*mass assignment*).

**Schema delle dipendenze**

```
Senza Facade                              Con Facade

IscrizioneCorsoController                 IscrizioneCorsoController
 ├── CorsoRepository                       └── IscrizioneCorsoFacade
 ├── IscrittoRepository                          ├── CorsoRepository
 ├── PalestraProperties (regola)                 ├── IscrittoRepository
 └── PromemoriaService                           ├── PalestraProperties (regola)
                                                 └── PromemoriaService
```

La Facade non conviene quando l'operazione usa un solo repository: sarebbe una classe in più che inoltra la chiamata, e il service basta.

## Tema 4 — Errori

Eseguire `richieste/errori.http` con il profilo `dev`.

| # | Caso | Status atteso | Status ottenuto |
| --- | --- | --- | --- |
| 1 | Validazione | 400 + `campi` | 400 + `campi` |
| 2 | JSON malformato | 400 | 400 |
| 3 | `Content-Type` sbagliato | 415 | 415 |
| 4 | Metodo non previsto | 405 | 405 |
| 5 | URL inesistente | 404 | 404 |
| 6 | Livello inesistente | 400 | 400 |
| 7 | Codice diverso tra URL e body | 400 | 400 |
| 8 | Iscritto inesistente | 404 | 404 |
| 9 | Codice duplicato | 409 | 409 |
| 10 | Limite di corsi | 409 | 409 |
| 11 | Bug simulato | 500 | 500 |

Solo il caso 11 passa dal catch-all (è l'unico che scrive `Errore non gestito` nel log).

## Tema 5 — OpenAPI

| URL | Profilo `dev` | Profilo `prod` |
| --- | --- | --- |
| `/swagger-ui.html` | 302 verso la pagina interattiva | 404 |
| `/v3/api-docs` | 200, il contratto in JSON | 404 |

Negli *Schemas* compaiono i DTO e non `Iscritto` perché springdoc descrive ciò che il controller riceve e restituisce. Se si aggiunge un campo a `IscrittoResponse`, dopo il riavvio compare in `/v3/api-docs` sotto `components.schemas.IscrittoResponse`.

In produzione la documentazione si disattiva perché mostra a chiunque la struttura dell'applicazione e permette di provarla dal browser.

## Tema 6 — API e pagina a confronto

Aggiungere un iscritto con dati non validi:

| | API | Pagina |
| --- | --- | --- |
| Richiesta | `POST /api/iscritti` con JSON | `POST /iscritti` con i dati del form |
| Risposta | `ProblemDetail` con `campi` | la stessa pagina HTML con i messaggi accanto ai campi |
| Status | 400 | 200 |
| Formato dell'errore | `application/problem+json` | `text/html` |
| Chi disegna l'interfaccia | il front-end | il server |

Un'app mobile si aggiunge più facilmente sull'API, perché riceve dati e non HTML. Se cambia l'età minima non si toccano i controller: si cambiano le regole in `IscrittoRequest` e in `IscrittoForm`.
