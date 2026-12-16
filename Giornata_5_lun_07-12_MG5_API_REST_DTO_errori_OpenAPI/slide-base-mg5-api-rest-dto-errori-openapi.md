# API REST per un front-end separato (Base · MG5)

Corso Java e Spring Boot Base (EXP_DATLAS_024) · Java 25 LTS · Spring Boot 4.1.2 (Spring Framework 7, Jackson 3) · Maven · Progetto fil rouge: *BiblioTech*

Sei temi, ciascuno con i 4 blocchi: API REST con `@RestController`; JSON con Jackson 3; DTO, Mapper e Facade; validazione ed errori uniformi con `ProblemDetail`; documentazione con OpenAPI e Swagger UI; Thymeleaf a confronto (gli ultimi 20 minuti, il primo argomento da tagliare). Pattern della mezza giornata: **DTO**, **Mapper** e **Facade**; idea guida: il **contratto dell'API è un confine** tra back-end e front-end, e ciò che attraversa il confine non è il modello interno.

Collegamento con MG4: il controller era solo la cima dei tre livelli (`LibroController` restituiva un `int`). Oggi diventa un'API completa, sopra gli stessi `Service` e `Repository`. In MG6 il repository passerà a un vero database: se il lavoro di oggi è fatto bene, **controller e DTO non cambieranno**.

**Se il tempo scarseggia, si taglia in quest'ordine:** (1) Tema 6 Thymeleaf (20 minuti); (2) Avanzato del Tema 5 (configurazione OpenAPI e tipi TypeScript, solo dimostrazione); (3) codice completo della Facade nel Tema 3 (restano il confronto ❌ / ✅ e il controller); (4) Avanzato del Tema 2. **Non si tagliano mai**: DTO e Mapper (Tema 3 Base e Intermedio), `@Valid` e `ProblemDetail` (Tema 4 Base e Intermedio), perché sono ciò che MG6 e MG8 danno per acquisito.

---

## Tema 1 — HTTP e API REST con `@RestController`

### Spiegazione teorica

- Un'**API REST** espone i dati dell'applicazione via HTTP in un formato standard (JSON), così qualsiasi client (sito, app mobile, altro servizio) li può usare. Il server **non genera la pagina**: restituisce dati
- Una conversazione HTTP: il client invia una **richiesta**, il server una **risposta**

| Richiesta | Risposta |
| --- | --- |
| **Metodo** (`GET`, `POST`…) | **Status code** (`200`, `404`…) |
| **URL** (`/api/libri/978-88-0000-001-1?genere=ROMANZO`) | **Header** (`Content-Type`, `Location`…) |
| **Header** (`Content-Type`, `Accept`…) | **Body** (JSON) |
| **Body** (facoltativo) | |

- **Metodi HTTP**:

| Metodo | Azione | Body | Sicuro | Idempotente |
| --- | --- | --- | --- | --- |
| `GET` | legge | no | ✅ | ✅ |
| `POST` | crea | sì | ❌ | ❌ |
| `PUT` | sostituisce **tutta** la risorsa | sì | ❌ | ✅ |
| `PATCH` | modifica **alcuni** campi | sì | ❌ | dipende |
| `DELETE` | elimina | no | ❌ | ✅ |

- **Sicuro** = non modifica nulla sul server. **Idempotente** = ripeterlo N volte lascia il server nello **stesso stato** che farlo una volta (due `PUT` uguali: stesso stato; due `POST`: due risorse, o un conflitto)
- **Status code**:

| Famiglia | Significato | Codici principali |
| --- | --- | --- |
| **2xx** | successo | `200 OK` · `201 Created` · `204 No Content` |
| **4xx** | errore del **client** | `400 Bad Request` · `404 Not Found` · `405 Method Not Allowed` · `409 Conflict` · `415 Unsupported Media Type` |
| **5xx** | errore del **server** | `500 Internal Server Error` |

- `401` e `403` (non autenticato / non autorizzato) arrivano con la sicurezza, in MG7
- **Principi REST**: URL che identificano **risorse** (sostantivi al plurale: `/api/libri`), **verbi** dati dal metodo HTTP (mai `/api/creaLibro`), **stateless** (ogni richiesta contiene tutto ciò che serve), formato standard (JSON)

```
GET    /api/libri                      → elenco
GET    /api/libri?genere=ROMANZO       → elenco filtrato (query string)
GET    /api/libri/978-88-0000-001-1    → un libro
POST   /api/libri                      → crea
PUT    /api/libri/978-88-0000-001-1    → sostituisce
DELETE /api/libri/978-88-0000-001-1    → elimina
```

- `@RestController` = `@Controller` + `@ResponseBody`: il valore restituito **non è il nome di una pagina**, ma i dati, che Spring converte in JSON
- Annotazioni del controller:

| Annotazione | Da dove legge | Esempio |
| --- | --- | --- |
| `@RequestMapping("/api/libri")` | prefisso comune della classe | |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` | collega metodo HTTP e URL | `@GetMapping("/{isbn}")` |
| `@PathVariable` | dal **percorso** | `/api/libri/{isbn}` |
| `@RequestParam` | dalla **query string** | `?genere=ROMANZO` |
| `@RequestBody` | dal **body** JSON → oggetto Java | `POST /api/libri` |

- Il **controller** traduce HTTP ↔ Java e delega al service (MG4): niente regole di business
- **`ResponseEntity<T>`** dà il controllo di **status**, **header** e **body**: `ok(body)` = 200, `created(uri).body(body)` = 201 con `Location`, `noContent().build()` = 204, `notFound().build()` = 404
- Un `Optional` vuoto non è un errore del programma: nell'API diventa un **404**
- **Mai** `200` con dentro `{"errore": "..."}`: il client deve capire l'esito dallo **status**
- Per provare l'API: `curl`, un file `.http` dell'IDE, Postman, o Swagger UI (Tema 5)

### Esempi teorici di utilizzo

- **Sito e app mobile con gli stessi dati**: un'unica API, due front-end diversi
- **Front-end separato** (React, Angular, Vue): chiede i dati in JSON e costruisce la pagina nel browser
- **Integrazione tra sistemi**: il gestionale di una scuola chiede all'API della biblioteca se un libro è disponibile
- **Filtri in query string** (`?genere=ROMANZO`): URL semplici da costruire e da salvare nei preferiti
- **Creare e ritrovare**: dopo un `POST` l'header `Location` dice al client dove si trova la risorsa appena creata
- **Cancellare due volte** lo stesso libro: lo stato finale è identico (il libro non c'è), per questo `DELETE` è idempotente

### Esempi di codice

#### Base
Cosa mostra: un controller di sola lettura su `LibroService`, con filtro e 404.

```java
// repository/LibroRepository.java — ora modificabile (database in MG6)
@Repository
public class LibroRepository {
    private final Map<String, Libro> libri = new ConcurrentHashMap<>();       // condiviso da tutte le richieste: struttura sicura per i thread

    public LibroRepository() {
        inserisci(new Libro("978-88-0000-001-1", "Il nome della rosa", 1980, Genere.ROMANZO));
        inserisci(new Libro("978-88-0000-002-8", "Sapiens", 2011, Genere.SAGGIO));
        inserisci(new Libro("978-88-0000-003-5", "Maus", 1986, Genere.FUMETTO));
    }

    public List<Libro> trovaTutti()                    { return List.copyOf(libri.values()); }
    public Optional<Libro> trovaPerIsbn(String isbn)   { return Optional.ofNullable(libri.get(isbn)); }
    public boolean inserisci(Libro libro)              { return libri.putIfAbsent(libro.isbn(), libro) == null; }   // true se non c'era
    public Libro salva(Libro libro)                    { libri.put(libro.isbn(), libro); return libro; }
    public boolean elimina(String isbn)                { return libri.remove(isbn) != null; }
}

// service/LibroService.java — per ora restituisce il modello di dominio (nel Tema 3 cambierà)
@Service
public class LibroService {
    private final LibroRepository repository;

    public LibroService(LibroRepository repository) { this.repository = repository; }

    public List<Libro> elenco(Genere genere) {
        return repository.trovaTutti().stream()
                .filter(l -> genere == null || l.genere() == genere)           // filtro facoltativo
                .sorted(Comparator.comparing(Libro::titolo))
                .toList();
    }

    public Optional<Libro> trova(String isbn) { return repository.trovaPerIsbn(isbn); }
}

// controller/LibroController.java
@RestController                                                                 // restituisce dati, convertiti in JSON
@RequestMapping("/api/libri")                                                   // prefisso comune
public class LibroController {
    private final LibroService service;

    public LibroController(LibroService service) { this.service = service; }

    @GetMapping                                                                 // GET /api/libri?genere=ROMANZO
    public List<Libro> elenco(@RequestParam(required = false) Genere genere) {  // "ROMANZO" → enum Genere, in automatico
        return service.elenco(genere);
    }

    @GetMapping("/{isbn}")                                                      // GET /api/libri/978-88-0000-001-1
    public ResponseEntity<Libro> dettaglio(@PathVariable String isbn) {
        return service.trova(isbn)
                .map(ResponseEntity::ok)                                        // presente → 200
                .orElse(ResponseEntity.notFound().build());                     // assente → 404
    }
}
```

```
GET /api/libri/978-88-0000-001-1   →   200 OK
{"isbn":"978-88-0000-001-1","titolo":"Il nome della rosa","anno":1980,"genere":"ROMANZO"}

GET /api/libri/000                 →   404 Not Found   (nessun body)
```

- Il metodo restituisce un **oggetto Java**: Spring lo trasforma in JSON (i dettagli sono nel Tema 2)
- Una `List<Libro>` diventa un **array** JSON
- Il parametro `genere` è un enum: `ROMANZO` in query string viene convertito da solo
- Il repository usa una `ConcurrentHashMap` perché il singleton è condiviso da più richieste (MG1 e MG4)
- Il controller non contiene regole: filtro e ordinamento stanno nel service

#### Intermedio
Cosa mostra: il CRUD completo, con gli status code giusti e l'header `Location`.

```java
// nel LibroService
public boolean crea(Libro libro)                { return repository.inserisci(libro); }      // false se l'ISBN esiste già
public Optional<Libro> sostituisci(Libro libro) { return repository.trovaPerIsbn(libro.isbn()).map(esistente -> repository.salva(libro)); }
public boolean elimina(String isbn)             { return repository.elimina(isbn); }

