# JPA e Spring Data: BiblioTech sul database (Base · MG6)

Corso Java e Spring Boot Base (EXP_DATLAS_024) · Java 25 LTS · Spring Boot 4.1.2 (Spring Framework 7, Hibernate 7, Spring Data JPA) · Maven · H2 su file · Progetto fil rouge: *BiblioTech*

Cinque temi, ciascuno con i 4 blocchi: persistenza con JPA, Hibernate e H2; Spring Data JPA e il pattern Repository; relazioni tra entità (Libro–Autore, Utente–Prestito); `@Query`, `JOIN FETCH` e il problema N+1; `@Transactional` e il pattern Proxy. Pattern della mezza giornata: **Repository** e **Proxy**; idea guida: **il database è un dettaglio dietro il Repository**, e i livelli di MG4–MG5 servono proprio a questo.

Collegamento con MG5: `LibroRepository` era una classe con una `ConcurrentHashMap`, e al riavvio i dati sparivano. Oggi diventa un'interfaccia Spring Data collegata a un database vero. **Il controller e i DTO di richiesta non cambiano**; cambiano entità, repository, mapper e service. L'unica novità visibile ai client è un campo in più nella risposta (`autore`, Tema 3): è la modifica **compatibile** descritta in MG5.

**Traguardo prima della pausa natalizia:** API completa con database. Alla fine di MG6 BiblioTech deve avere `GET`, `POST`, `PUT` e `DELETE` sui libri e `POST` sui prestiti, con i dati su file, e gli errori nello stesso formato di MG5.

**Esercizio facoltativo per la pausa (da consegnare dopo il 26/01):** aggiungere la risorsa **Recensione** (libro, utente, voto da 1 a 5, testo) con entità, repository, DTO Request e Response, validazione, errori uniformi e un `GET /api/libri/{isbn}/recensioni`. Consegna: il progetto e tre richieste di prova.

**Ripartizione indicativa** (210 minuti netti: le 4 ore meno 10 di ripasso, 15 di pausa e 5 di chiusura):

| Tema | Minuti | Base · Intermedio · Avanzato |
| --- | --- | --- |
| 1 · Persistenza con JPA, Hibernate e H2 | 40 | 20 · 10 · 10 |
| 2 · Spring Data JPA e Repository | 40 | 15 · 10 · 15 |
| 3 · Relazioni tra entità | 50 | 20 · 20 · 10 (il più denso: `Autore`, `Prestito`, dati di prova) |
| 4 · `@Query`, `JOIN FETCH` e N+1 | 35 | 10 · 15 · 10 |
| 5 · `@Transactional` e Proxy | 45 | 15 · 10 · 10, più 10 per la prova finale del traguardo |
| **Totale** | **210** | |

Tagliando nell'ordine qui sotto si liberano circa 10 minuti a ogni passo.

**Se il tempo scarseggia, si taglia in quest'ordine:** (1) Avanzato del Tema 5 (il Proxy scritto a mano; resta lo schema); (2) Avanzato del Tema 4; (3) Intermedio del Tema 2 (le query derivate di contorno); (4) Avanzato del Tema 1. **Non si tagliano mai**: l'entità `Libro` e la configurazione (Tema 1 Base), la relazione `@ManyToOne` con `mappedBy` (Tema 3 Base), il problema N+1 con la sua soluzione (Tema 4 Intermedio) e `@Transactional` sulla Facade (Tema 5 Base).

---

## Tema 1 — Persistenza con JPA, Hibernate e H2

### Spiegazione teorica

- Fino a MG5 i libri stavano in una `ConcurrentHashMap` dentro l'applicazione: al riavvio **tutto sparisce**
- **Persistenza** = salvare i dati in modo che sopravvivano al riavvio → un **database relazionale** (nel corso: **H2**, salvato su file)
- Scrivere a mano JDBC e SQL per ogni operazione è lungo e ripetitivo → si usa un **ORM** (*Object-Relational Mapping*): Java ragiona in **oggetti**, il database in **tabelle**, e l'ORM traduce tra i due mondi

```
Oggetto Java                          Tabella `libri`
Libro {                               ┌────┬────────────────┬──────────────────────┬──────┬─────────┐
  id     = 1                ◀──────▶  │ id │ isbn           │ titolo               │ anno │ genere  │
  isbn   = "978-88-0000-001-1"        ├────┼────────────────┼──────────────────────┼──────┼─────────┤
  titolo = "Il nome della rosa"       │  1 │ 978-88-0000-…  │ Il nome della rosa   │ 1980 │ ROMANZO │
  …                                   └────┴────────────────┴──────────────────────┴──────┴─────────┘
}
```

| Livello | Cos'è | Cosa fa |
| --- | --- | --- |
| **JPA** (Jakarta Persistence) | **Specifica**: annotazioni e interfacce standard | Dice *come* si mappa (`@Entity`, `@Id`…) |
| **Hibernate** | **Implementazione** di JPA, la più diffusa | Genera l'SQL, gestisce connessioni e cache |
| **Spring Data JPA** | Livello sopra JPA | Genera i repository: niente codice per il CRUD (Tema 2) |

- Un'unica dipendenza porta tutto: `spring-boot-starter-data-jpa`
- **H2** è un database scritto in Java: è una dipendenza Maven e gira **dentro** l'applicazione, senza installazioni
- Due modalità di H2:

| URL | Dove stanno i dati | Al riavvio |
| --- | --- | --- |
| `jdbc:h2:mem:bibliotech` | In memoria | Spariscono |
| `jdbc:h2:file:./data/bibliotech` | Nel file `data/bibliotech.mv.db` | **Restano** (scelta del corso) |

- **H2 Console**: pagina web su `/h2-console` per vedere tabelle e dati ed eseguire SQL. In Spring Boot 4 è un **modulo a parte** (`spring-boot-h2console`)
- Cambiare database (PostgreSQL, MySQL) in un progetto reale: cambiano **driver e URL**, le entità e i repository restano uguali
- **`ddl-auto`**: cosa fa Hibernate con le tabelle all'avvio

| Valore | Effetto | Quando |
| --- | --- | --- |
| `create-drop` | Crea le tabelle all'avvio, le elimina allo spegnimento | Prove veloci |
| `update` | Aggiunge tabelle e colonne mancanti, non cancella nulla | **Sviluppo** (corso) |
| `validate` | Controlla che lo schema corrisponda alle entità | Produzione |
| `none` | Non fa nulla | Produzione con script di migrazione |

- ⚠️ Con H2 **su file** `ddl-auto` va scritto sempre: se manca, le tabelle non vengono create e l'avvio fallisce con *Table "LIBRI" not found*
- ⚠️ `update` **aggiunge** soltanto: un campo rinominato diventa una colonna **nuova** e la vecchia resta con i suoi dati; una lunghezza cambiata non viene applicata
- In produzione le modifiche allo schema si fanno con **script di migrazione** versionati (Flyway, Liquibase: citati, non nel corso) e `ddl-auto=validate`
- Un'**entità** è una classe Java mappata su una tabella:

| Annotazione | Scopo |
| --- | --- |
| `@Entity` | La classe è un'entità JPA |
| `@Table(name = "libri")` | Nome della tabella (altrimenti quello della classe) |
| `@Id` | Chiave primaria |
| `@GeneratedValue(strategy = IDENTITY)` | L'id lo assegna il database (contatore automatico) |
| `@Column(nullable, length, unique)` | Dettagli della colonna |
| `@Enumerated(EnumType.STRING)` | Salva un enum come testo (`"ROMANZO"`) invece che come numero |

- Requisiti di un'entità: **costruttore senza argomenti** (anche `protected`: Hibernate crea l'oggetto e poi riempie i campi), classe **non `final`**, campi **non `final`**
- Per questo il record `Libro` di MG1 **non può essere un'entità**: diventa una classe, e gli invarianti (ISBN non vuoto, anno ≥ 1450) restano nel costruttore
- Due chiavi: l'**`id`** (numero generato, interno al database) e l'**ISBN** (`unique`, quello che l'API espone nell'URL). Cambiare il database non cambia gli URL di MG5
- Spring Boot converte `camelCase` in `snake_case`: `dataScadenza` → colonna `data_scadenza`
- **Validazione o vincolo del database?** Si usano **entrambi**: `@NotBlank` sul DTO (MG5) dà un messaggio leggibile **prima** dell'SQL; `@Column(nullable = false)` è la rete di sicurezza che il database applica sempre

### Esempi teorici di utilizzo

- **Catalogo che sopravvive al riavvio**: i libri inseriti con `POST /api/libri` restano dopo lo spegnimento del server
- **Database aziendale esistente**: le entità si mappano su tabelle già presenti con `@Table` e `@Column(name = …)`, con `ddl-auto=validate` perché Hibernate non tocchi nulla
- **Dal laboratorio alla produzione**: in classe H2 su file, in produzione PostgreSQL; cambia la configurazione, non il codice
- **Dati di prova identici per tutti**: uno stesso punto di partenza in aula (si carica con un `CommandLineRunner`, Tema 3)
- **Test veloci** (MG8): un H2 in memoria nuovo a ogni esecuzione, senza toccare i dati veri
- **Evoluzione dello schema**: in sviluppo `update` basta, in produzione ogni modifica è uno script versionato e rivisto

### Esempi di codice

#### Base
Cosa mostra: le dipendenze, la configurazione di H2 su file e il record `Libro` trasformato in entità.

```xml
<!-- pom.xml -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>        <!-- JPA + Hibernate + Spring Data -->
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>                                  <!-- il database H2 -->
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-h2console</artifactId>               <!-- pagina /h2-console: in Boot 4 è un modulo a parte -->
</dependency>
```

```properties
# application.properties
# database nel file data/bibliotech.mv.db (si crea al primo avvio)
spring.datasource.url=jdbc:h2:file:./data/bibliotech
spring.datasource.username=sa
# variabile d'ambiente DB_PASSWORD, con valore di riserva "corso" dopo i due punti
spring.datasource.password=${DB_PASSWORD:corso}
# in sviluppo Hibernate crea e aggiorna le tabelle
spring.jpa.hibernate.ddl-auto=update
# stampa l'SQL nel log, su più righe
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
# attiva la pagina /h2-console
spring.h2.console.enabled=true
```

```java
// model/Libro.java — da record (MG1) a classe: JPA vuole un costruttore vuoto e campi modificabili
@Entity
@Table(name = "libri")                                                          // nome della tabella
public class Libro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)                         // l'id lo assegna il database
    private Long id;

    @Column(nullable = false, unique = true, length = 20)                       // l'ISBN resta la chiave "pubblica" dell'API
    private String isbn;

    @Column(nullable = false, length = 150)
    private String titolo;

    private int anno;

    @Enumerated(EnumType.STRING)                                                // salva "ROMANZO", non un numero
    @Column(nullable = false)
    private Genere genere;

    protected Libro() { }                                                       // richiesto da JPA; il nostro codice non lo usa

    public Libro(String isbn, String titolo, int anno, Genere genere) {
        if (isbn == null || isbn.isBlank()) {                                   // gli invarianti di MG1 restano nel costruttore
            throw new IllegalArgumentException("L'ISBN è obbligatorio");
        }
        this.isbn = isbn;
        aggiorna(titolo, anno, genere);
    }

    public void aggiorna(String titolo, int anno, Genere genere) {              // modifica controllata (serve al PUT, Tema 2)
        if (anno < 1450) {
            throw new IllegalArgumentException("Anno non valido: " + anno);
        }
        this.titolo = titolo;
        this.anno = anno;
        this.genere = genere;
    }

    public Long getId()       { return id; }
    public String getIsbn()   { return isbn; }
    public String getTitolo() { return titolo; }
    public int getAnno()      { return anno; }
    public Genere getGenere() { return genere; }
}
```

