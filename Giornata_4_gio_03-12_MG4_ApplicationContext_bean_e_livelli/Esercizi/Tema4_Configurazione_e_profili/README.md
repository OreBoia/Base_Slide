# MG4 Tema 4: `@ConfigurationProperties`, profili e precedenza

Progetto da completare per i tre esercizi del Tema 4 (gestionale di una palestra).

Java 25 · Spring Boot 4.1.2 · Maven (wrapper incluso)

Non c'è un server web: il programma si avvia, stampa e termina. Così ogni prova dura pochi secondi.

Le parti da scrivere sono segnate con `TODO`, le risposte vanno in [`RISPOSTE.md`](RISPOSTE.md). Gli esercizi si fanno in ordine.

## Avvio

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

Per le prove con argomenti e variabili d'ambiente conviene creare il JAR (va ricreato dopo ogni modifica):

```bash
./mvnw clean package
java -jar target/palestra-configurazione-0.0.1-SNAPSHOT.jar
```

## Facile

Aggiungere in `application.properties` le chiavi `palestra.nome=FitCity` e `palestra.max-iscritti=200`. Creare il record `PalestraProperties(String nome, int maxIscritti)` con `@ConfigurationProperties(prefix = "palestra")`, registrarlo con `@ConfigurationPropertiesScan` e stamparne i valori in un `CommandLineRunner`. Cambiare il valore nel file, riavviare e verificare l'output: il codice Java non cambia.

File: `application.properties`, `config/PalestraProperties.java` (da creare), `PalestraApplication`, `demo/StampaConfigurazione`.

## Medio

Creare `application-dev.properties` e `application-prod.properties` con valori diversi di `palestra.max-iscritti` e di `logging.level.it.corso`. Avviare l'applicazione con ciascun profilo in tre modi (proprietà nel file, argomento, variabile d'ambiente) e annotare per ognuno la riga «The following 1 profile is active» e il valore che il programma stampa.

```bash
java -jar target/palestra-configurazione-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
SPRING_PROFILES_ACTIVE=prod java -jar target/palestra-configurazione-0.0.1-SNAPSHOT.jar
```

In PowerShell: `$env:SPRING_PROFILES_ACTIVE="prod"`, poi il comando `java -jar`. La variabile resta impostata: per toglierla, `Remove-Item Env:SPRING_PROFILES_ACTIVE`.

## Difficile

1. Aggiungere `@Validated`, `@Positive` su `maxIscritti` e `@NotBlank` su `nome`; impostare `max-iscritti=-1` e leggere il messaggio di errore completo.
2. Impostare `max-iscritti` nel file, in una variabile d'ambiente (`PALESTRA_MAXISCRITTI`) e come argomento (`--palestra.max-iscritti=...`), e scrivere quale valore vince in ogni combinazione. Provare senza profili attivi.
3. Spiegare perché la password di un database non deve stare in `application.properties` nel repository e come si passa da variabile d'ambiente.
