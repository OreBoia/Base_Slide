# ApplicationContext, bean e architettura a livelli (Base · MG4)

Corso Java e Spring Boot Base (EXP_DATLAS_024) · Java 25 LTS · Spring Boot 4.1.2 (Spring Framework 7) · Maven · Progetto fil rouge: *BiblioTech*

Quattro temi, ciascuno con i 4 blocchi: ApplicationContext, bean, ciclo di vita e scope; stereotipi e architettura a livelli; più implementazioni (Strategy con `@Primary`, `@Qualifier`, `@Profile`, `@Bean`); configurazione (`@Value`, `@ConfigurationProperties`, profili). Principio della mezza giornata: **Single Responsibility** (ogni livello, ogni classe una responsabilità), con **Layered Architecture**, **Strategy** e il **Singleton gestito dal container** come pattern.

Collegamento con MG2 e MG3: in MG2 le regole di multa erano lambda scelte da una `Map`; in MG3 `@Component` creava i bean e il costruttore li riceveva. Oggi diventano classi gestite da Spring e scelte da Spring, e BiblioTech prende la sua forma a tre livelli.

---

## Tema 1 — ApplicationContext, bean, ciclo di vita e scope

### Spiegazione teorica

- L'**ApplicationContext** è il *container* di Spring: crea i bean, li collega tra loro (Dependency Injection) e li tiene finché l'applicazione gira
- `SpringApplication.run(...)` lo avvia e lo **restituisce**
- Esiste anche la `BeanFactory`, il contenitore di base: l'`ApplicationContext` la estende aggiungendo proprietà, profili ed eventi. Nel codice di tutti i giorni si usa sempre l'`ApplicationContext`
- Un **bean** è un oggetto creato e gestito dal container. Non ogni oggetto è un bean: `Libro` e `Prestito` si creano con `new` (MG3), service e controller li crea Spring
- Un bean nasce in due modi:
  - **scansione**: la classe ha `@Component` (o uno stereotipo) ed è nel package radice o sotto
  - **dichiarazione**: un metodo `@Bean` dentro una classe `@Configuration` (si vede nel Tema 3)
- Ogni bean ha un **nome**: di default il nome della classe con l'iniziale minuscola (`PrestitoService` → `prestitoService`); si può scegliere con `@Component("sms")`
- Cosa succede all'avvio: Spring scansiona le classi → registra le *definizioni* dei bean → crea i **singleton** nell'ordine delle dipendenze → li inietta → chiama i metodi di inizializzazione → esegue i `CommandLineRunner`
- **Ciclo di vita** di un bean:

| Fase | Cosa succede |
| --- | --- |
| 1. Costruttore | Spring crea l'oggetto, passando le dipendenze |
| 2. Iniezione | Le dipendenze sono già arrivate dal costruttore |
| 3. `@PostConstruct` | Metodo eseguito **dopo** la creazione: qui si prepara il bean (caricare dati, aprire una risorsa) |
| 4. Uso | Il bean lavora finché l'applicazione gira |
| 5. `@PreDestroy` | Metodo eseguito allo **spegnimento**: qui si rilascia ciò che si è aperto |

