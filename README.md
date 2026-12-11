# FashionWise — Asistent inteligent pentru cumpărături vestimentare

[![CI — teste + Javadoc](https://github.com/Pop-Iuliu/FashionWise/actions/workflows/ci.yml/badge.svg)](https://github.com/Pop-Iuliu/FashionWise/actions/workflows/ci.yml)
[📘 Javadoc publicat (GitHub Pages)](https://pop-iuliu.github.io/FashionWise/)

**Status:** Demo Ready (toate cele 7 sprint-uri implementate)

## Descrierea proiectului
**FashionWise** este o aplicație web dezvoltată în **Java (Spring Boot)** destinată gestionării și optimizării cumpărăturilor vestimentare. Aplicația ajută utilizatorii să își monitorizeze garderoba, să calculeze automat **costul per purtare (Cost Per Wear)**, să își urmărească bugetul și să ia decizii de cumpărare mai responsabile cu ajutorul **Google Gemini AI** (analiză de text și imagini).

### Problema rezolvată
Multe persoane cumpără articole vestimentare fără a evalua suficient utilitatea acestora sau raportul dintre preț și frecvența purtării, ajungând să cheltuiască sume importante pe haine purtate rar sau deloc. FashionWise transformă istoricul garderobei în statistici clare și recomandări personalizate înainte de o nouă achiziție.

---

## Funcționalități implementate
- **Gestionarea articolelor vestimentare:** adăugare, vizualizare, editare și ștergere articole (denumire, categorie, culoare, stil, poză, notițe) — `WardrobeController` + `ClothingItemService`.
- **Înregistrarea achizițiilor:** preț, data cumpărării și magazinul, salvate odată cu articolul.
- **Monitorizarea purtărilor & Cost Per Wear:** buton rapid „+1 purtare”, istoric complet, calculul automat `preț / număr de purtări` (rotunjire `HALF_UP`, caz special: 0 purtări → CPW = preț).
- **Identificarea articolelor rar utilizate:** prag configurabil (implicit ≤ 2 purtări), filtru și badge dedicat în listă.
- **Gestionarea bugetului & Statistici:** buget lunar (create-or-update), bară de progres cu avertismente la 80% / depășire, statistici lunare/anuale, distribuție pe categorii și clasamente pe baza CPW.
- **Încărcarea și stocarea imaginilor:** upload securizat (doar JPEG/PNG/WebP, nume `UUID`, protecție path traversal), thumbnail-uri în listă și poză mare în detaliu.
- **Recomandări inteligente AI (Google Gemini — text):** evaluarea „merită să cumpăr?” cu context real din baza de date (buget rămas, articole din aceeași categorie, câte sunt rar purtate), verdict `RECOMANDAT / ANALIZEAZĂ / EVITĂ` + fallback determinist pe reguli locale când AI-ul nu e disponibil — demo-ul nu crapă niciodată.
- **Analiza imaginilor (Gemini Vision) & articole similare:** încarcă poza articolului dorit → AI-ul extrage tipul, culoarea și stilul (JSON structurat, parsare tolerantă) → `SimilarityService` calculează un scor transparent de similaritate (categorie +50, culoare +30, stil +20, fără diacritice/majuscule) și evidențiază duplicatele din garderobă.
- **Date demo + paginae de eroare prietenoase:** profil `demo` cu o garderobă realistă (9 articole, 49 purtări), tratare globală 404/500.

---

## Stack tehnologic
- **Backend:** Java 21 + Spring Boot 4.2.0 (Maven Wrapper `./mvnw`)
- **Frontend:** Thymeleaf + HTML5 / CSS3 (fără librării JS externe)
- **Bază de date:** MySQL 8.4 (prin Docker Compose) + H2 pentru teste automate și rulare locală rapidă
- **AI API:** Google Gemini API (`gemini-2.5-flash`) **sau** inferență OpenCode (`glm-5.3-flash`, endpoint compatibil OpenAI) — selectabile prin `fashionwise.ai.provider`
- **Versionare:** Git & GitHub

---

## AI: trei providere, aceeași interfață

Clientul AI activ se alege prin `fashionwise.ai.provider` (sau variabila `AI_PROVIDER` din `.env`):

| Provider | Valoare | Model implicit | Cheie (în `.env`) | Suport imagini |
|---|---|---|---|---|
| **Google Gemini** (implicit) | `gemini` | `gemini-2.5-flash` | `GEMINI_API_KEY` | ✔ |
| **OpenCode** | `opencode` | `glm-5.3-flash` | `OPENCODE_API_KEY` | ✔ (multimodal) |
| **Groq** | `groq` | `llama-3.3-70b-versatile` (+ `meta-llama/llama-4-scout-17b-16e-instruct` pentru imagini) | `GROQ_API_KEY` | ✔ (model vision separat) |

Toate implementează interfața `AiClient` (OpenCode și Groq partajează clasa de bază `OpenAiCompatibleAiClient` — ambele API-uri sunt compatibile OpenAI), deci restul aplicației (consultant, analiză imagini) nu știe ce provider rulează. Când AI-ul nu e configurat sau eșuează, consultantul cade automat pe reguli locale deterministe.

```bash
# comută pe OpenCode / GLM-5.3-Flash
AI_PROVIDER=opencode
OPENCODE_API_KEY=cheia_ta_din_console.opencode.ai
```

---

## Arhitectura aplicației

```mermaid
flowchart LR
    User(["Utilizator / Browser"]) -->|HTTP / HTML| Web["Spring MVC Controllers<br/>& Thymeleaf Views"]
    Web --> Services["Business Services<br/>Wardrobe / Wear / Budget<br/>Statistics / Advisor / Similarity"]
    Services --> Repos["Spring Data JPA<br/>Repositories"]
    Services --> Storage[("Stocare locală imagini<br/>uploads/")]
    Services -->|provider: gemini| Gemini["Google Gemini API<br/>Text & Vision"]
    Services -->|provider: opencode| OCode["OpenCode Inference<br/>GLM-5.3-Flash (OpenAI-compatible)"]
    Services -->|provider: groq| Groq["Groq API<br/>Llama 3.3 / Llama 4 Scout"]
    Repos --> DB[("MySQL 8.4<br/>Docker")]
```

---

## Diagramă UML

### 1. Diagramă UML de Clase (Domeniu & Servicii principale)

```mermaid
classDiagram
    direction LR

    class User {
        -Long id
        -String name
        -String email
        -LocalDateTime createdAt
        +getId() Long
        +getName() String
        +getEmail() String
    }

    class ClothingItem {
        -Long id
        -String name
        -String category
        -String color
        -String style
        -String imagePath
        -String notes
        +getWearCount() int
        +getCostPerWear() BigDecimal
        +isRarelyWorn() boolean
    }

    class Purchase {
        -Long id
        -BigDecimal price
        -LocalDate purchaseDate
        -String store
    }

    class WearRecord {
        -Long id
        -LocalDate wornDate
        -String notes
    }

    class Budget {
        -Long id
        -BigDecimal amountLimit
        -int year
        -int month
    }

    class GeminiProperties {
        <<record>>
        +String apiKey
        +String model
        +String baseUrl
        +isConfigured() boolean
    }

    class GeminiService {
        -GeminiProperties properties
        -RestClient restClient
        +isConfigured() boolean
        +tryGenerate(String prompt) Optional~String~
        +tryAnalyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) Optional~String~
        +generateRecommendation(String prompt) String
        +analyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) String
    }

    class PurchaseAdvisorService {
        +evaluate(PurchaseAdviceRequest request) PurchaseAdviceResponse
        +buildPrompt(...) String
    }

    class ImageAnalysisService {
        +analyze(byte[] imageBytes, String mimeType) ImageAnalysisResult
        +parse(String raw) ImageAnalysisResult
    }

    class SimilarityService {
        +findSimilarItems(ImageAnalysisResult target, int minScore) List~SimilarItemMatch~
        +normalize(String value) String
    }

    class ImageStorageService {
        +store(MultipartFile file) String
        +deleteIfExists(String fileName) void
    }

    User "1" *-- "0..*" ClothingItem : deține
    User "1" *-- "0..*" Budget : stabilește
    ClothingItem "1" *-- "0..1" Purchase : are achiziție
    ClothingItem "1" *-- "0..*" WearRecord : are purtări

    GeminiService --> GeminiProperties : folosește
    PurchaseAdvisorService --> GeminiService : recomandări text
    PurchaseAdvisorService --> BudgetService : buget rămas
    ImageAnalysisService --> GeminiService : Gemini Vision
    SimilarityService --> ClothingItem : compară garderoba
    ClothingItem --> ImageStorageService : salvează/șterge poze
```

### 2. Diagramă UML de Secvență — Analiză imagine & recomandare AI

```mermaid
sequenceDiagram
    actor U as Utilizator
    participant C as AdvisorController
    participant IA as ImageAnalysisService
    participant G as GeminiService (Gemini Vision)
    participant S as SimilarityService
    participant DB as MySQL (JPA)

    U->>C: Încarcă imagine articol dorit
    C->>IA: analyze(imageBytes, mimeType)
    IA->>G: tryAnalyzeClothingImage(imageBytes, mimeType, prompt)
    G-->>IA: JSON (category, color, style, description)
    IA-->>C: ImageAnalysisResult
    C->>S: findSimilarItems(userId, result)
    S->>DB: findByUserId(userId)
    DB-->>S: List<ClothingItem>
    S-->>C: Top articole similare + scor %
    C-->>U: Afișează atribute detectate, articole similare & recomandare
```

---

## Structura proiectului
```text
.
├── docker-compose.yml                         # Container MySQL 8.4 local
├── pom.xml                                    # Configurație Maven (Spring Boot 4.2.0, Java 21, plugin Javadoc)
├── sprints.md                                 # Plan detaliat pe 7 sprint-uri (YAGNI, Javadoc, Testare)
├── .env.example                               # Exemplu variabile de mediu (DB, GEMINI_API_KEY, OPENCODE_API_KEY, AI_PROVIDER)
└── src
    ├── main
    │   ├── java/ro/fashionwise
    │   │   ├── FashionWiseApplication.java    # Punct de intrare Spring Boot
    │   │   ├── config/                        # Configurări (Gemini/OpenCode/Groq properties, WebConfig, DemoDataLoader)
    │   │   ├── controller/                    # Controllere Spring MVC (Home, Wardrobe, Budget, Statistics, Advisor)
    │   │   ├── dto/                           # Formulare (mutabile, validări Jakarta) + DTO-uri statistici/AI
    │   │   ├── exception/                     # ResourceNotFoundException + GlobalExceptionHandler (404/500)
    │   │   ├── model/                         # Entități JPA (User, ClothingItem, Purchase, WearRecord, Budget)
    │   │   ├── repository/                    # Interfețe Spring Data JPA (+ interogări agregate)
    │   │   ├── service/                       # Business + AiClient: Gemini, OpenCode-GLM, Groq, advisor, similaritate
    │   │   └── util/                          # Utilitare (etichete perioade în română)
    │   └── resources
    │       ├── application.properties         # Configurație implicită (MySQL + Gemini + upload)
    │       ├── application-h2.properties      # Profil local H2 (fără Docker)
    │       ├── static/css|js                  # Stiluri și scripturi interfață
    │       └── templates/                     # Vizualizări Thymeleaf (dashboard, garderobă, buget, statistici, advisor, error)
    └── test
        ├── java/ro/fashionwise/               # 84 teste (JUnit 5, Mockito, MockMvc, MockRestServiceServer)
        └── resources/application.properties   # Configurație H2 in-memory pentru teste
```

---

## Convenții de dezvoltare
Planul complet de dezvoltare este detaliat în [**`sprints.md`**](./sprints.md) (7 sprint-uri, toate implementate), iar documentația de prezentare (rolul fiecărui fișier, Javadoc și punctele de analiză) în [**`documentatie-proiect.md`**](./documentatie-proiect.md). Acestea respectă:
- **YAGNI:** doar funcționalitățile necesare cerințelor și demo-ului, fără supraproiectare.
- **Javadoc:** clasele și metodele publice sunt documentate (`./mvnw javadoc:javadoc` se generează fără erori), inclusiv `package-info` pentru fiecare pachet.
- **Testare:** 84 de teste automate — unitare (JUnit 5 + Mockito), de persistență (H2), web (MockMvc) și integrare API (MockRestServiceServer) — rulate cu `./mvnw test`.

---

## Quick Start

### 1. Configurare variabile de mediu
```bash
cp .env.example .env
# Alege providerul AI (AI_PROVIDER=gemini sau opencode) și scrie cheia aferentă:
#  - GEMINI_API_KEY: https://aistudio.google.com/apikey
#  - OPENCODE_API_KEY: https://opencode.ai/console
```

### 2. Pornire bază de date (MySQL în Docker)
```bash
docker compose up -d
```

### 3. Pornire aplicație
```bash
./mvnw spring-boot:run
```
Aplicația va fi disponibilă la `http://localhost:8080`.

> **Fără Docker (profil H2 local):**
> ```bash
> ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
> ```
> Consola H2 este disponibilă la `http://localhost:8080/h2-console`.

> **Cu date demo (garderobă realistă preîncărcată):**
> ```bash
> ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2,demo
> ```
> Se inserează 9 articole, 49 purtări și un buget lunar — doar dacă baza de date este goală.

### 4. Rulare teste & documentație
```bash
./mvnw test            # 94 de teste automate
./mvnw javadoc:javadoc # documentația Javadoc în target/reports/apidocs
```

### 5. CI automat (GitHub Actions)
La fiecare push/PR pe `main`, workflow-ul [`ci.yml`](./.github/workflows/ci.yml) rulează automat testele și publică Javadoc-ul la **https://pop-iuliu.github.io/FashionWise/** (GitHub Pages).

---

## Rulare pe Windows (pachet de trimis cuiva)

Pentru un calculator Windows fără Java instalat:
1. Instalează Java 21: `winget install EclipseAdoptium.Temurin.21.JDK`
2. **Dublu-click pe `start-windows.bat`** → pornește cu baza H2 locală + date demo
3. Deschide **http://localhost:8080**

Ghid pas cu pas pentru destinatar: [`README-WINDOWS.md`](./README-WINDOWS.md).
Cheia AI se pune în `.env` (nu se versionază în Git — trimite-o separat sau prin pachetul zip).

---

---

## Scenariul demo (5–7 minute)
1. **Dashboard** (`/`) — imagine de ansamblu: articole, purtări, cheltuieli, buget curent, status Gemini AI.
2. **Garderobă** (`/wardrobe`) — adăugare articol cu poză → „+1 purtare” → scăderea Cost Per Wear → filtru „Doar rar purtate”.
3. **Buget** (`/budget`) & **Statistici** (`/stats`) — bară de progres, avertizare la 80%, evoluție lunară, distribuție pe categorii.
4. **Consultant AI** (`/advisor`) — „Blugi slim, 320 RON” cu 2 blugi deja în garderobă → verdict `ANALIZEAZĂ` + recomandare Gemini.
5. **Verifică după poză** (`/advisor/image`) — încarcă poza unui articol dorit → tip/culoare/stil detectate de Gemini Vision → articole similare evidențiate cu scor de similaritate.
6. **Calitate** — `./mvnw test` (84 verzi) și `./mvnw javadoc:javadoc` (fără erori).
