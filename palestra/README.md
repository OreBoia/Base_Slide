# Palestra

Gestionale di una palestra (iscritti, abbonamenti, corsi): progetto degli esercizi di **MG3** e **MG4** del corso Spring Boot Base.

Java 25 · Spring Boot 4.1.2 · Maven (wrapper incluso) · package radice `it.corso.palestra`

## Avvio

```bash
./mvnw spring-boot:run                      # dall'IDE: Run As → Spring Boot App
./mvnw test                                 # test
./mvnw clean package && java -jar target/palestra-0.0.1-SNAPSHOT.jar
```

Su Windows usare `mvnw.cmd`.

## Endpoint

| Metodo | URL | Cosa fa |
| --- | --- | --- |
| GET | `/api/orari` | Orari di apertura (stringa) |
| GET | `/api/info` | Nome della palestra e orario di apertura (da `application.properties`) |
| GET | `/api/iscritti/conteggio` | Numero di iscritti |
| GET | `/api/abbonamenti` | Abbonamenti con il prezzo finale |
| GET | `/actuator/health` | Stato dell'applicazione |

All'avvio il `CommandLineRunner` `AvvioDemo` stampa il promemoria di scadenza, il prezzo di un abbonamento da 40 € e la prossima data di rinnovo.

## Mappa esercizi → codice

| Giornata | Esercizio | Dove |
| --- | --- | --- |
| MG3 T1 | Progetto con Spring Web, DevTools, Actuator | `pom.xml` |
| MG3 T2 | `GET /api/orari` | `controller/OrariController` |
| MG3 T2 | `GET /api/info` con `palestra.apertura` e valore di riserva | `controller/InfoController`, `application.properties` |
| MG3 T3 | `PromemoriaService`, `EmailPromemoriaService`, `AbbonamentoService` con iniezione nel costruttore | `service/` |
| MG3 T3 | Test senza Spring con una finta | `src/test/.../AbbonamentoServiceTest` |
| MG4 T1 | `ListinoCorsi` con `@PostConstruct` / `@PreDestroy` | `service/ListinoCorsi` |
| MG4 T1 | Singleton vs prototype (`BadgeIngresso`) | `service/BadgeIngresso`, confronto nel `main` di `PalestraApplication` |
| MG4 T1 | Contatore con due thread: versione sbagliata e con `AtomicInteger` | `demo/ContatoreIngressi`, `demo/ContatoreIngressiSicuro`, `demo/ContatoreIngressiDemo` |
| MG4 T2 | Livelli per gli iscritti | `IscrittoController` → `IscrittoService` → `IscrittoRepository` |
| MG4 T2 | Abbonamenti divisi in livelli, sconto 10% over 65 nel service | `AbbonamentoController` → `AbbonamentoService` → `AbbonamentoRepository` |
| MG4 T3 | `ScontoAbbonamento` con `ScontoStudenti`, `ScontoNessuno`, `ScontoFamiglia` | `service/Sconto*` |
| MG4 T3 | Scelta dello sconto da `Map` + `palestra.sconto.tipo` | `AbbonamentoService` |
| MG4 T3 | `PoliticaRinnovo` con `RinnovoMensile` / `RinnovoAnnuale` e `Clock` come bean | `service/Rinnovo*`, `config/ClockConfig` |
| MG4 T4 | `PalestraProperties` (record) con `@ConfigurationProperties` e validazione | `config/PalestraProperties` |
| MG4 T4 | Profili `dev` e `prod` | `application-dev.properties`, `application-prod.properties` |

## Scelte fatte

- **Package per layer** (`controller`, `service`, `repository`, `model`, `dto`): è la variante consigliata nell'esercizio MG3 T2 Difficile. Non è stata creata anche la versione per funzionalità.
- **Sconto e rinnovo scelti da proprietà, non da `@Profile`**: `palestra.sconto.tipo` e `palestra.rinnovo.tipo` selezionano il bean tramite `Map`. Il `@Profile` non è stato aggiunto in parallelo, perché le due classi `RinnovoMensile` e `RinnovoAnnuale` non possono essere attive con entrambi i meccanismi.
- **Regola di sconto combinata**: prima lo sconto scelto con `palestra.sconto.tipo`, poi il 10% per chi ha più di 65 anni.
- **Errori provocati non nel codice finale**: dipendenza circolare, classe fuori dal package radice, seconda implementazione senza `@Primary`, `@Value` sbagliato e validazione con `max-iscritti=-1` vanno provati a mano seguendo gli esercizi. Il codice qui è quello funzionante.
- **Nessun JPA/H2**: l'esercizio MG3 T1 Difficile chiede di aggiungere `data-jpa` senza database per leggere l'errore. Non è incluso nel progetto finale, perché la persistenza arriva in MG6.

## Controllo dei profili

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
java -jar target/palestra-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
SPRING_PROFILES_ACTIVE=dev java -jar target/palestra-0.0.1-SNAPSHOT.jar
```

Con `dev` `palestra.max-iscritti` vale 50; con `prod` vale 500. Senza profilo vale 200 (`application.properties`).