- Perché `@PostConstruct` e non il costruttore: nel costruttore si ricevono le dipendenze; il lavoro che le usa va in `@PostConstruct`, quando il bean è completo
- `@PreDestroy` gira solo con uno spegnimento *ordinato* (Ctrl+C, pulsante Stop dell'IDE, `ctx.close()`): se il processo viene ucciso, non viene eseguito
- Lo **scope** dice quante istanze esistono:

| Scope | Istanze | Quando |
| --- | --- | --- |
| `singleton` (default) | **una per container**, creata all'avvio | service, repository, controller |
| `prototype` | **una nuova** ogni volta che il bean viene richiesto | oggetti con stato proprio, di breve vita |
| `request`, `session` | una per richiesta HTTP / per sessione | solo applicazioni web (non nel corso) |

- Il **singleton di Spring non è il pattern Singleton** del GoF: la classe non vieta altre istanze (niente costruttore privato né `getInstance()`), è una classe normale e **il container ne crea una sola**. Si ottiene lo stesso vantaggio (un'istanza condivisa) senza stato globale nascosto
- Conseguenza importante: il singleton è **condiviso da tutte le richieste**, che girano su thread diversi (MG1). Un bean singleton non deve avere campi modificabili legati a una richiesta: i service sono **stateless**
- Per i bean `prototype` Spring li crea ma poi non li gestisce più: `@PreDestroy` **non** viene chiamato
- **Fail-fast**: poiché i singleton nascono all'avvio, un bean mal configurato fa fallire l'avvio, non la prima richiesta di un utente
- `ctx.getBean(...)` serve a *guardare* il container (demo, test): nel codice applicativo si usa l'iniezione dal costruttore

### Esempi teorici di utilizzo

- **Service condiviso**: un solo `PrestitoService` serve tutte le richieste contemporanee, perché non conserva dati di una richiesta
- **Caricare dati all'avvio**: un bean che legge il catalogo iniziale in `@PostConstruct`, così è pronto prima della prima richiesta
- **Rilasciare risorse**: chiudere un file, una connessione o un pool in `@PreDestroy` quando l'applicazione si spegne
- **Oggetto con stato per ogni uso**: una ricevuta da costruire e consegnare è `prototype`, perché ogni prestito ha la sua
- **Capire perché un bean non c'è**: elencare i bean del container, o aprire `/actuator/beans` con Actuator
- **Errore subito, non in produzione**: una dipendenza mancante impedisce l'avvio, e lo si scopre in sviluppo

### Esempi di codice

#### Base
Cosa mostra: guardare il container, cioè quali bean ci sono e che sono singleton.

```java
@SpringBootApplication
public class BibliotecaApplication {

    public static void main(String[] args) {
        ConfigurableApplicationContext ctx =
                SpringApplication.run(BibliotecaApplication.class, args);   // run() restituisce il container

        PrestitoService a = ctx.getBean(PrestitoService.class);             // chiedo il bean per tipo
        PrestitoService b = ctx.getBean(PrestitoService.class);
        System.out.println(a == b);                                         // true: la stessa istanza

        for (String nome : ctx.getBeanDefinitionNames()) {                  // tutti i nomi dei bean
            Class<?> tipo = ctx.getType(nome);
            if (tipo != null && tipo.getPackageName().startsWith("it.corso.biblioteca")) {   // solo i nostri
                System.out.printf("%-24s → %s%n", nome, tipo.getName());
            }
        }
    }
}
```

```
true
bibliotecaApplication    → it.corso.biblioteca.BibliotecaApplication
emailNotificaService     → it.corso.biblioteca.service.EmailNotificaService
prestitoService          → it.corso.biblioteca.service.PrestitoService
avvioDemo                → it.corso.biblioteca.AvvioDemo
```

- `a == b` è `true`: Spring consegna sempre la **stessa** istanza (scope singleton)
- I nomi sono quelli di default: nome della classe con l'iniziale minuscola
- Il container contiene anche centinaia di bean di Spring Boot: si filtra per package per vedere solo i propri
- Qui `getBean` serve solo a mostrare il container; nel codice vero si usa il costruttore (MG3)
- L'ordine dei nomi può variare da un avvio all'altro

#### Intermedio
Cosa mostra: il ciclo di vita di un bean, con `@PostConstruct` e `@PreDestroy`.

```java
// repository/CatalogoLibri.java
@Component
public class CatalogoLibri {
    private final List<Libro> libri = new ArrayList<>();

    public CatalogoLibri() {
        System.out.println("CatalogoLibri: creato");                          // 1. costruttore
    }

    @PostConstruct                                                            // 3. dopo la creazione
    void carica() {
        libri.add(new Libro("978-88-0000-001-1", "Il nome della rosa", 1980, Genere.ROMANZO));
        libri.add(new Libro("978-88-0000-002-8", "Sapiens", 2011, Genere.SAGGIO));
        libri.add(new Libro("978-88-0000-003-5", "Maus", 1986, Genere.FUMETTO));
        System.out.println("CatalogoLibri: pronto con " + libri.size() + " libri");
    }

    @PreDestroy                                                               // 5. allo spegnimento
    void chiudi() {
        System.out.println("CatalogoLibri: chiuso");
    }

    public int conta() {
        return libri.size();
    }
}
```

```
CatalogoLibri: creato
CatalogoLibri: pronto con 3 libri
Started BibliotecaApplication in 2.1 seconds
... l'applicazione gira ...
^C   (Ctrl+C nel terminale)
CatalogoLibri: chiuso
```

- L'ordine è sempre lo stesso: costruttore → `@PostConstruct` → uso → `@PreDestroy`
- I due metodi non hanno parametri e possono essere non pubblici
- Il messaggio finale compare solo con uno spegnimento ordinato: Ctrl+C o il pulsante Stop dell'IDE
- `@PostConstruct` e `@PreDestroy` vengono dal package `jakarta.annotation`
- In MG6 lo stesso schema si userà per preparare e chiudere le connessioni al database

#### Avanzato
Cosa mostra: lo scope `prototype`, e il pericolo dello stato modificabile in un singleton.

```java
// model/Ricevuta.java — un oggetto con stato proprio: serve una nuova istanza per ogni prestito
@Component
@Scope("prototype")                                          // nuova istanza a ogni richiesta del bean
public class Ricevuta {
    private final String codice = UUID.randomUUID().toString().substring(0, 8);
    public String codice() { return codice; }
}

// service/PrestitoService.java
@Service                                                     // singleton (default)
public class PrestitoService {
    private final ObjectProvider<Ricevuta> ricevute;         // "fabbrica" di Ricevuta fornita da Spring

    public PrestitoService(ObjectProvider<Ricevuta> ricevute) {
        this.ricevute = ricevute;
    }

    public String registra(String titolo) {
        Ricevuta r = ricevute.getObject();                   // ogni chiamata: una Ricevuta nuova
        return "Prestito di " + titolo + " — ricevuta " + r.codice();
    }
}
```

```
Prestito di Maus — ricevuta 3f9a1c07
Prestito di Maus — ricevuta b82e5d44      ← un'altra ricevuta, lo stesso service
```

```java
// ❌ Ricevuta (prototype) iniettata nel costruttore di un singleton: ne arriva una sola
@Service
public class PrestitoServiceCostruttore {
    private final Ricevuta ricevuta;                         // creata UNA volta, quando nasce il service

    public PrestitoServiceCostruttore(Ricevuta ricevuta) {
        this.ricevuta = ricevuta;
    }

    public String registra(String titolo) {
        return "Prestito di " + titolo + " — ricevuta " + ricevuta.codice();
    }
}
```

```
Prestito di Maus — ricevuta 3f9a1c07
Prestito di Dune — ricevuta 3f9a1c07      ← sempre la stessa
```

```java
// ❌ Singleton con stato modificabile legato alla richiesta
@Service
public class PrestitoServiceSbagliato {
    private Libro ultimoLibro;                               // un solo campo, condiviso da TUTTE le richieste

    public String registra(Libro libro) {
        this.ultimoLibro = libro;                            // la richiesta A scrive...
        // ... un'altra richiesta B può sovrascrivere ultimoLibro proprio qui ...
        return "Registrato " + ultimoLibro.titolo();         // ...e A legge il libro di B
    }
}
// ✅ Il dato resta in una variabile locale (o in un parametro): ogni thread ha le sue
```

- `prototype` crea una nuova istanza ogni volta che il bean viene **richiesto al container**: iniettarlo nel costruttore lo richiede **una volta sola**, alla nascita del singleton
- Per averne una nuova a ogni uso serve `ObjectProvider` (versione ✅ qui sopra)
- Lo scope `prototype` è raro: serve per oggetti con stato, di breve vita
- Nell'esempio ❌ due richieste simultanee condividono lo stesso campo: il risultato dipende da chi scrive per ultimo (stessa famiglia di errori della concorrenza di MG1)
- Regola: nei bean singleton i campi sono dipendenze `final`, mai dati di una richiesta
- Nel caso di un contatore condiviso si usano strutture sicure per i thread (`AtomicInteger`, `ConcurrentHashMap`)
- Se manca il tempo: mostrare solo `prototype` con `ObjectProvider` e lasciare il campo condiviso come lettura per i partecipanti

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: nel progetto `palestra` creare un bean `ListinoCorsi` con `@Component`. Nel costruttore stampare «creato»; in un metodo `@PostConstruct` caricare tre corsi (yoga, pilates, spinning) in una lista e stampare quanti sono; in un metodo `@PreDestroy` stampare «chiuso». Avviare l'applicazione, fermarla con Ctrl+C e verificare l'ordine dei tre messaggi.

#### Medio
Obiettivo: nel `main` conservare l'`ApplicationContext` restituito da `run`, chiedere due volte il bean `ListinoCorsi` e confrontare i riferimenti con `==`. Poi creare un bean `BadgeIngresso` con `@Scope("prototype")` e fare lo stesso confronto. Stampare i nomi dei bean del package `it.corso.palestra` e spiegare la differenza di risultato tra i due confronti.

#### Difficile
Obiettivo: simulare il problema dello stato condiviso senza Spring. Scrivere una classe `ContatoreIngressi` con un campo `int totale` e un metodo `registraIngresso()`, e un `main` con due thread che lo chiamano 10.000 volte ciascuno: stampare il totale e spiegare perché è inferiore a 20.000. Correggere con `AtomicInteger`. Infine spiegare perché lo stesso errore si presenterebbe in un `@Service` singleton con quel campo.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Ciclo di vita | `service/ListinoCorsi.java` | `@PostConstruct`, `@PreDestroy` |
| Singleton e prototype | `service/BadgeIngresso.java`, `PalestraApplication.java` | confronto con `==` nel `main` |
| Stato condiviso | `demo/ContatoreIngressi.java`, `demo/ContatoreIngressiSicuro.java`, `demo/ContatoreIngressiDemo.java` | `int` contro `AtomicInteger` |

---

## Tema 2 — Stereotipi e architettura a livelli

### Spiegazione teorica

- Gli **stereotipi** sono annotazioni che marcano una classe come bean e ne dichiarano il ruolo:

| Annotazione | Ruolo | Livello |
| --- | --- | --- |
| `@Component` | bean generico | — |
| `@RestController` (`@Controller`) | riceve le richieste HTTP | presentazione |
| `@Service` | logica di business | servizio |
| `@Repository` | accesso ai dati | dati |
| `@Configuration` | dichiara bean con metodi `@Bean` | configurazione |

- `@Service`, `@Repository` e `@Controller` sono **specializzazioni di `@Component`**: per Spring creano lo stesso bean, ma dichiarano l'intenzione e permettono funzioni in più
- `@Repository` aggiunge la traduzione delle eccezioni del database in eccezioni Spring (MG6)
- `@RestController` restituisce **dati** (JSON, MG5) ed è `@Controller` + `@ResponseBody`; `@Controller` restituisce il **nome di una pagina HTML** (Thymeleaf, MG5)
- **Architettura a livelli** (*layered architecture*): il codice è diviso in livelli con una sola responsabilità ciascuno (**Single Responsibility**):

| Livello | Responsabilità | Cosa NON fa |
| --- | --- | --- |
| **Controller** | traduce HTTP ↔ chiamate Java | logica di business, accesso ai dati |
| **Service** | regole di business (multe, limiti, controlli) | conoscere HTTP, scrivere SQL |
| **Repository** | leggere e scrivere i dati | decidere le regole |

- Le dipendenze vanno in **una sola direzione**: Controller → Service → Repository

| Chiamata | Esito |
| --- | --- |
| Controller → Service | ✅ |
| Service → Repository | ✅ |
| Service → altro Service | ✅ purché non si formi un ciclo |
| Controller → Repository | ❌ salta la logica di business |
| Repository → Service | ❌ dipendenza circolare |
| Service → Controller | ❌ il service non conosce HTTP |

- Le classi del dominio (`Libro`, `Prestito`, nel package `model/`) **non sono un livello**: le usano tutti i livelli, e non dipendono da nessuno
- Perché i livelli: ognuno si cambia e si prova da solo (cambiare database non tocca i controller; provare una regola non richiede HTTP)
- Ogni livello dipende dall'**interfaccia o dal bean sotto di lui**, mai dalla sua implementazione interna (Dependency Inversion di MG3)
- **Component scan**: `@SpringBootApplication` cerca i bean nel package radice e nei sotto-package. Una classe fuori da quel package **non viene trovata**
- **Dipendenza circolare**: A ha bisogno di B e B ha bisogno di A. Con l'iniezione dal costruttore Spring non sa chi creare per primo e **l'applicazione non parte**
- Una dipendenza circolare è quasi sempre un segnale di **responsabilità mescolate**: la soluzione è spostare la parte comune in una classe di livello inferiore, non nascondere il problema
- In MG5 il controller userà i DTO (non le entità), in MG6 il repository passerà a un vero database

### Esempi teorici di utilizzo

- **Cambiare database**: si riscrive solo il repository; service e controller non si toccano
- **Nuova regola di business** (es. massimo 5 libri in prestito): si modifica il service, senza toccare né HTTP né dati
- **Nuovo client** (un'app mobile oltre al sito): si aggiunge un controller che riusa lo stesso service
- **Provare le regole di business**: si testa il service passandogli un repository finto, senza avviare HTTP (MG8)
- **Lavorare in squadra**: una persona sul controller e una sul repository, accordate sulle interfacce
- **Leggere un progetto nuovo**: la struttura per livelli dice subito dove cercare, per esempio una regola in `service/`

### Esempi di codice

#### Base
Cosa mostra: i tre livelli di BiblioTech per rispondere a «quanti libri ci sono?».

```java
// repository/LibroRepository.java — LIVELLO DATI
@Repository
public class LibroRepository {
    private final List<Libro> libri = List.of(                                  // per ora in memoria: database in MG6
            new Libro("978-88-0000-001-1", "Il nome della rosa", 1980, Genere.ROMANZO),
            new Libro("978-88-0000-002-8", "Sapiens", 2011, Genere.SAGGIO),
            new Libro("978-88-0000-003-5", "Maus", 1986, Genere.FUMETTO));

    public List<Libro> trovaTutti() {
        return libri;
    }
}

// service/LibroService.java — LIVELLO DI BUSINESS
@Service
public class LibroService {
    private final LibroRepository repository;

    public LibroService(LibroRepository repository) {                           // dipende solo dal livello sotto
        this.repository = repository;
    }

    public int contaLibri() {
        return repository.trovaTutti().size();
    }

    public List<Libro> perGenere(Genere genere) {                               // una regola: sta qui, non nel controller
        return repository.trovaTutti().stream()
                .filter(l -> l.genere() == genere)
                .toList();
    }
}

// controller/LibroController.java — LIVELLO DI PRESENTAZIONE
@RestController
public class LibroController {
    private final LibroService service;

    public LibroController(LibroService service) {                              // dipende solo dal livello sotto
        this.service = service;
    }

    @GetMapping("/api/libri/conteggio")                                         // GET /api/libri/conteggio
    public int conteggio() {
        return service.contaLibri();                                            // il controller solo traduce e delega
    }
}
```

```
GET http://localhost:8080/api/libri/conteggio   →   3
```

- Ogni classe ha uno stereotipo diverso e **una sola** responsabilità
- La catena è Controller → Service → Repository, sempre con iniezione dal costruttore
- Il controller non sa dove sono i dati: oggi una lista, in MG6 un database
- `perGenere` è una regola di business: sta nel service, non nel controller e non nel repository
- Il controller restituisce un `int`: in MG5 vedremo come restituire oggetti in JSON

#### Intermedio
Cosa mostra: un controller che fa tutto, e la stessa funzione divisa in livelli.

```java
// ❌ Controller "tuttofare": dati, regola di business e HTTP nella stessa classe
@RestController
public class MultaController {
    private final List<Libro> catalogo = new ArrayList<>();       // dati nel controller

    @GetMapping("/api/multa")
    public double multa(@RequestParam long giorniRitardo) {
        return Math.min(giorniRitardo * 0.50, 10.0);              // regola di business nel controller
    }
}
```

```java
// ✅ Divisione per responsabilità

// service/MultaService.java — la regola vive qui, e si prova senza HTTP
@Service
public class MultaService {
    public double calcola(long giorniRitardo) {
        return Math.min(giorniRitardo * 0.50, 10.0);
    }
}

// controller/MultaController.java — solo traduzione HTTP
@RestController
public class MultaController {
    private final MultaService service;

    public MultaController(MultaService service) {
        this.service = service;
    }

    @GetMapping("/api/multa")
    public double multa(@RequestParam long giorniRitardo) {
        return service.calcola(giorniRitardo);
    }
}

// Prova della regola, senza Spring e senza HTTP
System.out.println(new MultaService().calcola(30));               // 10.0 (tetto)
System.out.println(new MultaService().calcola(4));                // 2.0
```

- Nella versione ❌ per provare la multa bisogna avviare un server e fare una richiesta HTTP
- Nella versione ✅ la regola si prova con una riga di Java: è il vantaggio dei livelli
- Se domani la multa serve anche a una pagina web o a un'esportazione, il service è già pronto
- Per ora la regola è fissa nel service: nel Tema 3 diventerà una strategia scelta da Spring

#### Avanzato
Cosa mostra: i due errori tipici dell'architettura, cioè bean non trovato per package sbagliato e dipendenza circolare.

```
// Classe con @Service in un package FUORI dalla radice: it.corso.altro.service.ReportService

Description:
Parameter 0 of constructor in it.corso.biblioteca.controller.ReportController
required a bean of type 'it.corso.altro.service.ReportService' that could not be found.

Action:
Consider defining a bean of type 'it.corso.altro.service.ReportService' in your configuration.
```

```java
// ❌ Dipendenza circolare: PrestitoService ↔ UtenteService
@Service
public class PrestitoService {
    private final UtenteService utenti;                           // per controllare l'utente
    public PrestitoService(UtenteService utenti) { this.utenti = utenti; }
}

@Service
public class UtenteService {
    private final PrestitoService prestiti;                       // per contare i prestiti in corso
    public UtenteService(PrestitoService prestiti) { this.prestiti = prestiti; }
}
```

```
APPLICATION FAILED TO START

Description:

The dependencies of some of the beans in the application context form a cycle:

┌─────┐
|  prestitoService
↑     ↓
|  utenteService
└─────┘

Action:

Relying upon circular references is discouraged and they are prohibited by default.
Update your application to remove the dependency cycle between beans.
```

```java
// ✅ La parte comune scende di livello: entrambi dipendono dal repository, nessuno dall'altro
@Repository
public class PrestitoRepository {
    public int contaInCorso(String utente) { /* ... */ return 0; }
}

@Service
public class PrestitoService {
    private final PrestitoRepository prestiti;
    public PrestitoService(PrestitoRepository prestiti) { this.prestiti = prestiti; }
}

@Service
public class UtenteService {
    private final PrestitoRepository prestiti;                    // legge i prestiti dal livello dati
    public UtenteService(PrestitoRepository prestiti) { this.prestiti = prestiti; }
}
```

- Primo errore: la scansione parte dal package della classe principale; una classe in un package «fratello» non viene trovata
- Soluzione: spostare la classe sotto il package radice (non aggiungere configurazioni per aggirare il problema)
- Secondo errore: A ha bisogno di B per esistere e B di A: nessuno dei due può nascere per primo
- Il messaggio mostra il **ciclo** con le frecce: si legge quali bean sono coinvolti
- La soluzione non è un trucco tecnico, ma una domanda di progettazione: cosa serve davvero a entrambi? Quasi sempre è un'operazione sui dati, che sta nel livello sotto

### Esercizi

#### Facile
Obiettivo: nel progetto `palestra` creare i tre livelli per gli iscritti: `IscrittoRepository` (`@Repository`, con una lista fissa di tre iscritti), `IscrittoService` (`@Service`, con `contaIscritti()`) e `IscrittoController` (`@RestController`, con `GET /api/iscritti/conteggio`). Verificare nel browser il risultato.

#### Medio
Obiettivo: partire da un controller `AbbonamentoController` che contiene una lista di abbonamenti e calcola nel metodo `GET` il prezzo con sconto del 10% per chi ha più di 65 anni. Dividerlo in livelli, spostando i dati nel repository e la regola nel service. Provare la regola dello sconto con un `main` senza Spring e compilare una tabella «chi chiama chi» del progetto.

#### Difficile
Obiettivo: provocare e leggere due errori. Primo: spostare `IscrittoService` in un package `it.corso.altro`, avviare e leggere il messaggio, poi rimetterlo a posto. Secondo: far dipendere `AbbonamentoService` da `IscrittoService` e viceversa, leggere il ciclo nel log, e risolverlo spostando la parte comune in un repository. Spiegare perché la soluzione non è «far partire comunque l'applicazione».

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Controller | `controller/IscrittoController.java`, `controller/AbbonamentoController.java` | solo HTTP |
| Service | `service/IscrittoService.java`, `service/AbbonamentoService.java` | le regole, per esempio lo sconto over 65 |
| Repository | `repository/IscrittoRepository.java`, `repository/AbbonamentoRepository.java` | i dati. `IscrittoRepository` è stato poi esteso in MG5 |

---

## Tema 3 — Più implementazioni: Strategy con `@Primary`, `@Qualifier`, `@Profile` e `@Bean`

### Spiegazione teorica

- Il **pattern Strategy**: una famiglia di algoritmi intercambiabili dietro la stessa interfaccia, e un'unica classe che li usa senza conoscerli (MG2 con le lambda: `RegolaMulta`)
- Con Spring ogni strategia diventa un **bean**: `CalcolatoreMulte` non cambia mai, cambia il bean che riceve
- Aggiungere una regola = aggiungere **una classe**, senza toccare chi la usa (principio *open/closed*)
- Quando c'è **un solo** bean di quel tipo, Spring lo inietta da solo (MG3). Con **due o più** l'avvio fallisce: *required a single bean, but 2 were found*
- Tre modi per scegliere:

| Strumento | Dove si scrive | Significato |
| --- | --- | --- |
| `@Primary` | sulla classe del bean | «se non dici altro, usa questo» (il **default**) |
| `@Qualifier("nome")` | nel punto di iniezione | «in questo punto voglio proprio quello» |
| Iniettare una `Map<String, T>` | nel costruttore | «dammi **tutti** i bean, per nome»: poi si sceglie in codice |

- `@Qualifier` **batte** `@Primary`: il default vale solo dove non si specifica nulla
- Il nome per `@Qualifier` è il nome del bean: quello di default (`multaConTetto`) o quello scelto con `@Component("tetto")`
- Iniettando `List<RegolaMulta>` si ottengono tutti i bean; iniettando `Map<String, RegolaMulta>` si ottengono **per nome**
- **`@Profile`**: un bean esiste solo se il profilo indicato è attivo (`@Profile("prod")`); `@Profile("!prod")` significa «in tutti i profili tranne prod»
- Se nessun bean è disponibile in un profilo, l'avvio fallisce: conviene che un'implementazione sia attiva per default
- **`@Bean`**: per le classi **non nostre** (che non si possono annotare con `@Component`) si scrive un metodo `@Bean` dentro una classe `@Configuration`; il nome del bean è il nome del metodo
- `@Component` si mette sulle proprie classi, `@Bean` per configurare oggetti di librerie (un `Clock`, un `ObjectMapper`, un client)
- Il `Clock` come bean rende il tempo **sostituibile**: nei test si passa un `Clock.fixed(...)`, come in MG1 passavamo `oggi` come parametro

### Esempi teorici di utilizzo

- **Notifiche**: email in produzione, solo messaggio in console durante lo sviluppo, scelte dal profilo
- **Regole di calcolo** (multe, sconti, tariffe): una classe per regola, scelta da una proprietà di configurazione
- **Pagamenti**: carta, bonifico, contanti dietro una stessa interfaccia, scelti dall'utente tramite il nome
- **Test**: un'implementazione finta che sostituisce quella vera
- **Nuovo cliente con regole diverse**: si aggiunge una classe e si cambia una riga di configurazione
- **Libreria esterna** (un generatore di PDF, un client HTTP): la si configura una volta in un `@Bean` e la si inietta ovunque

### Esempi di codice

#### Base
Cosa mostra: le regole di multa di MG2 come bean, e la scelta con `@Primary` e `@Qualifier`.

```java
// regola/RegolaMulta.java — invariata rispetto a MG2
@FunctionalInterface
public interface RegolaMulta {
    double calcola(long giorniRitardo);
}

// regola/MultaGiornaliera.java
@Component("giornaliera")                                       // nome del bean scelto da noi
public class MultaGiornaliera implements RegolaMulta {
    @Override
    public double calcola(long giorniRitardo) {
        return giorniRitardo * 0.50;
    }
}

// regola/MultaConTetto.java
@Component("tetto")
public class MultaConTetto implements RegolaMulta {
    @Override
    public double calcola(long giorniRitardo) {
        return Math.min(giorniRitardo * 0.50, 10.0);
    }
}
```

```
// CalcolatoreMulte(RegolaMulta regola) con due bean di tipo RegolaMulta: l'applicazione non parte
// (output abbreviato)

Description:
Parameter 0 of constructor in it.corso.biblioteca.service.CalcolatoreMulte
required a single bean, but 2 were found:
	- giornaliera
	- tetto

Action:
Consider marking one of the beans as @Primary, updating the consumer to accept multiple beans,
or using @Qualifier to identify the bean that should be consumed
```

```java
// Soluzione 1 — @Primary: il default, deciso da chi fornisce la strategia
@Component("tetto")
@Primary                                                         // "se non dici altro, usa me"
public class MultaConTetto implements RegolaMulta { /* ... */ }

// Soluzione 2 — @Qualifier: la scelta, decisa da chi la usa
@Service
public class CalcolatoreMulte {
    private final RegolaMulta regola;

    public CalcolatoreMulte(@Qualifier("giornaliera") RegolaMulta regola) {   // qui voglio proprio questa
        this.regola = regola;
    }

    public double multa(Prestito p, LocalDate oggi) {
        long ritardo = ChronoUnit.DAYS.between(p.scadenza(), oggi);
        return ritardo <= 0 ? 0 : regola.calcola(ritardo);                    // codice identico a MG2
    }
}
```

- È l'errore già visto in MG3 (due implementazioni): oggi vediamo come risolverlo
- `CalcolatoreMulte` è **identico a quello di MG2**: cambia solo il modo in cui riceve la strategia
- `@Primary` dice qual è il default; `@Qualifier` sceglie in un punto preciso, e se c'è prevale su `@Primary`
- Il nome scritto in `@Component("tetto")` è quello da usare in `@Qualifier("tetto")`: se il nome non corrisponde, l'avvio fallisce
- Una regola nuova è una nuova classe `@Component`: `CalcolatoreMulte` non si tocca
- Con `@Primary` su una classe e nessun `@Qualifier`, tutti i punti di iniezione ricevono quella; il `@Qualifier` scavalca il default solo dove è scritto

#### Intermedio
Cosa mostra: tutte le regole iniettate in una `Map`, e la scelta da `application.properties`.

```java
// regola/MultaFissa.java — nuova regola: basta una classe, nient'altro cambia
@Component("fissa")
public class MultaFissa implements RegolaMulta {
    @Override
    public double calcola(long giorniRitardo) {
        return 5.0;
    }
}

// service/CalcolatoreMulte.java
@Service
public class CalcolatoreMulte {
    private final RegolaMulta regola;

    public CalcolatoreMulte(Map<String, RegolaMulta> regole,                     // Spring passa TUTTI i bean, per nome
                            @Value("${biblioteca.multa.regola:tetto}") String nomeRegola) {
        RegolaMulta scelta = regole.get(nomeRegola);
        if (scelta == null) {
            throw new IllegalStateException("Regola di multa sconosciuta: " + nomeRegola
                    + " (disponibili: " + new TreeSet<>(regole.keySet()) + ")");
        }
        this.regola = scelta;
    }
    // multa(...) invariato
}
```

```properties
# src/main/resources/application.properties
biblioteca.multa.regola=giornaliera
```

```
// Con biblioteca.multa.regola=tetoo (errore di battitura): l'applicazione non parte
Caused by: java.lang.IllegalStateException:
Regola di multa sconosciuta: tetoo (disponibili: [fissa, giornaliera, tetto])
```

- `Map<String, RegolaMulta>` contiene **tutti** i bean di quel tipo: la chiave è il nome del bean
- La regola si cambia nel file di configurazione, senza modificare il codice Java: il file sta dentro il JAR, quindi a JAR già pronto si usano un argomento, una variabile d'ambiente o un file esterno (Tema 4)
- `${biblioteca.multa.regola:tetto}` ha un valore di riserva: se la proprietà manca, si usa `tetto`
- Aver aggiunto `MultaFissa` non ha richiesto di modificare nessun'altra classe
- È lo schema anticipato in MG2 con la `Map` di lambda: ora i valori sono bean
- Questa versione di `CalcolatoreMulte` **sostituisce** quella con `@Qualifier`: stesso metodo `multa`, costruttore diverso
- Con un nome sbagliato l'applicazione si ferma all'avvio (fail-fast) con un messaggio che elenca i nomi validi

#### Avanzato
Cosa mostra: `@Profile` per scegliere l'implementazione, e `@Bean` per una classe non nostra.

```java
// service/ConsoleNotificaService.java — usata in sviluppo
@Component
@Profile("!prod")                                               // attiva in tutti i profili TRANNE prod
public class ConsoleNotificaService implements NotificaService {
    @Override
    public void invia(String messaggio) {
        System.out.println("🖥️ [simulato] " + messaggio);
    }
}

// service/EmailNotificaService.java — usata solo in produzione
@Component
@Profile("prod")                                                // attiva solo con il profilo prod
public class EmailNotificaService implements NotificaService {
    @Override
    public void invia(String messaggio) {
        System.out.println("📧 " + messaggio);                  // in un progetto vero: invio email
    }
}

// config/AppConfig.java — un bean per una classe che non è nostra
@Configuration
public class AppConfig {

    @Bean                                                       // il nome del bean è il nome del metodo: "clock"
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}

// service/PrestitoService.java
@Service
public class PrestitoService {
    private final NotificaService notifiche;
    private final Clock clock;                                  // non LocalDate.now(): il tempo è un'altra dipendenza

    public PrestitoService(NotificaService notifiche, Clock clock) {
        this.notifiche = notifiche;
        this.clock = clock;
    }

    public void registraPrestito(String titolo) {
        notifiche.invia("Prestito registrato il " + LocalDate.now(clock) + ": " + titolo);
    }
}

// Prova senza Spring: la data è decisa dal test
Clock fisso = Clock.fixed(Instant.parse("2027-01-15T10:00:00Z"), ZoneOffset.UTC);
PrestitoService servizio = new PrestitoService(new ConsoleNotificaService(), fisso);
servizio.registraPrestito("Maus");   // 🖥️ [simulato] Prestito registrato il 2027-01-15: Maus
```

- `EmailNotificaService` di MG3 ora ha `@Profile("prod")`: non è più sempre attiva
- Senza profilo attivo (o con `dev`) esiste solo `ConsoleNotificaService`; con `prod` esiste solo `EmailNotificaService`: in ogni caso **un solo** bean, quindi nessun conflitto
- `@Profile("!prod")` rende l'applicazione avviabile anche senza profilo: con `@Profile("dev")` e nessun profilo attivo non ci sarebbe nessun bean e l'avvio fallirebbe
- `PrestitoService` non cambia: conosce solo l'interfaccia (Dependency Inversion)
- `Clock` appartiene al JDK e non si può annotare con `@Component`: serve un metodo `@Bean`
- Con `Clock.fixed(...)` il test controlla la data: è lo stesso principio del parametro `oggi` di MG1, applicato con la DI
- Come si attiva un profilo (`spring.profiles.active`) si vede nel Tema 4
- Se manca il tempo: tenere `@Profile` e presentare `@Bean` e `Clock` a parte, quando servono nei test (MG8)

Cosa mostra: gli errori di `@Qualifier` sbagliato e di due `@Primary`.

```
// @Qualifier("tetoo"): il nome non corrisponde a nessun bean. L'applicazione non parte (output abbreviato)

Description:
Parameter 0 of constructor in it.corso.biblioteca.service.CalcolatoreMulte
required a bean of type 'it.corso.biblioteca.regola.RegolaMulta' that could not be found.

The injection point has the following annotations:
	- @org.springframework.beans.factory.annotation.Qualifier("tetoo")

Action:
Consider defining a bean of type 'it.corso.biblioteca.regola.RegolaMulta' in your configuration.
```

```
// @Primary su MultaConTetto E su MultaGiornaliera: due «default». L'applicazione non parte (messaggio abbreviato)

No qualifying bean of type 'it.corso.biblioteca.regola.RegolaMulta' available:
more than one 'primary' bean found among candidates: [giornaliera, tetto]
```

- Con il qualifier sbagliato l'errore dice «bean non trovato» e nell'*injection point* compare il qualifier cercato: si confronta con i nomi dei bean
- `@Primary` indica **un solo** default: due `@Primary` sono di nuovo un'ambiguità
- Se manca il tempo si mostra solo il primo errore

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: nel progetto `palestra` creare l'interfaccia `ScontoAbbonamento` con il metodo `double applica(double prezzo)` e due implementazioni: `ScontoStudenti` (−20%) e `ScontoNessuno` (prezzo invariato), entrambe con `@Component`. Creare `AbbonamentoService` che riceve uno `ScontoAbbonamento` nel costruttore e un `CommandLineRunner` che stampa il prezzo di un abbonamento da 40 €. Provocare l'errore delle due implementazioni, leggerlo e risolverlo con `@Qualifier`.

#### Medio
Obiettivo: riscrivere `AbbonamentoService` in modo che riceva una `Map<String, ScontoAbbonamento>` e scelga la regola dalla proprietà `palestra.sconto.tipo`. Aggiungere una terza classe `ScontoFamiglia` (−30%) senza modificare `AbbonamentoService`. Impostare un nome sbagliato nella proprietà e verificare che il messaggio di errore elenchi i nomi disponibili.

#### Difficile
Obiettivo: realizzare due politiche di rinnovo dell'abbonamento, `RinnovoMensile` e `RinnovoAnnuale`, dietro l'interfaccia `PoliticaRinnovo`, che calcola la nuova data di scadenza a partire da un `Clock` iniettato come bean. Scegliere la politica in due modi: prima con una proprietà (`Map` e nome), poi con `@Profile("mensile")` e `@Profile("annuale")`. Provare la scadenza senza Spring con `Clock.fixed(...)` e spiegare quale dei due modi di scelta è più adatto quando le politiche cambiano da un cliente all'altro e quale quando cambiano da ambiente a ambiente.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Strategy degli sconti | `service/ScontoAbbonamento.java` e le tre `Sconto*` | scelta da `Map` in `AbbonamentoService` |
| Strategy del rinnovo | `service/PoliticaRinnovo.java`, `RinnovoMensile`, `RinnovoAnnuale`, `RinnovoService` | scelta da proprietà |
| Bean dichiarato con `@Bean` | `config/ClockConfig.java` | il `Clock` sostituibile |
| Prova delle scadenze | `src/test/java/it/corso/palestra/service/RinnovoTest.java` | `Clock.fixed` |

---

## Tema 4 — Configurazione: `@ConfigurationProperties`, profili e precedenza

### Spiegazione teorica

- La **configurazione esterna** separa il *codice* (uguale ovunque) dai *valori* (diversi per ambiente): porta, regole, indirizzi
- Si scrive in `application.properties` (o `application.yml`) come coppie `chiave=valore`
- Due modi per leggere i valori:

| | `@Value("${chiave}")` | `@ConfigurationProperties(prefix = "...")` |
| --- | --- | --- |
| Quando | **un** valore isolato | un **gruppo** di valori collegati |
| Tipo | stringa convertita | **record** tipizzato (`int`, `boolean`, `List`…) |
| Valore di riserva | `${chiave:valore}` | `@DefaultValue("30")` |
| Controlli | nessuno | **validazione** con Bean Validation |
| Nel codice | la chiave è una stringa dentro l'annotazione | si legge `proprieta.maxLibri()`: il compilatore controlla il nome |

- Un record con `@ConfigurationProperties` si registra con `@ConfigurationPropertiesScan` sulla classe principale (oppure `@EnableConfigurationProperties`)
- **Relaxed binding**: la chiave `max-libri` nel file si lega al componente `maxLibri` del record (kebab-case ↔ camelCase)
- **Profili**: insiemi di configurazione per ambiente
  - `application.properties` vale sempre
  - `application-dev.properties` e `application-prod.properties` si aggiungono solo con quel profilo attivo e **sovrascrivono** i valori in comune
  - si attiva con `spring.profiles.active=dev`
- **Precedenza** (vince il più in alto):
  1. argomento da riga di comando (`--biblioteca.prestito.max-libri=12`)
  2. variabile d'ambiente
  3. `application-{profilo}.properties`
  4. `application.properties`
- I file `application.properties` e `application-{profilo}.properties` possono stare anche **fuori dal JAR**: nella cartella da cui si lancia `java -jar` oppure in una sottocartella `config/`. Quello esterno **vince** su quello interno e contiene solo i valori da cambiare
- A JAR già pronto un valore si cambia in tre modi: argomento, variabile d'ambiente, file esterno
- Nome della variabile d'ambiente: punti → `_`, trattini eliminati, tutto maiuscolo (`biblioteca.prestito.max-libri` → `BIBLIOTECA_PRESTITO_MAXLIBRI`; `spring.profiles.active` → `SPRING_PROFILES_ACTIVE`)
- **Validazione**: con `@Validated` e le annotazioni di Bean Validation (`@Positive`, `@NotBlank`…) un valore sbagliato blocca l'avvio con un messaggio chiaro (serve `spring-boot-starter-validation`)
- **Segreti** (password, chiavi API) **non si scrivono** nei file nel repository: si passano da variabile d'ambiente

### Esempi teorici di utilizzo

- **Regole di business modificabili**: durata del prestito, numero massimo di libri, tetto della multa, cambiati senza toccare il codice Java e, in produzione, senza ricostruire il JAR
- **Ambienti diversi**: stesso JAR in sviluppo (log dettagliati, database di prova) e in produzione (log sobri, database vero)
- **Porta diversa sullo stesso computer**: `--server.port=8082` all'avvio (come in MG3)
- **Segreti**: la password del database arriva da una variabile d'ambiente del server, non dal codice
- **Valori sbagliati scoperti subito**: `max-libri=-3` ferma l'avvio, non causa un bug in produzione
- **Un cliente diverso**: stesso programma, file di configurazione diverso

### Esempi di codice

#### Base
Cosa mostra: un gruppo di proprietà lette con un record `@ConfigurationProperties`.

```properties
# src/main/resources/application.properties
biblioteca.prestito.durata-giorni=30
biblioteca.prestito.max-libri=5
```

```java
// config/PrestitoProperties.java
@ConfigurationProperties(prefix = "biblioteca.prestito")      // legge tutte le chiavi che iniziano con questo prefisso
public record PrestitoProperties(int durataGiorni, int maxLibri) { }

// BibliotecaApplication.java
@SpringBootApplication
@ConfigurationPropertiesScan                                  // trova e registra i record @ConfigurationProperties
public class BibliotecaApplication { /* main(...) invariato */ }

// service/RegolePrestitoService.java
@Service
public class RegolePrestitoService {
    private final PrestitoProperties proprieta;               // è un bean: si inietta dal costruttore

    public RegolePrestitoService(PrestitoProperties proprieta) {
        this.proprieta = proprieta;
    }

    public boolean puoPrendereAltriLibri(int inCorso) {
        return inCorso < proprieta.maxLibri();                // il limite non è più scritto nel codice
    }

    public LocalDate scadenza(LocalDate oggi) {
        return oggi.plusDays(proprieta.durataGiorni());
    }
}
```

- `durata-giorni` nel file diventa `durataGiorni()` nel record: il collegamento è automatico
- I valori sono già `int`: nessuna conversione da fare a mano
- Il record è **immutabile** (MG1): i valori non cambiano dopo l'avvio
- Con tre o quattro valori collegati, un record è più leggibile di altrettanti `@Value`
- Le regole di BiblioTech (30 giorni, 5 libri) ora si cambiano nel file, non nel codice

#### Intermedio
Cosa mostra: due profili, `dev` e `prod`, con valori diversi, e come attivarli.

```properties
# application.properties — vale sempre
spring.application.name=biblioteca
# profilo di default per chi sviluppa
spring.profiles.active=dev
biblioteca.prestito.durata-giorni=30
biblioteca.prestito.max-libri=5

# application-dev.properties — si aggiunge con il profilo dev
logging.level.it.corso=DEBUG
# in sviluppo: limite più alto per provare
biblioteca.prestito.max-libri=10

# application-prod.properties — si aggiunge con il profilo prod
logging.level.it.corso=WARN
server.port=8090
```

```
# Tre modi per attivare un altro profilo (il primo vince su application.properties)
java -jar biblioteca.jar --spring.profiles.active=prod
SPRING_PROFILES_ACTIVE=prod java -jar biblioteca.jar
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

```
The following 1 profile is active: "prod"
Tomcat started on port 8090 (http) with context path '/'
```

- Con `dev` il limite è 10 e il log è dettagliato; con `prod` il limite resta quello di `application.properties` (5), il log è sobrio e la porta è 8090
- Nei file `.properties` il commento va su una **riga a parte**: un `#` dopo il valore *non* è un commento e finisce nel valore
- Un file di profilo contiene **solo le differenze**: il resto arriva da `application.properties`
- Nel log all'avvio compare sempre la riga con i profili attivi: è la prima cosa da controllare quando un valore non è quello atteso
- Gli stessi nomi di profilo si usano con `@Profile` sui bean (Tema 3): un profilo cambia sia i valori sia le classi attive
- Su Windows le varianti per PowerShell e `cmd` sono quelle già viste in MG3

#### Avanzato
Cosa mostra: la validazione dei valori, la precedenza tra le fonti e i segreti.

```java
// config/PrestitoProperties.java — con valori di riserva e controlli
@Validated                                                    // attiva i controlli di Bean Validation
@ConfigurationProperties(prefix = "biblioteca.prestito")
public record PrestitoProperties(
        @DefaultValue("30") @Positive int durataGiorni,       // se manca vale 30; se è <= 0 l'avvio fallisce
        @DefaultValue("5") @Positive int maxLibri,
        @NotBlank String nomeBiblioteca) { }                  // obbligatorio, non vuoto
```

```
// Con biblioteca.prestito.max-libri=-3: l'applicazione non parte (output abbreviato)

APPLICATION FAILED TO START

Description:

Binding to target [Bound target properties of 'biblioteca.prestito'] failed:

    Property: biblioteca.prestito.max-libri
    Value: "-3"
    Origin: class path resource [application.properties]
    Reason: must be greater than 0

Action:

Update your application's configuration
```

```
// Dimenticato @ConfigurationPropertiesScan: il record non è un bean. L'applicazione non parte (output abbreviato)

Description:
Parameter 0 of constructor in it.corso.biblioteca.service.RegolePrestitoService
required a bean of type 'it.corso.biblioteca.config.PrestitoProperties' that could not be found.

Action:
Consider defining a bean of type 'it.corso.biblioteca.config.PrestitoProperties' in your configuration.
```

```
# Precedenza — nel file: biblioteca.prestito.max-libri=5

java -jar biblioteca.jar                                      # max-libri = 5   (file)
BIBLIOTECA_PRESTITO_MAXLIBRI=8 java -jar biblioteca.jar       # max-libri = 8   (variabile d'ambiente)
java -jar biblioteca.jar --biblioteca.prestito.max-libri=12   # max-libri = 12  (argomento: vince su tutto)

# PowerShell
$env:BIBLIOTECA_PRESTITO_MAXLIBRI=8; java -jar biblioteca.jar
```

```
# File esterno: nella cartella da cui si avvia il JAR
biblioteca-1.0.jar
config/
└── application.properties          ← contiene solo: biblioteca.prestito.max-libri=20

java -jar biblioteca-1.0.jar        # max-libri = 20: il file esterno vince su quello dentro il JAR
```

```properties
# ❌ application.properties nel repository
spring.datasource.password=segreta123

# ✅ nel file solo il riferimento; il valore arriva dall'ambiente
spring.datasource.password=${DB_PASSWORD}
```

- `@Positive`, `@NotBlank` e `@Validated` vengono da Bean Validation: lo stesso strumento servirà per le richieste in MG5
- Il messaggio dice quale proprietà, quale valore, da quale file e perché è sbagliato
- La stessa proprietà in più fonti: vince quella più in alto nell'elenco di precedenza
- Il file contiene un valore di partenza, la variabile d'ambiente lo cambia per un server, l'argomento lo cambia per una sola esecuzione
- La password nel file finisce nel repository e nella cronologia di Git per sempre: va passata dall'ambiente (`${DB_PASSWORD}`)
- Con più fonti coinvolte, in caso di dubbio: guardare prima la riga dei profili attivi, poi la precedenza
- Il file esterno contiene solo i valori da cambiare: tutto il resto resta quello del JAR
- È il modo normale per dare a un server la sua configurazione senza ricostruire il JAR
- Il record dimenticato dà lo stesso errore di MG3 («bean non trovato»): un record con `@ConfigurationProperties` è una classe normale finché non viene registrato
- Si registra con `@ConfigurationPropertiesScan` sulla classe principale (oppure `@EnableConfigurationProperties(PrestitoProperties.class)`); con i record non si aggiunge `@Component`
- Se manca il tempo: tenere la validazione e una sola prova di precedenza (argomento contro file); i segreti si possono dire a voce

### Esercizi

> Tema degli esercizi: **Gestionale di una palestra** (iscritti, abbonamenti, corsi).

#### Facile
Obiettivo: nel progetto `palestra` aggiungere in `application.properties` le chiavi `palestra.nome=FitCity` e `palestra.max-iscritti=200`. Creare il record `PalestraProperties(String nome, int maxIscritti)` con `@ConfigurationProperties(prefix = "palestra")`, registrarlo con `@ConfigurationPropertiesScan` e stamparne i valori in un `CommandLineRunner`. Cambiare il valore nel file, riavviare e verificare l'output: il codice Java non cambia.

#### Medio
Obiettivo: creare `application-dev.properties` e `application-prod.properties` con valori diversi di `palestra.max-iscritti` e di `logging.level.it.corso`. Avviare l'applicazione con ciascun profilo in tre modi (proprietà nel file, argomento `--spring.profiles.active`, variabile d'ambiente) e annotare per ognuno la riga «The following 1 profile is active» e il valore che il programma stampa.

#### Difficile
Obiettivo: aggiungere `@Validated`, `@Positive` su `maxIscritti` e `@NotBlank` su `nome`; impostare `max-iscritti=-1` e leggere il messaggio di errore completo. Poi impostare `max-iscritti` nel file, in una variabile d'ambiente e come argomento, e scrivere quale valore vince in ogni combinazione. Infine spiegare perché la password di un database non deve stare in `application.properties` nel repository e come si passa da variabile d'ambiente.

### Nel progetto `palestra`

I percorsi delle classi partono da `palestra/src/main/java/it/corso/palestra/`; gli altri da `palestra/`.

| Cosa | Dove | Da guardare |
| --- | --- | --- |
| Proprietà in un record | `config/PalestraProperties.java` | `@ConfigurationProperties` e validazione |
| Registrazione | `PalestraApplication.java` | `@ConfigurationPropertiesScan` |
| Profili | `src/main/resources/application-dev.properties`, `application-prod.properties` | limiti, log, Swagger spento in `prod` |
