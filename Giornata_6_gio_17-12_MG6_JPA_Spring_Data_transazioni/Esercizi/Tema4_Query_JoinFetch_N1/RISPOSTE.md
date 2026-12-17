# Tema 4: risposte scritte

## Facile: la query in SQL

```sql
-- TODO: la stessa query scritta in SQL
```

| # | In JPQL | In SQL |
| --- | --- | --- |
| 1 | | |
| 2 | | |
| 3 | | |

## Medio: prima e dopo

| | Numero di `SELECT` per `GET /api/abbonamenti` |
| --- | --- |
| Prima (`findAll`) | |
| Dopo (`JOIN FETCH` o `@EntityGraph`) | |

La risposta JSON è cambiata?

## Difficile

Eccezione ottenuta con `open-in-view=false`:

Quale correzione lascia il problema N+1 e quale lo risolve (cinque righe):

Iscritti restituiti:

| Query | Nomi | Sara Blu c'è? |
| --- | --- | --- |
| `LEFT JOIN FETCH` | | |
| `JOIN FETCH` | | |