// nel LibroController
@PostMapping                                                                    // POST /api/libri
public ResponseEntity<Libro> crea(@RequestBody Libro libro) {                   // body JSON → record Libro
    if (!service.crea(libro)) {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();              // 409: esiste già un libro con quell'ISBN
    }
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()             // URL della richiesta corrente
            .path("/{isbn}").buildAndExpand(libro.isbn()).toUri();              // → /api/libri/978-88-0000-004-2
    return ResponseEntity.created(location).body(libro);                        // 201 + header Location
}

@PutMapping("/{isbn}")                                                          // PUT /api/libri/978-88-0000-001-1
public ResponseEntity<Libro> sostituisci(@PathVariable String isbn, @RequestBody Libro libro) {
    if (!isbn.equals(libro.isbn())) {
        return ResponseEntity.badRequest().build();                             // 400: ISBN nell'URL e nel body diversi
    }
    return service.sostituisci(libro)
            .map(ResponseEntity::ok)                                            // 200 con il libro sostituito
            .orElse(ResponseEntity.notFound().build());                         // 404 se non esisteva
}

@DeleteMapping("/{isbn}")                                                       // DELETE /api/libri/978-88-0000-001-1
public ResponseEntity<Void> elimina(@PathVariable String isbn) {
    return service.elimina(isbn)
            ? ResponseEntity.noContent().build()                                // 204: fatto, nessun body
            : ResponseEntity.notFound().build();                                // 404: non c'era
}
```

```
POST /api/libri   {"isbn":"978-88-0000-004-2","titolo":"Dune","anno":1965,"genere":"ROMANZO"}
→ 201 Created   Location: http://localhost:8080/api/libri/978-88-0000-004-2

POST /api/libri   (lo stesso body, di nuovo)
→ 409 Conflict
```

- `201` + `Location` dice al client **dove** si trova la risorsa creata, senza costruire l'URL a mano
- `204` significa «fatto, niente da restituire»: `ResponseEntity<Void>`
- `inserisci` usa `putIfAbsent`: controllo e inserimento in **una sola operazione**. Con `if (!esiste) salva` due richieste simultanee potrebbero passare entrambe (il check-then-act di MG1)
- `PUT` sostituisce **tutta** la risorsa; `PATCH` (modifica parziale) si usa meno e qui non lo implementiamo
- Per ora un JSON con un ISBN vuoto fa lanciare un'eccezione al record (MG1): il Tema 2 mostra cosa risponde l'API, il Tema 4 come farlo bene

#### Avanzato
Cosa mostra: l'idempotenza nei fatti, e gli errori che Spring risponde da solo.

```
# 1. Idempotenza: lo STATO finale è lo stesso, non necessariamente lo status code

