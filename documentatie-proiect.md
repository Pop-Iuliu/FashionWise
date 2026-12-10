# FashionWise — Documentație de prezentare

*Document de prezentare pentru susținerea proiectului: descrierea aplicației, rolul fiecărui fișier din cod, convențiile de documentație (Javadoc) și punctele de analiză.*

---

## Cuprins
1. [Prezentarea proiectului](#1-prezentarea-proiectului)
2. [Prezentarea codului — ce face fiecare fișier](#2-prezentarea-codului)
3. [Despre Javadoc: l-am folosit și de ce stil ne-am inspirat](#3-despre-javadoc)
4. [Punctele de analiză](#4-punctele-de-analiză)

---

## 1. Prezentarea proiectului

### 1.1 Ce este FashionWise
**FashionWise** este o aplicație web Java care ajută utilizatorii să ia decizii de cumpărare vestimentare mai responsabile. Utilizatorul își înregistrează articolele din garderobă (preț, dată, magazin, poză), marchează de fiecare dată când le poartă, iar aplicația calculează automat **Cost Per Wear (CPW)** — costul real al fiecărui articol raportat la cât de des este purtat.

Pe baza acestui istoric, aplicația:
- evidențiază **articolele rar purtate** (bani „blocați” în haine nefolosite);
- ține evidența unui **buget lunar** și avertizează la 80% consum / depășire;
- generează **statistici lunare, anuale și pe categorii**;
- oferă, înainte de o achiziție nouă, un **consultant AI personalizat** („merită să cumpăr?”) conectat la datele reale din baza de date;
- analizează **poza unui articol dorit** (tip, culoare, stil) prin AI multimodal și compară cu garderoba existentă pentru a evita achizițiile duplicate.

### 1.2 Problema rezolvată
Mulți oameni cumpără haine fără să analizeze raportul preț/frecvență de utilizare. Un pulover de 400 RON purtat o singură dată „costă” 400 RON; purtat de 40 de ori, costă 10 RON. FashionWise face vizibilă această matematică și o transformă în recomandări concrete, înainte de cheltuirea banilor — nu după.

### 1.3 Stackul tehologic și de ce
| Componentă | Tehnologie | Justificare |
|---|---|---|
| Limbaj | **Java 21** | cerința proiectului; modele moderne (records, text blocks) |
| Backend | **Spring Boot 4.2** (Web MVC, Data JPA, Validation, Thymeleaf) | standard de industrie; stratificare clară; ecosistem matur |
| Build | **Maven** cu Maven Wrapper (`./mvnw`) | rulează fără instalare globală; reproducibil |
| Frontend | **Thymeleaf + HTML/CSS/JS vanilla** | render server-side, un singur artifact de livrat; fără toolchain Node |
| Bază de date | **MySQL 8.4** în Docker; **H2** pentru teste | MySQL = cerința de production-like; H2 in-memory = teste rapide, fără dependențe |
| AI | **3 providere interschimbabile**: Google Gemini (`gemini-2.5-flash`), OpenCode (`glm-5.3-flash`), Groq (Llama 3.3 / Llama 4 Scout) | multimodal (text+imagini); selecție prin config; fallback local dacă AI nu e disponibil |
| Testare | **JUnit 5, Mockito, MockMvc, MockRestServiceServer** | piramida de teste: unit → integrare → web → end-to-end |
| Versionare | **Git / GitHub** | standard |

### 1.4 Arhitectura pe scurt
Aplicația urmează arhitectura clasică stratificată Spring Boot:

```
Browser  ──HTTP──▶  Controller (strat web, Thymeleaf)
                         │
                         ▼
                    Service (logica de business, @Transactional)
                         │                    │
                         ▼                    ▼
                  Repository (Spring     Client AI (AiClient:
                  Data JPA, HQL)         Gemini/OpenCode/Groq)
                         │
                         ▼
                    MySQL / H2  +  uploads/ (imagini pe disc)
```

Principiul central: **controllerele nu conțin logică de business, iar serviciile nu știu de unde vin cererile (web) și unde merge răspunsul (template).** Comunicarea web↔business se face prin DTO-uri și formulare validate.

---

## 2. Prezentarea codului

### 2.1 Fișierele din rădăcina proiectului

| Fișier | Rol |
|---|---|
| `pom.xml` | Configurația Maven: părinte Spring Boot 4.2.0, Java 21, dependențele (web, thymeleaf, data-jpa, validation, mysql, h2), plugin-ul Javadoc cu encoding UTF-8 |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven Wrapper — permite rularea proiectului fără Maven instalat global |
| `docker-compose.yml` | Container MySQL 8.4: bază `fashionwise`, user dedicat, volum persistent, healthcheck |
| `.env.example` | Șablon pentru variabilele secrete: credențiale MySQL, `GEMINI_API_KEY`, `OPENCODE_API_KEY`, `GROQ_API_KEY`, `AI_PROVIDER` |
| `.gitignore` | Exclude din versionare: `target/`, `.env`, `uploads/`, `data/`, fișiere IDE |
| `README.md` | Ghidul principal: funcționalități, stack, diagrame UML (arhitectură, clase, secvență), Quick Start, scenariul de demo |
| `sprints.md` | Planul de dezvoltare pe 7 sprint-uri (toate implementate), cu principii YAGNI, Javadoc, testare și Definition of Done per sprint |
| `documentatie-proiect.md` | Documentația de prezentare: descrierea proiectului, rolul fiecărui fișier, convențiile de Javadoc (și inspirat de unde) + punctele de analiză pentru susținere |

### 2.2 Pachetul `ro.fashionwise` — punctul de intrare

| Fișier | Rol |
|---|---|
| `FashionWiseApplication.java` | Clasa principală `@SpringBootApplication` + `@ConfigurationPropertiesScan` — pornește contextul Spring, Tomcatul încorporat și activează legarea claselor de proprietăți AI |

### 2.3 Pachetul `model` — entitățile JPA (modelarea datelor)

| Fișier | Rol |
|---|---|
| `User.java` | Utilizatorul: nume, email (unic, validat), dată de creare. Deține relația „1:N” cu `ClothingItem` și `Budget` (cascadare completă). Table `users` |
| `ClothingItem.java` | **Inima domeniului**: articolul vestimentar (nume, categorie, culoare, stil, cale imagine, notițe). Conține regula-cheie de business: `getCostPerWear()` (preț/purtări, `HALF_UP`, caz special 0 purtări → CPW = preț), `getWearCount()` și `isRarelyWorn()` (prag `RARELY_WORN_THRESHOLD = 2`) |
| `Purchase.java` | Achiziția articolului: preț (`@DecimalMin 0`), data cumpărării (`@PastOrPresent` implicit la validare în formular), magazinul. Relație „1:1” cu `ClothingItem` |
| `WearRecord.java` | O singură purtare: data (+ notițe). Relație „N:1” cu articolul. Fiecare rând crește numărul de purtări și scade automat CPW |
| `Budget.java` | Bugetul lunar al utilizatorului: limită + (an, lună). Constraint unic pe `(user, an, lună)` la nivel de bază — o singură linie de buget per perioadă |
| `package-info.java` | Documentația pachetului (rolul modelării datelor) |

### 2.4 Pachetul `repository` — accesul la date

| Fișier | Rol |
|---|---|
| `UserRepository.java` | `findByEmail()` — utilizat la rezolvarea utilizatorului implicit |
| `ClothingItemRepository.java` | `findByUserId()` (lista garderobei), `findByUserIdAndCategoryIgnoreCase()` |
| `PurchaseRepository.java` | Interogările **agregate** pentru statistici: `sumTotalSpent()`, `sumSpentBetween(start, end)` (folosit la buget și total anual) și `sumByYearGroupedByMonth(year)` — HQL grupat pe lună pentru evoluția lunară |
| `WearRecordRepository.java` | Istoricul purtărilor unui articol (ordonat descrescător), numărare |
| `BudgetRepository.java` | `findByUserIdAndYearAndMonth()` — căutarea bugetului unei perioade |
| `package-info.java` | Documentația pachetului |

### 2.5 Pachetul `service` — logica de business (cea mai consistentă parte)

**Serviciile de business:**

| Fișier | Rol |
|---|---|
| `CurrentUserService.java` | Rezolvă utilizatorul „curent”. La nivel de demo: utilizator implicit unic creat la prima utilizare, cu protecție la concurență (`synchronized` + `@Transactional(REQUIRES_NEW)`) — punct unic de înlocuire când se adaugă autentificare reală |
| `ClothingItemService.java` | CRUD-ul complet al garderobei: listare cu **filtrare** (categorie, „rar purtate”) și **sortare** (`name_asc`, `cpw_desc`, `wears_asc`, `date_desc`), creare/actualizare articol+achiziție+imagine din formular, ștergere (cascadată + curățare fișier imagine). Încapsulează regulile de mapare formular→entitate |
| `WearRecordService.java` | Monitorizarea purtărilor: înregistrare (respinge date din viitor, menține coerența bidirecțională între articol și istoric), ștergere, istoric, `findRarelyWornForCurrentUser()` |
| `BudgetService.java` | Stabilirea bugetului (create-or-update, o linie per lună) și calculul `BudgetSummary`: cheltuit, rămas, procent (`HALF_UP`), depășire. Calculul pur matematic e separat (`buildSummary`) pentru testabilitate |
| `StatisticsService.java` | Agregările pentru rapoarte: total anual, evoluție lunară (HQL + completarea lunilor goale cu zero), distribuție pe categorii (cu CPW mediu), top „cel mai bun CPW” (doar purtate) și top „cel mai puțin utilizate” |
| `ImageStorageService.java` | Stocarea securizată a imaginilor pe disc: whitelist MIME (JPEG/PNG/WebP) + extensii, respingerea fișierelor goale, **nume generate UUID** (numele original nu ajunge pe disc → fără path traversal la salvare), verificarea căii la ștergere, curățare la înlocuire/ștergere articol |
| `PurchaseAdvisorService.java` | **Consultantul „merită să cumpăr?”**: agregă contextul real (buget rămas, nr. articole din categorie, câte rar purtate), construiește promptul structurat în română, trimite la clientul AI activ și extrage verdictul (`RECOMANDAT/ANALIZEAZĂ/EVITĂ`). La indisponibilitatea AI-ului: **fallback determinist pe reguli** (preț vs. buget, saturarea categoriei) — aplicația funcționează mereu |
| `ImageAnalysisService.java` | Analiza pozei prin AI multimodal: prompt care cere JSON strict (`category/color/style/description`), parsare tolerantă (elimină code-fences, găsește obiectul JSON, eșec → rezultat gol `unavailable()`, niciodată excepție în UI) |
| `SimilarityService.java` | Identificarea articolelor similare: scor transparent 0–100 (categorie +50, culoare +30, stil +20), normalizare cu `java.text.Normalizer` (fără diacritice, case-insensitive), prag minim 50, sortare descrescătoare |

**Stratul AI — abstractizarea providereelor:**

| Fișier | Rol |
|---|---|
| `AiClient.java` | **Interfața comună** a tuturor clienților AI: `isConfigured()`, `tryGenerate(prompt)`, `tryAnalyzeClothingImage(bytes, mime, prompt)` + metode default „prietenoase” (transformă erorile în mesaje afișabile). Datorită ei, consultantul și analiza de imagini nu știu ce model rulează |
| `OpenAiCompatibleAiClient.java` | Clasă de bază pentru API-urile **compatibile OpenAI**: legătura Chat Completions (text) + conținut multimodal `image_url` (data-URI base64), timeout-uri (10s conectare / 60s răspuns), parsarea răspunsului `choices[0].message.content`, erori → empty |
| `GeminiService.java` | Providerul **implicit**: protocolul nativ Google Gemini (`generateContent`, imagine inline base64, header `x-goog-api-key`). Activ la `fashionwise.ai.provider=gemini` |
| `OpenCodeService.java` | Provider **OpenCode** (opencode.ai): inferență pe `glm-5.3-flash` (multimodal). Activ la `fashionwise.ai.provider=opencode` |
| `GroqService.java` | Provider **Groq** (api.groq.com): `llama-3.3-70b-versatile` pentru text și `llama-4-scout` pentru imagini (modele separate, pentru că Groq are modele specializate). Activ la `fashionwise.ai.provider=groq` |
| `package-info.java` | Documentația pachetului |

### 2.6 Pachetul `controller` — stratul web (Spring MVC)

| Fișier | Rol |
|---|---|
| `HomeController.java` | Dashboard-ul `/`: număr de articole/purtări, cheltuieli lunare și totale, starea bugetului curent, providerul AI activ și statusul configurării |
| `WardrobeController.java` | CRUD-ul garderobei: `/wardrobe` (listă cu filtre/sortări), `/new`, `POST` creare, `/{id}` (detaliu cu CPW și istoric purtări), `/{id}/edit`, `POST /{id}` actualizare, `/{id}/delete`, plus purtările: `/wears/quick` („+1 azi”), `/wears` (cu dată + notițe), `/wears/{id}/delete`. Erorile de validare și de imagine reapar în formular |
| `BudgetController.java` | `/budget`: formular an/lună/limită + rezumatul consumului (bară de progres, avertismente la 80% și la depășire) |
| `StatisticsController.java` | `/stats?year=`: total anual, evoluție lunară (12 luni, cu bare CSS normalizate), distribuție pe categorii, clasamentele CPW |
| `AdvisorController.java` | `/advisor`: formular „merită să cumpăr?” → `POST /evaluate` → afișează verdictul; `/advisor/image`: încarcă o poză → analiza AI → articole similare din garderobă, cu butoane de precompletare spre consultant și spre adăugarea în garderobă |
| `package-info.java` | Documentația pachetului |

### 2.7 Pachetul `dto` — obiectele de transfer

| Fișier | Rol |
|---|---|
| `ClothingItemForm.java` | Formularul articolului (mutabil, pentru legare MVC): denumire, categorie, culoare, stil, notițe, preț, dată, magazin + câmpul `image` (multipart). Validări Jakarta (`@NotBlank`, `@DecimalMin`, `@PastOrPresent`). `fromEntity()` — precompletarea la editare |
| `WearRecordForm.java` | Formularul „adaugă purtare”: dată (gol = azi) + notițe |
| `BudgetForm.java` | Formularul bugetului: an (2000–2100), lună (1–12), limită (≥ 0) |
| `PurchaseAdviceForm.java` | Formularul consultantului AI: nume, categorie, preț estimat, culoare, stil, notițe |
| `BudgetSummary.java` | *Record* de citire: starea bugetului (limită, cheltuit, rămas, procent, depășire, `hasBudget`) |
| `CategoryExpenseStat.java` | *Record*: statistică pe categorie (nr. articole, total cheltuit, CPW mediu) |
| `MonthlyExpenseStat.java` | *Record*: statistică pe lună (total cheltuit, nr. achiziții) |
| `PurchaseAdviceRequest.java` | *Record*: cererea de consultanță (articolul vizat + preț estimat) |
| `PurchaseAdviceResponse.java` | *Record*: răspunsul consultantului (verdict, explicație, buget rămas, nr. articole similare, sursa: `ai`/`fallback`) |
| `ImageAnalysisResult.java` | *Record*: rezultatul analizei de imagine (category/color/style/description + `aiGenerated`) și `unavailable()` — rezultatul gol sigur pentru randare |
| `SimilarItemMatch.java` | *Record*: o potrivire de similaritate (articolul, scorul 0–100, atributele potrivite) |
| `package-info.java` | Documentația pachetului |

### 2.8 Pachetul `exception`

| Fișier | Rol |
|---|---|
| `ResourceNotFoundException.java` | Excepția de business pentru resurse inexistente (articol, purtare) |
| `GlobalExceptionHandler.java` | `@ControllerAdvice`: `ResourceNotFoundException` → pagina 404 prietenoasă, `NoResourceFoundException` (URL greșit) → 404, `MaxUploadSizeExceededException` → mesaj clar privind limita de 10 MB, orice altă excepție → pagina 500 |
| `package-info.java` | Documentația pachetului |

### 2.9 Pachetul `config`

| Fișier | Rol |
|---|---|
| `GeminiProperties.java` | Proprietăți tipizate pentru Gemini (`fashionwise.gemini.*`): cheie, model, bază URL |
| `OpenCodeProperties.java` | Proprietăți pentru OpenCode (`fashionwise.opencode.*`): cheie, model (`glm-5.3-flash`), bază URL |
| `GroqProperties.java` | Proprietăți pentru Groq (`fashionwise.groq.*`): cheie, model de chat, **model de vision separat**, bază URL |
| `WebConfig.java` | Servește imaginile salvate la `/uploads/**` din directorul local configurat |
| `DemoDataLoader.java` | `ApplicationRunner` pe profilul `demo`: dacă baza e goală, inserează o garderobă realistă (9 articole: purtate des, rar, deloc), achiziții pe ultimele luni și un buget consumat ~53% — scenariul perfect de prezentare |
| `package-info.java` | Documentația pachetului |

### 2.10 Pachetul `util`

| Fișier | Rol |
|---|---|
| `PeriodLabels.java` | Numele lunilor și etichetele „lună an” în limba română (formatare `Locale`-dependentă), evitând apeluri de tip `T(...)` în template-urile Thymeleaf |
| `package-info.java` | Documentația pachetului |

### 2.11 Resursele (`src/main/resources`)

| Fișier | Rol |
|---|---|
| `application.properties` | Configurația principală: MySQL (conectare din `.env`), JPA (`ddl-auto=update`, `open-in-view` explicit), Thymeleaf (cache off pentru dezvoltare), upload (10 MB), directorul de imagini, `fashionwise.ai.provider` + proprietățile celor 3 clienți AI |
| `application-h2.properties` | Profilul `h2`: bază H2 pe fișier în mod MySQL + consolă H2 la `/h2-console` — rulare completă fără Docker |
| `static/css/style.css` | Tot designul aplicației: layout, tabele, formulare, badge-uri, alerte, bare de progres, carduri de verdict AI — variabile CSS, fără framework |
| `static/js/app.js` | Singurul script: confirmarea ștergerii prin `data-item-name` (evită restricția Thymeleaf 3.1 privind string-urile în atribute de evenimente) |

### 2.12 Template-urile Thymeleaf (`src/main/resources/templates`)

| Fișier | Rol |
|---|---|
| `fragments/layout.html` | Fragmentele partajate: bara de navigare (cu evidențierea secțiunii active) și mesajele flash (succes/eroare) |
| `index.html` | Dashboard-ul: carduri de statistici, starea bugetului curent cu bară de progres, modulele disponibile |
| `wardrobe/list.html` | Lista garderobei: filtre (categorie, „rar purtate”, sortare), tabel cu thumbnail, purtări, CPW, badge „Rar purtat”, acțiuni; empty-state prietenos |
| `wardrobe/form.html` | Formularul unic de adăugare/editare: validări afișate pe câmpuri, `datalist` de categorii, upload imagine, preview la editare |
| `wardrobe/detail.html` | Detaliul articolului: poza, carduri (preț, purtări, CPW, dată), formularul de purtare, istoricul purtărilor |
| `budget/index.html` | Bugetul: formularul de setare, numerele cheie, bară de progres colorată (verde/galben/roșu), avertismente |
| `stats/index.html` | Statisticile: total anual, tabel lunar cu bare de magnitudine, distribuție pe categorii, topuri „cel mai bun CPW” și „cel mai puțin utilizate” |
| `advisor/index.html` | Consultantul AI: formularul + cardul de verdict (colorat după tip), explicația formatată, impactul asupra bugetului, sursa răspunsului |
| `advisor/image-check.html` | Verificarea după poză: upload, atributele detectate, butoanele de precompletare, tabela articolelor similare cu scoruri |
| `error/404.html`, `error/500.html` | Paginile de eroare prietenoase, cu buton „Înapoi la Dashboard” |

### 2.13 Testele (`src/test/java/ro/fashionwise` — 94 de teste)

| Fișier | Tip | Ce verifică |
|---|---|---|
| `model/ClothingItemCostPerWearTest.java` | unitar (pur) | Regula CPW: 0 purtări → preț; 1 purtare → preț; 3 purtări/100 RON → 33,33 (`HALF_UP`); lipsa achiziției → 0; pragul „rar purtat” |
| `service/ClothingItemServiceTest.java` | unitar (Mockito) | Crearea cu achiziție atașată, actualizarea, `ResourceNotFoundException` la id inexistent, ștergerea (inclusiv fișierul de imagine), filtrarea/sortarea, salvarea imaginii |
| `service/WearRecordServiceTest.java` | unitar (Mockito) | Înregistrarea purtării (cu coerență bidirecțională), data implicită „azi”, respingerea datelor din viitor, ștergerea, protecția purtărilor „străine”, filtrul rar purtate |
| `service/BudgetServiceTest.java` | unitar (Mockito) | Create-or-update la buget, rezumat fără buget, calculul procentului și al depășirii, buget sub limită |
| `service/StatisticsServiceTest.java` | integrare (H2) | Agregările reale: total pe ani, breakdown lunar pe 12 luni (inclusiv luni goale), distribuție pe categorii cu CPW mediu, clasamentele |
| `service/ImageStorageServiceTest.java` | unitar (@TempDir) | Salvarea cu nume UUID, extensiile corecte, respingerea PDF/gol/`.gif`, **protecția path traversal la ștergere**, toleranța la fișiere lipsă |
| `service/GeminiServiceTest.java` | integrare HTTP (mock) | Protocolul Gemini: extragerea textului, lipsa cheii → fără request HTTP, erori HTTP/rețea → `Optional.empty()` |
| `service/OpenCodeServiceTest.java` | integrare HTTP (mock) | Chat Completions OpenCode: header `Bearer`, modelul în body, conținut multimodal `image_url`, erori → graceful |
| `service/GroqServiceTest.java` | integrare HTTP (mock) | Endpoint Groq, modelul de chat vs. modelul de vision distinct, fără cheie → fără request, 403 → graceful |
| `service/PurchaseAdvisorServiceTest.java` | unitar (Mockito) | Regulile de fallback (RECOMANDAT/EVITĂ/ANALIZEAZĂ), preferința pentru răspunsul AI, **conținutul promptului** (buget, categorie, contorizări reale) |
| `service/ImageAnalysisServiceTest.java` | unitar (Mockito) | Parsarea JSON curat și în code-fences, fallback la text malformat/gol, promptul cu cerință de JSON |
| `service/SimilarityServiceTest.java` | unitar (Mockito) | Scorurile 100/80/50, normalizarea diacriticelor și majusculor, atribute goale → fără potrivire, sortarea descrescătoare |
| `controller/WardrobeControllerTest.java` | web (MockMvc) | Randarea listei, filtrul „rar purtate”, crearea (redirect) și validările, detaliul cu CPW, „+1 purtare” rapid, respingerea datei din viitor, ștergerea |
| `controller/WardrobeImageUploadMvcTest.java` | web (MockMvc) | Multipart POST salvează `imagePath`, fișier non-imagine → eroare de câmp, imaginea se servește la `/uploads/**` cu bytes identici |
| `controller/BudgetAndStatsControllerTest.java` | web (MockMvc) | Randarea paginilor de buget/statistici, salvarea bugetului, respingerea limitei negative |
| `controller/AdvisorControllerTest.java` | web (MockMvc) | Paginile consultantului și image-check, evaluarea cu fallback, validările formularului, error flash la lipsa fișierului |
| `config/OpenCodeProviderWiringTest.java` | context | Cu `provider=opencode`: bean-ul activ e `OpenCodeService`, Gemini nu există |
| `config/GroqProviderWiringTest.java` | context | Cu `provider=groq`: bean-ul activ e `GroqService`, celelalte nu există |
| `ErrorHandlingMvcTest.java` | web (MockMvc) | Articol inexistent → 404 prietenos; URL inexistent → 404 |
| `FashionWiseApplicationTests.java` | integrare | Contextul pornește; persistarea unui articol cu purtări și calculul CPW prin JPA real |
| `FashionWiseEndToEndTest.java` | end-to-end (MockMvc) | **Fluxul complet**: articol cu poză → 2 purtări → CPW 50,00 în UI → buget → statistici → consultant AI → verificare poză → consistență în DB |

**Rulare:** `./mvnw test` (pe H2 in-memory — rapid, fără Docker).

---

## 3. Despre Javadoc

### 3.1 Da, Javadoc este prezent și generabil
- Fiecare clasă publică din `model`, `service`, `controller`, `config`, `dto`, `exception`, `util` are bloc Javadoc cu **responsabilitatea clasei** și contextul de utilizare.
- Fiecare metodă publică de business are `@param` pentru fiecare argument, `@return` pentru valoarea returnată și `@throws` pentru excepțiile posibile (ex. `ClothingItemService.findById`, `WearRecordService.recordWear`, `ImageStorageService.store`, `PurchaseAdvisorService.evaluate`).
- Fiecare pachet are `package-info.java` cu descrierea rolului stratului.
- Javadoc-ul **nu e redundant**: nu am documentat getteri/setteri banali (decizie YAGNI aplicată și documentației), dar da, regulile non-triviale — de exemplu `getCostPerWear()` documentează explicit ce se întâmplă la 0 purtări și ce rotunjire se folosește.
- Verificare: `./mvnw javadoc:javadoc` se rulează **fără erori** (plugin configurat în `pom.xml` cu encoding UTF-8); rezultatul e în `target/reports/apidocs`.

### 3.2 De unde ne-am inspirat (răspuns la întrebare)

Stilul de Javadoc și structura codului nu sunt copiate dintr-un proiect anume, ci urmează convenții publice, recunoscute:

1. **Convențiile oficiale Oracle/Sun** — documentul clasic *„How to Write Doc Comments for Javadoc”* (de la autorigorii JDK): structura `@param` / `@return` / `@throws`, prima frază scurtă și concluzientă, folosirea `{@code ...}` și `{@link ...}` pentru referințe încrucișate. Regula de aur din acea convenție pe care am respectat-o: *documentează contractul, nu implementarea*.
2. **Codul sursă al Spring Framework** — am urmat stilul folosit în codul Spring (pe care îl citim direct în dependențe): Javadoc pe clasă care spune *ce responsabilitate are clasa și în ce context e folosită*, menționarea garantărilor (ex. „never {@code null}”, comportamentul la concurență), descrierea excepțiilor runtime. Formatul de cod e și el cel standard Spring: indentare cu taburi, lățime rezonabilă a liniilor, comentarii scurte în engleză/română doar unde ajută.
3. **Doctrinele din *Clean Code* (Robert C. Martin)** și **YAGNI (Extreme Programming, Martin Fowler)** — servicii mici cu o singură responsabilitate, nume exprimative (`Cost Per Wear` apare în cod exact ca în limbajul utilizatorului), evitarea comentariilor care parazitează codul curat.
4. **Documentația oficială Google Gemini / OpenAI / Groq** — contractele clienților AI descriu exact ce garantează fiecare metodă (inclusiv comportamentul la eroare: `Optional.empty()` în loc de excepții), în stilul contract-first din documentațiile lor publice.

Pe scurt: **convențiile Oracle pentru conținut, stilul Spring pentru formă, principiile Clean Code/YAGNI pentru ce merită și ce nu merită documentat.**

---

## 4. Punctele de analiză

Secțiunea de mai jos sintetizează punctele care merită analizate/prezentate la susținere — de la problema de business până la complexitate, securitate și calitate.

### 4.1 Analiza problemei și a domeniului
- **Metrica centrală:** Cost Per Wear = `preț / număr purtări`.Transformă o decizie subiectivă („a meritat haina?”) într-una măsurabilă.
- **Comportament vizat:** decizia de cumpărare înainte de achiziție (nu analiza retroactivă) — de aceea consultantul primește contextul *actual* al bugetului și garderobei.
- **Entitățile domeniului** mapează exact procesul real: utilizator → articol → achiziție → purtări repetate; bugetul separă decizia financiară de cea de garderobă.

### 4.2 Analiza arhitecturii
- **Stratificare clasică** (web → service → repository) cu dependențe doar „în jos”: controllerul nu atinge niciodată entitățile direct prin repository, ci prin servicii; serviciile primesc formulare validate (DTO), nu `HttpServletRequest`.
- **Inversiunea dependenței la nivel de AI:** tot codul de business depinde de interfața `AiClient`; cele 3 implementări (Gemini/OpenCode/Groq) sunt selectate prin `@ConditionalOnProperty` — adăugarea unui al patrulea provider e o clasă de ~40 linii, fără nicio schimbare în restul codului.
- **Coerența agregatelor:** mutațiile prin `WearRecordService` mențin mereu ambele capete ale relației articol↔purtări sincronizate, ca CPW-ul afișat imediat după operație să fie corect.
- **Fallback determinist:** consultantul nu depinde de disponibilitatea AI-ului — regulile locale (preț vs. buget, saturarea categoriei) garantează un răspuns mereu; sursa (AI/reguli) e afișată transparent utilizatorului.

### 4.3 Analiza datelor
- **Modelarea relațiilor:** `User 1—N ClothingItem`, `ClothingItem 1—1 Purchase`, `ClothingItem 1—N WearRecord`, `User 1—N Budget`; cascadare la ștergere (`orphanRemoval`), folosirea `LAZY` pe asociații.
- **Integritate la nivel de bază**, nu doar în cod: e-mail unic, constraint unic `(user, an, lună)` pe bugete, `nullable=false` pe preț/dată.
- **Tipuri corecte pentru bani și date:** `BigDecimal` (cu `precision`/`scale`) pentru prețuri — niciodată `double`; `LocalDate`/`LocalDateTime` pentru timp.
- **Constrângeri validate în două straturi:** Bean Validation pe formulare (experiența utilizatorului) + validări JPA (ultima linie de apărare).

### 4.4 Analiza algoritmilor (cu complexitate)
| Algoritm | Reguli | Cost |
|---|---|---|
| Cost Per Wear | `preț / purtări`, rotunjire `HALF_UP` la 2 zecimale; 0 purtări → CPW = preț (estimare pesimistă) | O(1) |
| Articol „rar purtat” | `wearCount ≤ 2` (prag constant) | O(1) |
| Filtrare/sortare garderobă | filtrare în memorie (categorie, prag) + `Comparator` compus (nume, CPW desc, purtări, dată) | O(n log n) pe articolele utilizatorului — acceptabil pentru n ≤ câteva sute (decizie YAGNI documentată) |
| Statistici lunare | agregare SQL/HQL `GROUP BY month()` + completarea lunilor goale | O(log n) în SQL + O(12) |
| Distribuție pe categorii | grupare în memorie cu CPW mediu `HALF_UP` | O(n) |
| Scor de similaritate | suma ponderată pe atribute normalizate: categorie +50, culoare +30, stil +20; normalizare NFD (eliminarea diacriticelor combinate) | O(n·m), m = lungimea atributelor; transparent și auditabil, spre deosebire de embeddings |
| Regulile de fallback | arbore de decizie pe 2 semnale: buget rămas, saturare categorie | O(1) |
| Parsare tolerantă AI | extragerea sub-șirului `{…}` + parsare JSON; orice eșec → rezultat gol | O(len) |

**Decizie cheie de analiză:** similaritatea prin atribute extrase de AI + scor explicabil, nu embeddings/vector DB — complet testabil, zero infrastructură nouă, iar scorul afișat utilizatorului este explicabil („categorie + culoare”).

### 4.5 Analiza securității
- **Upload de fișiere (vectorul clasic de atac):** whitelist MIME + extensii, respingerea fișierelor goale, **nume generate `UUID`** (numele original de la client nu atinge niciodată discul), verificarea căii la ștergere rămâne în directorul rădăcină (path traversal), limită de 10 MB la nivel de container + mesaj prietenos.
- **Cheile API** trăiesc doar în `.env` (gitignored) sau variabile de mediu; `.env.example` documentează shape-ul, nu valorile.
- **XSS:** Thymeleaf face escape implicit la toate valorile; nu am folosit `th:utext` nicăieri; confirmările de ștergere folosesc `data-*` + event delegation (restricția Thymeleaf 3.1 privind string-urile în handler-e de evenimente, respectată prin construcție).
- **Tratarea erorilor:** stack-trace-urile nu ajung la utilizator — `@ControllerAdvice` transformă totul în pagini prietenoase; erorile interne se loghează.
- **Concurență la prima pornire:** crearea utilizatorului implicit e `synchronized` + `REQUIRES_NEW`, eliminând coliziunea unică la e-mail între cererile concurente (bug descoperit și fixat în timpul integrării).

### 4.6 Analiza calității (verificabilitate)
- **94 de teste** în piramidă: unitare pure (reguli de calcul), unitare cu mock (interacțiuni între servicii), integrare H2 (interogări reale), web MockMvc (rute, validări, randare), integrare HTTP mock (protocoalele AI fără chei reale), **end-to-end** pe întregul flux utilizator.
- **Definition of Done** pe fiecare sprint: funcționalitate accesibilă din UI, fără cod mort, Javadoc complet, teste verzi, pornire curată pe ambele profile.
- **Documentație generabilă și verificabilă:** `./mvnw javadoc:javadoc` fără erori; diagrame UML în `README.md` ținute la zi cu codul.

### 4.7 Analiza deciziilor YAGNI (ce am exclus conștient și de ce)
| Exclus | De ce | Punct de extensie |
|---|---|---|
| Spring Security / OAuth / JWT | aplicația e single-user la demo | `CurrentUserService` — singura clasă de schimbat |
| Frontend SPA (React/Vue) | render server-side suficient; zero toolchain | template-urile Thymeleaf pot fi înlocuite treptat |
| Redimensionare imagini / S3 | discul local e suficient la volumul demo-ului | `ImageStorageService` — interfață internă mică |
| Embeddings / vector DB pentru similaritate | scorul pe atribute e explicabil și testabil | `SimilarityService.match()` — punct de înlocuire |
| Istoric conversațional AI (chat) | o singură întrebare → un răspuns e tot ce cere funcționalitatea | `PurchaseAdvisorService` |
| Export CSV/PDF al statisticilor | dincolo de necesarul demo-ului | `StatisticsService` expune deja datele agregate |

### 4.8 Limite cunoscute și direcții de extindere
1. **Autentificare reală** — gardoroba e a unui singur utilizator implicit; extensia e izolată în `CurrentUserService`.
2. **Similaritate semantică** — scorul pe atribute poate greși pe stiluri subiective; extindere naturală: embeddings peste descrierea generată de AI.
3. **Multilingv** — UI-ul și prompturile sunt în română prin design (publicul țintă al proiectului); externalizarea în `messages.properties` e standardul Spring pentru internaționalizare.
4. **Rate limiting la AI** — providerul OpenCode/Gemini își are propriile limite; aplicația tratează grațios erorile, dar nu implementează propriul contor de cotă.
5. **CI/CD** — testele rulează local; un pipeline GitHub Actions cu `mvnw test` ar fi pasul următor natural.

---

*Document generat la stadiul actual al proiectului: 7/7 sprint-uri implementate, 94 de teste verzi, Javadoc generabil fără erori, 3 providere AI interschimbabile.*