```
Hibernate:
    create table libri (
        anno integer not null,
        id bigint generated by default as identity,
        isbn varchar(20) not null,
        titolo varchar(150) not null,
        genere enum ('FUMETTO','ROMANZO','SAGGIO') not null,
        primary key (id)
    )
    (più un vincolo unique su isbn: l'ordine e i nomi degli elementi possono variare)
```

- Al primo avvio compare il file `data/bibliotech.mv.db`: H2 crea il database da solo. La cartella `data/` va nel `.gitignore`
- Il log mostra l'SQL che Hibernate ha generato dall'entità: confrontarlo con la classe, campo per campo
- `@Column(nullable = false)` diventa `NOT NULL`; `@Column(unique = true)` diventa un vincolo `unique`
- `${DB_PASSWORD:corso}` usa la variabile d'ambiente se esiste e `corso` altrimenti. Senza il valore di riserva, una variabile mancante lascerebbe nel file la **password letterale** `${DB_PASSWORD}` e l'avvio successivo, con la variabile impostata, darebbe *Wrong user name or password*
- Nei file `.properties` il commento `#` va su una **riga propria** (MG4): a fine riga diventerebbe parte del valore
- Un `record` non può essere un'entità: i dati devono poter cambiare dopo la creazione e Hibernate ha bisogno di un costruttore vuoto
- Il controllo dell'anno e dell'ISBN nel costruttore protegge la classe anche quando i dati non arrivano dall'API

#### Intermedio
Cosa mostra: i tipi Java e le colonne, e due trappole classiche: il numero al posto del nome dell'enum e il campo rinominato con `update`.

```java
// model/Utente.java — il secondo mattone di BiblioTech (le relazioni arrivano nel Tema 3)
@Entity
@Table(name = "utenti")
public class Utente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String username;                                                    // l'identificativo che l'API dei prestiti usa già (MG5)

    @Column(nullable = false, length = 80)
    private String nome;

    protected Utente() { }

    public Utente(String username, String nome) {
        this.username = username;
        this.nome = nome;
    }

    public Long getId()         { return id; }
    public String getUsername() { return username; }
    public String getNome()     { return nome; }
}
```

```java
// ❌ Senza @Enumerated(STRING) JPA salva la POSIZIONE dell'enum: 0, 1, 2…
@Enumerated(EnumType.ORDINAL)
private Genere genere;
// enum Genere { ROMANZO, SAGGIO, FUMETTO }   →   nel database: 0, 1, 2
// Se domani si inserisce POESIA tra ROMANZO e SAGGIO, tutti i saggi già salvati diventano poesie.

// ✅ Il nome non cambia se si riordina l'enum
@Enumerated(EnumType.STRING)
private Genere genere;                                                          // nel database: 'ROMANZO', 'SAGGIO', 'FUMETTO'
```

| Tipo Java | Colonna (H2) | Nota |
| --- | --- | --- |
| `String` | `varchar(255)` | la lunghezza si fissa con `length` |
| `int` / `long` | `integer` / `bigint` | un `int` non può essere `null`: la colonna è `not null` |
| `Integer` / `Long` | `integer` / `bigint` | permettono `null` |
| `LocalDate` / `LocalDateTime` | `date` / `timestamp` | |
| `BigDecimal` | `numeric` | per gli importi: mai `double` (`0.1 + 0.2 ≠ 0.3`) |
| enum con `STRING` | `enum (…)` | i valori si fissano alla creazione della colonna |

- `Utente.username` è `unique`: nessuna annotazione di validazione controlla i duplicati, li ferma il **database** (Tema 2)
- Con `update`, rinominare nel codice `titolo` in `nome` **non rinomina la colonna**: Hibernate ne aggiunge una nuova e la vecchia resta con i suoi dati
- Con `update`, aggiungere un valore a un enum già salvato può non bastare: la colonna `enum(…)` esistente non lo conosce. In aula, se lo schema si sporca: ad app ferma si cancella la cartella `data/` e si riavvia
- La H2 Console mostra i nomi in maiuscolo (`LIBRI`): H2 non distingue maiuscole e minuscole nei nomi senza virgolette

#### Avanzato
Cosa mostra: la stessa applicazione in sviluppo e in produzione con i profili di MG4, e come si guarda dentro il database con la H2 Console.

```properties
# application-dev.properties — profilo "dev"
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.h2.console.enabled=true
```

```properties
# application-prod.properties — profilo "prod"
# in produzione Hibernate NON modifica lo schema: lo controlla soltanto
spring.jpa.hibernate.ddl-auto=validate
spring.jpa.show-sql=false
spring.h2.console.enabled=false
# nessun valore di riserva: se la password manca, l'avvio deve fallire
spring.datasource.password=${DB_PASSWORD}
```

```
# Con "prod" e una colonna mancante nel database
Caused by: org.hibernate.tool.schema.spi.SchemaManagementException:
    Schema-validation: missing column [anno] in table [libri]
(testo indicativo: il messaggio esatto dipende dalla versione di Hibernate)
```

```
# H2 Console: http://localhost:8080/h2-console
JDBC URL:   jdbc:h2:file:./data/bibliotech        (uguale a spring.datasource.url)
User name:  sa
Password:   corso

SELECT * FROM LIBRI;
SELECT genere, COUNT(*) FROM LIBRI GROUP BY genere;
```

- Il profilo si sceglie come in MG4 (`--spring.profiles.active=prod`): lo stesso JAR si comporta diversamente
- `validate` fa fallire l'avvio se entità e schema divergono: è meglio scoprirlo subito che con una `SQLException` a metà di una richiesta
- In `prod` la console è spenta: è un'interfaccia SQL aperta sul database
- La password di produzione **non ha valore di riserva** e non sta nel repository: arriva dall'ambiente
- La H2 Console serve a guardare con gli occhi ciò che l'applicazione ha scritto: dopo ogni prova si confronta la tabella con la risposta dell'API
- Per H2 su file la console deve usare lo **stesso URL, utente e password** dell'applicazione. La console gira dentro l'applicazione e può aprire il file mentre l'app è accesa; un **secondo processo** (l'applicazione avviata due volte, un client esterno) trova invece *Database may be already in use*
- Se manca il tempo: tenere solo il confronto `update` / `validate` e lasciare la console come dimostrazione del docente

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: creare il progetto `palestra` con `spring-boot-starter-data-jpa`, H2 su file e H2 Console. Trasformare la classe `Iscritto` (id, nome obbligatorio di massimo 60 caratteri, email, anno di nascita) in un'entità con id generato dal database, avviare l'applicazione e confrontare nella H2 Console la tabella creata con l'SQL stampato nel log. Poi fermare e riavviare l'applicazione e verificare che la tabella e il file in `data/` siano ancora lì.

#### Medio
Obiettivo: aggiungere l'entità `Abbonamento` con un tipo (enum `MENSILE`, `TRIMESTRALE`, `ANNUALE` salvato come testo), il prezzo (`BigDecimal`) e la data di scadenza (`LocalDate`). Rendere `Iscritto.email` unica e verificare nel log il vincolo creato. Provare per esperimento `@Enumerated(EnumType.ORDINAL)`, inserire due abbonamenti dalla H2 Console, riordinare l'enum e spiegare che cosa è cambiato per i dati già salvati.

#### Difficile
Obiettivo: creare i profili `dev` e `prod` con `ddl-auto` diversi. Aggiungere un campo `telefono` a `Iscritto` e osservare che cosa fanno `update` e `validate`; poi rinominare un campo e documentare che cosa resta nel database. Scrivere in un file di testo le istruzioni con cui il gruppo prepara un database di produzione, indicando dove metterebbe uno script di migrazione e perché la password non ha un valore di riserva in `prod`.

---

## Tema 2 — Spring Data JPA e il pattern Repository

### Spiegazione teorica

- **Repository** (pattern): un oggetto che si comporta come una **collezione di entità** e nasconde come vengono salvate. Il service chiede «i libri di questo genere» e non sa se sotto c'è una mappa, un file o un database
- Il `LibroRepository` di MG5 era già un Repository (`trovaTutti`, `trovaPerIsbn`, `inserisci`…): oggi cambia **l'implementazione**, non il ruolo
- Con Spring Data JPA basta dichiarare un'**interfaccia**: **Spring genera la classe all'avvio**. Il codice da scrivere per il CRUD è zero
- `JpaRepository<Libro, Long>`: i due parametri sono l'**entità** e il **tipo dell'id**

```
Repository<T, ID>                       marker
  └── CrudRepository<T, ID>             save, findById, findAll, deleteById, count, existsById…
        └── ListCrudRepository         come sopra, ma restituisce List
JpaRepository<T, ID>                    tutto quanto sopra + saveAndFlush, flush, saveAll…
```

| Operazione | Metodo | SQL generato |
| --- | --- | --- |
| Create | `save(libroNuovo)` (id `null`) | `INSERT` |
| Read | `findById(id)` → `Optional<Libro>` · `findAll()` | `SELECT` |
| Update | `save(libroEsistente)` (id presente) | `SELECT` + `UPDATE` |
| Delete | `deleteById(id)` · `delete(libro)` | `DELETE` |
| Altro | `existsById(id)` · `count()` | `SELECT` |

- `save()` **restituisce l'entità salvata**: dopo un `INSERT` contiene l'`id` generato. Si usa il valore restituito, non l'oggetto di partenza
- **Query derivate**: Spring legge il **nome** del metodo e costruisce la query. Il nome usa i nomi dei **campi Java**:

| Parola chiave | Esempio | Condizione |
| --- | --- | --- |
| `findBy` | `findByIsbn(String isbn)` | `WHERE isbn = ?` |
| `And` / `Or` | `findByGenereAndAnno(…)` | `WHERE genere = ? AND anno = ?` |
| `Between` | `findByAnnoBetween(int da, int a)` | `WHERE anno BETWEEN ? AND ?` |
| `Containing` + `IgnoreCase` | `findByTitoloContainingIgnoreCase(String t)` | `LIKE` senza maiuscole |
| `OrderBy…Desc` | `findByGenereOrderByAnnoDesc(Genere g)` | `ORDER BY anno DESC` |
| `existsBy` / `countBy` | `existsByIsbn(String isbn)` | esiste? / quanti? |
| `First` / `Top5` | `findFirstByOrderByAnnoDesc()` | solo i primi risultati |

- Un errore nel nome (`findByTitlo`) **fa fallire l'avvio** dell'applicazione: l'errore si scopre subito, non alla prima richiesta
- Tipi di ritorno: `Optional<T>` (un risultato), `List<T>`, `boolean` (`existsBy`), `long` (`countBy`)
- `Sort` e (in MG9) `Pageable` come ultimo parametro: ordinamento e paginazione senza scrivere SQL
- Oltre 2–3 condizioni il nome diventa illeggibile → `@Query` (Tema 4)
- ⚠️ **Il controllo e l'inserimento in due passi tornano a essere due passi**: in MG5 `putIfAbsent` li univa in uno solo (il *check-then-act* di MG1). Con il database ci pensa il vincolo `unique`: il controllo con `existsByIsbn` dà un messaggio chiaro, il vincolo è la garanzia vera
- Il lavoro di oggi si vede nella **cosa che non cambia**: il `LibroController` e i DTO di richiesta di MG5 restano identici