PUT    /api/libri/978-88-0000-001-1  {…}   → 200      (prima volta)
PUT    /api/libri/978-88-0000-001-1  {…}   → 200      (seconda volta: stesso stato)
DELETE /api/libri/978-88-0000-001-1        → 204      (prima volta: il libro c'era)
DELETE /api/libri/978-88-0000-001-1        → 404      (seconda volta: stato identico, il libro non c'è)
POST   /api/libri             {…}          → 201, poi 409   (non idempotente: il secondo POST dà un esito diverso)
```

```
# 2. Errori che Spring risponde senza codice nostro

POST   /api/libri   body: {"isbn":                           → 400  JSON malformato
POST   /api/libri   Content-Type: text/plain, body: ciao      → 415  Content-Type non supportato
DELETE /api/libri                                             → 405  metodo non previsto su questo URL
GET    /api/libri?genere=POESIA                               → 400  "POESIA" non è un valore di Genere
GET    /api/libro/1                                           → 404  URL inesistente (manca la "i")
```

```
# Windows (PowerShell): il JSON con le virgolette è scomodo. Si salva in un file e si invia il file
curl.exe -X POST http://localhost:8080/api/libri -H "Content-Type: application/json" -d "@libro.json"
```

- `DELETE` ripetuto restituisce uno status diverso (204 poi 404) ma lascia **lo stesso stato** sul server: è questo che significa idempotente
- 400, 405, 415 e 404 arrivano da Spring: il Tema 4 renderà uniforme anche il loro corpo
- Quando una risposta non è quella attesa: prima lo **status**, poi gli **header**, infine il **body**
- Se il front-end gira su un altro indirizzo (per esempio `http://localhost:3000`) il **browser** blocca le chiamate verso `localhost:8080`: è la politica **CORS**, non un errore dell'API. Il server deve autorizzare l'origine, e lo si configura in **MG7** insieme a Spring Security. `curl` e Swagger UI (Tema 5, servita dallo stesso indirizzo dell'API) non sono soggetti al blocco
- Da PowerShell conviene un file `libro.json` con `-d "@libro.json"`; in alternativa un file `.http` dell'IDE o Swagger UI (Tema 5)
- Se manca il tempo: tenere solo il blocco sull'idempotenza

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi). Il modello è un record `Iscritto(String codice, String nome, int anno, Livello livello)` con `Livello` enum (`PRINCIPIANTE`, `INTERMEDIO`, `AVANZATO`).

#### Facile
Obiettivo: nel progetto `palestra` creare `IscrittoRepository` (in memoria, con tre iscritti), `IscrittoService` e `IscrittoController` con `GET /api/iscritti` (filtro facoltativo `livello`) e `GET /api/iscritti/{codice}` che risponde 404 se l'iscritto non esiste. Provare le richieste con `curl` o con un file `.http` e annotare per ognuna status e `Content-Type` della risposta.

#### Medio
Obiettivo: completare il CRUD con `POST` (201 con `Location`, 409 se il codice esiste), `PUT` (200 o 404) e `DELETE` (204 o 404). Eseguire due volte di fila la stessa `PUT`, la stessa `POST` e la stessa `DELETE` e riempire una tabella con gli status ottenuti, spiegando per ciascun metodo se è idempotente.

#### Difficile
Obiettivo: provocare e documentare cinque errori senza scrivere codice di gestione: JSON malformato, `Content-Type` sbagliato, metodo non previsto, valore di `livello` inesistente, URL inesistente. Per ognuno annotare lo status, il corpo della risposta e il tipo di eccezione che compare nel log. Spiegare infine perché il `PUT` con un `codice` diverso tra URL e body è stato rifiutato con 400 e non accettato.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| CRUD | `controller/IscrittoController.java` | status, `ResponseEntity`, `Location` |
| Logica e dati | `service/IscrittoService.java`, `repository/IscrittoRepository.java` | filtro, `ConcurrentHashMap` |
| Richieste pronte | `richieste/iscritti.http` | CRUD e idempotenza |
| Risposte scritte | `docs/MG5-note.md` | tabelle di status ed errori |

---

## Tema 2 — JSON con Jackson 3

### Spiegazione teorica

- **Jackson** è la libreria (inclusa nello starter web) che converte tra oggetti Java e JSON:
  - **serializzazione**: oggetto Java → JSON (la **risposta**)
  - **deserializzazione**: JSON → oggetto Java (`@RequestBody`)
- Spring Boot 4 usa **Jackson 3**: le classi sono nel package `tools.jackson.databind` (in Jackson 2 era `com.fasterxml.jackson.databind`); le **annotazioni** (`@JsonProperty`, `@JsonIgnore`…) restano in `com.fasterxml.jackson.annotation`
- Chi aggiorna un progetto da Spring Boot 3 deve correggere gli `import` di `ObjectMapper` e simili: è un errore di compilazione, non di comportamento
- Jackson 3 gestisce da solo i **`record`** (MG1), le date di `java.time` e gli enum: nessuna libreria in più da aggiungere
- Cosa fa Spring Boot di default:

| Tipo Java | JSON |
| --- | --- |
| `record` / classe con getter | oggetto `{ … }` |
| `List<T>` | array `[ … ]` |
| `String`, numeri, `boolean` | stringa, numero, `true`/`false` |
| `enum` | il **nome** della costante (`"ROMANZO"`) |
| `LocalDate` | stringa **ISO-8601** (`"2026-12-07"`), non un numero |
| valore `null` | `null` |

- In **ingresso** le proprietà del JSON che la classe non conosce vengono **ignorate**
- L'**ordine dei campi** nel JSON non fa parte del contratto: i client non devono dipendere da esso
- Annotazioni principali:

| Annotazione | Effetto |
| --- | --- |
| `@JsonProperty("nome")` | il campo ha un altro nome nel JSON |
| `@JsonIgnore` | il campo **non** compare nel JSON (né in uscita né in ingresso) |
| `@JsonFormat(pattern = "dd/MM/yyyy")` | formato di una data |
| `@JsonInclude(JsonInclude.Include.NON_NULL)` | i campi `null` non compaiono |

- Le annotazioni cambiano la **forma del JSON**, non la classe Java: sono la prima ragione per cui conviene un oggetto dedicato al JSON (i DTO, Tema 3)
- Errori **in ingresso**: JSON malformato o tipo sbagliato (`"anno": "abc"`) → **400**; `Content-Type` diverso da `application/json` → **415**
- Se il **costruttore del record** rifiuta i dati (`IllegalArgumentException` in MG1), la deserializzazione fallisce e l'API risponde **400**
- Un JSON può essere **provato senza HTTP**: basta il `JsonMapper` che Spring Boot mette a disposizione come bean

### Esempi teorici di utilizzo

- **Date leggibili da qualsiasi linguaggio**: `"2026-12-07"` è lo standard ISO, lo capisce anche JavaScript
- **Campo interno da non esporre** (note del bibliotecario): `@JsonIgnore`, e il client non lo vede mai
- **Nome diverso nel JSON** da quello in Java (`titolo` in Java, `title` in un front-end inglese): `@JsonProperty`
- **Risposta più leggera**: `@JsonInclude(NON_NULL)` evita di trasmettere centinaia di campi vuoti
- **Client che invia campi in più** (una versione futura dell'app): il server li ignora e continua a funzionare
- **Migrazione da Spring Boot 3**: un progetto con codice che usa `ObjectMapper` cambia gli `import` verso `tools.jackson.databind`

### Esempi di codice

#### Base
Cosa mostra: il JSON prodotto da un record, senza HTTP, con il bean di Jackson.

```java
@Component
public class ProvaJson implements CommandLineRunner {                           // eseguito una volta all'avvio (MG3)
    private final ObjectMapper mapper;                                          // tools.jackson.databind.ObjectMapper: bean di Spring Boot

    public ProvaJson(ObjectMapper mapper) { this.mapper = mapper; }

    @Override
    public void run(String... args) {
        Libro rosa = new Libro("978-88-0000-001-1", "Il nome della rosa", 1980, Genere.ROMANZO);
        Prestito p = Prestito.apri(rosa, "mario", LocalDate.of(2026, 12, 7));

        System.out.println(mapper.writeValueAsString(rosa));                    // oggetto → JSON (stringa)
        System.out.println(mapper.writeValueAsString(List.of(rosa, rosa)));     // lista → array
        System.out.println(p.scadenza() + " → " + mapper.writeValueAsString(p.scadenza()));
    }
}
```

```
{"isbn":"978-88-0000-001-1","titolo":"Il nome della rosa","anno":1980,"genere":"ROMANZO"}
[{"isbn":"978-88-0000-001-1",…},{"isbn":"978-88-0000-001-1",…}]
2027-01-06 → "2027-01-06"
```

- `writeValueAsString` produce il JSON come `String`: lo stesso lavoro che Spring fa per ogni risposta di un `@RestController`
- Il record diventa un oggetto con un campo per ogni componente; l'enum diventa il **nome** della costante
- La data è una stringa ISO (`"2027-01-06"`), non un numero né un oggetto con anno, mese e giorno
- In Jackson 3 gli errori sono eccezioni **non controllate**: non serve `try/catch` né `throws` (come le eccezioni di MG1 che scegliamo di non dichiarare)
- Come per `getBean` (MG4), il `CommandLineRunner` è un modo per **vedere** il JSON; nel codice vero lo produce Spring

#### Intermedio
Cosa mostra: le annotazioni di Jackson su un record, per cambiare la forma del JSON.

```java
@JsonInclude(JsonInclude.Include.NON_NULL)                                      // i campi null non compaiono
public record PrestitoJson(
        String isbn,
        @JsonProperty("utenteId") String utente,                                // nel JSON si chiama "utenteId"
        @JsonFormat(pattern = "dd/MM/yyyy") LocalDate scadenza,                 // "06/01/2027" invece di "2027-01-06"
        @JsonIgnore String notaBibliotecario,                                   // dato interno: non esce e non entra
        String restituitoIl) { }                                                // null finché il libro è fuori

PrestitoJson p = new PrestitoJson("978-88-0000-001-1", "mario",
        LocalDate.of(2027, 1, 6), "ha chiesto una proroga", null);
System.out.println(mapper.writeValueAsString(p));
```

```
{"isbn":"978-88-0000-001-1","utenteId":"mario","scadenza":"06/01/2027"}
```

- `utente` esce come `utenteId`: la classe Java e il JSON possono avere nomi diversi
- `notaBibliotecario` non compare: nemmeno se il client la invia nel body (è ignorata anche in ingresso)
- `restituitoIl` è `null` e non compare grazie a `@JsonInclude(NON_NULL)`
- `@JsonFormat` vale **in entrambe le direzioni**: il client deve inviare la data nello stesso formato
- Per le date la scelta migliore resta il formato ISO di default: cambiarlo serve solo se il client lo impone

#### Avanzato
Cosa mostra: cosa succede in **ingresso**, e il legame con le regole del record di MG1.

```java
// Deserializzazione: JSON → record
String json = """
        {"isbn":"978-88-0000-004-2","titolo":"Dune","anno":1965,"genere":"ROMANZO","editore":"Mondadori"}
        """;
Libro dune = mapper.readValue(json, Libro.class);                               // "editore" non esiste in Libro: ignorato
System.out.println(dune);                                                       // Libro[isbn=978-88-0000-004-2, titolo=Dune, …]
```

```
// Tre JSON che l'API rifiuta con 400 Bad Request

{"isbn":"978-88-0000-004-2","titolo":"Dune","anno":"millenovecento","genere":"ROMANZO"}
→ il campo "anno" non è un numero

{"isbn":"978-88-0000-004-2","titolo":"Dune","anno":1965,"genere":"POESIA"}
→ "POESIA" non è un valore di Genere

{"isbn":"","titolo":"Dune","anno":1965,"genere":"ROMANZO"}
→ il costruttore del record lancia IllegalArgumentException("ISBN obbligatorio"): la creazione fallisce
```

```
// Corpo della risposta, per ora, nei tre casi: l'errore standard di Spring Boot (il messaggio è nascosto)
{"timestamp":"2026-12-07T09:30:12.345+00:00","status":400,"error":"Bad Request","path":"/api/libri"}
```

- Il campo sconosciuto `editore` è ignorato: il client può evolvere senza rompere il server
- Nel terzo caso la **regola del record di MG1** protegge l'applicazione: un `Libro` non valido non esiste mai
- Il client però riceve solo «400», senza sapere **quale campo** è sbagliato: è il problema che risolvono Bean Validation e `ProblemDetail` (Tema 4)
- Il messaggio di errore completo, `HttpMessageNotReadableException`, compare nel log del server
- Se manca il tempo: tenere i tre JSON rifiutati e saltare la deserializzazione in codice

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: nel progetto `palestra` creare un `CommandLineRunner` che riceve il bean `ObjectMapper`, costruisce un `Iscritto` e un abbonamento con una `LocalDate` e ne stampa il JSON. Verificare che la data sia in formato ISO, che l'enum sia un testo e che un `List<Iscritto>` diventi un array.

#### Medio
Obiettivo: creare un record `AbbonamentoJson` con quattro campi: uno con nome diverso nel JSON, una data in formato `dd/MM/yyyy`, un campo interno (note della segreteria) escluso dal JSON e un campo facoltativo escluso quando è `null`. Stampare il JSON e poi provare a leggere un JSON che contiene il campo interno, verificando che venga ignorato.

#### Difficile
Obiettivo: scrivere un record `Iscritto` con un costruttore compatto che rifiuta `codice` vuoto e `anno` inferiore a 1900, poi provare a leggere tre JSON: uno valido, uno con un campo in più, uno con `codice` vuoto. Per ogni caso annotare cosa fa Jackson e che status risponderebbe l'API. Spiegare perché la regola del record non basta a un front-end che vuole mostrare «il codice è obbligatorio» accanto al campo.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| JSON senza HTTP | `demo/ProvaJson.java` | `ObjectMapper` di Jackson 3 |
| Annotazioni | `dto/AbbonamentoJson.java` | nome, data, campo escluso, `NON_NULL` |
| Regole del record | `model/Iscritto.java`, `model/Livello.java` | costruttore compatto |
| I tre JSON | `src/test/java/it/corso/palestra/dto/JsonTest.java` | valido, campo in più, codice vuoto |

---

## Tema 3 — DTO, Mapper e Facade

### Spiegazione teorica

- Nel Tema 1 il controller restituiva direttamente `Libro`: funziona, ma lega l'**API al modello interno**
- Problemi di un'API che espone il modello:
  - **accoppiamento**: cambiare il modello (in MG6 `Libro` diventa un'entità con un `id`) cambia anche il JSON, e rompe i client
  - **dati in più**: campi interni o sensibili (una nota, un hash) escono senza che nessuno l'abbia deciso
  - **dati in meno**: il front-end vuole l'etichetta «Romanzo» e i giorni di prestito, che nel record non ci sono
  - **ingresso non controllato**: il client può impostare campi che non dovrebbe toccare (*mass assignment*)
  - **annotazioni mescolate**: JSON, validazione e (in MG6) JPA sulla stessa classe
- Soluzione: un oggetto dedicato ai dati che attraversano il confine, il **DTO** (*Data Transfer Object*)
- Un DTO è un **record** semplice, senza regole di business:

| DTO | Direzione | Contiene |
| --- | --- | --- |
| **Request** (`LibroRequest`) | client → server | solo i campi che il client **può** inviare, con la validazione (Tema 4) |
| **Response** (`LibroResponse`) | server → client | solo i campi che il client **deve** vedere, anche calcolati |

```
Client ──LibroRequest──▶ Controller ──▶ Service: Request → Libro → Repository
Client ◀─LibroResponse── Controller ◀── Service: Libro → Response
```

- Il **Mapper** è la classe che converte tra modello e DTO: `toModel(request)` e `toResponse(modello)`. Scritto a mano è chiaro e senza magia; per progetti grandi esistono librerie che generano il codice (MapStruct, cenni)
- Il mapping avviene nel **service**: il controller vede solo DTO, il repository vede solo il modello
- Si possono avere **più Response** per lo stesso modello: una sintetica per l'elenco, una ricca per il dettaglio
- **Facade** (pattern): un oggetto con **un'unica interfaccia semplice** davanti a più classi che collaborano. Il controller chiama **un solo metodo** («registra il prestito») e non conosce le cinque classi che servono a farlo
- La Facade è il **caso d'uso**: il controller espone *cosa* si può fare, non *come*. Nei casi semplici il service è già la Facade; serve una classe a parte quando un'operazione coinvolge più service e repository
- Il **contratto dell'API** (URL, JSON di richiesta e di risposta, errori) è l'impegno verso i client: DTO e Facade lo tengono stabile mentre il modello interno cambia
- Un contratto pubblicato si **può estendere, non spezzare**: i client già in uso non si aggiornano nello stesso momento del server

| Modifica | Compatibile? | Perché |
| --- | --- | --- |
| Aggiungere un campo alla **Response** | ✅ | i client leggono solo i campi che conoscono |
| Aggiungere un campo **facoltativo** alla Request | ✅ | i vecchi client non lo inviano e funziona uguale |
| Aggiungere un campo **obbligatorio** alla Request | ❌ | i vecchi client ricevono 400 |
| Rinominare o togliere un campo della Response | ❌ | il client cerca un campo che non c'è più |
| Cambiare il tipo di un campo (`anno` da numero a testo) | ❌ | la lettura del JSON fallisce |
| Aggiungere un valore a un enum (`Genere.POESIA`) | ⚠️ | un client con un elenco chiuso di generi non lo riconosce |

- Quando la rottura è inevitabile: una **nuova versione** accanto alla vecchia (`/api/v1/libri` e `/api/v2/libri`), con la v1 che resta attiva per un periodo concordato

### Esempi teorici di utilizzo

- **Utenti con password**: il DTO di risposta non contiene l'hash, quindi non può uscire per errore
- **Elenco e dettaglio**: nell'elenco di libri bastano titolo e genere; nel dettaglio servono anche i giorni di prestito → due Response diverse
- **Il database cambia** (in MG6 `Libro` ha un `id`): il DTO resta uguale e i client non se ne accorgono
- **Un'operazione che coinvolge più parti** (prestito: verifica del libro, limite dei prestiti, notifica): una Facade, e il controller resta di tre righe
- **Front-end e back-end sviluppati da persone diverse**: il DTO è il contratto che si discute e si firma
- **Test**: il mapper e la Facade si provano da soli, senza HTTP (MG8)

### Esempi di codice

#### Base
Cosa mostra: DTO di richiesta e di risposta come record, un mapper scritto a mano, e la struttura dei package.

```java
// dto/LibroRequest.java — cosa il client PUÒ inviare
public record LibroRequest(String isbn, String titolo, int anno, Genere genere) { }

// dto/LibroResponse.java — cosa il client VEDE (anche dati calcolati)
public record LibroResponse(String isbn, String titolo, int anno,
                            Genere genere,                                      // codice: "ROMANZO", lo stesso valore che la Request accetta
                            String genereEtichetta,                             // testo per chi legge: "Romanzo"
                            int giorniPrestito) { }

// mapper/LibroMapper.java
@Component
public class LibroMapper {

    public Libro toModel(LibroRequest request) {                                // Request → modello (il costruttore del record controlla i dati)
        return new Libro(request.isbn(), request.titolo(), request.anno(), request.genere());
    }

    public LibroResponse toResponse(Libro libro) {                              // modello → Response
        return new LibroResponse(
                libro.isbn(),
                libro.titolo(),
                libro.anno(),
                libro.genere(),                                                 // il codice da rimandare al server
                libro.genere().etichetta(),                                     // da mostrare a video
                libro.genere().giorniPrestito());                               // dato calcolato, assente in Libro
    }
}
```

```
GET /api/libri/978-88-0000-001-1   →   200 OK
{"isbn":"978-88-0000-001-1","titolo":"Il nome della rosa","anno":1980,"genere":"ROMANZO","genereEtichetta":"Romanzo","giorniPrestito":30}
```

- `LibroResponse` contiene due campi che il modello non ha: `genereEtichetta` e `giorniPrestito`
- Il `genere` esce come **codice** (`ROMANZO`), lo stesso valore che `LibroRequest` accetta: il client lo può rimandare in un `PUT`. L'etichetta è un campo a parte, solo per la visualizzazione. Una sola stringa «Romanzo» non andrebbe bene per entrambi gli usi
- Il mapper è un normale bean con `@Component`: si inietta nel service dal costruttore
- Tutte le regole di conversione sono **in un posto solo**: se il JSON cambia si tocca solo qui
- La Response è fatta per il client, non per la comodità del database
- In MG6 il mapper dovrà convertire un'entità e non più il record: controller e DTO non cambieranno

```
bibliotech                               (package base del progetto)
├── controller/   LibroController, PrestitoController
├── facade/       PrestitoFacade
├── service/      LibroService
├── mapper/       LibroMapper, PrestitoMapper
├── dto/          LibroRequest, LibroResponse, PrestitoRequest, PrestitoResponse
├── exception/    LibroNonTrovatoException, LibroDuplicatoException, LimitePrestitiException, GestoreErrori
├── repository/   LibroRepository, PrestitoRepository
├── model/        Libro, Genere, Prestito
└── config/       OpenApiConfig
```

- Rispetto a MG4 sono nuovi `mapper/`, `facade/` e `exception/`; `dto/` ora contiene Request e Response
- Le dipendenze vanno sempre **verso il basso**: controller → facade/service → repository

#### Intermedio
Cosa mostra: il service che restituisce DTO e il controller che non vede più il modello, e come far evolvere il contratto.

```java
// service/LibroService.java — ora lavora con i DTO
@Service
public class LibroService {
    private final LibroRepository repository;
    private final LibroMapper mapper;

    public LibroService(LibroRepository repository, LibroMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<LibroResponse> elenco(Genere genere) {
        return repository.trovaTutti().stream()
                .filter(l -> genere == null || l.genere() == genere)
                .sorted(Comparator.comparing(Libro::titolo))
                .map(mapper::toResponse)                                        // modello → Response
                .toList();
    }

    public Optional<LibroResponse> trova(String isbn) {
        return repository.trovaPerIsbn(isbn).map(mapper::toResponse);
    }

    public Optional<LibroResponse> crea(LibroRequest request) {
        Libro libro = mapper.toModel(request);                                  // Request → modello
        return repository.inserisci(libro)
                ? Optional.of(mapper.toResponse(libro))
                : Optional.empty();                                             // vuoto = ISBN già presente
    }
}

// controller/LibroController.java — solo DTO, in ingresso e in uscita
@PostMapping
public ResponseEntity<LibroResponse> crea(@RequestBody LibroRequest request) {
    return service.crea(request)
            .map(creato -> {
                URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                        .path("/{isbn}").buildAndExpand(creato.isbn()).toUri();
                return ResponseEntity.created(location).body(creato);           // 201 + Location
            })
            .orElse(ResponseEntity.status(HttpStatus.CONFLICT).build());        // 409
}
```

```
POST /api/libri   {"isbn":"978-88-0000-004-2","titolo":"Dune","anno":1965,"genere":"ROMANZO","giorniPrestito":999}
→ 201 Created
{"isbn":"978-88-0000-004-2","titolo":"Dune","anno":1965,"genere":"ROMANZO","genereEtichetta":"Romanzo","giorniPrestito":30}
```

- Il client ha inviato `giorniPrestito: 999`: nella Request quel campo **non esiste**, quindi è ignorato e il valore calcolato è 30
- Il controller non importa `Libro`: vede solo `LibroRequest` e `LibroResponse`
- Il service è l'unico che conosce sia i DTO sia il modello: è il punto di conversione
- `Optional` vuoto significa «conflitto»: il Tema 4 sostituirà questo schema con eccezioni
- Il mapping nel service evita di ripetere la conversione in ogni metodo del controller

```java
// ✅ Compatibile: nuovo campo nella Response (ipotesi: il modello avrà un autore)
public record LibroResponse(String isbn, String titolo, int anno, Genere genere,
                            String genereEtichetta, int giorniPrestito,
                            String autore) { }                                  // i client esistenti lo ignorano e funzionano come prima

// ❌ Non compatibile: "anno" diventa "annoPubblicazione" → NON si modifica la v1
@RestController
@RequestMapping("/api/v1/libri")                                                // resta com'è, con LibroResponse
public class LibroControllerV1 { /* … */ }

@RestController
@RequestMapping("/api/v2/libri")                                                // la novità vive su un altro URL, con LibroResponseV2
public class LibroControllerV2 { /* … */ }
```

- Il service e il repository sono gli stessi: cambia solo il **confine**, cioè DTO e controller
- Più versioni da mantenere hanno un costo: si cerca prima di restare compatibili
- Cenno: Spring Framework 7 offre anche un supporto nativo al versionamento (attributo `version` nelle annotazioni di mapping, versione letta da header, parametro o percorso, intestazioni `Deprecation` e `Sunset`). I nomi esatti vanno controllati sulla documentazione prima di usarlo a lezione

#### Avanzato
Cosa mostra: una Facade per il caso d'uso «registra un prestito», che nasconde le classi coinvolte.

```java
// ❌ Senza Facade: il controller conosce e coordina cinque classi
@PostMapping
public ResponseEntity<PrestitoResponse> registra(@RequestBody PrestitoRequest r) {
    Libro libro = libroRepository.trovaPerIsbn(r.isbn()).orElse(null);
    if (libro == null) { return ResponseEntity.notFound().build(); }
    if (!regole.puoPrendereAltriLibri(prestitoRepository.contaInCorso(r.utente()))) { return ResponseEntity.status(409).build(); }
    Prestito p = Prestito.apri(libro, r.utente(), LocalDate.now(clock));
    prestitoRepository.salva(p);
    notifiche.invia("Prestito registrato: " + libro.titolo());
    return ResponseEntity.ok(mapper.toResponse(p));
}
```

```java
// ✅ Con Facade: il controller chiama UN metodo

// facade/PrestitoFacade.java — il caso d'uso «registra un prestito»
@Service
public class PrestitoFacade {
    private final LibroRepository libri;
    private final PrestitoRepository prestiti;
    private final RegolePrestitoService regole;                                 // MG4, Tema 4
    private final NotificaService notifiche;                                    // MG3
    private final PrestitoMapper mapper;
    private final Clock clock;                                                  // MG4, Tema 3

    // costruttore con le sei dipendenze…

    public Optional<PrestitoResponse> registra(PrestitoRequest request) {
        Optional<Libro> libro = libri.trovaPerIsbn(request.isbn());
        if (libro.isEmpty()) {
            return Optional.empty();                                            // libro inesistente
        }
        if (!regole.puoPrendereAltriLibri(prestiti.contaInCorso(request.utente()))) {
            throw new IllegalStateException("Limite di prestiti raggiunto");    // il Tema 4 lo trasformerà in 409
        }
        Prestito prestito = Prestito.apri(libro.get(), request.utente(), LocalDate.now(clock));   // factory method di MG1
        prestiti.salva(prestito);
        notifiche.invia("Prestito registrato: " + libro.get().titolo());
        return Optional.of(mapper.toResponse(prestito));
    }
}

// controller/PrestitoController.java
@RestController
@RequestMapping("/api/prestiti")
public class PrestitoController {
    private final PrestitoFacade facade;                                        // una sola dipendenza

    public PrestitoController(PrestitoFacade facade) { this.facade = facade; }

    @PostMapping
    public ResponseEntity<PrestitoResponse> registra(@RequestBody PrestitoRequest request) {
        return facade.registra(request)
                .map(r -> ResponseEntity.status(HttpStatus.CREATED).body(r))
                .orElse(ResponseEntity.notFound().build());
    }
}
```

- Prima il controller dipendeva da **sei** classi e conteneva regole; ora ne conosce **una** e dice solo «registra»
- `PrestitoRequest(isbn, utente)` e `PrestitoResponse(isbn, titolo, utente, scadenza)` sono DTO come quelli del Base; `PrestitoRepository` (MG4) ha ora anche `salva`
- La Facade usa le classi dei moduli precedenti: `Prestito.apri` (MG1), `NotificaService` (MG3), `RegolePrestitoService` e `Clock` (MG4)
- Il controller resta tre righe e non cambia se domani il prestito richiede un controllo in più
- La Facade non è un'altra tecnologia, è una **scelta di organizzazione**: ognuno dei collaboratori resta piccolo e provabile
- Nei casi semplici (un libro, una tabella) il service è già la Facade: non si crea una classe in più per principio
- Se manca il tempo: mostrare solo il confronto ❌ / ✅ e lasciare il codice completo della Facade come lettura

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: nel progetto `palestra` creare `IscrittoRequest` (codice, nome, anno, livello) e `IscrittoResponse` (codice, nome, livello leggibile, età calcolata) come record, e un `IscrittoMapper`. Cambiare `IscrittoService` e `IscrittoController` in modo che il controller non importi più la classe `Iscritto`. Verificare in `GET` che compaiano i dati calcolati.

#### Medio
Obiettivo: creare due Response per lo stesso iscritto: `IscrittoSintesi` (codice e nome, per l'elenco) e `IscrittoDettaglio` (con livello, età e abbonamento attivo, per il dettaglio). Provare ad aggiungere in un `POST` un campo che la Request non prevede (per esempio `abbonamentoAttivo: true`) e annotare cosa succede e perché è una protezione.

#### Difficile
Obiettivo: realizzare una `IscrizioneCorsoFacade` con il metodo `iscrivi(IscrizioneRequest)` che coordina `CorsoRepository` (posti disponibili), `IscrittoRepository`, una regola configurabile (numero massimo di corsi per iscritto) e un `PromemoriaService`. Il controller deve avere **una sola dipendenza**. Disegnare lo schema delle dipendenze prima e dopo la Facade e spiegare in due righe quando **non** conviene crearla.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Request e Response | `dto/IscrittoRequest.java`, `IscrittoResponse`, `IscrittoSintesi`, `IscrittoDettaglio` | cosa entra e cosa esce |
| Mapper | `mapper/IscrittoMapper.java` | dati calcolati: età ed etichetta |
| Facade | `facade/IscrizioneCorsoFacade.java` | il caso d'uso «iscrivi a un corso» |
| Controller con una dipendenza | `controller/IscrizioneCorsoController.java` | `POST /api/iscrizioni` |

---

## Tema 4 — Validazione ed errori uniformi con `ProblemDetail`

### Spiegazione teorica

- Un'API deve rifiutare i dati sbagliati **e dire perché**, in un formato che il client sa leggere
- **Bean Validation** (Jakarta Validation): regole dichiarate con annotazioni sui componenti del DTO di richiesta. Serve `spring-boot-starter-validation`

| Annotazione | Regola |
| --- | --- |
| `@NotNull` | non `null` |
| `@NotBlank` | testo non vuoto né fatto di soli spazi |
| `@Size(min, max)` | lunghezza di testi e collezioni |
| `@Min`, `@Max`, `@Positive` | limiti numerici |
| `@Email` | formato email |
| `@Pattern(regexp = …)` | espressione regolare |

- Ogni annotazione accetta `message = "…"`: il testo che il client riceve
- ⚠️ `@Size`, `@Email` e `@Pattern` accettano `null`: per un campo obbligatorio vanno combinate con `@NotBlank` (testo) o `@NotNull`
- `@Valid` davanti a `@RequestBody` attiva i controlli **prima** di eseguire il metodo. Se falliscono, Spring lancia `MethodArgumentNotValidException` e risponde **400**
- La validazione sul server è l'**unico** controllo affidabile: quello del front-end si aggira (`curl`, strumenti del browser)
- Due livelli di difesa: il **DTO** rifiuta i dati con un messaggio per campo; il **record di dominio** (MG1) protegge gli invarianti. Il primo è per il client, il secondo per l'applicazione
- **Errori di dominio**: il service lancia **eccezioni** (estendono `RuntimeException`) che dicono *cosa* è successo: `LibroNonTrovatoException`, `LibroDuplicatoException`
- Un **`@RestControllerAdvice`** raccoglie le eccezioni di **tutti** i controller e le trasforma in risposte HTTP: il controller non contiene `try/catch`
- `@ExceptionHandler(Tipo.class)` sul metodo che gestisce quel tipo; Spring sceglie l'handler **più specifico**
- **Formato uniforme**: tutti gli errori hanno la stessa forma, così il client li gestisce con un solo codice. Lo standard è **Problem Details** (RFC 9457), e Spring lo offre con la classe `ProblemDetail`:

| Campo | Significato |
| --- | --- |
| `type` | URI che identifica il tipo di problema (default `about:blank`) |
| `title` | titolo breve |
| `status` | lo status HTTP |
| `detail` | spiegazione per questo caso |
| `instance` | URL della richiesta (con Spring Framework 7.0 lo compila Spring; dalla 7.1 va impostato a mano) |
| *proprietà aggiunte* | per esempio `campi`, con l'errore di ogni campo |

- Il tipo di contenuto è `application/problem+json`
- Estendendo `ResponseEntityExceptionHandler`, anche gli errori standard di Spring (JSON malformato, `Content-Type` sbagliato, metodo non previsto, URL inesistente) escono come `ProblemDetail`, senza gestirli uno per uno
- ⚠️ Un handler su `Exception.class` («catch-all») trasformerebbe in **500** ogni errore senza un handler più specifico: va usato solo come ultima rete e **senza mostrare lo stack trace** al client (che va nel log)
- Status appropriati: `400` dati non validi · `404` risorsa inesistente · `409` conflitto con lo stato (duplicato, limite raggiunto) · `415`/`405` richiesta non supportata · `500` errore nostro

### Esempi teorici di utilizzo

- **Form di registrazione** nel front-end: ogni errore compare accanto al proprio campo, perché la risposta li elenca per nome di campo
- **Un solo gestore degli errori nel front-end**: legge `status`, `title`, `detail` e mostra il messaggio, per qualsiasi endpoint
- **Dati sporchi bloccati subito**: un anno 3000 o un titolo vuoto non arrivano mai al service
- **Operazione in conflitto** (prestito oltre il limite): 409 con un messaggio chiaro, invece di un generico «errore»
- **Errore nostro**: il client riceve un 500 sobrio; i dettagli tecnici restano nel log
- **Documentazione e test**: gli errori sono parte del contratto e si verificano come i successi

### Esempi di codice

#### Base
Cosa mostra: regole di validazione sul DTO di richiesta e `@Valid` nel controller.

```java
// dto/LibroRequest.java — le regole stanno nel DTO, non nel modello
public record LibroRequest(
        @NotBlank(message = "L'ISBN è obbligatorio")
        @Pattern(regexp = "\\d{3}-\\d{2}-\\d{4}-\\d{3}-\\d", message = "ISBN nel formato 978-88-0000-001-1")
        String isbn,

        @NotBlank(message = "Il titolo è obbligatorio")
        @Size(max = 150, message = "Il titolo può avere al massimo 150 caratteri")
        String titolo,

        @Min(value = 1450, message = "L'anno non può essere precedente al 1450")
        @Max(value = 2100, message = "Anno non valido")
        int anno,

        @NotNull(message = "Il genere è obbligatorio")
        Genere genere) { }

// controller/LibroController.java
@PostMapping
public ResponseEntity<LibroResponse> crea(@Valid @RequestBody LibroRequest request) {   // @Valid: controlla PRIMA di entrare
    // … come nel Tema 3
}
```

```
POST /api/libri   {"isbn":"","titolo":"","anno":3000,"genere":"ROMANZO"}
→ 400 Bad Request
   (il metodo del controller non viene eseguito; il corpo, per ora, è l'errore standard senza i campi)
```

- Le regole sono sul **DTO**: il modello (`Libro`) resta pulito
- `@Valid` fa scattare tutti i controlli prima di eseguire il metodo: il service non vede mai dati non validi
- Bisogna aggiungere `spring-boot-starter-validation` al `pom.xml`: senza, le annotazioni vengono ignorate
- Sono le stesse annotazioni di Bean Validation già viste in MG4 (`@NotBlank`, `@Positive`), qui usate su un DTO
- Il 400 senza dettagli non basta a un front-end: serve il gestore centrale

#### Intermedio
Cosa mostra: eccezioni di dominio e un `@RestControllerAdvice` che risponde con `ProblemDetail`, e il controller finale con tutti i metodi.

```java
// exception/LibroNonTrovatoException.java
public class LibroNonTrovatoException extends RuntimeException {
    public LibroNonTrovatoException(String isbn) { super("Libro con ISBN " + isbn + " non trovato"); }
}

// exception/LibroDuplicatoException.java
public class LibroDuplicatoException extends RuntimeException {
    public LibroDuplicatoException(String isbn) { super("Esiste già un libro con ISBN " + isbn); }
}

// nel LibroService: ora lancia le eccezioni invece di restituire Optional vuoti per gli errori
public LibroResponse dettaglio(String isbn) {
    return repository.trovaPerIsbn(isbn)
            .map(mapper::toResponse)
            .orElseThrow(() -> new LibroNonTrovatoException(isbn));             // il service dice COSA è successo
}

public LibroResponse crea(LibroRequest request) {
    Libro libro = mapper.toModel(request);
    if (!repository.inserisci(libro)) {
        throw new LibroDuplicatoException(libro.isbn());                        // al posto del vecchio Optional vuoto
    }
    return mapper.toResponse(libro);
}

// exception/GestoreErrori.java
@RestControllerAdvice                                                           // vale per TUTTI i controller
public class GestoreErrori {

    @ExceptionHandler(LibroNonTrovatoException.class)
    public ProblemDetail nonTrovato(LibroNonTrovatoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problema.setTitle("Libro non trovato");
        return problema;                                                        // Spring lo invia con status 404
    }

    @ExceptionHandler(LibroDuplicatoException.class)
    public ProblemDetail duplicato(LibroDuplicatoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setTitle("Libro già presente");
        return problema;
    }
}
```

```
GET /api/libri/000   →   404 Not Found   Content-Type: application/problem+json
{
  "type": "about:blank",
  "title": "Libro non trovato",
  "status": 404,
  "detail": "Libro con ISBN 000 non trovato",
  "instance": "/api/libri/000"
}
```

- Il controller non ha più `ResponseEntity.notFound()` né `if`: restituisce il DTO e basta
- Il **service** dice cosa è successo (eccezione); l'**advice** decide come si traduce in HTTP
- `ProblemDetail` porta lo status con sé: il metodo non deve restituire un `ResponseEntity`
- `instance` dice a quale richiesta si riferisce l'errore (utile nei log del client). Con Spring Framework 7.0 lo compila Spring con l'URL; dalla 7.1 non lo fa più e va impostato nell'handler: `problema.setInstance(URI.create(request.getRequestURI()))`
- Per il 404 si può usare `Optional` nel controller **oppure** l'eccezione gestita centralmente: in un progetto conviene sceglierne **una**

**Controller finale**: tutti i metodi con DTO, `@Valid` ed eccezioni.

```java
// exception/RichiestaNonValidaException.java — dati coerenti ciascuno per sé, ma incoerenti tra loro
public class RichiestaNonValidaException extends RuntimeException {
    public RichiestaNonValidaException(String messaggio) { super(messaggio); }
}

// nel LibroService (versione finale: nessun Optional per gli errori)
public LibroResponse sostituisci(String isbn, LibroRequest request) {
    if (!isbn.equals(request.isbn())) {
        throw new RichiestaNonValidaException("L'ISBN nell'URL e nel body deve coincidere");
    }
    if (repository.trovaPerIsbn(isbn).isEmpty()) {
        throw new LibroNonTrovatoException(isbn);                               // PUT su un libro che non c'è → 404
    }
    return mapper.toResponse(repository.salva(mapper.toModel(request)));
}

public void elimina(String isbn) {
    if (!repository.elimina(isbn)) {
        throw new LibroNonTrovatoException(isbn);
    }
}

// controller/LibroController.java — il controller finale
@RestController
@RequestMapping("/api/libri")
public class LibroController {
    private final LibroService service;

    public LibroController(LibroService service) { this.service = service; }

    @GetMapping
    public List<LibroResponse> elenco(@RequestParam(required = false) Genere genere) {
        return service.elenco(genere);
    }

    @GetMapping("/{isbn}")
    public LibroResponse dettaglio(@PathVariable String isbn) {
        return service.dettaglio(isbn);                                         // 404 → eccezione → advice
    }

    @PostMapping
    public ResponseEntity<LibroResponse> crea(@Valid @RequestBody LibroRequest request) {
        LibroResponse creato = service.crea(request);                           // 409 → eccezione → advice
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{isbn}").buildAndExpand(creato.isbn()).toUri();
        return ResponseEntity.created(location).body(creato);                   // 201 + Location
    }

    @PutMapping("/{isbn}")
    public LibroResponse sostituisci(@PathVariable String isbn, @Valid @RequestBody LibroRequest request) {
        return service.sostituisci(isbn, request);                              // 200
    }

    @DeleteMapping("/{isbn}")
    public ResponseEntity<Void> elimina(@PathVariable String isbn) {
        service.elimina(isbn);
        return ResponseEntity.noContent().build();                              // 204
    }
}

// nel GestoreErrori (Intermedio; nell'Avanzato lo stesso metodo si aggiunge alla classe estesa)
@ExceptionHandler(RichiestaNonValidaException.class)
public ProblemDetail nonValida(RichiestaNonValidaException ex) {
    ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    problema.setTitle("Richiesta non valida");
    return problema;
}
```

- Questo è il controller **completo**: DTO (Tema 3), `@Valid` (Tema 4 Base), eccezioni centralizzate (Tema 4 Intermedio). Nessun `if` di errore e nessun `ResponseEntity.notFound()`
- Solo `POST` e `DELETE` restituiscono un `ResponseEntity`, perché devono decidere 201 + `Location` e 204; gli altri restituiscono il DTO e Spring risponde 200
- Il controllo «ISBN nell'URL = ISBN nel body» non è una regola di Bean Validation (riguarda due campi di origini diverse): sta nel service e dà 400
- In **MG6** il repository passa al database: questo controller e i DTO non cambiano

#### Avanzato
Cosa mostra: un unico gestore per validazione, errori standard di Spring e 500.

```java
// exception/GestoreErrori.java
@RestControllerAdvice
public class GestoreErrori extends ResponseEntityExceptionHandler {             // gestisce già JSON malformato, 415, 405, URL inesistente…
    private static final Logger log = LoggerFactory.getLogger(GestoreErrori.class);

    @Override                                                                   // @Valid fallito: aggiungiamo l'elenco dei campi
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> campi = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> campi.putIfAbsent(e.getField(), e.getDefaultMessage()));   // un messaggio per campo

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "I dati inviati non sono validi");
        problema.setTitle("Dati non validi");
        problema.setProperty("campi", campi);                                   // proprietà aggiunta al problema
        return handleExceptionInternal(ex, problema, headers, status, request);
    }

    @ExceptionHandler(LibroNonTrovatoException.class)
    public ProblemDetail nonTrovato(LibroNonTrovatoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({LibroDuplicatoException.class, LimitePrestitiException.class})
    public ProblemDetail conflitto(RuntimeException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(RichiestaNonValidaException.class)
    public ProblemDetail nonValida(RichiestaNonValidaException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setTitle("Richiesta non valida");
        return problema;
    }

    @ExceptionHandler(Exception.class)                                          // ultima rete di sicurezza
    public ProblemDetail generico(Exception ex, HttpServletRequest req) {
        log.error("Errore non gestito su {}", req.getRequestURI(), ex);         // il dettaglio va nel log…
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Errore interno, riprovare più tardi");                         // …al client un messaggio sobrio
    }
}
```

```
POST /api/libri   {"isbn":"","titolo":"","anno":3000,"genere":"ROMANZO"}   →   400 Bad Request
{
  "type": "about:blank",
  "title": "Dati non validi",
  "status": 400,
  "detail": "I dati inviati non sono validi",
  "instance": "/api/libri",
  "campi": {
    "isbn": "L'ISBN è obbligatorio",
    "titolo": "Il titolo è obbligatorio",
    "anno": "Anno non valido"
  }
}
```

| Richiesta | Status | Chi lo produce |
| --- | --- | --- |
| `@Valid` fallito | 400 + `campi` | il nostro override |
| JSON malformato | 400 | `ResponseEntityExceptionHandler` |
| `Content-Type` sbagliato | 415 | `ResponseEntityExceptionHandler` |
| URL inesistente | 404 | `ResponseEntityExceptionHandler` |
| Libro inesistente | 404 | `LibroNonTrovatoException` |
| ISBN duplicato, limite prestiti | 409 | `conflitto` |
| ISBN nell'URL diverso da quello nel body | 400 | `RichiestaNonValidaException` |
| Bug del server | 500 | il catch-all |

- Estendere `ResponseEntityExceptionHandler` evita di scrivere un handler per ciascuna eccezione di Spring MVC, e le rende `ProblemDetail`
- Questo `GestoreErrori` **sostituisce** quello dell'Intermedio (stessa classe, più completa): in un progetto ne esiste uno solo
- Il campo `instance` dei JSON di esempio dipende dalla versione di Spring Framework (vedi Intermedio): guardare la risposta reale con la versione del progetto
- Il catch-all **non** vede le eccezioni già gestite dalla classe base, perché Spring sceglie sempre l'handler più specifico
- Il client riceve `campi` (un messaggio per campo): il front-end li mostra accanto al form
- `LimitePrestitiException` (409) sostituisce l'`IllegalStateException` che la Facade del Tema 3 lanciava al limite dei prestiti
- Nel 500 il client riceve un messaggio generico; lo **stack trace** resta nel log (logging in MG8)
- Per il test dell'esercizio: una richiesta per ciascuna riga della tabella, con lo status atteso e quello ottenuto
- Se manca il tempo: mostrare solo la tabella e il JSON del 400, lasciando l'intero codice come lettura

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: aggiungere `spring-boot-starter-validation` a `palestra` e le regole su `IscrittoRequest`: nome obbligatorio tra 3 e 60 caratteri, anno tra 1920 e 2015, livello obbligatorio. Usare `@Valid` nel `POST` e provare tre richieste non valide con `curl`, annotando status e corpo ottenuti.

#### Medio
Obiettivo: creare `IscrittoNonTrovatoException` e `IscrittoDuplicatoException`, farle lanciare dal service e scrivere un `@RestControllerAdvice` che le trasforma in `ProblemDetail` (404 e 409) con `title` e `instance`. Rimuovere dal controller tutti i `ResponseEntity.notFound()` e gli `if`, e verificare che i JSON di errore abbiano tutti la stessa forma.

#### Difficile
Obiettivo: estendere `ResponseEntityExceptionHandler` e personalizzare la risposta di validazione con la proprietà `campi`. Aggiungere un catch-all che scrive nel log e risponde 500. Preparare una cartella di almeno 10 richieste (una per riga della tabella: validazione, JSON malformato, `Content-Type`, metodo, URL, id inesistente, duplicato, limite di iscrizioni, bug simulato…), con una tabella «status atteso / status ottenuto». Verificare che nessun errore previsto finisca nel catch-all.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Regole di validazione | `dto/IscrittoRequest.java`, `dto/IscrizioneRequest.java` | messaggi per campo |
| Eccezioni di dominio | `exception/` | cosa è successo |
| Gestore unico | `exception/GestoreErrori.java` | `ProblemDetail`, `campi`, catch-all |
| Bug simulato | `controller/BugController.java` | solo profilo `dev` |
| Le prove | `richieste/errori.http`, `src/test/java/it/corso/palestra/controller/ApiTest.java` | uno status per riga |

---

## Tema 5 — Documentare l'API con OpenAPI e Swagger UI

### Spiegazione teorica

- **OpenAPI** è lo standard per **descrivere un'API REST** in un file (JSON o YAML): URL, metodi, parametri, JSON di richiesta e di risposta, errori. È il **contratto** tra chi scrive il back-end e chi scrive il front-end
- **Swagger UI** è la pagina web che mostra quel contratto e permette di **provare** ogni endpoint dal browser
- **springdoc-openapi** genera il file OpenAPI **leggendo il codice**: controller, DTO, annotazioni di validazione
- Per Spring Boot 4 serve **springdoc-openapi 3.x** (la 2.x è per Spring Boot 3)
- Dipendenza (Maven): `org.springdoc:springdoc-openapi-starter-webmvc-ui`; nessuna configurazione necessaria
- Due indirizzi:

| URL | Cosa contiene |
| --- | --- |
| `/v3/api-docs` | il contratto in JSON (per le macchine) |
| `/swagger-ui.html` | la pagina interattiva (per le persone) |

- Il codice è la **fonte unica**: se un campo del DTO cambia, il contratto cambia da solo
- springdoc legge anche **Bean Validation**: `@NotBlank` diventa «obbligatorio», `@Size(max = 150)` diventa lunghezza massima
- Annotazioni facoltative per arricchire la descrizione:

| Annotazione | Effetto |
| --- | --- |
| `@Tag(name = "Libri")` | raggruppa gli endpoint del controller |
| `@Operation(summary = "…")` | descrive un endpoint |
| `@ApiResponse(responseCode = "404", …)` | descrive una risposta (anche di errore) |
| `@Schema(description = "…", example = "…")` | descrive e dà un esempio a un campo del DTO |

- A cosa serve davvero: **provare** l'API senza strumenti esterni, **condividere** il contratto con il front-end, **generare** automaticamente i tipi del client (per esempio TypeScript)
- ⚠️ In **produzione** la documentazione interattiva si disattiva (o si protegge): rivela la struttura dell'applicazione. Si usano i profili (MG4)

### Esempi teorici di utilizzo

- **Provare un endpoint dal browser**: compilare il body, premere *Execute* e leggere status, header e corpo della risposta
- **Front-end e back-end in parallelo**: il front-end legge il contratto e può iniziare prima che l'API sia finita
- **Tipi TypeScript generati** dal file OpenAPI: il front-end non riscrive a mano i DTO e un cambio di contratto produce un errore di compilazione
- **Documentazione sempre aggiornata**: non esiste una pagina separata da tenere allineata
- **Collaudo da parte di un cliente**: apre Swagger UI e prova gli endpoint senza installare nulla
- **Errori documentati**: ogni endpoint dichiara quali status può restituire

### Esempi di codice

#### Base
Cosa mostra: aggiungere springdoc e aprire la pagina, senza scrivere altro codice.

```xml
<!-- pom.xml: springdoc-openapi per Spring Boot 4 (serie 3.x) -->
<properties>
    <springdoc.version>3.1.1</springdoc.version>                  <!-- da verificare: ultima 3.x su Maven Central -->
</properties>

<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>${springdoc.version}</version>                       <!-- definita in <properties> -->
</dependency>
```

```
http://localhost:8080/swagger-ui.html      →  pagina interattiva
http://localhost:8080/v3/api-docs          →  il contratto in JSON
```

```
BiblioTech API
├── GET    /api/libri               elenco (parametro facoltativo: genere)
├── POST   /api/libri               crea
├── GET    /api/libri/{isbn}        dettaglio
├── PUT    /api/libri/{isbn}        sostituisce
├── DELETE /api/libri/{isbn}        elimina
└── POST   /api/prestiti            registra un prestito
Schemas: LibroRequest · LibroResponse · PrestitoRequest · PrestitoResponse
```

- Basta la dipendenza: nessuna annotazione, nessuna configurazione
- Ogni riga si apre, si compila e si esegue con *Try it out → Execute*
- Gli **Schemas** sono i DTO: nel contratto compaiono quelli, non il modello interno (il Tema 3 si vede qui)
- Nel `pom.xml` si usa la serie `3.x` di springdoc (la 2.x è per Spring Boot 3). Il numero 3.1.1 è quello trovato per Boot 4.1 al momento della scrittura: prima di usarlo controllare l'ultima versione su Maven Central e sul README di springdoc
- La pagina è utile subito per provare i `POST` senza `curl`

#### Intermedio
Cosa mostra: descrizioni di endpoint, risposte di errore e campi con esempio.

```java
@Tag(name = "Libri", description = "Catalogo della biblioteca")                  // raggruppa gli endpoint
@RestController
@RequestMapping("/api/libri")
public class LibroController {

    @Operation(summary = "Dettaglio di un libro", description = "Cerca un libro per ISBN")
    @ApiResponse(responseCode = "200", description = "Libro trovato")
    @ApiResponse(responseCode = "404", description = "Nessun libro con questo ISBN",
            content = @Content(mediaType = "application/problem+json",
                               schema = @Schema(implementation = ProblemDetail.class)))   // il formato degli errori (Tema 4)
    @GetMapping("/{isbn}")
    public LibroResponse dettaglio(@PathVariable String isbn) {
        return service.dettaglio(isbn);
    }
}

public record LibroRequest(
        @Schema(description = "Codice ISBN", example = "978-88-0000-001-1")
        @NotBlank String isbn,

        @Schema(description = "Titolo del libro", example = "Il nome della rosa")
        @NotBlank @Size(max = 150) String titolo,

        @Schema(description = "Anno di pubblicazione", example = "1980")
        @Min(1450) int anno) { }                                                // (il campo genere è omesso per brevità)
```

- `@Tag` e `@Operation` danno ordine e descrizioni leggibili alla pagina
- `@ApiResponse` documenta **anche gli errori**: il front-end sa cosa può ricevere (404 con `ProblemDetail`)
- `@Schema(example = …)` precompila il body in Swagger UI: chi prova l'API non parte da un form vuoto
- Le annotazioni di OpenAPI sono **facoltative**: senza, springdoc descrive comunque tutto ciò che può dedurre
- Le descrizioni sono documentazione, non logica: il controller continua a funzionare allo stesso modo

#### Avanzato
Cosa mostra: configurazione del titolo, disattivazione in produzione e generazione dei tipi per il front-end.

```java
// config/OpenApiConfig.java
@Configuration
public class OpenApiConfig {

    @Bean                                                                       // MG4: @Bean per configurare una libreria
    public OpenAPI biblioTechOpenApi() {
        return new OpenAPI().info(new Info()
                .title("BiblioTech API")
                .version("1.0")
                .description("API del catalogo e dei prestiti della biblioteca"));
    }
}
```

```properties
# application-prod.properties — in produzione la documentazione interattiva è disattivata (profili: MG4)
springdoc.api-docs.enabled=false
springdoc.swagger-ui.enabled=false
```

```
# Dal contratto ai tipi del front-end (Node.js sul computer del front-end)
npx openapi-typescript http://localhost:8080/v3/api-docs -o src/api/biblioTech.d.ts
```

```typescript
// biblioTech.d.ts (estratto, generato: non si scrive a mano)
export interface LibroResponse {
    isbn: string;
    titolo: string;
    anno: number;
    genere: "ROMANZO" | "SAGGIO" | "FUMETTO";
    genereEtichetta: string;
    giorniPrestito: number;
}
```

- L'`OpenAPI` bean è un `@Bean` (MG4): configura la libreria con le informazioni dell'applicazione
- Il profilo `prod` (MG4) spegne `/swagger-ui.html` e `/v3/api-docs`
- Il file generato è **TypeScript**: se un campo del DTO cambia, il front-end non compila finché non si adegua
- L'enum `Genere` diventa un'**unione di valori**: il front-end non può scrivere un genere inesistente, lo segnala il compilatore
- Qui il contratto smette di essere documentazione e diventa **verifica automatica**
- Se manca il tempo: tenere la disattivazione in produzione e lasciare i tipi TypeScript come demo del docente

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: aggiungere springdoc-openapi (serie 3.x) a `palestra`, avviare l'applicazione e aprire `/swagger-ui.html`. Provare dalla pagina un `GET` e un `POST`, e trovare nella pagina la sezione *Schemas* spiegando perché compaiono i DTO e non `Iscritto`.

#### Medio
Obiettivo: aggiungere `@Tag`, `@Operation` e almeno due `@ApiResponse` (successo ed errore) ai metodi di `IscrittoController`, e `@Schema` con un esempio sui campi di `IscrittoRequest`. Verificare in Swagger UI che il body del `POST` sia precompilato e che l'errore 404 mostri il formato `ProblemDetail`.

#### Difficile
Obiettivo: creare il bean `OpenAPI` con titolo e descrizione, e disattivare Swagger UI e `/v3/api-docs` nel profilo `prod`, verificando i due casi (profilo `dev` e `prod`) e annotando cosa risponde ciascun URL. Aggiungere poi un campo a `IscrittoResponse`, rileggere `/v3/api-docs` e trovare la modifica nel JSON. Spiegare in due righe perché disattivare la documentazione in produzione.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Dipendenza | `pom.xml` | `springdoc.version` 3.1.1, la serie costruita su Boot 4.1 |
| Descrizioni | `controller/IscrittoController.java` | `@Tag`, `@Operation`, `@ApiResponse` |
| Esempi | `dto/IscrittoRequest.java` | `@Schema(example = …)` |
| Titolo | `config/OpenApiConfig.java` | bean `OpenAPI` |
| Produzione | `src/main/resources/application-prod.properties` | documentazione disattivata |

---

## Tema 6 — Thymeleaf a confronto con un front-end separato (20 minuti)

### Spiegazione teorica

- **Thymeleaf** è un *template engine*: unisce un file HTML con i dati del `Model` e produce **la pagina completa sul server**
- I comandi sono **attributi `th:*`** dentro tag HTML normali; il file resta HTML valido
- Si usa con **`@Controller`** (non `@RestController`): il metodo restituisce il **nome del template** (`"libri/elenco"` → `templates/libri/elenco.html`)
- Serve lo starter `spring-boot-starter-thymeleaf`
- Espressioni principali: `${…}` legge dal `Model`; `@{…}` costruisce un URL; `*{…}` legge un campo dell'oggetto del form
- Attributi principali: `th:text`, `th:each`, `th:if`, `th:href`, `th:object` e `th:field` (form)

| | API REST (oggi) | Pagine Thymeleaf |
| --- | --- | --- |
| Annotazione | `@RestController` | `@Controller` |
| Il metodo restituisce | **dati** (DTO → JSON) | il **nome di un template** |
| Chi costruisce la pagina | il **client** (React, app mobile) | il **server** |
| Dopo un salvataggio | status (`201`, `204`) | redirect (`302`) |
| Errori | `ProblemDetail` + status | pagina di errore o messaggi nel form |
| Quando conviene | front-end separato, più client | gestionali semplici, pagine interne |

- **Lo stesso service** serve sia l'API sia le pagine: cambia solo il controller (MG4: i livelli)
- Thymeleaf è la scelta giusta quando non serve un front-end separato; con un front-end separato (il caso di questo corso) il server espone solo l'API
- Il form di una pagina usa `@Valid` con **`BindingResult`**: gli errori restano nel form, mentre nell'API vanno a `ProblemDetail`

### Esempi teorici di utilizzo

- **Pagina interna di amministrazione** costruita in fretta, senza progetto front-end
- **Sito con poche pagine** e nessuna app mobile: un solo progetto, un solo deploy
- **Pagine per i motori di ricerca**: il server consegna HTML già pronto
- **Prototipo veloce** da mostrare a un cliente, prima di decidere il front-end definitivo
- **Pagina accanto all'API** (una pagina di stampa del catalogo): stesso service, un altro controller
- **Capire un front-end separato**: confrontare la stessa schermata nelle due versioni mostra cosa cambia

### Esempi di codice

#### Base
Cosa mostra: la stessa lista di libri, come pagina HTML.

```java
// controller/LibroPaginaController.java — ATTENZIONE: @Controller, non @RestController
@Controller
@RequestMapping("/libri")
public class LibroPaginaController {
    private final LibroService service;                             // lo STESSO service dell'API

    public LibroPaginaController(LibroService service) { this.service = service; }

    @GetMapping
    public String elenco(Model model) {
        model.addAttribute("libri", service.elenco(null));          // i DTO vanno nel Model
        return "libri/elenco";                                      // nome del template, non dati
    }
}
```

```html
<!-- src/main/resources/templates/libri/elenco.html -->
<h1>Catalogo</h1>
<p th:if="${#lists.isEmpty(libri)}">Nessun libro in catalogo.</p>
<table th:unless="${#lists.isEmpty(libri)}">
  <tr th:each="libro : ${libri}">                                  <!-- ripete la riga per ogni libro -->
    <td th:text="${libro.titolo}">Titolo di esempio</td>             <!-- il testo segnaposto sparisce con il server -->
    <td th:text="${libro.genereEtichetta}">Genere</td>
    <td th:text="${libro.giorniPrestito}">30</td>
  </tr>
</table>
```

- Il metodo restituisce una **stringa** (il nome del template): il server costruisce l'HTML e lo invia
- Il service e i DTO sono gli stessi dell'API: qui `LibroResponse` serve alla pagina
- `${#lists.isEmpty(libri)}` evita la trappola della lista vuota considerata vera in `th:if`
- Aprendo il file HTML direttamente nel browser si vedono i segnaposto: è un *natural template*

#### Intermedio
Cosa mostra: un form con validazione, che mostra gli errori accanto ai campi.

```java
// dto/LibroForm.java — classe con getter e setter: il form lega i campi per nome (th:field)
public class LibroForm {
    @NotBlank private String isbn;
    @NotBlank private String titolo;
    @Min(1450) private int anno = 2000;
    @NotNull private Genere genere;
    // getter e setter…
}

@GetMapping("/nuovo")
public String nuovo(Model model) {
    model.addAttribute("libro", new LibroForm());                      // oggetto anche per il form vuoto
    return "libri/form";
}

@PostMapping
public String crea(@Valid @ModelAttribute("libro") LibroForm form,     // dati del form → oggetto, con validazione
                   BindingResult errori) {                             // SUBITO dopo il parametro validato
    if (errori.hasErrors()) {
        return "libri/form";                                           // stessa pagina: valori ed errori restano
    }
    service.crea(new LibroRequest(form.getIsbn(), form.getTitolo(), form.getAnno(), form.getGenere()));
    return "redirect:/libri";                                          // dopo il salvataggio: redirect (PRG)
}
```

```html
<form th:object="${libro}" th:action="@{/libri}" method="post">
  <input type="text" th:field="*{titolo}" th:errorclass="campo-errato">
  <span th:if="${#fields.hasErrors('titolo')}" th:errors="*{titolo}">Errore</span>
  <button type="submit">Salva</button>
</form>
```

- `@Valid` e `BindingResult`: stessi controlli del Tema 4, ma gli errori restano **nella pagina**
- Con errori si restituisce la **stessa vista**, non un redirect: si perderebbero valori ed errori
- Dopo un salvataggio riuscito si fa il **redirect**, così premere F5 non crea un duplicato
- `LibroForm` è il DTO della pagina: stessa idea di `LibroRequest`, ma è una classe con getter e setter perché il form lega i campi per nome
- Dopo `@Valid`, un errore di conversione (testo in un campo numerico) arriva nello stesso `BindingResult`
- Nell'API lo stesso errore diventava un `ProblemDetail` con `campi`; qui diventa un messaggio accanto al campo

#### Avanzato
Cosa mostra: la stessa risorsa nelle due versioni, uno accanto all'altro.

```java
// Due controller sullo stesso service: cambia solo la forma della risposta

@RestController @RequestMapping("/api/libri")
class LibroApi {
    @GetMapping("/{isbn}")
    LibroResponse dettaglio(@PathVariable String isbn) {                 // DATI: il client decide come mostrarli
        return service.dettaglio(isbn);
    }
}

@Controller @RequestMapping("/libri")
class LibroPagina {
    @GetMapping("/{isbn}")
    String dettaglio(@PathVariable String isbn, Model model) {          // PAGINA: il server decide come mostrarli
        model.addAttribute("libro", service.dettaglio(isbn));
        return "libri/dettaglio";
    }
}
```

| `GET …/978-88-0000-001-1` | API `/api/libri/…` | Pagina `/libri/…` |
| --- | --- | --- |
| Risposta | `{"titolo":"Il nome della rosa",…}` | HTML completo con il titolo nel `<h1>` |
| `Content-Type` | `application/json` | `text/html` |
| Libro inesistente | 404 + `ProblemDetail` | pagina di errore 404 |
| Chi disegna l'interfaccia | il front-end | il server |
| Altri client (app mobile) | usano lo stesso JSON | non possono riusare l'HTML |

- Il service e i DTO sono **uguali**: i livelli di MG4 permettono di aggiungere una seconda «faccia» senza toccare la logica
- L'API restituisce **dati** a qualsiasi client; la pagina restituisce **presentazione** per un browser
- In un progetto con front-end separato Thymeleaf non serve: per questo oggi occupa solo 20 minuti
- Se manca il tempo, l'intero Tema 6 si salta: è il primo argomento da tagliare della mezza giornata

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: aggiungere lo starter Thymeleaf a `palestra` e creare `IscrittoPaginaController` con una pagina `/iscritti` che mostra una tabella con codice, nome e livello usando lo stesso `IscrittoService`. Mostrare «Nessun iscritto» quando la lista è vuota.

#### Medio
Obiettivo: creare un form per aggiungere un iscritto con `th:object` e `th:field`, validato con `@Valid` e `BindingResult`: gli errori compaiono accanto ai campi e, dopo il salvataggio riuscito, la pagina fa il redirect all'elenco. Verificare che F5 dopo il salvataggio non crei un duplicato.

#### Difficile
Obiettivo: confrontare per iscritto, in una tabella, la stessa operazione (aggiungere un iscritto con dati non validi) nell'API e nella pagina: richiesta, risposta, status, formato dell'errore, chi disegna l'interfaccia. Indicare in quale dei due casi è più semplice aggiungere un'app mobile e perché, e quale controller non va toccato se cambia la regola sull'età minima.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Controller di pagina | `controller/IscrittoPaginaController.java` | `@Controller`, stesso service dell'API |
| DTO del form | `dto/IscrittoForm.java` | getter e setter |
| Elenco | `src/main/resources/templates/iscritti/elenco.html` | `th:each`, lista vuota |
| Form | `src/main/resources/templates/iscritti/form.html` | `th:object`, `th:field`, errori |
