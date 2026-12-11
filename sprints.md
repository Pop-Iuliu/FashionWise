# FashionWise — Plan de Dezvoltare pe 7 Sprint-uri (Nivel Demo)

Acest document definește planul iterativ de dezvoltare în **7 sprint-uri** pentru a duce proiectul **FashionWise** de la scheletul inițial la o aplicație completă, stabilă și pregătită pentru **demo live**.

---

## Principii transversale (aplicate în fiecare sprint)

### 1. YAGNI (*You Aren't Gonna Need It*)
Implementăm strict ce aduce valoare directă pentru funcționalitățile din README și pentru demo-ul final. Evităm supraproiectarea:
- **Fără** microservicii, cozi de mesaje, GraphQL sau frontend SPA separat — rămânem pe Spring Boot + Thymeleaf.
- **Fără** autentificare complexă OAuth2 / JWT / resetare parolă pe email — folosim un utilizator implicit configurat simplu, suficient pentru demo și ușor de extins ulterior.
- **Fără** baze de date vectoriale sau stocare cloud S3 — folosim MySQL + disc local (`uploads/`) + scor deterministic peste atributele extrase de Gemini Vision.
- **Fără** biblioteci grele de grafice sau build JS — bare de progres și grafice simple în HTML/CSS/SVG randate server-side.

### 2. Standard Javadoc
- Fiecare clasă publică din `model`, `service`, `controller` și `config` are bloc Javadoc cu responsabilitatea ei clară.
- Fiecare metodă publică de business (servicii, calcule precum Cost Per Wear, algoritmul de similaritate, clientul Gemini) documentează parametrii (`@param`), valoarea returnată (`@return`) și excepțiile posibile (`@throws`).
- Nu scriem Javadoc redundant pe getter/setter-e banale (YAGNI aplicat și în documentație).
- Validare la final: `./mvnw javadoc:javadoc` fără erori.

### 3. Strategia de Testare
Fiecare sprint adaugă teste automate rulate cu `./mvnw test` (pe profilul H2 in-memory, deci rulează rapid și fără Docker):
- **Teste unitare (JUnit 5 + Mockito):** reguli de business, calcule (`Cost Per Wear`, bugete, scor similaritate, parsare răspuns AI).
- **Teste de persistență (`@DataJpaTest` / `@SpringBootTest`):** relații JPA, cascadări și interogări agregate (`SUM`, filtrări pe intervale de date).
- **Teste web (`MockMvc`):** rute HTTP, validări de formular, coduri de status, redirect-uri și randare template-uri Thymeleaf.
- **Teste integrare API extern (`MockRestServiceServer`):** simularea răspunsurilor Google Gemini fără apeluri reale și fără consum de cotă.

### Definition of Done (DoD) comună tuturor sprint-urilor
- [ ] Funcționalitatea este accesibilă din interfața web Thymeleaf.
- [ ] Nu există cod mort, clase nefolosite sau abstracții premature (verificare YAGNI).
- [ ] Javadoc complet și corect pe clasele și metodele publice noi/modificate.
- [ ] Toate testele existente și cele noi trec (`./mvnw test` → `BUILD SUCCESS`).
- [ ] Aplicația pornește curat atât pe MySQL (Docker), cât și pe profilul `h2`.
- [ ] Demo-ul sprint-ului poate fi parcurs cap-coadă în 2–3 minute.

---

## Rezumatul celor 7 Sprint-uri

| Sprint | Titlu | Increment livrat la demo | Status |
| :---: | :--- | :--- | :--- |
| **1** | Utilizator Implicit & CRUD Garderobă + Achiziții | Adăugare, listare, editare și ștergere articole cu preț și dată | ✅ Implementat |
| **2** | Monitorizare Purtări, Cost Per Wear & Articole Rar Purtate | `+1 purtare`, istoric purtări, CPW automat, filtru „rar utilizate” | ✅ Implementat |
| **3** | Buget Lunar & Statistici Cheltuieli | Setare buget, alertă depășire, statistici lunare/anuale/pe categorii | ✅ Implementat |
| **4** | Upload Imagini & Stocare Locală Sigură | Încărcare și afișare fotografii pentru fiecare articol | ✅ Implementat |
| **5** | Recomandări Inteligente AI (Gemini Text) | Consultant „Merită să cumpăr?” conectat la buget și istoric | ✅ Implementat |
| **6** | Analiză Imagini (Gemini Vision) & Articole Similare | Detectare automată tip/culoare/stil din poză + detectare duplicate în garderobă | ✅ Implementat |
| **7** | Date Demo, Polish UX, Audit Javadoc & Scenariu Demo | Aplicație finisată, date demo realiste, pagini eroare, Javadoc & teste 100% verzi | ✅ Implementat |