### Esempi teorici di utilizzo

- **Ricerca per titolo parziale** («libri che contengono "rosa"»): un metodo del repository, nessun SQL
- **Ultimi arrivi**: `findTop5ByOrderByAnnoDesc` per una vetrina della home
- **Controllo duplicati prima di salvare**: `existsByIsbn`, e un vincolo `unique` come rete di sicurezza
- **Statistiche semplici**: `countByGenere` per un cruscotto con il numero di libri per genere
- **Sostituire l'archivio**: da mappa a database senza toccare i livelli superiori, perché il Repository è il confine
- **Un'API di sola lettura per un'app mobile**: gli stessi repository, un secondo controller

### Esempi di codice

#### Base
Cosa mostra: il repository come interfaccia, il service che lo usa e il mapper adattato all'entità. Il controller non compare perché **non cambia**.

```java
// repository/LibroRepository.java — era una classe con ConcurrentHashMap (MG5): ora è un'interfaccia
public interface LibroRepository extends JpaRepository<Libro, Long> {           // entità e tipo dell'id

    Optional<Libro> findByIsbn(String isbn);                                    // SELECT … WHERE isbn = ?
    boolean existsByIsbn(String isbn);                                          // true/false senza caricare il libro
    List<Libro> findByGenere(Genere genere, Sort ordinamento);                  // filtro + ordinamento
}

// service/LibroService.java — stessi metodi pubblici di MG5, ora sul database
@Service
public class LibroService {
    private final LibroRepository repository;
    private final LibroMapper mapper;

    public LibroService(LibroRepository repository, LibroMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<LibroResponse> elenco(Genere genere) {
        Sort perTitolo = Sort.by("titolo");                                     // il nome del CAMPO Java, non della colonna
        List<Libro> libri = (genere == null)
                ? repository.findAll(perTitolo)
                : repository.findByGenere(genere, perTitolo);
        return libri.stream().map(mapper::toResponse).toList();
    }

    public LibroResponse dettaglio(String isbn) {
        return repository.findByIsbn(isbn)
                .map(mapper::toResponse)
                .orElseThrow(() -> new LibroNonTrovatoException(isbn));         // l'eccezione di MG5
    }

    public LibroResponse crea(LibroRequest request) {
        if (repository.existsByIsbn(request.isbn())) {
            throw new LibroDuplicatoException(request.isbn());                  // l'eccezione di MG5 → 409
        }
        Libro salvato = repository.save(mapper.toModel(request));               // INSERT: l'entità restituita ha l'id
        return mapper.toResponse(salvato);
    }
}

// mapper/LibroMapper.java — cambiano solo i nomi dei metodi di lettura (getter al posto degli accessor del record)
public LibroResponse toResponse(Libro libro) {
    return new LibroResponse(
            libro.getIsbn(), libro.getTitolo(), libro.getAnno(),
            libro.getGenere(),                                                  // il codice (MG5)
            libro.getGenere().etichetta(),                                      // l'etichetta (MG5)
            libro.getGenere().giorniPrestito());
}
```

| Livello | MG5 → MG6 |
| --- | --- |
| `LibroController` | **invariato** |
| `LibroRequest` | **invariato** |
| `LibroService`, `LibroMapper` | cambiano le chiamate al repository e i getter |
| `LibroRepository` | da classe a interfaccia |
| `Libro` | da record a entità (Tema 1) |

**Dal repository di MG5 a Spring Data**, metodo per metodo (chi riscrive il proprio progetto parte da qui):

