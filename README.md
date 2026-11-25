# CityLogic — SimCity Lite Engine

## 1. Descrizione del Progetto

**CityLogic** è un motore di simulazione urbana rule-based sviluppato in Java, focalizzato sul Domain Model piuttosto che sulla grafica. Il sistema modella una griglia urbana configurabile (default 20×20 celle) dove l'utente posiziona edifici e infrastrutture per ottimizzare le metriche cittadine attraverso cicli di simulazione chiamati **tick**.

### Obiettivi

- Simulare la crescita di una città virtuale attraverso un motore a regole deterministiche
- Permettere all'utente di sperimentare strategie di pianificazione urbana (posizionamento edifici, attivazione policy)
- Fornire feedback quantitativo sull'efficacia delle scelte tramite metriche aggregate (Budget, Population, Pollution, Happiness, Jobs, Health, Safety)

### Funzionalità Principali

| Area | Descrizione |
|------|-------------|
| **Urban Grid** | Griglia logica dove posizionare Buildings (Residential, Industrial, Commercial) e Infrastructure (Power Plants, Parks, Roads). Ogni oggetto piazzato impatta il City State globale. |
| **Simulation Engine** | Meccanismo a tick che itera sulla griglia, aggiorna le metriche globali e applica le regole di crescita (es. le zone residenziali non crescono senza una Power Plant vicina). |
| **Policy & Strategy** | Sistema di ordinanze cittadine (es. Environmental Tax, Industrial Expansion) implementato con lo Strategy Pattern. Il calcolo di inquinamento e reddito cambia dinamicamente in base alla policy attiva. |
| **Persistence** | Salvataggio e caricamento dello stato completo della città in formato JSON tramite Jackson. |
| **Dashboard** | Interfaccia Java Swing con visualizzazione real-time di griglia, metriche, trend (tabella e grafici a linee), log eventi e controlli di simulazione. |
| **Random Events** | Sistema di eventi dinamici (Fire, Economic Crash, Heatwave, Wildfire, Attack) che notificano gli edifici coinvolti tramite Observer Pattern. |
| **Citizen Satisfaction** | Modello di soddisfazione multi-dimensionale (Jobs, Health, Safety) che alimenta l'indice di Happiness complessivo. |

### Design Patterns Utilizzati

- **Strategy Pattern** — Policy cittadine intercambiabili a runtime
- **Factory Pattern** — Creazione di edifici tramite `BuildingFactory` senza dipendenze su classi concrete
- **Observer Pattern** — Dashboard e StatusLogger osservano il CityState per aggiornamenti disaccoppiati

---

## 2. Istruzioni di Installazione e Lancio

### Prerequisiti

Installare **JDK 25** e **Apache Maven 3.9.x**. È sufficiente decomprimere gli archivi in una cartella locale (es. `C:\Java\`).

### Configurazione dell'Ambiente

Configurare le variabili d'ambiente (Windows CMD):

```bat
set JAVA_HOME=C:\Java\jdk-25.0.3+9
set PATH=%JAVA_HOME%\bin;%PATH%
set PATH=C:\Java\apache-maven-3.9.15\bin;%PATH%
```

In alternativa, configurare `JAVA_HOME` e `PATH` nelle variabili d'ambiente di sistema per renderle persistenti.

### Compilazione

```bash
cd citylogic
mvn compile
```

### Esecuzione dei Test

```bash
mvn test
```

Per generare il report HTML dei test:

```bash
mvn verify
```

Il report viene generato in `citylogic/target/site/surefire-report.html`.

### Lancio dell'Applicazione

```bash
cd citylogic
mvn exec:java
```

Oppure, per compilare e lanciare in un unico comando:

```bash
mvn compile exec:java
```

Il programma avvia la simulazione con una finestra Java Swing (CityDashboard) che mostra la griglia, le metriche, i trend e il log eventi. L'utente può interagire posizionando edifici, avanzando i tick e cambiando policy.

---

## 3. Ambiente di Esecuzione e Vincoli Tecnici

| Requisito | Valore |
|-----------|--------|
| **Linguaggio** | Java 25 |
| **Build System** | Apache Maven ≥ 3.9.x |
| **Sistema Operativo** | Windows, macOS, Linux (qualsiasi piattaforma con JDK 25) |
| **Interfaccia Grafica** | Java Swing (incluso nel JDK, nessuna dipendenza aggiuntiva) |
| **Encoding** | UTF-8 |

### Vincoli

- **Java 25 obbligatorio**: il `pom.xml` specifica `<maven.compiler.source>25</maven.compiler.source>`. Versioni precedenti del JDK non sono supportate.
- **Nessun database**: la persistenza è interamente basata su file JSON. Non sono richiesti servizi esterni.
- **Nessuna dipendenza runtime su librerie UI esterne**: l'interfaccia utilizza esclusivamente Java Swing, incluso nel JDK standard.
- **Connessione Internet non richiesta** a runtime. Maven richiede connessione solo al primo download delle dipendenze.

---

## 4. Software Reuse e SBOM (Software Bill of Materials)

Il progetto riutilizza le seguenti librerie esterne, gestite come dipendenze Maven:

| Libreria | Versione | Scope | Funzione |
|----------|----------|-------|----------|
| **Jackson Databind** (`com.fasterxml.jackson.core:jackson-databind`) | 2.17.0 | Runtime | Serializzazione/deserializzazione JSON per il salvataggio e caricamento dello stato della città (griglia, metriche, policy attiva). Utilizzata dal `PersistenceManager`. |
| **JUnit Jupiter** (`org.junit.jupiter:junit-jupiter`) | 5.10.2 | Test | Framework di testing automatizzato per unit test. Il progetto include 214 test case che coprono tutte le classi significative del dominio e del motore di simulazione. |

### Dipendenze Transitive Rilevanti (incluse da Jackson)

| Libreria | Funzione |
|----------|----------|
| `jackson-core` | Parser/generator JSON a basso livello |
| `jackson-annotations` | Annotazioni per il mapping oggetti-JSON |

### Nota sulla Supply Chain

Tutte le dipendenze sono scaricate dal Maven Central Repository ufficiale. Non vengono utilizzati repository privati o librerie non verificate. Le versioni sono fissate nel `pom.xml` per garantire build riproducibili.

---

## 5. Strumenti AI Utilizzati

Lo sviluppo del progetto è stato assistito da strumenti di intelligenza artificiale in tutte le fasi:

| Fase | Strumento | Utilizzo |
|------|-----------|----------|
| User Stories | GitHub Copilot (Claude) | Drafting e raffinamento delle user stories su Jira |
| Design | GitHub Copilot (Claude) | Generazione di scheletri UML e definizione architetturale |
| Coding | GitHub Copilot (Claude) | Code generation guidata con richiesta esplicita di design patterns (Strategy, Factory, Observer) |
| Testing | GitHub Copilot (Claude) | Generazione automatica di test case, inclusi edge case (budget negativo, griglia piena, eventi simultanei) |
| Documentazione | GitHub Copilot (Claude) | Supporto alla stesura di documentazione tecnica |

Il registro cronologico completo dei prompt utilizzati durante lo sviluppo (con testo verbatim, autore, modello AI e fase) è disponibile nel file [`Prompts_log.md`](Prompts_log.md).