---

## Sprint 1 — Utilizator Implicit & CRUD Garderobă + Achiziții

### Obiectiv
Utilizatorul poate gestiona complet articolele vestimentare din garderobă (adăugare, vizualizare listă, modificare, ștergere) împreună cu detaliile achiziției (denumire, categorie, culoare, stil, preț, data cumpărării, magazin).

### Ce NU facem (YAGNI)
- Nu implementăm Spring Security, înregistrare/login, roluri sau multi-tenancy.
- Nu adăugăm încă upload de imagini (vine în Sprint 4) sau paginare complexă.
- Nu introducem MapStruct — maparea DTO ↔ Entity se face direct, explicit și lizibil.

### Task-uri de implementare
1. **Utilizator implicit (`CurrentUserService`):**
   - Creează `ro.fashionwise.service.CurrentUserService` care returnează utilizatorul implicit din DB (îl creează o singură dată la nevoie, ex. `elena@fashionwise.ro`).
2. **DTO cu validare (`ClothingItemForm`):**
   - Creează `ro.fashionwise.dto.ClothingItemForm` cu validări Jakarta (`@NotBlank` pe `name` și `category`, `@NotNull` + `@DecimalMin("0.00")` pe `price`, `@NotNull` + `@PastOrPresent` pe `purchaseDate`).
3. **Logica de business (`ClothingItemService`):**
   - Metode: `findAllForCurrentUser()`, `findById(Long id)`, `create(ClothingItemForm form)`, `update(Long id, ClothingItemForm form)`, `delete(Long id)`.
   - Aruncă o excepție dedicată simplă (`ResourceNotFoundException`) pentru ID-uri inexistente.
4. **Controller & Interfață Thymeleaf:**
   - Creează `ro.fashionwise.controller.WardrobeController` (`GET /wardrobe`, `GET /wardrobe/new`, `POST /wardrobe`, `GET /wardrobe/{id}/edit`, `POST /wardrobe/{id}`, `POST /wardrobe/{id}/delete`).
   - Creează fragment comun de navigare `src/main/resources/templates/fragments/navbar.html`.
   - Creează `templates/wardrobe/list.html` și `templates/wardrobe/form.html` cu afișarea mesajelor de validare și flash messages (`RedirectAttributes`).

### Javadoc
- Documentează entitățile `User`, `ClothingItem`, `Purchase` (rol în domeniu și relații).
- Documentează complet `CurrentUserService`, `ClothingItemService` și `ResourceNotFoundException` (`@param`, `@return`, `@throws`).

### Testare
- `ClothingItemServiceTest` (unit, Mockito):
  - creare articol cu achiziție atașată;
  - actualizare articol existent;
  - aruncare `ResourceNotFoundException` pe ID inexistent;
  - ștergere articol.
- `WardrobeControllerTest` (`MockMvc`):
  - `GET /wardrobe` returnează `200 OK` și modelul cu articole;
  - `POST /wardrobe` cu date valide face redirect `302` la `/wardrobe`;
  - `POST /wardrobe` cu preț negativ sau nume gol reafișează formularul cu erori de validare.

### Demo Sprint 1
Adaugă 2 articole (ex. „Blugi drepți – 249 RON”, „Geacă denim – 380 RON”), editează prețul unuia, verifică actualizarea în listă și dashboard, apoi șterge un articol.

---

## Sprint 2 — Monitorizarea Purtărilor, Cost Per Wear & Articole Rar Utilizate