| `LibroRepository` di MG5 (mappa) | Spring Data (MG6) | Cosa cambia |
| --- | --- | --- |
| `trovaTutti()` | `findAll()` · `findAll(Sort)` | l'ordinamento passa dallo stream al database |
| `trovaPerIsbn(isbn)` | `findByIsbn(isbn)` | sempre un `Optional`; l'ISBN ora è un campo, la chiave primaria è `id` |
| `inserisci(libro)` (`putIfAbsent`, restituisce `boolean`) | `existsByIsbn` + `save` | il `boolean` diventa l'eccezione `LibroDuplicatoException`; la garanzia è il vincolo `unique` (Avanzato) |
| `salva(libro)` (sostituisce l'oggetto) | `findByIsbn` + `aggiorna(…)` + `save` | si modifica l'entità letta dal database, non si sostituisce |
| `elimina(isbn)` (restituisce `boolean`) | `findByIsbn` + `delete(libro)` | il `404` nasce da `LibroNonTrovatoException` |
| `contaInCorso(utente)` (in `PrestitoRepository`) | `countByUtenteUsernameAndRestituzioneIsNull(username)` | restituisce `long` (Tema 3) |

- I nomi a sinistra li avevamo scelti noi; quelli a destra sono fissi (`findAll`, `save`, `delete`) oppure seguono la regola dei nomi (`findBy…`, `existsBy…`, `countBy…`)
- La classe con la `ConcurrentHashMap` **si cancella**: non resta nulla da riscrivere a mano

- Nessuna classe implementa `LibroRepository`: la genera Spring all'avvio e la inietta nel service, come qualsiasi bean
- `findAll(Sort)` e `findByGenere(…, Sort)` ordinano **nel database**, dove prima il service ordinava con uno stream
- `existsByIsbn` evita di caricare l'intero libro solo per sapere se c'è
- Con `show-sql=true` ogni metodo del repository mostra nel log l'SQL che ha prodotto
- Il service mappa sempre in DTO prima di restituire: il controller non vede mai un'entità (MG5)

#### Intermedio
Cosa mostra: il CRUD completo del service sul database e le query derivate più comuni, con l'SQL che producono.

```java
// repository/LibroRepository.java — altre query derivate
public interface LibroRepository extends JpaRepository<Libro, Long> {

    Optional<Libro> findByIsbn(String isbn);
    boolean existsByIsbn(String isbn);
    List<Libro> findByGenere(Genere genere, Sort ordinamento);

    List<Libro> findByAnnoBetweenOrderByAnnoDesc(int da, int a);                // WHERE anno BETWEEN ? AND ? ORDER BY anno DESC
    List<Libro> findByTitoloContainingIgnoreCase(String parte);                 // WHERE lower(titolo) LIKE lower(?)
    Optional<Libro> findFirstByOrderByAnnoDesc();                               // il più recente: Optional, perché la tabella può essere vuota
    long countByGenere(Genere genere);                                          // SELECT count(*) … WHERE genere = ?
}

// nel LibroService — PUT e DELETE come nel controller finale di MG5
public LibroResponse sostituisci(String isbn, LibroRequest request) {
    if (!isbn.equals(request.isbn())) {
        throw new RichiestaNonValidaException("L'ISBN nell'URL e nel body deve coincidere");
    }
    Libro libro = repository.findByIsbn(isbn)
            .orElseThrow(() -> new LibroNonTrovatoException(isbn));             // 404 se non esiste
    libro.aggiorna(request.titolo(), request.anno(), request.genere());         // si modifica l'entità letta dal database…
    return mapper.toResponse(repository.save(libro));                           // …e si salva: id presente → UPDATE
}

public void elimina(String isbn) {
    Libro libro = repository.findByIsbn(isbn)
            .orElseThrow(() -> new LibroNonTrovatoException(isbn));
    repository.delete(libro);                                                   // DELETE
}
```

```
GET /api/libri?genere=ROMANZO
Hibernate: select l1_0.id, l1_0.anno, l1_0.genere, l1_0.isbn, l1_0.titolo
           from libri l1_0 where l1_0.genere=? order by l1_0.titolo
(estratto indicativo: i nomi degli alias possono variare)
```

- Nel `PUT` si **legge** l'entità esistente e si modificano i suoi campi, invece di salvare l'oggetto arrivato dal client: l'id e i campi non esposti restano quelli del database
- `Optional` per un solo risultato, `List` per più risultati, `long` per un conteggio: il tipo di ritorno dice che cosa aspettarsi
- Le query derivate sono comode finché il nome si legge come una frase; oltre le tre condizioni conviene `@Query` (Tema 4)
- Aggiungere un filtro `?titolo=` all'API è un'estensione **compatibile** (MG5, Tema 3): il service lo supporta già con `findByTitoloContainingIgnoreCase`
- Non si usano per ora le query derivate di cancellazione (`deleteByIsbn`): hanno bisogno di una transazione (Tema 5)
- `DELETE` di un libro che ha prestiti: qui dà ancora `500` perché la chiave esterna lo impedisce; la correzione è nel Tema 3 (Avanzato, punto 4)
- Se manca il tempo: tenere il `PUT` e `DELETE` e lasciare il resto del repository come lettura

#### Avanzato
Cosa mostra: due richieste con lo stesso ISBN nello stesso istante, e come il vincolo `unique` del database ferma la seconda.

```java
// nel LibroService — il controllo è "gentile", il vincolo è la garanzia
public LibroResponse crea(LibroRequest request) {
    if (repository.existsByIsbn(request.isbn())) {                              // 1. messaggio chiaro nel caso normale
        throw new LibroDuplicatoException(request.isbn());
    }
    try {
        Libro salvato = repository.saveAndFlush(mapper.toModel(request));       // 2. forza l'INSERT adesso, così l'errore esce qui
        return mapper.toResponse(salvato);
    } catch (DataIntegrityViolationException e) {                               // 3. due richieste insieme: vince il vincolo unique
        throw new LibroDuplicatoException(request.isbn());
    }
}
```

| Istante | Richiesta A | Richiesta B |
| --- | --- | --- |
| 1 | `existsByIsbn` → `false` | |
| 2 | | `existsByIsbn` → `false` |
| 3 | `INSERT` riuscito | |
| 4 | | `INSERT` → violazione del vincolo `unique` |
| 5 | `201 Created` | `DataIntegrityViolationException` → `409` |

```
# l'errore del database, nel log (indicativo)
Caused by: org.h2.jdbc.JdbcSQLIntegrityConstraintViolationException:
    Unique index or primary key violation: "PUBLIC.UK_…_INDEX_… ON PUBLIC.LIBRI(ISBN NULLS FIRST)"
```

```bash
# due richieste quasi simultanee (Linux/macOS): una deve dare 201 e l'altra 409
seq 2 | xargs -P 2 -I{} curl -s -o /dev/null -w "%{http_code}\n" -X POST http://localhost:8080/api/libri \
     -H "Content-Type: application/json" \
     -d '{"isbn":"978-88-0000-099-9","titolo":"Prova","anno":2020,"genere":"SAGGIO"}'
```

- È lo stesso problema del *check-then-act* di MG1 e di `putIfAbsent` di MG5: il controllo e l'azione non sono un'unica operazione. Qui la garanzia la dà il **database**
- Il controllo con `existsByIsbn` si tiene lo stesso: nel 99% dei casi dà un messaggio più chiaro e non costa un'eccezione
- `saveAndFlush` forza subito la scrittura sul database, così la violazione esce dentro il `try` e non più tardi
- `DataIntegrityViolationException` è l'eccezione di Spring per i vincoli violati (unique, chiave esterna, `NOT NULL`): senza gestirla l'API risponderebbe 500
- Il `GestoreErrori` di MG5 già trasforma `LibroDuplicatoException` in 409: nessun codice nuovo nel controller
- La corsa tra le due richieste non è garantita a ogni tentativo: se il risultato è sempre 201 e poi 409 in sequenza, si ripete con più richieste (`seq 10`)
- Su Windows lo stesso test si fa da due finestre PowerShell, oppure con due richieste da Swagger UI (MG5, Tema 5)
- Se manca il tempo: mostrare solo la tabella degli istanti e lasciare il codice come lettura

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: creare `IscrittoRepository` (interfaccia su `JpaRepository<Iscritto, Long>`) e riscrivere il `IscrittoService` di MG5 in modo che elenco, dettaglio, inserimento, modifica ed eliminazione lavorino sul database, **senza modificare controller e DTO**. Verificare che gli iscritti inseriti restino dopo un riavvio e annotare quali classi hanno richiesto modifiche.

#### Medio
Obiettivo: aggiungere al repository le query derivate per cercare gli iscritti per livello (con ordinamento per nome), per nome parziale senza distinzione di maiuscole e per anno di nascita compreso tra due valori. Aggiungere `countByLivello` e stampare nel log il numero di iscritti per ciascun livello all'avvio. Provare a scrivere male il nome di un metodo (`findByNomme…`) e annotare che cosa succede all'avvio.

#### Difficile
Obiettivo: rendere unica l'email degli iscritti e scrivere un `IscrittoService.crea` con controllo `existsByEmail` e rete di sicurezza per `DataIntegrityViolationException`, che risponde 409 con il formato di errore di MG5. Dimostrare con due richieste simultanee (due terminali o un piccolo script) che una sola va a buon fine, e scrivere in tre righe perché il solo controllo `existsByEmail` non basta.

---

## Tema 3 — Relazioni tra entità: Libro–Autore e Utente–Prestito

### Spiegazione teorica

- Nel database le tabelle sono collegate da **chiavi esterne** (FK); in Java gli oggetti sono collegati da **riferimenti** (`libro.getAutore()`). JPA traduce gli uni negli altri:

| Annotazione | Cardinalità | In BiblioTech | Nel database |
| --- | --- | --- | --- |
| `@ManyToOne` | molti → uno | molti libri hanno un autore | colonna FK `autore_id` nella tabella `libri` |
| `@OneToMany` | uno → molti | un autore ha molti libri | nessuna colonna: è il lato opposto della FK |
| `@OneToOne` | uno → uno | (citata) un utente ha un profilo | FK con vincolo `unique` |
| `@ManyToMany` | molti ↔ molti | (citata, non in programma) | tabella di collegamento |

- **Unidirezionale**: solo un lato conosce l'altro (`Libro` conosce `Autore`). **Bidirezionale**: entrambi si conoscono (`Autore` ha anche la lista dei libri): più comodo da navigare, ma **va tenuto allineato** a mano
- **Owning side** (lato proprietario): il lato che possiede la FK. È l'**unico** che Hibernate guarda per scrivere nel database. In una relazione molti-a-uno è **sempre il lato «molti»** (`Libro`)
- **Inverse side** (lato inverso): il lato con `mappedBy`. Serve solo per **leggere e navigare**

```
Autore  (lato INVERSO)                      Libro  (lato PROPRIETARIO)
@OneToMany(mappedBy = "autore")  ◀──────▶   @ManyToOne
List<Libro> libri;                          @JoinColumn(name = "autore_id")
                                            Autore autore;     ← QUESTO scrive la FK nel database
```

- `mappedBy = "autore"` significa: «la relazione è già mappata dal campo `autore` della classe `Libro`»
- ⚠️ Aggiungere un libro **solo** a `autore.getLibri()` **non salva nulla**: va impostato `libro.setAutore(autore)`. Si usa un **metodo di sincronizzazione** (`aggiungiLibro`) che aggiorna entrambi i lati
- **Caricamento**: `@ManyToOne` è **EAGER** per default (carica subito l'oggetto collegato), `@OneToMany` è **LAZY** (carica solo quando serve). Buona pratica: dichiarare **`LAZY`** esplicitamente su `@ManyToOne`, e caricare insieme solo quando serve (Tema 4)
- Quando il collegamento ha **dati propri** (la scadenza di un prestito, la data di restituzione) non si usa `@ManyToMany`: si crea un'**entità intermedia** con due `@ManyToOne`. È il caso di `Prestito`, che collega `Utente` e `Libro`
- **Cascade** (propagare salvataggio ed eliminazione dal genitore ai figli) serve per le **composizioni**, dove il figlio non ha senso senza il genitore (un ordine e le sue righe). **Non** si usa tra `Libro` e `Autore`: eliminare un libro non deve eliminare l'autore
- Eliminare un genitore che ha figli viola la FK → `DataIntegrityViolationException` → **500** se non gestita. Strade: **bloccare** con un controllo (→ 409), usare cascade se è una composizione, oppure scollegare i figli
- ⚠️ **Mai restituire entità dall'API**: serializzando in JSON un `Autore` → i suoi `libri` → l'`autore` di ogni libro → di nuovo i `libri`… la risposta è un errore. Lo evitano i **DTO di MG5**, ed è uno dei motivi per cui esistono
- Il mapper ora legge anche la relazione: `LibroResponse` guadagna il campo `autore`. È una modifica **compatibile** (MG5, Tema 3): i client esistenti lo ignorano

### Esempi teorici di utilizzo

- **Catalogo con autori**: la pagina di un autore mostra i suoi libri senza scrivere una query a mano
- **Prestito in biblioteca**: un utente prende in prestito più libri, e un libro è stato preso da più utenti nel tempo → entità intermedia `Prestito` con date proprie
- **Ordine con righe** (e-commerce): eliminando l'ordine spariscono le sue righe → cascade, perché le righe non esistono da sole
- **Eliminazione di un autore con libri**: l'applicazione risponde 409 con un messaggio chiaro, invece di un errore del database
- **Profilo utente**: dati anagrafici separati dalle credenziali in una tabella dedicata → `@OneToOne`
- **Etichette e categorie**: un libro con più categorie → `@ManyToMany` (citata, fuori programma)

### Esempi di codice

#### Base
Cosa mostra: la relazione bidirezionale `Autore` 1—N `Libro` con lato proprietario, `mappedBy`, metodo di sincronizzazione e la risposta che guadagna l'autore.

```java
// model/Autore.java
@Entity
@Table(name = "autori")
public class Autore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nome;                                                        // "Umberto Eco"

    @OneToMany(mappedBy = "autore")                                             // lato INVERSO: la FK sta in Libro.autore
    private List<Libro> libri = new ArrayList<>();                              // inizializzata: mai null

    protected Autore() { }

    public Autore(String nome) { this.nome = nome; }

    public void aggiungiLibro(Libro libro) {                                    // tiene allineati i due lati
        libri.add(libro);                                                       // lato in memoria
        libro.setAutore(this);                                                  // lato che SCRIVE la FK nel database
    }

    public Long getId()           { return id; }
    public String getNome()       { return nome; }
    public List<Libro> getLibri() { return libri; }

    @Override
    public String toString() { return "Autore{id=" + id + ", nome=" + nome + "}"; }   // senza la lista dei libri (vedi Avanzato)
}

// in model/Libro.java — si aggiungono il campo e i suoi metodi
@ManyToOne(fetch = FetchType.LAZY)                                              // lato PROPRIETARIO: possiede la FK; LAZY esplicito
@JoinColumn(name = "autore_id")                                                 // colonna autore_id nella tabella libri (può essere NULL)
private Autore autore;

public Autore getAutore()              { return autore; }
public void setAutore(Autore autore)   { this.autore = autore; }

// repository/AutoreRepository.java
public interface AutoreRepository extends JpaRepository<Autore, Long> { }
```

```java
// dto/LibroResponse.java — UN campo in più, in fondo
public record LibroResponse(String isbn, String titolo, int anno, Genere genere,
                            String genereEtichetta, int giorniPrestito,
                            String autore) { }                                  // nuovo: nome dell'autore, o null

// nel LibroMapper
public LibroResponse toResponse(Libro libro) {
    String autore = (libro.getAutore() == null) ? null : libro.getAutore().getNome();   // un libro può non avere l'autore
    return new LibroResponse(libro.getIsbn(), libro.getTitolo(), libro.getAnno(),
            libro.getGenere(), libro.getGenere().etichetta(), libro.getGenere().giorniPrestito(),
            autore);
}
```

```
GET /api/libri/978-88-0000-001-1   →   200 OK
{"isbn":"978-88-0000-001-1","titolo":"Il nome della rosa","anno":1980,"genere":"ROMANZO",
 "genereEtichetta":"Romanzo","giorniPrestito":30,"autore":"Umberto Eco"}
```

- Il lato con `@JoinColumn` è quello che **scrive**; quello con `mappedBy` **legge**
- Nel database la tabella `libri` ha una colonna `autore_id` con una chiave esterna verso `autori`; la tabella `autori` non ha nessuna colonna sui libri
- `aggiungiLibro` evita l'errore classico di aggiornare solo la lista e trovare `autore_id` vuoto nel database
- L'autore è **facoltativo**: un libro creato con `POST /api/libri` (MG5) non ne ha uno, e la risposta mostra `"autore": null`
- Il campo nuovo è in **fondo** alla `LibroResponse` e il client di MG5 continua a funzionare: è la modifica compatibile del Tema 3 di MG5
- Nel codice di oggi il `LibroRequest` **non cambia**: l'autore arriva dai dati di prova. Come si assegna da API, con un campo facoltativo e compatibile, è nell'estensione qui sotto
- `toString()` dell'autore **non** stampa i libri: vedi l'Avanzato

**Estensione facoltativa: assegnare l'autore da API** (modifica compatibile, MG5 Tema 3). Un campo **in fondo** alla richiesta, senza obbligo:

```java
// dto/LibroRequest.java — i quattro campi di MG5 con le stesse validazioni, più uno in fondo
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
        Genere genere,

        Long autoreId) { }                                                      // nuovo e facoltativo: null = libro senza autore, come oggi
```

```java
// nel LibroService.crea (Tema 2): al posto di  repository.save(mapper.toModel(request))
Libro nuovo = mapper.toModel(request);                                          // il mapper usa i soli quattro campi di sempre
if (request.autoreId() != null) {
    Autore autore = autori.findById(request.autoreId())                         // AutoreRepository: nuova dipendenza del service
            .orElseThrow(() -> new AutoreNonTrovatoException(request.autoreId()));   // → 404, come LibroNonTrovatoException
    autore.aggiungiLibro(nuovo);                                                // imposta autore_id (metodo di sincronizzazione)
}
Libro salvato = repository.save(nuovo);
return mapper.toResponse(salvato);
```

```bash
# autoreId = l'id di Umberto Eco nella H2 Console (con i dati di prova è di norma 1)
curl -s -X POST http://localhost:8080/api/libri -H "Content-Type: application/json" \
     -d '{"isbn":"978-88-0000-005-9","titolo":"Baudolino","anno":2000,"genere":"ROMANZO","autoreId":1}'
# → 201, con "autore":"Umberto Eco"      (con "autoreId":999 → 404)
```

- Il campo è **facoltativo**: un client di MG5, che non lo manda, continua a funzionare e riceve `"autore": null`
- Un `autoreId` inesistente dà `404`: meglio di un libro salvato con l'autore vuoto
- Il `PUT` di oggi **ignora** `autoreId` (`aggiorna` non tocca l'autore): va detto ai client, altrimenti credono di averlo cambiato. Cambiare l'autore è un altro caso d'uso
- Il libro creato per la prova resta nel database: si elimina con `DELETE` prima della prova finale del Tema 5
- Se manca il tempo: lasciare l'estensione come lettura

#### Intermedio
Cosa mostra: l'entità intermedia `Prestito` tra `Utente` e `Libro`, i repository con le query derivate che servono alla Facade e il caricamento dei dati iniziali.

```java
// model/Prestito.java — entità intermedia: il collegamento Utente–Libro ha dati propri
@Entity
@Table(name = "prestiti")
public class Prestito {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "libro_id", nullable = false)
    private Libro libro;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utente_id", nullable = false)
    private Utente utente;

    @Column(nullable = false)
    private LocalDate scadenza;

    private LocalDate restituzione;                                             // null = ancora in prestito

    protected Prestito() { }

    private Prestito(Libro libro, Utente utente, LocalDate scadenza) {
        this.libro = libro;
        this.utente = utente;
        this.scadenza = scadenza;
    }

    public static Prestito apri(Libro libro, Utente utente, LocalDate oggi) {   // il factory method di MG1, ora su un'entità
        return new Prestito(libro, utente, oggi.plusDays(libro.getGenere().giorniPrestito()));
    }

    public void restituisci(LocalDate oggi) { this.restituzione = oggi; }

    public Long getId()                { return id; }
    public Libro getLibro()            { return libro; }
    public Utente getUtente()          { return utente; }
    public LocalDate getScadenza()     { return scadenza; }
    public LocalDate getRestituzione() { return restituzione; }
}

// repository/PrestitoRepository.java
public interface PrestitoRepository extends JpaRepository<Prestito, Long> {
    long countByUtenteUsernameAndRestituzioneIsNull(String username);           // prestiti in corso: utente.username = ? AND restituzione IS NULL
}

// repository/UtenteRepository.java
public interface UtenteRepository extends JpaRepository<Utente, Long> {
    Optional<Utente> findByUsername(String username);
}

// mapper/PrestitoMapper.java — la PrestitoResponse di MG5 non cambia
@Component
public class PrestitoMapper {
    public PrestitoResponse toResponse(Prestito prestito) {
        return new PrestitoResponse(prestito.getLibro().getIsbn(), prestito.getLibro().getTitolo(),
                prestito.getUtente().getUsername(), prestito.getScadenza());
    }
}
```

```java
// config/CaricaDatiIniziali.java — dati di prova, caricati UNA volta
@Component
@Profile("!prod")                                                               // MG4: solo in sviluppo
public class CaricaDatiIniziali implements CommandLineRunner {                  // MG3
    private final LibroRepository libri;
    private final AutoreRepository autori;
    private final UtenteRepository utenti;

    // costruttore con le tre dipendenze…

    @Override
    public void run(String... args) {
        if (libri.count() > 0) {
            return;                                                             // il database su file conserva i dati: non si duplicano a ogni avvio
        }
        Autore eco = autori.save(new Autore("Umberto Eco"));
        Autore harari = autori.save(new Autore("Yuval Noah Harari"));
        Autore spiegelman = autori.save(new Autore("Art Spiegelman"));

        Libro rosa = new Libro("978-88-0000-001-1", "Il nome della rosa", 1980, Genere.ROMANZO);
        eco.aggiungiLibro(rosa);                                                // imposta autore_id
        libri.save(rosa);
        Libro sapiens = new Libro("978-88-0000-002-8", "Sapiens", 2011, Genere.SAGGIO);
        harari.aggiungiLibro(sapiens);
        libri.save(sapiens);
        Libro maus = new Libro("978-88-0000-003-5", "Maus", 1986, Genere.FUMETTO);
        spiegelman.aggiungiLibro(maus);
        libri.save(maus);

        utenti.save(new Utente("mrossi", "Mario Rossi"));
        utenti.save(new Utente("lbianchi", "Laura Bianchi"));
    }
}
```

- `Prestito` non è un `@ManyToMany` perché il collegamento ha dati **suoi** (la scadenza, la restituzione): un `@ManyToMany` non può contenerli
- Il costruttore è `private` e c'è il factory method `apri`: la classe resta protetta come in MG1, e JPA usa il costruttore `protected` vuoto
- `countByUtenteUsernameAndRestituzioneIsNull` segue la relazione `utente` → `username` e controlla `restituzione IS NULL`: il prestito è «in corso» finché non ha una data di restituzione
- `PrestitoResponse` e `PrestitoRequest` di MG5 **non cambiano**: il mapper pesca i dati attraversando le relazioni
- Il caricamento con `libri.count() > 0` evita il problema dei duplicati a ogni riavvio, che con un database su file e `ddl-auto=update` colpisce uno script `data.sql`
- Prima si salva l'autore, poi il libro che lo referenzia: senza cascade, Hibernate non salva da solo gli oggetti collegati
- Se manca il tempo: tenere `Prestito` e il repository, e lasciare il caricamento dei dati come file già pronto da copiare

#### Avanzato
Cosa mostra: quattro errori tipici con le relazioni (lato sbagliato, ciclo infinito, eliminazione di un autore con libri, eliminazione di un libro con prestiti) e come si correggono.

```java
// ❌ 1. Si aggiorna solo il lato inverso: nel database non finisce nulla
Autore eco = autori.save(new Autore("Umberto Eco"));
Libro baudolino = new Libro("978-88-0000-009-0", "Baudolino", 2000, Genere.ROMANZO);
eco.getLibri().add(baudolino);                                                  // solo la lista in memoria
libri.save(baudolino);                                                          // INSERT con autore_id = NULL

// ✅ al suo posto, aggiungiLibro() imposta entrambi i lati
eco.aggiungiLibro(baudolino);
libri.save(baudolino);                                                          // INSERT con autore_id = 1
```

```java
// ❌ 2. toString() che stampa entrambi i lati: Autore → Libro → Autore → …
// in Autore:  return "Autore{nome=" + nome + ", libri=" + libri + "}";
// in Libro:   return "Libro{titolo=" + titolo + ", autore=" + autore + "}";
// → StackOverflowError al primo log o al primo debug

// ✅ nei toString() si stampano id e campi semplici, mai le relazioni
// ✅ nelle API non si restituiscono mai le entità: i DTO di MG5 hanno solo i campi che servono
```

```java
// ❌ 3. Eliminare un autore che ha libri: viola la chiave esterna
autori.deleteById(1L);              // DataIntegrityViolationException → 500

// ✅ controllo preventivo → 409 con il formato di errore di MG5
// repository/LibroRepository.java
boolean existsByAutoreId(Long autoreId);                                        // WHERE autore_id = ?

// service/AutoreService.java
public void elimina(Long id) {
    if (libri.existsByAutoreId(id)) {
        throw new AutoreConLibriException(id);                                  // RuntimeException con messaggio chiaro
    }
    autori.deleteById(id);
}

// nel GestoreErrori di MG5: l'eccezione si aggiunge all'elenco dei conflitti
@ExceptionHandler({LibroDuplicatoException.class, LimitePrestitiException.class, AutoreConLibriException.class})
public ProblemDetail conflitto(RuntimeException ex) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
}
```

```java
// ❌ 4. Eliminare un libro che ha dei prestiti: la chiave esterna prestiti.libro_id lo impedisce
libri.delete(rosa);                 // DataIntegrityViolationException → 500: è la prima prova di chi usa l'API

// ✅ stesso schema del punto 3: controllo preventivo → 409
// repository/PrestitoRepository.java
boolean existsByLibroIsbn(String isbn);                                         // WHERE libro.isbn = ?

// exception/LibroInPrestitoException.java
public class LibroInPrestitoException extends RuntimeException {
    public LibroInPrestitoException(String isbn) {
        super("Il libro " + isbn + " ha dei prestiti registrati e non può essere eliminato");
    }
}

// service/LibroService.java — sostituisce l'elimina del Tema 2 (nel costruttore entra anche PrestitoRepository)
public void elimina(String isbn) {
    Libro libro = repository.findByIsbn(isbn)
            .orElseThrow(() -> new LibroNonTrovatoException(isbn));             // 404 se non esiste
    if (prestiti.existsByLibroIsbn(isbn)) {
        throw new LibroInPrestitoException(isbn);                               // 409 con messaggio chiaro
    }
    repository.delete(libro);
}

// nel GestoreErrori di MG5: il quarto conflitto entra nell'elenco, e arriva una rete di sicurezza
@ExceptionHandler({LibroDuplicatoException.class, LimitePrestitiException.class,
                   AutoreConLibriException.class, LibroInPrestitoException.class})
public ProblemDetail conflitto(RuntimeException ex) {                           // invariato, con un'eccezione in più
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
}

@ExceptionHandler(DataIntegrityViolationException.class)                        // vincoli che nessun controllo ha previsto
public ProblemDetail vincolo(DataIntegrityViolationException ex) {
    log.warn("Vincolo violato", ex);                                            // nel log il dettaglio…
    return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
            "L'operazione è in conflitto con altri dati");                      // …al client un messaggio sobrio
}
```

- Nel punto 1 il codice **compila e non dà errori**: l'autore del libro resta vuoto e se ne accorge solo chi guarda il database. È il motivo per cui il metodo di sincronizzazione sta nell'entità
- Nel punto 2 il ciclo si presenta in tre modi: `toString()`, risposta JSON con un'entità, log di debug. Tutti si evitano con la stessa regola: **non stampare né restituire le relazioni**
- Nel punto 3 le strade sono tre: **bloccare** (qui, perché i libri hanno vita propria), **cascade** (solo per composizioni) o **scollegare** (`autore_id` a `null`, possibile perché la colonna lo ammette)
- Il punto 4 è la prima cosa che prova chi usa l'API completa: `DELETE` su un libro prestato. Senza il controllo la risposta è un `500`, con il controllo un `409` che spiega il motivo
- Il controllo conta anche i prestiti **già restituiti**, perché la chiave esterna punta ancora al libro. Per togliere dal catalogo un libro con uno storico si userebbe un campo «non più disponibile» invece della cancellazione (fuori programma)
- La rete `DataIntegrityViolationException` copre ciò che il controllo non vede (un prestito registrato un istante dopo il controllo): il controllo dà il messaggio chiaro, il database la garanzia, come nel Tema 2. Il messaggio è generico perché la stessa eccezione raggruppa anche errori nostri (un `NOT NULL` violato): per questo si scrive nel log
- Se manca il tempo: mostrare solo i punti 1, 3 e 4 (il punto 2 si dice a parole)

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: modellare la relazione bidirezionale **Iscritto 1—N Abbonamento** (lato proprietario su `Abbonamento`, `mappedBy` su `Iscritto`) con un metodo di sincronizzazione. Caricare due iscritti con alcuni abbonamenti all'avvio, guardare la colonna `iscritto_id` nella H2 Console e aggiungere il campo `iscritto` (solo il nome) alla risposta dell'abbonamento, spiegando perché è una modifica compatibile.

#### Medio
Obiettivo: collegare iscritti e corsi con un'**entità intermedia** `Iscrizione` che memorizzi la data di iscrizione e se la lezione di prova è stata usata. Scrivere `IscrizioneRepository` con una query derivata che conta le iscrizioni di un corso. Spiegare in tre righe perché qui non va bene un `@ManyToMany`.

#### Difficile
Obiettivo: gestire l'eliminazione di un `Corso` con iscrizioni. Riprodurre prima l'errore 500, poi implementare la strada «bloccare» con una `CorsoConIscrizioniException` e una risposta 409 nel formato di errore di MG5. Poi provare l'alternativa «scollegare» e confrontare i due comportamenti. Come esperimento, scrivere un `toString()` che stampa entrambi i lati della relazione e annotare l'errore ottenuto.

---

## Tema 4 — `@Query`, `JOIN FETCH` e il problema N+1

### Spiegazione teorica

- Le query derivate dal nome bastano per i casi semplici; quando il nome diventa illeggibile, o serve una condizione sulla relazione, si scrive la query con **`@Query`**
- Il linguaggio è **JPQL** (*Jakarta Persistence Query Language*): simile a SQL, ma lavora su **classi e campi Java**, non su tabelle e colonne

| | SQL | JPQL |
| --- | --- | --- |
| Si scrive su | tabelle e colonne | classi e campi |
| Esempio | `SELECT * FROM libri l JOIN autori a ON l.autore_id = a.id WHERE a.nome = ?` | `SELECT l FROM Libro l WHERE l.autore.nome = :nome` |
| Il join | si scrive con `ON` | segue il **campo** (`l.autore`) |
| Dipende dal database | sì | no: Hibernate traduce nel dialetto giusto |

- **Parametri**: per nome (`:genere` + `@Param("genere")`), più leggibili dei parametri per posizione (`?1`). I valori sono legati in modo sicuro: niente *SQL injection*
- `nativeQuery = true` per scrivere SQL vero: legato al database specifico, **ultima risorsa**
- **Caricamento LAZY** (Tema 3): una relazione `LAZY` non viene letta finché non si usa. Hibernate mette al suo posto un segnaposto (proxy) e va a leggere dal database **al primo accesso**
- **Problema N+1**: 1 query per i libri + **1 query per l'autore di ciascun libro**, quando il mapper li legge uno a uno. Con 100 libri e 100 autori sono 101 query invece di una

```
SELECT … FROM libri               ← 1 query
SELECT … FROM autori WHERE id = ? ← +1 per il primo libro
SELECT … FROM autori WHERE id = ? ← +1 per il secondo libro
SELECT … FROM autori WHERE id = ? ← +1 per il terzo libro      → 1 + N query
```

- Nella pratica le query extra sono **una per ogni autore diverso**: la cache della sessione evita di rileggere lo stesso autore. Non cambia il problema, cambia il conto
- Non dà errori né rallentamenti con 3 libri nell'aula: si vede **nel log**, con `spring.jpa.show-sql=true`, e in produzione con migliaia di righe
- **Soluzione**: leggere i libri **e** gli autori in una sola query
  - **`JOIN FETCH`** nella `@Query`: `SELECT l FROM Libro l LEFT JOIN FETCH l.autore`
  - **`@EntityGraph(attributePaths = "autore")`** su un metodo derivato: stesso risultato senza scrivere JPQL
- `LEFT JOIN FETCH` (non `JOIN FETCH`) quando la relazione è facoltativa: altrimenti i libri **senza autore spariscono** dal risultato
- **`LazyInitializationException`**: accesso a una relazione `LAZY` quando la sessione di Hibernate è già chiusa
  - In Spring Boot spesso **non compare**, perché `spring.jpa.open-in-view` è attivo per default (con un avviso all'avvio): la sessione resta aperta fino alla fine della richiesta. Comodo, ma **nasconde** il problema N+1 e tiene occupata la connessione al database
- Regola per non sbagliare: i dati che il DTO usa si leggono **con la query**, non per caso mentre si mappa

### Esempi teorici di utilizzo

- **Elenco con i dati collegati**: l'elenco dei libri con il nome dell'autore, o l'elenco dei prestiti con titolo e utente: una query con `JOIN FETCH`
- **Ricerca con condizione sulla relazione**: «i libri di un autore il cui nome contiene "eco"» → `@Query` con `l.autore.nome`
- **Report con più condizioni**: «libri recenti di un genere ordinati per anno e titolo» → `@Query` leggibile al posto di un nome di 80 caratteri
- **Un cruscotto lento**: la pagina impiega secondi con 2.000 righe perché fa 2.001 query; con `JOIN FETCH` ne fa una
- **Revisione del log**: prima di consegnare un'API si guarda il log di `GET /api/libri` e si conta quante `SELECT` compaiono
- **Passare a `open-in-view=false`**: la scelta di molti progetti, che costringe a leggere tutto ciò che serve dentro il service

### Esempi di codice

#### Base
Cosa mostra: due `@Query` con parametri per nome, una sulla relazione, e il confronto con l'SQL equivalente.

```java
public interface LibroRepository extends JpaRepository<Libro, Long> {

    // JPQL: lavora su CLASSI e CAMPI Java (Libro, l.anno), non su tabelle e colonne
    @Query("""
           SELECT l FROM Libro l
           WHERE l.genere = :genere AND l.anno >= :dalAnno
           ORDER BY l.anno DESC, l.titolo
           """)
    List<Libro> recentiPerGenere(@Param("genere") Genere genere, @Param("dalAnno") int dalAnno);

    // si naviga la relazione con il punto: l.autore.nome
    @Query("""
           SELECT l FROM Libro l
           WHERE LOWER(l.autore.nome) LIKE LOWER(CONCAT('%', :nome, '%'))
           ORDER BY l.titolo
           """)
    List<Libro> perNomeAutore(@Param("nome") String nome);
}

// nel LibroService
public List<LibroResponse> recenti(Genere genere, int dalAnno) {
    return repository.recentiPerGenere(genere, dalAnno).stream().map(mapper::toResponse).toList();
}
```

```sql
-- ciò che Hibernate esegue per la seconda query (indicativo)
select l1_0.id, l1_0.anno, l1_0.autore_id, l1_0.genere, l1_0.isbn, l1_0.titolo
from libri l1_0
join autori a1_0 on a1_0.id = l1_0.autore_id
where lower(a1_0.nome) like lower(('%'||?||'%'))
order by l1_0.titolo
```

- Nel JPQL compaiono `Libro` e `l.anno` (nomi **Java**); nell'SQL `libri` e `autore_id` (nomi del **database**)
- I parametri `:genere` e `:dalAnno` sono legati ai parametri del metodo con `@Param`
- `l.autore.nome` fa il join da solo: non serve scrivere la condizione `ON`. È un join **interno**: i libri senza autore non compaiono
- I tre apici `"""` (blocco di testo di Java) permettono di scrivere la query su più righe
- Se la query ha una sola condizione semplice, la query derivata è meglio: meno codice e controllata all'avvio

#### Intermedio
Cosa mostra: il problema N+1 riprodotto su `GET /api/libri`, letto nel log, e le due soluzioni.

```
GET /api/libri     (3 libri, 3 autori diversi)  — con findAll(Sort) e il mapper di Tema 3

Hibernate: select l1_0.id, l1_0.anno, l1_0.autore_id, l1_0.genere, l1_0.isbn, l1_0.titolo from libri l1_0 order by l1_0.titolo
Hibernate: select a1_0.id, a1_0.nome from autori a1_0 where a1_0.id=?
Hibernate: select a1_0.id, a1_0.nome from autori a1_0 where a1_0.id=?
Hibernate: select a1_0.id, a1_0.nome from autori a1_0 where a1_0.id=?
(estratto indicativo: 1 query per i libri + 1 per ogni autore → 4 query per 3 libri)
```

```java
// repository/LibroRepository.java

// ✅ Soluzione 1: JOIN FETCH nella query. Libri E autori in UNA sola SELECT
@Query("SELECT l FROM Libro l LEFT JOIN FETCH l.autore ORDER BY l.titolo")      // LEFT: i libri senza autore restano
List<Libro> trovaTuttiConAutore();

// ✅ Soluzione 2: @EntityGraph su un metodo derivato. Stesso risultato, senza JPQL
@EntityGraph(attributePaths = "autore")
List<Libro> findByGenere(Genere genere, Sort ordinamento);

// nel LibroService — l'elenco usa la query che porta anche gli autori
public List<LibroResponse> elenco(Genere genere) {
    List<Libro> libri = (genere == null)
            ? repository.trovaTuttiConAutore()
            : repository.findByGenere(genere, Sort.by("titolo"));               // con @EntityGraph: l'autore è già caricato
    return libri.stream().map(mapper::toResponse).toList();
}
```

```
GET /api/libri     (stessi dati) — dopo la correzione

Hibernate: select l1_0.id, l1_0.anno, a1_0.id, a1_0.nome, l1_0.genere, l1_0.isbn, l1_0.titolo
           from libri l1_0 left join autori a1_0 on a1_0.id = l1_0.autore_id order by l1_0.titolo
(estratto indicativo: 1 query sola, qualunque sia il numero di libri)
```

- La **risposta JSON è identica** prima e dopo: il problema non si vede dal client, solo dal log (e dai tempi con molti dati)
- Con 100 libri di 100 autori diversi si passa da 101 query a **1**
- Il `JOIN FETCH` va nella query che serve al DTO: è la query a decidere **quali dati** si leggono, non il mapper per caso
- `@EntityGraph(attributePaths = "autore")` si legge come «per questo metodo carica anche `autore`»
- Per accorgersene in un progetto vero: `spring.jpa.show-sql=true` in sviluppo e il **conto delle `SELECT`** dopo ogni chiamata nuova
- Un `FetchType.EAGER` sulla relazione **non è una soluzione**: carica sempre, anche quando non serve, e può produrre lo stesso N+1 in altre query
- Se manca il tempo: tenere il log prima e dopo e la sola soluzione `JOIN FETCH`

#### Avanzato
Cosa mostra: `open-in-view=false`, la `LazyInitializationException` che ne esce e le due strade per correggerla.

```properties
# application.properties — la sessione di Hibernate si chiude alla fine del service, non della richiesta
spring.jpa.open-in-view=false
```

```
# senza JOIN FETCH e senza transazione, con open-in-view=false
GET /api/libri   →   500 Internal Server Error
org.hibernate.LazyInitializationException:
    Could not initialize proxy [it.bibliotech.model.Autore#1] - no session
        at it.bibliotech.mapper.LibroMapper.toResponse(LibroMapper.java:21)
(testo indicativo: il messaggio esatto dipende dalla versione di Hibernate)
```

```java
// ✅ Strada 1 — la più semplice: la query porta i dati che il DTO usa (Tema 4 Intermedio)
List<Libro> libri = repository.trovaTuttiConAutore();                           // autore già letto: il mapper non accede più al database

// ✅ Strada 2 — la sessione resta aperta per tutta la durata del metodo (Tema 5)
@Transactional(readOnly = true)
public List<LibroResponse> elenco(Genere genere) {
    return repository.findAll(Sort.by("titolo")).stream()
            .map(mapper::toResponse)                                            // gli accessi LAZY funzionano, ma restano N+1
            .toList();
}
```

| Impostazione | Con accesso LAZY nel mapper | Che cosa succede davvero |
| --- | --- | --- |
| `open-in-view=true` (default) | funziona | N+1 **nascosto**, connessione occupata fino alla risposta |
| `open-in-view=false` senza transazione | `LazyInitializationException` | il problema è **evidente** subito |
| `open-in-view=false` + `JOIN FETCH` | funziona | 1 query, nessuna sorpresa |

- Con `open-in-view=false` l'errore compare **alla prima prova**, in sviluppo: è meglio dell'N+1 che resta nascosto per mesi
- In MG5 il **mapping sta nel service**, non nel controller: per questo `open-in-view=false` è possibile. Se il mapping fosse nel controller, la sessione sarebbe già chiusa
- La strada 2 elimina l'errore ma **non il N+1**: il caricamento riprende un autore per volta. Per un elenco la strada giusta è la 1
- ⚠️ Con la **paginazione** (MG9) un `JOIN FETCH` su una relazione **«a molti»** (una lista) porta Hibernate a paginare **in memoria**, con un avviso nel log. Su un `@ManyToOne` come `autore` non c'è problema
- Se manca il tempo: tenere solo la tabella e dire a voce quale strada si sceglie

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: scrivere in `AbbonamentoRepository` una `@Query` JPQL con parametro per nome che restituisce gli abbonamenti di un iscritto non ancora scaduti (`scadenza >= :oggi`), ordinati per scadenza. Scriverne poi la versione in SQL e annotare almeno tre differenze di sintassi.

#### Medio
Obiettivo: esporre `GET /api/abbonamenti` con il nome dell'iscritto nella risposta. Caricare 5 iscritti con abbonamenti, attivare `show-sql` e **contare le `SELECT`** del log. Correggere con `JOIN FETCH` o `@EntityGraph`, ricontare e compilare una tabella «prima / dopo» con il numero di query. Verificare che la risposta JSON non sia cambiata.

#### Difficile
Obiettivo: impostare `spring.jpa.open-in-view=false` e riprodurre la `LazyInitializationException` sull'elenco degli abbonamenti. Correggerla in due modi (la query con `JOIN FETCH` e `@Transactional(readOnly = true)` sul service) e spiegare in cinque righe quale dei due lascia il problema N+1 e quale lo risolve. Verificare poi che gli iscritti **senza abbonamenti** restino nel risultato di un `LEFT JOIN FETCH` e spariscano con un `JOIN FETCH` semplice.

---

## Tema 5 — `@Transactional` e il pattern Proxy

### Spiegazione teorica

- **Transazione**: un gruppo di operazioni che riescono **tutte** o **nessuna**. Registrare un prestito significa creare il record e inviare la notifica: se la seconda fallisce, la prima va annullata
- `@Transactional` sul metodo del **service** (o della Facade): Spring **apre** la transazione all'inizio del metodo e la **chiude** alla fine
  - fine normale → **commit** (le modifiche diventano definitive)
  - `RuntimeException` (o `Error`) → **rollback** (tutto annullato)
  - ⚠️ eccezione **checked** (come `IOException`) → **commit** di default; per annullare serve `@Transactional(rollbackFor = …)`
- `@Transactional(readOnly = true)`: per i metodi che **solo leggono**; segnala a Spring e a Hibernate che non ci saranno scritture
- Dove si mette: sul **service o sulla Facade**, cioè dove inizia il **caso d'uso**. Non sul controller, non sull'entità, non sul repository
- I metodi di `JpaRepository` sono già transazionali **uno per uno**: `@Transactional` sul service serve a rendere atomiche **più operazioni insieme**
- Schema comune: `@Transactional(readOnly = true)` sulla **classe** + `@Transactional` sui metodi che **scrivono** (che lo sovrascrivono)
- ⚠️ L'import giusto è `org.springframework.transaction.annotation.Transactional` (ha `readOnly` e `rollbackFor`). Esiste anche `jakarta.transaction.Transactional` con attributi diversi: l'IDE le propone entrambe
- Dentro la transazione le entità lette sono **managed**: Hibernate le tiene d'occhio e, a fine transazione, scrive da solo le modifiche (**dirty checking**). Per questo, in un metodo `@Transactional`, dopo `prestito.restituisci(oggi)` non serve nessun `save()`
- Le entità lette **fuori** da una transazione sono **detached**: le loro modifiche non vengono più seguite
- **Proxy** (pattern): un oggetto che sta **davanti** a un altro, con la **stessa interfaccia**, e aggiunge un comportamento prima e dopo la chiamata, senza che chi chiama se ne accorga

```
Controller ──▶ [ PROXY ]               ──▶ PrestitoFacade (l'oggetto vero)
               1. BEGIN
               2. chiama il metodo vero
               3. COMMIT, oppure ROLLBACK se c'è un'eccezione
```

- È quello che fa Spring con `@Transactional`: all'avvio sostituisce il bean con un **proxy** (di norma una sottoclasse generata a runtime). Il controller crede di parlare con la Facade e parla con il proxy
- Anche i **repository** di Spring Data sono proxy: la classe che implementa `LibroRepository` non l'ha scritta nessuno, la genera Spring
- Conseguenze, da ricordare:
  - ⚠️ **chiamata dall'interno della stessa classe** (`this.metodo()`): non passa dal proxy, quindi l'annotazione è **ignorata**
  - la classe e i metodi `@Transactional` non possono essere `final` né `private`
  - la regola `RuntimeException` → rollback, checked → commit vale perché la decide il proxy
- Il **Proxy** si confronta con lo **Strategy** di MG4: lo Strategy sceglie *quale* comportamento usare, il Proxy aggiunge un comportamento *intorno* a quello esistente. Nell'Intermedio si ritroverà come AOP

### Esempi teorici di utilizzo

- **Prestito in biblioteca**: creazione del prestito e invio della notifica come un'unica operazione
- **Bonifico bancario**: addebito e accredito riescono insieme o non succede nulla
- **Ordine con scarico di magazzino**: se manca un articolo, tutto l'ordine si annulla
- **Report in sola lettura**: `readOnly = true` per tutti i metodi di consultazione di un service
- **Aggiornamento di un campo**: `restituisci(oggi)` su un'entità letta nella stessa transazione, senza `save()`
- **Servizio che chiama un altro metodo transazionale della stessa classe**: l'annotazione sul secondo metodo non fa nulla e il dato resta a metà

### Esempi di codice

#### Base
Cosa mostra: la Facade `registra` di MG5, ora sul database e con `@Transactional`; se la notifica fallisce, il prestito sparisce.

```java
// facade/PrestitoFacade.java — il caso d'uso «registra un prestito» (MG5), ora sul database
@Service
public class PrestitoFacade {
    private final LibroRepository libri;
    private final UtenteRepository utenti;
    private final PrestitoRepository prestiti;
    private final RegolePrestitoService regole;                                 // MG4
    private final NotificaService notifiche;                                    // MG3
    private final PrestitoMapper mapper;
    private final Clock clock;                                                  // MG4

    // costruttore con le sette dipendenze…

    @Transactional                                                              // tutto il metodo è UNA transazione: tutto o niente
    public Optional<PrestitoResponse> registra(PrestitoRequest request) {
        Optional<Libro> libro = libri.findByIsbn(request.isbn());
        if (libro.isEmpty()) {
            return Optional.empty();                                            // libro inesistente → 404 nel controller
        }
        Utente utente = utenti.findByUsername(request.utente())
                .orElseThrow(() -> new UtenteNonTrovatoException(request.utente()));
        long inCorso = prestiti.countByUtenteUsernameAndRestituzioneIsNull(request.utente());
        if (!regole.puoPrendereAltriLibri(Math.toIntExact(inCorso))) {
            throw new LimitePrestitiException("Limite di prestiti raggiunto");  // → 409 (MG5)
        }
        Prestito prestito = prestiti.save(Prestito.apri(libro.get(), utente, LocalDate.now(clock)));   // INSERT
        notifiche.invia("Prestito registrato: " + libro.get().getTitolo());     // se lancia una RuntimeException → ROLLBACK dell'INSERT
        return Optional.of(mapper.toResponse(prestito));
    }
}
```

**Come far fallire la notifica** (solo per la prova, da togliere subito dopo). `NotificaService` è l'interfaccia di MG4; in sviluppo la implementa `ConsoleNotificaService`:

```java
// service/ConsoleNotificaService.java — SOLO PER LA PROVA DI ROLLBACK
@Override
public void invia(String messaggio) {
    System.out.println("🖥️ [simulato] " + messaggio);
    throw new IllegalStateException("Notifica non inviata (prova di rollback)");      // RuntimeException → rollback
}
```

1. Con `@Transactional` sulla Facade: `POST /api/prestiti` con `mrossi` e `978-88-0000-001-1` → `500`; nella H2 Console `SELECT * FROM prestiti;` → **nessuna riga**
2. Si commenta `@Transactional`, si riavvia, stessa richiesta → `500`; `SELECT * FROM prestiti;` → **una riga**
3. Si toglie il `throw`, si rimette `@Transactional` e si elimina la riga rimasta con `DELETE FROM prestiti;` dalla H2 Console

- Il `500` è la risposta che il `GestoreErrori` di MG5 dà alle eccezioni non previste: nel log compare lo stack trace, al client solo «Errore interno»
- Con il profilo `prod` `ConsoleNotificaService` non esiste (`@Profile("!prod")`): la prova si fa in sviluppo

```
Con @Transactional, e notifiche.invia(…) che lancia un'eccezione:
POST /api/prestiti  {"isbn":"978-88-0000-001-1","utente":"mrossi"}   →   500
SELECT * FROM PRESTITI;      →   nessuna riga: l'INSERT è stato annullato

Senza @Transactional, stessa eccezione:
POST /api/prestiti  {"isbn":"978-88-0000-001-1","utente":"mrossi"}   →   500
SELECT * FROM PRESTITI;      →   1 riga: il prestito esiste, ma l'utente non ha ricevuto nessuna notifica
```

- L'unica riga che cambia tra le due situazioni è `@Transactional`: provare, guardare nella H2 Console, rimettere
- `UtenteNonTrovatoException` è una `RuntimeException` come `LibroNonTrovatoException`: nel `GestoreErrori` di MG5 si aggiunge all'elenco dei 404
- `Math.toIntExact(long)` converte il conteggio nel tipo che `RegolePrestitoService` (MG4) già usa
- La Facade tiene dentro la transazione **tutta** la sequenza: lettura, controllo del limite, scrittura e notifica
- ⚠️ La notifica dentro la transazione ha un limite: se il **commit** fallisse dopo l'invio, il messaggio sarebbe già partito. Per le azioni verso l'esterno esiste un modo più robusto (eventi dopo il commit), che si vedrà nell'Intermedio
- L'eccezione dopo il `save` annulla l'`INSERT` nel database; non annulla invece ciò che è fuori dal database (un messaggio già inviato, un file già scritto)

**Prova finale del traguardo «API completa con database»** (circa 10 minuti, ognuno sul proprio progetto). Con l'applicazione avviata e il database contenente **solo i dati di prova**, ogni riga deve dare l'esito atteso:

| # | Richiesta | Esito atteso | Da controllare |
| --- | --- | --- | --- |
| 1 | `GET /api/libri` | `200` | 3 libri, ciascuno con il campo `autore` |
| 2 | `GET /api/libri?genere=ROMANZO` | `200` | solo i romanzi, in ordine di titolo |
| 3 | `GET /api/libri/978-88-0000-999-9` | `404` | errore nel formato di MG5 (`ProblemDetail`) |
| 4 | `POST /api/libri` con ISBN `978-88-0000-004-2` | `201` | header `Location`; `"autore": null` |
| 5 | la stessa `POST` ripetuta | `409` | nessuna riga in più nella tabella `libri` |
| 6 | `PUT /api/libri/978-88-0000-004-2` con un titolo diverso | `200` | nella H2 Console la stessa riga, con lo stesso `id` |
| 7 | `POST /api/prestiti` con `{"isbn":"978-88-0000-001-1","utente":"mrossi"}` | `201` | una riga in `prestiti`, scadenza = oggi + 30 giorni |
| 8 | `POST /api/prestiti` con l'utente `nessuno` | `404` | nessuna riga nuova in `prestiti` |
| 9 | `DELETE /api/libri/978-88-0000-001-1` | `409` | il libro ha un prestito (Tema 3, Avanzato) |
| 10 | `DELETE /api/libri/978-88-0000-004-2` | `204` | la riga è sparita da `libri` |
| 11 | **riavvio** dell'applicazione, poi `GET /api/libri` | `200` | gli stessi 3 libri e 1 prestito: i dati restano e i dati di prova non si duplicano |

```bash
# riga 4 (le altre righe sono variazioni dello stesso comando)
curl -i -X POST http://localhost:8080/api/libri -H "Content-Type: application/json" \
     -d '{"isbn":"978-88-0000-004-2","titolo":"Prova","anno":2020,"genere":"SAGGIO"}'
```

- Il traguardo è raggiunto quando le 11 righe tornano. Una riga che non torna si annota con richiesta, esito ottenuto e riga di log: è il punto di partenza della lezione dopo la pausa
- Le righe 9 e 11 dicono se il database fa il suo lavoro: la chiave esterna che protegge il libro e i dati che sopravvivono al riavvio
- Ripetendo la riga 7 oltre `maxLibri` (MG4) la risposta diventa `409`: il limite di prestiti ora è contato sul database
- Le prove delle pagine precedenti lasciano righe nel database (rollback, autore da API): prima della prova finale si ripulisce dalla H2 Console, oppure si ferma l'applicazione, si cancella la cartella `data/` e si riparte con i dati di prova
- Su Windows le stesse richieste si fanno da Swagger UI (MG5, Tema 5) o da un file `.http` dell'IDE

#### Intermedio
Cosa mostra: le regole di rollback (eccezione checked), il dirty checking senza `save()` e lo schema con `readOnly` sulla classe.

```java
// ❌ Eccezione CHECKED: la transazione fa COMMIT, e il prestito resta anche se la scrittura del registro è fallita
@Transactional
public Prestito registraConRegistro(PrestitoRequest request) throws IOException {
    Prestito prestito = prestiti.save(creaPrestito(request));
    registroCartaceo.scrivi(prestito);                                          // lancia IOException (checked) → nessun rollback!
    return prestito;
}

// ✅ Si chiede esplicitamente il rollback anche per questa eccezione
@Transactional(rollbackFor = IOException.class)
public Prestito registraConRegistro(PrestitoRequest request) throws IOException {
    // …stesso corpo
}
```

```java
// Dirty checking: nella transazione l'entità è MANAGED, e le modifiche si scrivono da sole
@Transactional
public PrestitoResponse restituisci(Long prestitoId) {
    Prestito prestito = prestiti.findById(prestitoId)
            .orElseThrow(() -> new PrestitoNonTrovatoException(prestitoId));
    prestito.restituisci(LocalDate.now(clock));                                 // modifica l'oggetto…
    return mapper.toResponse(prestito);                                         // …nessun save(): a fine metodo Hibernate scrive l'UPDATE
}
```

```java
// Schema comune: sola lettura per default, scrittura solo dove serve
@Service
@Transactional(readOnly = true)                                                 // tutti i metodi sono di sola lettura…
public class LibroService {

    public List<LibroResponse> elenco(Genere genere) { … }                      // …lettura: eredita readOnly
    public LibroResponse dettaglio(String isbn)      { … }

    @Transactional                                                              // …i metodi che scrivono lo sovrascrivono
    public LibroResponse crea(LibroRequest request)  { … }

    @Transactional
    public LibroResponse sostituisci(String isbn, LibroRequest request) { … }

    @Transactional
    public void elimina(String isbn)                 { … }
}
```

| Eccezione lanciata dal metodo | Esito di default | Per cambiarlo |
| --- | --- | --- |
| `RuntimeException` (anche le nostre) | **rollback** | — |
| `Error` | **rollback** | — |
| Eccezione **checked** (`IOException`) | **commit** | `rollbackFor = IOException.class` |
| Nessuna | **commit** | — |

- Il comportamento sulle eccezioni checked è la trappola più comune: il codice «sembra» transazionale e il dato resta a metà
- `restituisci` funziona **solo** perché dentro la transazione: se l'`@Transactional` mancasse, la modifica andrebbe persa senza errori
- Con `readOnly = true` sulla classe, un nuovo metodo di **sola lettura** non richiede nessuna annotazione; chi scrive deve ricordarsi di aggiungerla
- Un `UPDATE` è scritto **a fine metodo**, non alla riga della modifica: nel log compare al momento del commit
- Con `open-in-view=false` (Tema 4) `@Transactional(readOnly = true)` sul service mantiene la sessione aperta mentre il mapper legge le relazioni
- Se manca il tempo: tenere la tabella delle eccezioni e il dirty checking

#### Avanzato
Cosa mostra: il Proxy scritto a mano in Java, senza Spring, con il rollback e la trappola della chiamata dall'interno.

```java
// Il nostro @Transactional in miniatura
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface Transazionale { }

interface PrestitoOperazioni {                                                  // il proxy ha bisogno di un'interfaccia
    void registra(String isbn);
    void registraTutti(List<String> elenco);
}

class PrestitoOperazioniReali implements PrestitoOperazioni {

    @Override
    @Transazionale                                                              // solo questo metodo è transazionale
    public void registra(String isbn) {
        System.out.println("   salvo il prestito di " + isbn);
        if (isbn.equals("ERRORE")) {
            throw new IllegalStateException("notifica non inviata");
        }
    }

    @Override                                                                   // nessuna annotazione
    public void registraTutti(List<String> elenco) {
        for (String isbn : elenco) {
            this.registra(isbn);                                                // chiamata dall'interno: NON passa dal proxy
        }
    }
}

// Il proxy: stessa interfaccia, in più apre e chiude la transazione sui metodi annotati
// (metodo statico della classe ProvaProxy; import da java.lang.reflect: Proxy, Method, InvocationHandler, InvocationTargetException)
static PrestitoOperazioni conTransazione(PrestitoOperazioni reale) {
    InvocationHandler gestore = (proxy, metodo, argomenti) -> {
        Method sulReale = reale.getClass().getMethod(metodo.getName(), metodo.getParameterTypes());
        if (!sulReale.isAnnotationPresent(Transazionale.class)) {
            try {
                return metodo.invoke(reale, argomenti);                         // niente annotazione: passa e basta
            } catch (InvocationTargetException e) {
                throw e.getCause();
            }
        }
        System.out.println("BEGIN        (" + metodo.getName() + ")");
        try {
            Object risultato = metodo.invoke(reale, argomenti);
            System.out.println("COMMIT");
            return risultato;
        } catch (InvocationTargetException e) {
            System.out.println("ROLLBACK     (" + e.getCause().getMessage() + ")");
            throw e.getCause();
        }
    };
    return (PrestitoOperazioni) Proxy.newProxyInstance(
            PrestitoOperazioni.class.getClassLoader(), new Class<?>[]{PrestitoOperazioni.class}, gestore);
}

// main: PrestitoOperazioni facade = conTransazione(new PrestitoOperazioniReali());
//       facade.registra("978-88-0000-001-1");        facade.registra("ERRORE");        facade.registraTutti(List.of("A", "ERRORE"));
```

```
1) chiamata riuscita
BEGIN        (registra)
   salvo il prestito di 978-88-0000-001-1
COMMIT
2) chiamata con errore
BEGIN        (registra)
   salvo il prestito di ERRORE
ROLLBACK     (notifica non inviata)
   l'eccezione arriva al chiamante: notifica non inviata
3) autochiamata: registraTutti chiama this.registra
   salvo il prestito di A
   salvo il prestito di ERRORE
   eccezione: notifica non inviata (il prestito di A resta salvato)
```

```java
// ✅ Come si corregge la trappola della chiamata dall'interno (in Spring)
// 1. si mette @Transactional sul metodo che inizia il caso d'uso (registraTutti)…
@Transactional
public void registraTutti(List<String> elenco) { … }

// 2. …oppure si sposta il metodo transazionale in UN ALTRO bean e lo si chiama da fuori
@Service
class RegistroPrestiti {                                                        // un bean separato: la chiamata passa dal proxy
    @Transactional public void registra(String isbn) { … }
}
```

- L'output è **reale**: lo si ottiene compilando e lanciando il programma con un normale JDK, senza Spring
- Il punto 3 è la trappola vera: dall'esterno si chiama `registraTutti` (nessuna annotazione) e dentro `this.registra` salta il proxy. **Nessun** `BEGIN`, nessun `ROLLBACK`, il prestito di `A` resta salvato
- Spring fa la stessa cosa, con più accortezze: crea il proxy all'avvio (per default come sottoclasse della Facade), legge `@Transactional` e collega il metodo alla transazione del database
- `PrestitoFacade` e `LibroRepository` sono proxy. Se un metodo `@Transactional` sembra non funzionare, la prima domanda è: **la chiamata arriva da fuori del bean?**
- Il pattern Proxy è lo stesso dietro altre annotazioni che nell'Intermedio vedremo con AOP (`@Cacheable`, `@Retryable`)
- Per chi va più veloce (fuori programma): `@ManyToMany` con `Set` e tabella di collegamento; il lock ottimistico con un campo `@Version` (due modifiche contemporanee → 409); Spring Data per MongoDB e Redis in una panoramica di 10 minuti
- Se manca il tempo: mostrare il pattern a schema e l'output, senza il codice del proxy

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: scrivere `IscrizioneFacade.iscrivi(corsoId, iscrittoId)` con `@Transactional`: crea l'`Iscrizione` e decrementa i posti disponibili del corso, rifiutando l'operazione se i posti sono finiti. Verificare nella H2 Console che, quando il metodo lancia un'eccezione **dopo** il decremento, i posti non cambiano. Poi togliere `@Transactional` e osservare la differenza.

#### Medio
Obiettivo: aggiungere alla Facade la scrittura di una riga in un file di registro (`java.io.IOException`, eccezione checked) e dimostrare che con `@Transactional` semplice l'iscrizione resta salvata anche se la scrittura fallisce. Correggere con `rollbackFor`. Poi scrivere `rinnova(abbonamentoId)`, che sposta la scadenza **senza** chiamare `save()`, e spiegare perché funziona solo dentro la transazione.

#### Difficile
Obiettivo: creare un metodo `iscriviGruppo(corsoId, List<Long> iscrittiIds)` che chiama `this.iscrivi(…)` per ognuno e dimostrare, con un iscritto inesistente a metà elenco, che gli iscritti precedenti restano salvati. Correggere in **due modi** (annotazione sul metodo esterno, oppure bean separato) e spiegare in cinque righe con il disegno del Proxy perché la prima versione non funzionava. Verificare che la classe dell'oggetto iniettato nel controller **non** sia la tua (`facade.getClass()` stampato all'avvio).
