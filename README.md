# Che si fa stasera?
Un progetto di **Maggio Ciro**

API REST e sito web per gli eventi estivi del Gargano e dintorni (sagre, concerti, sport, cultura, feste e gite).
Progetto backend realizzato con Spring Boot, PostgreSQL e Docker, con un frontend in HTML, CSS e JavaScript servito dalla stessa applicazione.

## Tecnologie
Java 25 · Spring Boot 4.1.2 · Spring Data JPA · Spring Security (HTTP Basic) · PostgreSQL · Maven · Docker / Docker Compose · JUnit 5, Mockito e H2 (test) · HTML, CSS e JavaScript (moduli ES)

## Avvio con Docker
Servono Docker Desktop (acceso) e Git. Le porte `8080` (sito e API) e `5433` (database) devono essere libere.

```
git clone https://github.com/cirom12/chesifastasera.git
cd chesifastasera
copy .env.example .env
docker compose up --build
```
Il comando `copy` è per Windows; su macOS e Linux usa `cp .env.example .env`.

Prima di avviare, apri `.env` e compila **tutte e due** le password, altrimenti `docker compose` si ferma con un messaggio:
- `DB_PASSWORD`: la password del database;
- `ADMIN_PASSWORD`: la password dell'amministratore (vedi [Autenticazione](#autenticazione)).

Poi apri `http://localhost:8080`: il sito e l'API (`/api/events`) rispondono sullo stesso indirizzo.
Il database parte vuoto: aggiungi i primi eventi con la [collezione Postman](#collezione-postman).

Per fermare tutto: `docker compose down` (i dati restano nel volume). Per cancellare anche i dati: `docker compose down -v`.

## Avvio in locale (senza Docker)
1. Installa PostgreSQL e crea il database `chesifastasera`.
2. Imposta le variabili d'ambiente:
 - `DB_PASSWORD`: la password dell'utente `postgres`;
 - `ADMIN_PASSWORD`: la password dell'amministratore, obbligatoria (facoltativa `ADMIN_USER`, predefinita `admin`).
3. Avvia l'app: `.\mvnw spring-boot:run` (su macOS e Linux `./mvnw spring-boot:run`).

## Frontend
Il sito è servito dall'applicazione stessa su `http://localhost:8080` e usa l'API. È scritto in HTML, CSS e JavaScript (moduli ES), senza librerie né build, e si trova in `src/main/resources/static`.

Di default mostra gli eventi di oggi ("Eventi di stasera"); si può cambiare giorno, cercare per testo, filtrare per categoria, prezzo e città, e segnare i preferiti (salvati nel browser).
La ricerca cerca in titolo, luogo, città e descrizione.

## Endpoint
| Metodo | URL | Descrizione | Accesso |
|---|---|---|---|
| GET | `/api/events` | Elenco eventi (con filtri), ordinati per data di inizio | Pubblico |
| GET | `/api/events/{id}` | Dettaglio di un evento | Pubblico |
| POST | `/api/events` | Crea un evento | Amministratore |
| PUT | `/api/events/{id}` | Sostituisce un evento | Amministratore |
| DELETE | `/api/events/{id}` | Elimina un evento | Amministratore |

### Filtri (opzionali e combinabili)
| Parametro | Esempio | Significato |
|---|---|---|
| `category` | `FESTIVAL` | Categoria: `CONCERT`, `FESTIVAL`, `PARTY`, `CULTURE`, `SPORT`, `TRIP` |
| `city` | `Termoli` | Città (senza distinzione tra maiuscole e minuscole) |
| `free` | `true` | Solo eventi gratuiti (`false` = a pagamento) |
| `date` | `2026-06-27` | Eventi attivi in quel giorno |

Esempio: `GET /api/events?category=FESTIVAL&city=Termoli`

## Autenticazione
La lettura (`GET`) è pubblica. Creare, modificare ed eliminare eventi (`POST`, `PUT`, `DELETE`) richiede l'autenticazione **HTTP Basic** con l'utente amministratore.

Le credenziali non sono nel codice ma nelle variabili d'ambiente `ADMIN_USER` (predefinita: `admin`) e `ADMIN_PASSWORD` (obbligatoria: senza, l'applicazione non parte).
Senza credenziali, o con credenziali errate, la risposta è `401 Unauthorized` con lo stesso formato JSON degli altri errori.

> **Limite noto:** HTTP Basic invia le credenziali codificate (Base64), non cifrate. Per un uso reale l'applicazione va esposta tramite HTTPS.

## Collezione Postman
Nel file `docs/postman/che-si-fa-stasera.postman_collection.json` trovi richieste pronte per tutti gli endpoint.

1. In Postman: **Import** e seleziona il file. L'indirizzo base è nella variabile `baseUrl` e l'utente nella variabile `adminUser`.
2. Crea un *Environment* con una variabile `adminPassword` (la tua `ADMIN_PASSWORD`) e selezionalo in alto a destra. La password non è inclusa nel file esportato.

## Esempio di evento
Corpo di un `POST` o di un `PUT` (richiede l'autenticazione):
```json
{
 "title": "Borgo diVino in Tour 2026",
 "startDate": "2026-06-26",
 "endDate": "2026-06-28",
 "city": "Termoli",
 "place": "Borgo Antico",
 "category": "FESTIVAL",
 "free": false,
 "ticketPrice": "A pagamento",
 "time": "Dalle ore 18:00",
 "description": "Tre giorni dedicati al vino di qualità.",
 "contacts": null,
 "ticketUrl": "https://www.borgodivino.it"
}
```
Obbligatori: `title`, `startDate`, `city`, `category`. `endDate` è facoltativa (vuota = evento di un solo giorno).

## Formato degli errori
Gli errori `400` (dati non validi) e `401` (autenticazione mancante o errata) hanno questo formato:
```json
{
 "status": 400,
 "message": "Dati non validi",
 "details": ["Il titolo è obbligatorio"],
 "timestamp": "2026-11-17T10:30:00"
}
```
Un evento inesistente risponde `404` con il corpo vuoto.

## Schema del database
Tabella `events`, creata automaticamente all'avvio da Hibernate:
| Colonna | Tipo | Note |
|---|---|---|
| id | bigint | chiave primaria, autogenerata |
| title | varchar(255) | obbligatorio |
| start_date | date | obbligatoria |
| end_date | date | facoltativa |
| city | varchar(255) | obbligatoria |
| place | varchar(255) | facoltativo |
| category | varchar(255) | obbligatoria, testo dell'enum |
| free | boolean | obbligatorio |
| ticket_price, time, ticket_url | varchar(255) | facoltativi |
| description | varchar(2000) | facoltativa |
| contacts | varchar(1000) | facoltativo |

## Struttura del progetto
```
src/main/java/com/cirosoft/chesifastasera/
 config/ sicurezza (HTTP Basic)
 controllers/ endpoint REST
 services/ logica dell'applicazione
 repositories/ accesso al database (Spring Data JPA)
 models/ entità Event e categorie
 exceptions/ gestione uniforme degli errori
src/main/resources/static/ frontend (index.html, css, js, img)
docs/postman/ collezione Postman
```

## Test
Tutti i test, senza bisogno di database né di variabili d'ambiente (usano H2 in memoria):
```
.\mvnw test
```

## Licenza
Vedi il file `LICENSE`.