### Obiectiv
Utilizatorul poate înregistra purtările fiecărui articol, vede automat **Cost Per Wear (CPW)** și identifică imediat articolele rar utilizate.

### Ce NU facem (YAGNI)
- Nu implementăm planner de ținute (outfits) sau integrare meteo.
- Nu adăugăm calendar JavaScript complex — un buton rapid `+1 purtare azi` și un formular mic pentru dată + notiță sunt suficiente.

### Task-uri de implementare
1. **Logică CPW & rar utilizate:**
   - Verifică și rafinează `ClothingItem.getCostPerWear()` și adaugă `isRarelyWorn(int threshold)` (ex. implicit `threshold = 2` purtări pentru articole cumpărate de cel puțin 30 de zile, sau simplu `wearCount <= 2` cu prag configurabil).
2. **Serviciu purtări (`WearRecordService`):**
   - `recordWear(Long itemId, LocalDate date, String notes)` — adaugă o înregistrare `WearRecord` (default `LocalDate.now()`).
   - `deleteWear(Long wearId)` — permite corectarea unei purtări adăugate din greșeală.
   - `findByItemId(Long itemId)` — istoricul ordonat descrescător după dată.
   - `findRarelyWornForCurrentUser(int maxWears)` — lista articolelor rar purtate.
3. **Interfață & Filtrare:**
   - Pagină de detaliu `templates/wardrobe/detail.html` (`GET /wardrobe/{id}`): informații articol, preț, nr. purtări, CPW evidențiat, formular „Adaugă purtare” și tabel cu istoricul purtărilor.
   - Buton rapid `+1 purtare` direct din `wardrobe/list.html` (`POST /wardrobe/{id}/wears/quick`).
   - Filtre simple prin query params în `/wardrobe`: `?category=...`, `?rarelyWorn=true`, `?sort=cpw_desc|wears_asc|date_desc`.
   - Badge vizual „Rar purtat” pe articolele cu puține purtări.

### Javadoc
- Documentează `WearRecord`, `WearRecordService` și regulile exacte de calcul pentru `getCostPerWear()` (inclusiv comportamentul la 0 purtări și rotunjirea la 2 zecimale `RoundingMode.HALF_UP`).

### Testare
- `ClothingItemCostPerWearTest` (unit):
  - 0 purtări → CPW egal cu prețul de achiziție;
  - 1 purtare → CPW egal cu prețul;
  - 3 purtări la 100 RON → `33.33` (`HALF_UP`);
  - achiziție `null` → `0`.
- `WearRecordServiceTest` (unit):
  - înregistrare purtare validă, dată viitoare respinsă, ștergere purtare, filtrare articole rar purtate.
- `WardrobeDetailAndWearMvcTest` (`MockMvc`):
  - `POST /wardrobe/{id}/wears/quick` crește numărul de purtări și recalculează CPW;
  - `GET /wardrobe?rarelyWorn=true` returnează doar articolele sub prag.

### Demo Sprint 2
Deschide un articol de 300 RON (CPW 300 RON), apasă de 3 ori `+1 purtare`, arată scăderea CPW la 100 RON, deschide pagina de detaliu cu istoricul și activează filtrul „Articole rar purtate”.

---

## Sprint 3 — Gestionarea Bugetului & Statistici de Cheltuieli

### Obiectiv
Utilizatorul își poate stabili un buget vestimentar lunar, vede în timp real cât a cheltuit raportat la buget și consultă statistici lunare, anuale și pe categorii.

### Ce NU facem (YAGNI)
- Nu implementăm export CSV/PDF/Excel sau multi-valută (rămânem pe `RON`).
- Nu adăugăm Chart.js / npm bundle — folosim bare de progres și grafice cu bare construite curat în CSS + Thymeleaf.

### Task-uri de implementare
1. **DTO-uri de raportare (Java `record`):**
   - `BudgetSummary(int year, int month, BigDecimal limit, BigDecimal spent, BigDecimal remaining, int percentUsed, boolean exceeded)`
   - `CategoryExpenseStat(String category, long itemCount, BigDecimal totalSpent, BigDecimal averageCostPerWear)`
   - `MonthlyExpenseStat(int year, int month, BigDecimal totalSpent, long purchaseCount)`
