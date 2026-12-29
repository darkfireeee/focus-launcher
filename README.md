# Focus Launcher

**Focus Launcher** (`com.focuslauncher.app`) est un lanceur Android 11+ (`minSdk = 30`) **100 % local-first** conçu pour maximiser la concentration sur ses objectifs :

- **Sélection initiale & filtrage anti-tentation (`F16`)** : dès le premier démarrage, l'utilisateur choisit les applications qu'il souhaite garder visibles sur le lanceur (masquant les sources de distraction hors de vue) et peut ajuster sa sélection à tout moment.
- **Moteur UI ultra-personnalisable** : architecture Compose en 6 couches inspirée de Smart Launcher 6, Pixel Material 3 Expressive, Niagara Launcher et Paper Launcher, avec bascule contextuelle automatique (`P0 → P4`) et export `.focuspack.json`.
- **Contrôle système natif (Kotlin)** : blocage gradué par lancement (5 modes), pare-feu réseau local sans root (`FocusVpnService`), batching des notifications, escalade anti-contournement à 3 niveaux (Standard / `Shizuku` / `Device Owner`) et processus de secours `:recovery`.
- **Exécution & vérification** : agenda organisé et annoncé (`TextToSpeech`), horloge à vraie alarme (`setAlarmClock()` + `FullScreenIntent` dans `:alarm` `directBootAware`), preuves cryptographiques (photo live `CameraX`, capture app, OCR post-rédaction) et bloc-notes Markdown relié (`@Fts4` + miroir Obsidian).
- **Section API IA & App de Vérification (`F17`)** : connecteur opt-in BYOK (Gemini API, OpenAI-compatible, Ollama local) ou application compagnon de vérification pour analyser les preuves et l'avancement des objectifs.

## Documentation d'Architecture

- [Plan Directeur Complet](PLAN_DETAILLE.md)
- [01 — Stack Technique (Kotlin/Flutter/Rust) & Architecture Système](docs/01_stack_et_architecture_systeme.md)
- [02 — Blocage par Lancement, Réseau & Anti-Contournement](docs/02_blocage_lancement_reseau_et_anticontournement.md)
- [03 — Agenda Annoncé, Vraie Alarme, Preuves & Bloc-Notes](docs/03_agenda_horloge_alarme_preuves_et_notes.md)
- [04 — Moteur UI/UX Ultra-Personnalisable](docs/04_ui_ux_ultra_personnalisable.md)
- [05 — Feuille de Route, Spikes `adb`, Risques & Ressources Web](docs/05_roadmap_risques_et_ressources_web.md)

## Variantes de Build

- **`foss`** *(prioritaire — GitHub Releases / Obtainium / F-Droid)* : 100 % open-source, sans services Google propriétaires.
- **`play`** *(ultérieure — Google Play Store)* : variante compartimentée compatible avec les politiques Play.

## Compilation (Phase 1)

```bash
./gradlew :app:assembleFossDebug
./gradlew testFossDebugUnitTest
```
