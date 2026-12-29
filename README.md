# Focus Launcher

**Focus Launcher** (`com.focuslauncher.app`) est un lanceur Android 11+ (`minSdk = 30`) **100 % local-first** conçu pour maximiser la concentration sur ses objectifs.

👉 **[Télécharger l'APK installable (`v0.2.0-alpha`)](https://github.com/darkfireeee/focus-launcher/releases/tag/v0.2.0-alpha)** (`FocusLauncher-v0.2.0-foss-arm64.apk`, 6 Mo, signé v2, aligné 16 Ko Android 15/16).

## Captures d'Écran Réelles (Rendu Jetpack Compose Pixel 6)

### Les 4 Presets UI Morphables en Direct
| Pixel Material 3 Expressive | Paper / Calm E-Ink (Deep Focus) | Focus Niagara (Wave Alphabet) | Smart Launcher 6 Pro (Glass) |
|---|---|---|---|
| ![Pixel M3E](docs/screenshots/02_home_pixel_m3e.png) | ![Paper E-Ink](docs/screenshots/03_home_paper_eink.png) | ![Focus Niagara](docs/screenshots/04_home_focus_niagara.png) | ![Smart Launcher 6 Pro](docs/screenshots/05_home_smart_launcher_6_pro.png) |

### Sélection Anti-Tentation, Agenda, Vraie Alarme, Preuves & API IA
| Sélection d'apps visibles (`F16`) | Agenda Annoncé & Alarmes | Vraie Alarme Plein Écran | Coffre Preuves & Bloc-Notes | API IA & Vérification (`F17`) |
|---|---|---|---|---|
| ![Onboarding Apps](docs/screenshots/01_onboarding_selection_apps.png) | ![Agenda](docs/screenshots/06_agenda_alarmes.png) | ![Alarme](docs/screenshots/07_vraie_alarme_plein_ecran.png) | ![Preuves](docs/screenshots/08_preuves_et_bloc_notes.png) | ![API IA](docs/screenshots/09_api_ia_et_verification.png) |

## Fonctionnalités Clés

- **Sélection initiale & filtrage anti-tentation (`F16`)** : dès le premier démarrage, choisissez les apps visibles sur l'Accueil ou le Tiroir et masquez les distractions hors de vue (modifiable à tout moment).
- **Moteur UI ultra-personnalisable** : 4 presets natifs (*Pixel M3E*, *Paper / Calm E-Ink*, *Focus Niagara*, *Smart Launcher 6 Pro*), bascule contextuelle automatique (`P0 → P4`) et export `.focuspack.json` v1.
- **Contrôle système natif (Kotlin)** : blocage gradué au lancement (Modes 1–5 + chirurgie Shorts/Reels), pare-feu réseau local sans root (`FocusVpnService`), batching notifications (`FocusNotificationListener`), escalade Tier 1–3 (`Device Owner`), valve d'urgence 5 min et processus anti-brick `:recovery`.
- **Agenda annoncé & Horloge à vraie alarme** : timeline quotidienne, garde-fou 6 h Deep Work, annonces vocales `TextToSpeech` (Horaires Calmes), synchro `CalendarContract`, et vraie alarme plein écran (`AlarmManager.setAlarmClock()`, `USAGE_ALARM`, FSM 10 états sans deadlock).
- **Preuves cryptographiques & Bloc-Notes relié** : photo live caméra L2 (`.nomedia`), note-preuve L1, chaîne SHA-256 + ECDSA `AndroidKeyStore`, recherche plein texte `@Fts4` et export Obsidian `.md`.
- **Section API IA & App de Vérification (`F17`)** : analyseur hors-ligne + connecteurs BYOK opt-in (Gemini API, OpenAI-compatible, Ollama local) ou app compagnon de vérification via contrat IPC, avec clé chiffrée `AndroidKeyStore` et anonymisation avant envoi.

## Documentation d'Architecture

- [Plan Directeur Complet](PLAN_DETAILLE.md)
- [01 — Stack Technique (Kotlin/Flutter/Rust) & Architecture Système](docs/01_stack_et_architecture_systeme.md)
- [02 — Blocage par Lancement, Réseau & Anti-Contournement](docs/02_blocage_lancement_reseau_et_anticontournement.md)
- [03 — Agenda Annoncé, Vraie Alarme, Preuves & Bloc-Notes](docs/03_agenda_horloge_alarme_preuves_et_notes.md)
- [04 — Moteur UI/UX Ultra-Personnalisable](docs/04_ui_ux_ultra_personnalisable.md)
- [05 — Feuille de Route, Spikes `adb`, Risques & Ressources Web](docs/05_roadmap_risques_et_ressources_web.md)

## Compilation & Tests

```bash
./gradlew :app:assembleFossRelease
./gradlew :screenshot-tests:recordPaparazziDebug
```