2. **Servicii (`BudgetService` & `StatisticsService`):**
   - `BudgetService`: `setMonthlyBudget(int year, int month, BigDecimal amountLimit)` (create or update), `getSummary(int year, int month)`.
   - `StatisticsService`: `getYearlyTotal(int year)`, `getMonthlyBreakdown(int year)`, `getBreakdownByCategory()`, `getMostCostEffectiveItems(int limit)` (cel mai mic CPW), `getLeastUsedItems(int limit)`.
3. **Interogări JPA (`PurchaseRepository`):**
   - Adaugă query-uri curate pentru total pe lună/an și grupare pe categorii.
4. **Controllere & Pagini:**
   - `BudgetController` (`GET /budget`, `POST /budget`) + `templates/budget/index.html` (selector lună/an, formular limită buget, bară de progres verde/galben/roșu).
   - `StatisticsController` (`GET /stats`) + `templates/stats/index.html` (cheltuieli anuale, evoluție lunară pe 12 luni, distribuție pe categorii, top articole cu cel mai bun / cel mai slab CPW).
   - Actualizează `HomeController` și `templates/index.html` pentru a afișa starea bugetului curent și link-uri rapide către toate secțiunile.

### Javadoc
- Documentează `Budget`, `BudgetService`, `StatisticsService` și toate `record`-urile de statistici.

### Testare
- `BudgetServiceTest` (unit):
  - buget nesetat (`limit = null/0`), consum 50% (`exceeded = false`), consum 100%, depășire 120% (`exceeded = true`, `remaining` negativ).
- `StatisticsServiceTest` (unit + `@DataJpaTest`):
  - agregare corectă pe luni (inclusiv luni cu 0 cheltuieli);
  - agregare corectă pe categorii;
  - verificare sumă anuală vs. suma lunilor.
- `BudgetAndStatsControllerTest` (`MockMvc`):
  - `POST /budget` salvează bugetul și afișează bara de progres actualizată;
  - `GET /stats?year=2026` returnează `200 OK`.

### Demo Sprint 3
Setează un buget de 500 RON pe luna curentă, adaugă un articol de 350 RON (arată 70% consumat), adaugă încă unul de 200 RON (arată alerta de depășire), apoi navighează la `/stats` pentru graficul lunar și distribuția pe categorii.

---

## Sprint 4 — Încărcarea Imaginilor & Stocare Locală Sigură

### Obiectiv
Utilizatorul poate încărca imagini pentru articolele vestimentare din garderobă, iar acestea sunt stocate sigur și afișate în listă și în pagina de detaliu.

### Ce NU facem (YAGNI)
- Nu integrăm AWS S3, Cloudinary sau procesare/redimensionare asincronă.
- Nu stocăm fișiere binare `BLOB` în MySQL (păstrăm doar `imagePath` în `clothing_items`, fișierul fiind pe disc în `uploads/`).

### Task-uri de implementare
1. **Serviciu stocare (`ImageStorageService`):**
   - Citește directorul din `fashionwise.uploads.dir` (`uploads`).
   - Validează tipul MIME permis (`image/jpeg`, `image/png`, `image/webp`) și extensia.
   - Generează nume unic cu `UUID` (elimină riscul de coliziuni și de path traversal).
   - Metodă `store(MultipartFile file)` → returnează calea relativă salvată.
   - Metodă `deleteIfExists(String relativePath)` → curăță imaginea veche la înlocuire sau la ștergerea articolului.
2. **Servire imagini (`WebConfig`):**
   - Creează `ro.fashionwise.config.WebConfig` implementând `WebMvcConfigurer` pentru a mapa `/uploads/**` la directorul local `uploads/`.
3. **Integrare în CRUD garderobă:**
   - Adaugă input `<input type="file" name="image" accept="image/*">` în `wardrobe/form.html` (`enctype="multipart/form-data"`).
   - Afișează thumbnail în `wardrobe/list.html` și imaginea mare în `wardrobe/detail.html` (cu placeholder elegant dacă articolul nu are poză).

### Javadoc
- Documentează `ImageStorageService` (formate suportate, limită de dimensiune, garanții de securitate împotriva path traversal) și `WebConfig`.

### Testare
- `ImageStorageServiceTest` (unit cu `@TempDir` și `MockMultipartFile`):
  - salvare imagine PNG/JPEG validă și existența fișierului pe disc;
  - respingere tip fișier invalid (ex. `application/pdf`, `text/plain`);
  - respingere fișier gol;
  - protecție path traversal (`../../etc/passwd` nu poate ieși din directorul `uploads`);
  - ștergere fișier existent și ignorare sigură pentru fișier inexistent.
- `WardrobeImageUploadMvcTest` (`MockMvc`):
  - `multipart("/wardrobe")` cu imagine atașată salvează `imagePath` în DB.

### Demo Sprint 4
Adaugă un articol nou cu o fotografie de pe disc, arată thumbnail-ul în lista garderobei și poza completă în pagina de detaliu, apoi editează articolul înlocuind poza.

---

## Sprint 5 — Recomandări Inteligente AI (Google Gemini — Text & Context Garderobă)

### Obiectiv
Înainte de o nouă achiziție, utilizatorul poate introduce articolul pe care vrea să îl cumpere (denumire, categorie, preț estimat, culoare, stil), iar aplicația trimite contextul real din baza de date către **Google Gemini API** pentru a genera o recomandare personalizată argumentată.

### Ce NU facem (YAGNI)
- Nu construim un chatbot conversațional cu istoric salvat în DB.
- Nu folosim Spring AI (evităm dependențe grele și breaking changes); folosim `GeminiService` bazat pe `RestClient`, deja configurat.

### Task-uri de implementare
1. **Rafinare `GeminiService`:**
   - Adaugă configurare timeout pe `RestClient` și tratare explicită a erorilor HTTP (ex. `401/403` cheie invalidă, `429` rată depășită, timeout rețea) cu mesaje prietenoase în limba română.
2. **DTO-uri (`PurchaseAdviceRequest` & `PurchaseAdviceResponse`):**
   - `PurchaseAdviceRequest`: denumire, categorie, preț estimat, culoare, stil, notițe opționale.
   - `PurchaseAdviceResponse`: verdict scurt (`RECOMANDAT` / `ANALIZEAZĂ` / `EVITĂ`), explicație AI, impact estimat asupra bugetului lunar, număr articole similare deja deținute în aceeași categorie.
3. **Serviciu de consiliere (`PurchaseAdvisorService`):**
   - Agregă date reale din `BudgetService` și `ClothingItemRepository` (buget rămas luna curentă, câte articole din aceeași categorie are deja utilizatorul, câte dintre ele sunt rar purtate, CPW mediu).
   - Construiește un prompt structurat clar în română (cerând verdict + 3 argumente concrete + estimare număr de purtări necesar pentru un CPW bun).
   - Oferă un fallback deterministic bazat pe reguli (buget + nr. articole în categorie) dacă `GEMINI_API_KEY` lipsește sau API-ul are o eroare temporară — astfel demo-ul nu crapă niciodată!
4. **Controller & UI:**
   - `AdvisorController` (`GET /advisor`, `POST /advisor/evaluate`) + `templates/advisor/index.html` cu card vizual de verdict și impactul asupra bugetului.

### Javadoc
- Documentează `PurchaseAdvisorService` (cum se construiește contextul trimis la AI și logica de fallback), `GeminiService` și DTO-urile aferente.

### Testare
- `GeminiServiceTest` (`MockRestServiceServer`):
  - răspuns HTTP 200 valid → extrage textul corect;
  - lipsă `GEMINI_API_KEY` → nu face request HTTP și returnează mesaj clar;
  - eroare HTTP 429 / 500 → tratează grațios fără excepție neprinsă.
- `PurchaseAdvisorServiceTest` (unit, Mockito):
  - verifică faptul că promptul trimis la `GeminiService` conține bugetul rămas, categoria și articolele existente;
  - verifică calculul impactului asupra bugetului și fallback-ul când AI nu e configurat.
- `AdvisorControllerTest` (`MockMvc`):
  - `POST /advisor/evaluate` validează prețul/categoria și randează cardul cu recomandarea.

### Demo Sprint 5
Cu bugetul aproape atins și 3 perechi de blugi deja în garderobă (din care 1 rar purtată), testează în `/advisor` intenția de a cumpăra „Blugi noi – 320 RON” și arată recomandarea personalizată generată de Gemini (plus impactul asupra bugetului).

---

## Sprint 6 — Analiza Imaginilor cu AI & Identificarea Articolelor Similare

### Obiectiv
Utilizatorul poate încărca imaginea unui articol vestimentar pentru:
1. Identificarea automată a **tipului/categoriei, culorii și stilului** prin **Google Gemini Vision**.
2. **Compararea automată cu garderoba existentă** pentru a detecta articole similare și a preveni cumpărăturile redundante.

### Ce NU facem (YAGNI)
- Nu construim un motor de vector embeddings sau computer vision local (OpenCV/PyTorch).
- Gemini Vision extrage atributele structurate (JSON), iar comparația cu garderoba se face transparent, rapid și 100% testabil în Java prin `SimilarityService`.

### Task-uri de implementare
1. **Analiză imagine structurată (`ImageAnalysisService`):**
   - Creează record-ul `ImageAnalysisResult(String category, String color, String style, String description, boolean aiGenerated)`.
   - Trimite imaginea încărcată către `GeminiService.analyzeClothingImage(...)` cu un prompt care cere strict un JSON cu câmpurile `category`, `color`, `style`, `description`.
   - Parsează sigur răspunsul (curăță eventualele marcaje ```` ```json ```` și tratează JSON malformat printr-un rezultat parțial/fallback fără crash).
2. **Identificare articole similare (`SimilarityService`):**
   - Creează record-ul `SimilarItemMatch(ClothingItem item, int similarityScore, List<String> matchedAttributes)`.
   - Calculează un scor 0–100 bazat pe:
     - potrivire `category` (+50 puncte),
     - potrivire `color` (+30 puncte),
     - potrivire `style` (+20 puncte),
     - normalizare diacritice și case-insensitive (ex. „Albastru” == „albastru”).
   - Returnează top articole cu scor ≥ 50, ordonate descrescător.
3. **Integrare în interfața web:**
   - Pagină / tab dedicat `templates/advisor/image-check.html` (`GET /advisor/image`, `POST /advisor/image`):
     - utilizatorul încarcă o poză a unui articol pe care vrea să-l cumpere;
     - vede caracteristicile detectate de AI (tip, culoare, stil, descriere);
     - vede lista articolelor similare deja existente în garderobă (cu poză, scor % și nr. de purtări) + avertisment dacă are deja piese asemănătoare purtate rar;
     - buton „Trimite către Verifică achiziția” (precompletează `/advisor` cu categoria, culoarea și stilul detectate) și „Adaugă în garderobă” (precompletează `/wardrobe/new`).

### Javadoc
- Documentează detaliat `ImageAnalysisService` (formatul JSON așteptat de la Gemini Vision și strategia de parsare) și `SimilarityService` (formula exactă de scoring și pragurile folosite).

### Testare
- `SimilarityServiceTest` (unit):
  - potrivire completă (categorie + culoare + stil → 100);
  - potrivire parțială (doar categorie + culoare → 80);
  - diferențe de majuscule/diacritice (ex. `Cămașă` vs `camasa`);
  - garderobă goală sau fără potriviri peste prag → listă goală;
  - ordonare descrescătoare după scor.
- `ImageAnalysisServiceTest` (unit, Mockito):
  - parsare JSON curat;
  - parsare JSON învelit în code fence ```` ```json ... ``` ````;
  - răspuns nevalid / text liber → fallback controlat fără excepție.
- `ImageCheckControllerTest` (`MockMvc`):
  - upload imagine validă → afișează atributele detectate și articolele similare din garderobă;
  - upload fișier non-imagine → mesaj clar de eroare.

### Demo Sprint 6
Încarcă poza unei perechi de blugi albaștri casual → aplicația detectează automat `Pantaloni / Albastru / Casual` prin Gemini Vision și evidențiază imediat blugii similari deja existenți în garderobă (cu scorul de similaritate și CPW-ul lor).

---

## Sprint 7 — Date Demo, Polish UX, Audit Javadoc & Pregătire Demo Final

### Obiectiv
Finisarea aplicației la nivel de prezentare: date demo preîncărcate realist, tratare unitară a erorilor, UI curat și responsive, documentație Javadoc generabilă fără erori și o suită completă de teste end-to-end.

### Ce NU facem (YAGNI)
- Nu construim pipeline CI/CD complex sau deployment în Kubernetes.
- Nu adăugăm funcționalități noi în afara README-ului — Sprint 7 este dedicat exclusiv stabilității, calității și experienței de demo.

### Task-uri de implementare
1. **Profil `demo` cu date realiste (`DemoDataLoader`):**
   - Componentă anotată `@Profile("demo")` care populează DB (doar dacă e goală) cu:
     - utilizatorul demo „Elena”;
     - 8–10 articole variate (blugi, sacou, rochie de ocazie rar purtată, adidași foarte purtați, geacă, cămașă, pulover) cu prețuri, date de achiziție pe ultimele 4 luni și purtări realiste;
     - buget lunar configurat astfel încât să fie la ~80% consumat (ideal pentru a demonstra alerta de buget și recomandarea AI).
2. **Tratare globală a erorilor:**
   - `GlobalExceptionHandler` (`@ControllerAdvice`) pentru `ResourceNotFoundException` (404), fișier prea mare `MaxUploadSizeExceededException` (mesaj prietenos) și erori neprevăzute (500).
   - Pagini curate `templates/error/404.html` și `templates/error/500.html` cu buton „Înapoi la Dashboard”.
3. **Polish UI / UX:**
   - Verificare consistență navigație (`Dashboard`, `Garderobă`, `Buget`, `Statistici`, `Consultant AI`, `Analiză Poză`).
   - Confirmare simplă la ștergere (`onclick="return confirm(...)"`), stare goală prietenoasă (empty states) când nu există articole, layout responsive.
4. **Configurare și audit Javadoc:**
   - Adaugă `maven-javadoc-plugin` în `pom.xml`.
   - Adaugă `package-info.java` în pachetele principale (`model`, `repository`, `service`, `controller`, `config`).
   - Rulează `./mvnw javadoc:javadoc` și rezolvă toate erorile/avertismentele de sintaxă Javadoc.
5. **Scenariul de Demo Final (5–7 minute):**
   - **Minutul 0–1:** Prezentare Dashboard (`/`) cu datele din profilul `demo` (articole, purtări, cheltuieli, buget curent, status Gemini AI).
   - **Minutul 1–2:** Garderobă (`/wardrobe`) — adăugare articol nou cu imagine, înregistrare `+1 purtare`, vizualizare scădere Cost Per Wear și filtru „Articole rar purtate”.
   - **Minutul 2–3:** Buget (`/budget`) & Statistici (`/stats`) — bară de progres, depășire buget, cheltuieli lunare/anuale și pe categorii.
   - **Minutul 3–5:** Consultant AI (`/advisor`) & Analiză Imagine (`/advisor/image`) — încărcare poză articol vestimentar → detectare tip/culoare/stil cu AI multimodal → afișare articole similare din garderobă → recomandare personalizată înainte de cumpărare.
   - **Minutul 5–6:** Arătare scurtă a suitei de teste (`./mvnw test`) și a documentației generate (`./mvnw javadoc:javadoc`).

### Testare
- `FashionWiseEndToEndTest` (`@SpringBootTest` + `MockMvc`):
  - parcurge fluxul complet: creare articol → înregistrare 2 purtări → verificare CPW → setare buget → verificare statistici → evaluare recomandare AI → detectare articol similar.
- `ErrorHandlingMvcTest`:
  - accesare `/wardrobe/99999` → HTTP `404` și template prietenos `error/404`.
- Verificare finală completă:
  - `./mvnw test` (toate testele verzi);
  - `./mvnw javadoc:javadoc` (generare fără erori);
  - pornire live cu `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2,demo` și cu MySQL Docker (`docker compose up -d`).
