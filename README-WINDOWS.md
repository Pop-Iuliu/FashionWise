# Ghid rapid — rulare pe Windows

Acest pachet conține aplicația **FashionWise** gata configurată (cheia AI OpenCode e deja în fișierul `.env`).

## 1. Instalează Java (o singură dată)

Aplicația are nevoie de **Java 21**. Verifică dacă îl ai deja (CMD/PowerShell):

```powershell
java -version
```

Dacă răspunsul spune `openjdk version "21..."` — sari la pasul 2. Altfel, instalează gratuit:

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

(sau descarcă de la https://adoptium.net/temurin/releases/?version=21), apoi **redeschide terminalul**.

## 2. Pornește aplicația

**Dublu-click pe `start-windows.bat`.**

Așteaptă până vezi în fereastră:

```
Started FashionWiseApplication ...
```

apoi deschide în browser:

**http://localhost:8080**

> Baza de date (H2) și datele demo se creează automat la prima pornire — nu instalezi nimic altceva.
> Datele rămân în folderul `data/` între rulări; șterge folderul dacă vrei o garderobă nou-nouță.

## 3. Ce poți vedea în 5 minute

1. **Dashboard** — articole, purtări, cheltuieli, buget, status AI (`OpenCode / glm-5.3-flash — Conectat`)
2. **Garderobă** — `+1 purtare` și privește cum scade **Cost per purtare**; filtrează „Doar rar purtate"
3. **Buget** — bară de progres și avertizare la 80%
4. **Statistici** — cheltuieli lunare/anuale, distribuție pe categorii
5. **Consultant AI** — scrie „Blugi slim, Pantaloni, 320 RON" și primești verdict + argumente generate de GLM
6. **Consultant AI → Verifică după poză** — încarcă o poză cu un articol vestimentar și vezi tipul/culoarea/stilul detectate + articolele similare din garderobă

## Opțional

| Comandă (în folderul proiectului, PowerShell/CMD) | Ce face |
|---|---|
| `mvnw.cmd test` | rulează cele 94 de teste automate |
| `mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=h2` | pornire **fără** date demo |
| `mvnw.cmd javadoc:javadoc` | generează documentația în `target\reports\apidocs` |

## Note

- Aplicația folosește baza **H2 locală** — nu necesită Docker sau MySQL.
- Cheia din `.env` este personală: cu fiecare recomandare AI se consumă din creditul contului OpenCode asociat.
- Ești pe alt sistem? Vezi `README.md` (macOS/Linux sau MySQL + Docker).
