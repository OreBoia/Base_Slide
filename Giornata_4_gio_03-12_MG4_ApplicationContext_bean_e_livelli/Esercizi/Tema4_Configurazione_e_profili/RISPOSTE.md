# Tema 4: risposte scritte

## Medio: profili

| Modo di attivazione | Profilo | Riga «The following 1 profile is active» | `maxIscritti` stampato |
| --- | --- | --- | --- |
| Proprietà nel file | `dev` | | |
| Proprietà nel file | `prod` | | |
| `--spring.profiles.active` | `dev` | | |
| `--spring.profiles.active` | `prod` | | |
| Variabile d'ambiente | `dev` | | |
| Variabile d'ambiente | `prod` | | |

## Difficile

Messaggio di errore completo con `max-iscritti=-1`:

```
```

Quale valore vince (usare un numero diverso in ogni fonte):

| File | Variabile d'ambiente | Argomento | Valore stampato |
| --- | --- | --- | --- |
| sì | no | no | |
| sì | sì | no | |
| sì | no | sì | |
| sì | sì | sì | |

Perché la password di un database non deve stare in `application.properties` nel repository:

Come si passa da variabile d'ambiente:
