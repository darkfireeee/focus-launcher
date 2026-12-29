# Plan Directeur Complet — Lanceur Android Focus & Écosystème d'Applications Système de Contrôle

> **Statut** : Plan Architectural, Produit, UI/UX & Technique Complet (prêt pour revue et validation avant démarrage du code).
> **Philosophie** : 100 % *local-first* (zéro serveur cloud obligatoire, zéro tracker), fondé sur les API Android 14–16+ vérifiées et sur la science comportementale.

---

## Table des Matières & Dossiers Techniques Détaillés

Ce document présente la **vision directrice complète et autonome** du projet. Chaque domaine fait l'objet d'un dossier technique de spécification approfondi :

1. **[Dossier 01 — Choix Technologique (Kotlin / Flutter / Rust) & Architecture des Applications Système de Contrôle](docs/01_stack_et_architecture_systeme.md)**
2. **[Dossier 02 — Système de Concentration : Blocage par Lancement, Par le Réseau & Anti-Contournement](docs/02_blocage_lancement_reseau_et_anticontournement.md)**
3. **[Dossier 03 — Agenda Organisé & Annoncé, Horloge à Vraie Alarme, Vérification de Preuves & Bloc-Notes Relié](docs/03_agenda_horloge_alarme_preuves_et_notes.md)**
4. **[Dossier 04 — Moteur UI/UX Ultra-Personnalisable (Smart Launcher 6, Pixel M3E, Niagara, Paper & Launchers Focus)](docs/04_ui_ux_ultra_personnalisable.md)**
5. **[Dossier 05 — Feuille de Route Détaillée, Validation Technique, Registre des Risques & Catalogue des Ressources Web Vérifiées](docs/05_roadmap_risques_et_ressources_web.md)**

---

## 1. Synthèse Exécutive : Réponse Directe à Chaque Exigence

| Votre Besoin Initial | Décision Architecturale & Produit Retenue |
|---|---|
| **Langages (`Kotlin`, `Flutter`, `Rust`) — *« si un seul peut faire le boulot »*** | **100 % Kotlin 2.x + Jetpack Compose (Material 3 / M3 Expressive)** pour tout le MVP et la v1. **Flutter (Dart) est écarté** (dégradation documentée des widgets Android via `PlatformView`, double RAM, 100 % des services de contrôle restent de toute façon en Kotlin). **Rust (`UniFFI` + `cargo-ndk`) est différé en v2** uniquement si l'on ajoute le filtrage domaine/DoH/QUIC/ECH dans les navigateurs ou la coexistence WireGuard (`smoltcp` + `boringtun`). |
| **Applications système qui effectuent le contrôle** | **Monolithe Modulaire** (`com.focuslauncher.app` — 1 APK multi-modules Gradle avec processus principal par défaut unique écrivain Room/SQLCipher + processus isolés `:vpn`, `:alarm` `directBootAware` sur stockage DE, et `:recovery` zéro dépendance) couplé à une **escalade anti-contournement à 3 niveaux** (Tier 1 Friction sans ADB → Tier 2 `Shizuku` → Tier 3 `Device Owner` / `Dhizuku`) et une couture IPC `:core:control-contract` prête pour une éventuelle scission 2-APK (Play Store + Compagnon GitHub). |
| **Bloquer les apps de distraction (lancement + réseau)** | **5 modes de lancement gradués** anti-réactance (Pause de friction 5–15 s validée *PNAS*, Quotas temps/ouvertures/déverrouillages, Blocage Agenda/Allowlist + ajout utilitaire 2FA, Chirurgie Shorts/Reels, **Déverrouillage Conditionnel par Crédits d'Effort**) + **Pare-feu local `FocusVpnService`** sans root (`addAllowedApplication` blackhole IPv4/IPv6 + `setMetered(false)` + invariant anti-liste-vide) + **Batching de notifications** (`NotificationListenerService`, 3×/jour + tiroir filtré) pour neutraliser les push FCM. |
| **Agenda organisé, clair et annoncé + Vraie Alarme** | Hiérarchie `Objectif → Tâche → Créneau` (fuseaux horaires `FLOATING_LOCAL`/`FIXED_INSTANT` + `ACTION_TIMEZONE_CHANGED` + grâce voyage 36 h), timeline visuelle intégrée au lanceur (*Maintenant + Suivant*), rituels Matin/Soir, **annonces vocales `TextToSpeech` contextuelles** (horaires calmes par défaut, zéro localisation obligatoire), synchro bidirectionnelle `CalendarContract` (Outbox non-cascadante + DAVx⁵), et **Horloge à Vraie Alarme** (`AlarmManager.setAlarmClock()` + `FullScreenIntent` + `USAGE_ALARM`, FSM 10 états sans deadlock, bouton *« Démarrer la tâche maintenant »* + contrôle silencieux borné T+5 min). |
| **Vérification des objectifs (photos, captures sur app) & Bloc-notes relié** | **Moteur de preuves à 3 niveaux** : L1 Note-comme-preuve / Checklist ; L2 Photo live `CameraX` (anti-galerie) & Capture d'écran 1-tap post-fermeture du volet système (API 34+ `takeScreenshotOfWindow()` + repli `MediaProjection` + respect `FLAG_SECURE`) ; L3 Corroboration `UsageStatsManager` (`USER_INTERACTION` + profil `screenOffSec`) + **OCR strictement POST-rédaction** (`Tesseract4Android` `foss` / `ML Kit v2` `play`) dans un **coffre cryptographique** (chaîne à 2 niveaux `contentSha256` + `dHash` + `bootCount` + `chainHash` ECDSA `AndroidKeyStore` + AES-256 `SQLCipher`), relié bidirectionnellement à un **Bloc-Notes Markdown** (`NoteFts` & `ProofArtifactFts` + miroir SAF Obsidian `.md`). |
| **UI ultra-personnalisable (Smart Launcher 6, Pixel, Niagara, Paper…)** | **Moteur UI unifié en 6 couches** (Jetpack Compose + `AppWidgetHostView` isolé + Haze 2 + `Reorderable`, **stratégie fond d'écran duale Android 14+**, **polices SIL OFL embarquées en `res/font/`**) livrant **4 Presets morphables en direct** (*Focus Niagara*, *Smart Launcher 6 Pro*, *Pixel Material 3 Expressive*, *Paper / Calm E-Ink*), schéma JSON sans perte `.focuspack.json` (`freeLayout`/`focusLayout`), **basculement contextuel automatique P0–P4**, packs d'icônes `appfilter.xml` + générateur runtime 100 %. |

---

## 2. Architecture Produit en Boucle Fermée (Le Lanceur comme Point de Passage Obligé)

Les bloqueurs isolés échouent (jusqu'à **40 % d'abandon sous 3 jours** en blocage rigide selon MindGuard 2025) car ils répriment sans guider vers l'action ; les agendas isolés échouent car une simple notification se balaie en 0,4 s. En unifiant les **6 sous-systèmes au cœur du Lanceur Android (`ROLE_HOME`)**, chaque déverrouillage du téléphone s'inscrit dans une boucle fermée déterministe :

```text
┌────────────────────────────────────────────────────────────────────────────────────────┐
│                    BOUCLE FERMÉE FOCUS & EXÉCUTION (100 % LOCAL-FIRST)                 │
│                                                                                        │
│  [1. INTENTION]          [2. AGENDA ANNONCÉ]           [3. VRAIE ALARME (:alarm)]      │
│  Objectifs (Goal)   ──►  Timeline Maintenant/Suivant ──► setAlarmClock() + FSI         │
│  + Jalons (Task)         + Briefing Matin / T-5 TTS      + Rampe audio USAGE_ALARM     │
│  + Critères Preuve       + Garde-fou Capacité / Fuseaux  + Mission QR/NFC/Photo        │
│  + Note Hub liée         + Synchro CalendarContract      + Snooze borné (≤ 2)          │
│         ▲                                                         │                    │
│         │                                         « Démarrer la tâche maintenant »     │
│         │                                                         ▼                    │
│  [6. RÉCOMPENSE & BILAN]                                [4. EXÉCUTION PROTÉGÉE]        │
│  • Déverrouillage Conditionnel                          • Preset auto (P0/P1 Paper     │
│    par Crédits d'Effort                                   ou Focus Niagara)            │
│  • Retour UI Expressive (P4)                            • Lancement bloqué (5 modes)   │
│  • Focus Score & Séries                                 • Réseau coupé (:vpn)          │
│  • Clôture Soir & Rollover                              • Notifs batchées 3×/j         │
│         ▲                                               • Pilule Preuve & +Note        │
│         │                                                         │                    │
│         └──────────── [5. PREUVES & BLOC-NOTES RELIÉ] ◄───────────┘                    │
│                       • L1 : Note-comme-Preuve / Checklist                             │
│                       • L2 : Photo live CameraX / Capture App 1-tap (post-volet)       │
│                       • L3 : UsageStats (USER_INTERACTION) + OCR post-rédaction        │
│                              + Chaîne 2 niveaux (contentSha256/dHash/bootCount/ECDSA)  │
└────────────────────────────────────────────────────────────────────────────────────────┘
```

---

## 3. Choix de Stack Technique : Verdict Tranché (`Kotlin` vs `Flutter` vs `Rust`)

> Spécification complète dans **[Dossier 01 — Stack & Architecture Système](docs/01_stack_et_architecture_systeme.md)**.

| Critère Décisif | **Kotlin 2.x + Jetpack Compose *(Retenu MVP/v1)*** | **Flutter (Dart) + Pont Kotlin *(Écarté)*** | **Rust (`UniFFI` / `cargo-ndk`) *(Optionnel v2)*** |
|---|---|---|---|
| **APIs Lanceur & Android 15/16** | Natif 1re classe (`ROLE_HOME`, `LauncherApps`, Private Space, Monet) | Plugins `MethodChannel` maison partout | Non applicable (UI reste en Kotlin) |
| **Widgets tiers `AppWidgetHostView`** | Natif via `AndroidView` (zéro copie inter-moteur) | Bugs documentés `PlatformView`/Impeller (`#167547`, `#177796`, `#153228`) | Non applicable |
| **Services Système de Contrôle** | 100 % natif, 1 seule base Room/Flow | **100 % doit rester en Kotlin** (prouvé par `akaMrNagar/Mindful` ; isolates sans push hôte) | Uniquement utile dans le tunnel TUN v2 |
| **Pare-feu Réseau** | **MVP** : Blackhole par app (~150 LOC drain pur / ~350–500 LOC TCP RST + ICMPv4/v6, zéro surcoût sur apps autorisées) | Doit être écrit en Kotlin | **v2** : `smoltcp` + `boringtun` (filtrage domaine/DoH/QUIC/ECH navigateur & WireGuard sans GC) |
| **RAM, Démarrage & 16 Ko ELF** | Optimal (~25–50 Mo) ; code Kotlin 100 % conforme 16 Ko | Lourd (ART + Impeller + VM Dart) | Exige NDK r28+ / `-Wl,-z,max-page-size=16384` + `zipalign` + `check_elf_alignment.sh` (01/02/2027) |
| **Simplicité** | **1 seul langage pour tout le MVP** | 2 langages + pont JSON + double DB | 2 langages (introduit uniquement en v2) |

**Socle technique MVP** : Kotlin 2.x, `minSdk = 30` recommandé (`29` repli), `compileSdk = 36` avec Haze `2.2.0` (ou `compileSdk = 37+` avec Haze `2.3.0`), `targetSdk = 35/36`, Jetpack Compose Material 3 / M3 Expressive, `AndroidView` (widgets isolés), `CameraX`, Room + `net.zetetic:sqlcipher-android` + double `@Fts4` (`NoteFts` & `ProofArtifactFts`), `MultiProcessDataStoreFactory` (DE/CE), `android:allowBackup="false"`, Hilt/Koin, Coroutines/`StateFlow`, Haze 2 (`HazePerformanceMode.Default`), `Reorderable`, polices SIL OFL embarquées (`res/font/`), `OcrEngine` & `DepthSegmentationEngine` isolés par variante (`Tesseract4Android` sur `foss`, `ML Kit v2` sur `play`).

---

## 4. Architecture des Applications Système de Contrôle & Escalade 3 Niveaux

> Spécification complète dans **[Dossier 01](docs/01_stack_et_architecture_systeme.md)** et **[Dossier 02](docs/02_blocage_lancement_reseau_et_anticontournement.md)**.

### 4.1 Monolithe Modulaire Multi-Processus, Direct Boot & Contrat IPC (`:core:control-contract`)
Plutôt que d'imposer 4 installations séparées dès le départ (multipliant les déverrouillages *Restricted Settings* et exemptions batterie OEM) ou un module AOSP `/system/priv-app` réservé aux ROM custom (risque de bootloop sans `privapp-permissions-*.xml`), le système est architecturé en **1 APK Monolithe Modulaire (`com.focuslauncher.app`)** découpé en modules Gradle (`app/`, `core/*`, `feature/*`, `system/*`, `native/` v2) avec :
- **4 processus OS isolés** :
  1. **Processus Principal (`com.focuslauncher.app`, par défaut)** : unique écrivain Room+SQLCipher (CE), `HomeActivity`, `FocusAccessibilityService`, `FocusNotificationListener`, `UserUnlockedBootReceiver`.
  2. **`:vpn`** (`FocusVpnService`) : isolé, zéro accès Room, `systemExempted` vérifié à l'exécution + repli `specialUse` (`local_vpn_firewall`), zéro permission `INTERNET` en blackhole pur MVP.
  3. **`:alarm`** (`DirectBootAlarmReceiver`, `HardAlarmRingingService`, `HardAlarmActivity`, tous **`android:directBootAware="true"`**) : **n'ouvre jamais Room** — lit uniquement un snapshot `AlarmPayload` / miroir DE `AlarmScheduleShadow` (`createDeviceProtectedStorageContext()` + `MultiProcessDataStoreFactory`) et écrit ses mutations vers Main via Binder non exporté / outbox DE.
  4. **`:recovery`** (`EmergencyRecoveryActivity`, `android:directBootAware="true"`, **zéro dépendance Hilt/Room/SQLCipher/Compose**) : déclenché par un **Watchdog Crash-Loop pré-init en ligne 1 de `Application.attachBaseContext()`** (si `≥ 3` crashs/60 s, lève automatiquement les restrictions Tier 3 bloquantes).
- **Conformité Direct Boot, Auto Backup & FGS Android 14/15/16+** : séparation `DirectBootAlarmReceiver` (`ACTION_LOCKED_BOOT_COMPLETED`, DE uniquement, `WorkManagerInitializer` désactivé en Direct Boot) vs `UserUnlockedBootReceiver` (`ACTION_BOOT_COMPLETED` + `ACTION_USER_UNLOCKED`, `WorkManager` conditionné à `UserManager.isUserUnlocked()`), `android:allowBackup="false"` + gestion `KeyPermanentlyInvalidatedException`, `FocusSessionWatchdogService` en `specialUse`, `ProofMediaProjectionService` en `mediaProjection`, **aucun FGS** pour Accessibilité/Notifications, **jamais `dataSync`** au boot.
- **Couture IPC `:core:control-contract`** : permet, sans refactorisation, de compiler une **scission 2-APK** (`protectionLevel="signature"` + AIDL ; `sharedUserId` déprécié depuis API 29) si une publication Google Play stricte est souhaitée en parallèle du canal principal **GitHub Releases + Obtainium + F-Droid (`foss`)**.

### 4.2 Escalade Anti-Contournement à 3 Niveaux (+ Valve de Secours & Anti-Brick)

| Niveau | Mécanisme & Prérequis | Couverture Anti-Contournement & Limites Honnêtes |
|---|---|---|
| **Tier 1 — Standard** *(Friction forte, zéro ADB)* | `ROLE_HOME` + `FocusAccessibilityService` (`canRetrieveWindowContent` + `flagRetrieveInteractiveWindows` + `TYPE_ACCESSIBILITY_OVERLAY`) + `FocusVpnService` (blackhole par app) + `FocusNotificationListener` + `DeviceAdminReceiver` + `LauncherApps.Callback` `(pkg, userSerial)` | Bloque lancements, réseaux par app, Shorts/Reels, Split-Screen/PiP, réinstallations, `com.android.vpndialogs`, centres OEM, `ACTION_HOME_SETTINGS`. *Limites honnêtes Tier 1 : navigateurs/PWAs/WebViews autorisés (MVP), Mode Sans Échec, et scénario Mode Avion + avance horloge + reboot.* |
| **Tier 2 — Power User** *(`Shizuku`, ADB sans fil)* | [`Shizuku-API`](https://github.com/RikkaApps/Shizuku-API) sans root ni suppression de comptes | Ajoute `pm suspend` / `am force-stop` / `appops`. *Repli automatique sur Tier 1 après redémarrage tant que Shizuku n'est pas relancé.* |
| **Tier 3 — Hardcore** *(Verrouillage OS Device Owner `dpm` / `Dhizuku`)* | Provisioning unique `adb shell dpm set-device-owner` (recommandé ; avertissement modèle de menace `Dhizuku`) | Verrouillage OS absolu : `setPackagesSuspended()`, `setUninstallBlocked()`, **MVP `setAlwaysOnVpnPackage(..., lockdownEnabled = false)` + `DISALLOW_CONFIG_VPN`** (`lockdownEnabled = true` réservé strictement à la v2 Rust full-tunnel), `DISALLOW_SAFE_BOOT`, `DISALLOW_APPS_CONTROL`, `DISALLOW_ADD_USER`, **`setAutoTimeEnabled(true)` + `setAutoTimeZoneEnabled(true)` + `DISALLOW_CONFIG_DATE_TIME`**. **Interdiction ferme de `DISALLOW_DEBUGGING_FEATURES` & `DISALLOW_FACTORY_RESET`.** |
| **Valve de Secours & `:recovery`** *(Tous Tiers)* | Appels/Urgences toujours exemptés ; **Mode Accès Sûr Batterie < 10 %** ; Pause d'urgence **60 s + motif ≥ 20 car.** ; **Passe Journée Imprévue/Maladie (1–2/mois)** ; Watchdog pré-init **`:recovery`** + clé hors-ligne (`clearDeviceOwnerApp()` API 26 vérifié S6) | Prévient la réactance (abandon à J3) et garantit qu'aucune boucle de crash ne brique jamais le téléphone. |

---

## 5. Synthèse des 4 Piliers de Contrôle & Productivité et Modèle de Données Unifié

### 5.1 Pilier 1 — Blocage par Lancement, Réseau & Notifications ([Dossier 02](docs/02_blocage_lancement_reseau_et_anticontournement.md))
- **5 Modes de Lancement Gradués** : (1) Pause consciente 5–15 s avec bouton explicite *« Revenir à l'objectif »* (étude *PNAS* 2023 : -57 % d'ouvertures), (2) Quotas temps / ouvertures / déverrouillages (`DailyQuotaUsage`), (3) Blocage Agenda (Blocklist ou Allowlist stricte + ajout utilitaire essentiel 2FA/PDF en 15 s), (4) Chirurgie Shorts/Reels/Explore via `AccessibilityNodeInfo`, (5) **Déverrouillage Conditionnel par Crédits d'Effort / Preuves de Session**.
- **Pare-Feu Réseau `FocusVpnService`** : TUN local pur Kotlin (`addAllowedApplication` IPv4+IPv6, **invariant anti-liste-vide pré-`establish()`**, `setMetered(false)`, TCP RST/ICMPv4-v6 fail-fast, `lockdownEnabled = false` en Tier 3 MVP) sans aucun impact sur les apps de travail. Couplé au **Batching de notifications** (3×/jour + tiroir filtré, étude Fitz et al. 2019, repli DND via `ACCESS_NOTIFICATION_POLICY`) pour neutraliser push FCM et Direct-Reply/Bubbles. Évolution v2 Rust (`smoltcp` + `boringtun` : anti-DoH/DoH3, drop QUIC `UDP/443`, stripping `HTTPS`/`SVCB` anti-ECH Android 17, DNS global `netd` UID=0 + `getConnectionOwnerUid()`, `lockdownEnabled = true`).

### 5.2 Pilier 2 — Agenda Organisé & Annoncé ([Dossier 03](docs/03_agenda_horloge_alarme_preuves_et_notes.md#1-agenda-organisé--annoncé-planning-clair-et-annoncé))
- Hiérarchie `Goal` → `Task` → `TimeBlock` avec politique de fuseaux horaires **`FLOATING_LOCAL`** (routines locales en voyage) vs **`FIXED_INSTANT`** (réunions UTC) + `ACTION_TIMEZONE_CHANGED` + grâce voyage 36 h sur `streakDays`. Bandeau *Maintenant + Suivant* sur l'écran d'accueil, timeline verticale avec Modèles de Routines, Réalisé vs Planifié et Garde-fou de capacité (> 6 h Deep Work).
- 5 points d'annonce proactifs (Briefing matin, T-5 min avec annulation T=0 si démarrage anticipé, T-0, T-End avec prolongation +15 min, Clôture du soir & Rollover), synthèse vocale `TextToSpeech` contextuelle basée par défaut sur les **Horaires Calmes planifiés** + statut `BUSY` (zéro localisation obligatoire), et synchro bidirectionnelle `CalendarContract` (`CalendarSyncOutbox` non-cascadante portant `extCalendarId`/`extEventId` + `ContentResolver.requestSync()` + nettoyage HTML pour Google Calendar et DAVx⁵).

### 5.3 Pilier 3 — Horloge à Vraie Alarme de Tâche ([Dossier 03](docs/03_agenda_horloge_alarme_preuves_et_notes.md#2-horloge-à-vraie-alarme-vraie-alarme-pour-accomplir-la-tâche))
- `AlarmManager.setAlarmClock()` + `FullScreenIntent` + `USAGE_ALARM` (rampe 0 → 85 % en 30 s, contournement Doze/NPD prioritairement via `USAGE_ALARM` + `CATEGORY_ALARM`, nuance `setBypassDnd(true)`), **FSM 10 états formellement sans deadlock ni livelock** (timeout 3 min → `MISSED`, `MISSION_GATE` → `DEFERRED_LOGGED` sans impasse, snooze borné anti-collision, `MISSED_POWER_OFF` au reboot, pré-vol des 4 permissions critiques).
- Voie principale : **« Démarrer la tâche maintenant »** (`KeyguardManager.requestDismissKeyguard()` sur écran verrouillé → ouvre `launchPkgName` + blocage + mission QR/NFC/Photo optionnelle + **contrôle silencieux T+5 min borné à max 1 re-sonnerie**). Préemption immédiate en cas d'appel entrant en cours de sonnerie (`TelephonyCallback` / `OnModeChangedListener` opt-in).

### 5.4 Pilier 4 — Vérification des Preuves & Bloc-Notes Relié ([Dossier 03](docs/03_agenda_horloge_alarme_preuves_et_notes.md#3-moteur-de-vérification-des-preuves-3-niveaux-de-confiance--coffre-infalsifiable))
- **3 Niveaux de Preuves** : L1 Note-comme-Preuve / Checklist ; L2 Photo live `CameraX` (anti-galerie) & Capture d'écran 1-tap sur app (fermeture préalable du volet système via `GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE` / `TileService.startActivityAndCollapse()` → API 34+ `takeScreenshotOfWindow()` + `ERROR_TAKE_SCREENSHOT_SECURE_WINDOW` + garde `sourcePkgName == task.launchPkgName`, repli `MediaProjection`) ; L3 Score 0–100 (`UsageStatsManager` corroboré par `USER_INTERACTION` + profil hors-écran `screenOffSec` + **OCR strictement POST-rédaction** `Tesseract4Android`/`ML Kit v2`, après Floutage/Recadrage 1-tap).
- **Intégrité Résistante à la Purge & Confidentialité** : **chaîne à 2 niveaux** (`contentSha256` + empreinte perceptuelle `dHash` + `bootCount` + `monotonicElapsedMs` + `chainHash` signé ECDSA `AndroidKeyStore`, vérifiable indéfiniment même après purge WebP 30 j) + AES-256 `SQLCipher` + `android:allowBackup="false"` + `.nomedia`.
- **Bloc-Notes Relié** : Room + **double `@Fts4` (`NoteFts` & `ProofArtifactFts`)** (< 50 ms) + graphe bidirectionnel `EntityLink` (`@Index` sur paires source/cible) + capture éclair + Note-comme-preuve + miroir optionnel SAF **Obsidian `.md` (`YAML frontmatter` + `[[wikilinks]]`)**.

### 5.5 Vue d'Ensemble du Modèle de Données Unifié (Room + SQLCipher + Double `@Fts4`)
Les 6 sous-systèmes s'appuient sur **14 entités relationnelles + 2 tables virtuelles `@Fts4` = 16 tables** (écrivain unique dans le processus Principal `com.focuslauncher.app`) :
- **Exécution & Agenda** : `Goal`, `Task`, `TimeBlock`, `AlarmConfig`, `FocusSessionLog`, `CalendarSyncOutbox` *(non-cascadante pour `DELETE`)*.
- **Contrôle, Quotas, Tags & Notifications** : `BlockerProfile` *(multi-modes)*, `DailyQuotaUsage`, `AppTagMapping`, `RespiteSchedule`, `BatchedNotificationLog`.
- **Preuves & Connaissances** : `ProofArtifact`, `ProofArtifactFts` (`@Fts4`), `Note`, `NoteFts` (`@Fts4`), `EntityLink`.

---

## 6. Pilier 5 — Moteur UI/UX Ultra-Personnalisable : 4 Presets & Morphing Contextuel (P0–P4)

> Spécification complète, benchmarks 11 launchers, stratégie fond d'écran duale Android 14+ et schéma JSON sans perte `.focuspack.json` dans **[Dossier 04 — Moteur UI/UX](docs/04_ui_ux_ultra_personnalisable.md)**.

### 6.1 Matrice Synthétique des 4 Presets Natifs Morphables

| Preset Natif | Style & Inspirations | Canvas & Tiroir | Surfaces, Icônes & Mouvement |
|---|---|---|---|
| **1. Focus Niagara** | Niagara Launcher + Before Launcher | Liste verticale Favoris (5–8) + **Wave Alphabet** ambidextre + Notifications inline & Résumé 6 h | Voile propre, `Josefin Sans` / `Space Grotesk` (`res/font/`), Minimal Dots ou Anycons, dialogues mi-hauteur |
| **2. Smart Launcher 6 Pro** | Smart Launcher 6.6 + Nova + Kvaesitso | Sous-grille libre (`0.5x`), **Icon Groups** (Flower/Honeycomb/Arch/Grid), **Dock multi-pages avec widgets**, **Tiroir auto-catégorisé** (barre Bas/Gauche/Droite/Côté), Widget Stacks & Popup Widgets | **Ambient / Frosted / Opaque / Liquid Glass** (Haze 2 SAF / Blur OS), packs `appfilter.xml` + générateur runtime 100 % (25 formes), Page Manager complet |
| **3. Pixel Material 3 Expressive** | Google Pixel + Lawnchair 16 | Grille M3E propre, bandeau *At-a-Glance* Objectif, pilule Recherche basse, tiroir prédictif + Private Space | **Material You Monet** tonal (`HCT`/`Celebi`), **M3E `MotionScheme`** (rebond spatial + 35 `MaterialShapes`), Predictive Back, Lawnicons |
| **4. Paper / Calm E-Ink** | Paper Launcher + Olauncher + minimalist phone | **Grille à cellules fixes** (espace négatif préservé), horloge poster géante (profondeur isolée `play`), tiroir texte A–Z | **Papier os / Sépia / Encre sombre + 1 accent**, `Bebas Neue` + `Newsreader` (`res/font/`), icônes masquées ou filaires Mono/Encre, **0 animation**, *Match Wallpaper* |

### 6.2 Basculement Contextuel Automatique (Priorités P0 → P4 & Batterie Critique)

| Priorité | État du Système Focus | Action du Moteur UI |
|---|---|---|
| **P0** *(bornée)* | Alarme de tâche qui sonne / Preuve en attente | Verrouille sur l'Overlay Focus / Écran Alarme-Preuve 1-tap ; **grâce 15–30 min → rétrogradation auto en badge `PROOF_OVERDUE`** ; Studio verrouillé. |
| **P1** | Bloc Deep Focus planifié actif | Bascule auto → **Paper / Calm E-Ink** (0 animation, distractions masquées, Tiroir filtré actif). |
| **P2** | Fenêtre de Travail Léger / Étude | Bascule auto → **Focus Niagara** (outils de travail uniquement, Digest notifications planifié). |
| **P3** | Soirée / Sommeil | Bascule auto → **Paper Encre Sombre / AMOLED** + pause consciente 15 s sur les loisirs. |
| **P4** | Temps Libre / Crédits d'Effort du jour validés | Restaure **Smart Launcher 6 Pro** ou **Pixel Material 3 Expressive** en récompense visuelle (`freeLayout` et `focusLayout` persistés séparément !). *Sous 10 % batterie : Mode Accès Sûr sans flou GPU.* |

---

## 7. Feuille de Route Acyclique (6 Phases), Risques Majeurs & Traçabilité F1–F15

> Feuille de route détaillée, 8 spikes techniques `adb` (Android 11–16), registre complet des 10 risques et catalogue des ressources web vérifiées dans **[Dossier 05](docs/05_roadmap_risques_et_ressources_web.md)**.

### 7.1 Les 6 Phases d'Implémentation (Tranches Verticales Acycliques)
1. **Phase 1 — Socle, Base Chiffrée, Spike S3 16 Ko & Lanceur MVP (2 Presets)** : multi-modules Kotlin/Compose (`minSdk = 30`), Room+SQLCipher (16 tables), `MultiProcessDataStoreFactory`, `android:allowBackup="false"`, `ROLE_HOME`, Private Space, `AppWidgetHost` + quarantaine, **2 presets complémentaires (*Pixel M3E* + *Paper / Calm E-Ink* sans Depth Clock)** prouvant le morphing P1↔P4 dès le MVP, polices SIL OFL `res/font/`, fond dual Android 14+, `.focuspack.json` v1, **Spike S3 16 Ko (SQLCipher) dès l'entrée**.
2. **Phase 2 — Agenda Annoncé, Vraie Alarme (`:alarm`) & Blocage Lancement MVP (Modes 1–3)** : timeline, `FLOATING_LOCAL`/`FIXED_INSTANT` + `ACTION_TIMEZONE_CHANGED`, TTS Horaires Calmes, `CalendarContract`/DAVx⁵ (Outbox non-cascadante), alarme `:alarm` (`directBootAware`, miroir DE, FSM 10 états sans deadlock, préemption appel mid-ring), socle `EnforcementEngine` Modes 1–3 + contrôle T+5 min borné, onboarding OEM.
3. **Phase 3 — Pare-Feu Local VPN (`:vpn`), Mode 4 Shorts/Reels, Notifications & Preset *Focus Niagara*** : `FocusVpnService` (invariant anti-liste-vide, `systemExempted`/`specialUse`), chirurgie Shorts/Reels, `TYPE_ACCESSIBILITY_OVERLAY` Split-Screen/PiP, garde `vpndialogs`/OEM/`ACTION_HOME_SETTINGS`, `FocusNotificationListener`, Valve + Batterie < 10 % + Passe Imprévu, **Preset *Focus Niagara*** + bascule auto P1–P4 + guide *Restricted Settings*.
4. **Phase 4 — Preuves (OCR Post-Rédaction + Intégrité), Bloc-Notes Relié, Mode 5 & P0 + *Smart Launcher 6 Pro*** : `CameraX`, capture 1-tap post-volet (API 34+ `takeScreenshotOfWindow()` + `ERROR_TAKE_SCREENSHOT_SECURE_WINDOW`), **OCR post-rédaction** (`Tesseract4Android`/`ML Kit v2`), **Re-check S3 16 Ko**, chaîne 2 niveaux (`contentSha256`/`dHash`/`bootCount`/`chainHash`), Mode 5 Crédits d'Effort & P0, `NoteFts` & `ProofArtifactFts`, Obsidian `.md`, et **Preset *Smart Launcher 6 Pro*** (sous-grille `0.5x`, Icon Groups, Widget Stacks, Popup Widgets, Liquid Glass, générateur runtime, Paper Depth `play`).
5. **Phase 5 — Escalade Tier 2 (`Shizuku`), Tier 3 (`Device Owner`) & Processus Secours `:recovery`** : suspension OS, **`setAlwaysOnVpnPackage(..., lockdownEnabled = false)`** + `DISALLOW_CONFIG_VPN`, `DISALLOW_SAFE_BOOT`, `DISALLOW_APPS_CONTROL`, `setAutoTimeEnabled`/`setAutoTimeZoneEnabled`/`DISALLOW_CONFIG_DATE_TIME` (interdiction `DISALLOW_DEBUGGING_FEATURES` & `DISALLOW_FACTORY_RESET`), Watchdog pré-init Crash-Loop + `:recovery` zéro dépendance.
6. **Phase 6 — v2 Moteur Réseau Rust (DoH / QUIC / ECH / WireGuard) & Release Dual-Channel** : `native/` (`UniFFI` + `cargo-ndk` + `smoltcp` + `boringtun`, **Re-check S3 16 Ko**, débloquant `lockdownEnabled = true` en Tier 3) et CI/CD variantes **`foss`** (GitHub/Obtainium/F-Droid) + option **`play`** (2-APK AIDL).

### 7.2 Top 5 des Risques Critiques à Maîtriser dès les Spikes
1. **Rejet Google Play** (combo Accessibilité + VPN + Alarmes) → canal principal `foss` (GitHub/Obtainium/F-Droid) + variante (`flavor`) `play` compartimentée.
2. **Réactance psychologique & impasses UX (40 % abandon J3)** → mode gradué par défaut, Mode 5 par Crédits d'Effort, grâce P0 15–30 min, valve d'urgence 60 s, Mode Accès Sûr Batterie < 10 % et Passe Imprévu 1–2/mois.
3. **Fatigue d'alarme, voyages & gêne sociale** → plafond ≤ 2–3 Tâches Ancres/jour, FSM sans deadlock, préemption appel mid-ring, Horaires Calmes sans localisation obligatoire et fuseaux `FLOATING_LOCAL`.
4. **Direct Boot, tueurs OEM & révocations Android 14–16+** → séparation DE/CE (`DirectBootAlarmReceiver` `:alarm` vs `UserUnlockedBootReceiver` Main), `android:allowBackup="false"`, auto-diagnostic quotidien et assistant OEM.
5. **Vie privée des captures & anti-brick Device Owner** → **OCR strictement POST-rédaction** (0 secret en `ProofArtifactFts`), chaîne à 2 niveaux survivant à la purge 30 j, Watchdog pré-init `:recovery` zéro dépendance et interdiction ferme de `DISALLOW_DEBUGGING_FEATURES` / `DISALLOW_FACTORY_RESET`.

### 7.3 Matrice de Traçabilité Complète (`F1–F15`)

| Fonctionnalités | Couverture Détaillée |
|---|---|
| `F1` Stack Kotlin/Flutter/Rust · `F2` Apps Système de Contrôle · `F14` Plateforme Android 14–16+ & Distribution | [Dossier 01](docs/01_stack_et_architecture_systeme.md) (+ [Dossier 05](docs/05_roadmap_risques_et_ressources_web.md)) |
| `F3` Escalade Anti-Contournement 3 Niveaux · `F4` Blocage Lancement (5 modes) · `F5` Pare-Feu Réseau VPN · `F6` Batching Notifications | [Dossier 02](docs/02_blocage_lancement_reseau_et_anticontournement.md) |
| `F7` Agenda Annoncé · `F8` Horloge Vraie Alarme · `F9` Preuves & Coffre Cryptographique · `F10` Bloc-Notes Relié · `F11` Schéma Room Unifié | [Dossier 03](docs/03_agenda_horloge_alarme_preuves_et_notes.md) |
| `F12` Benchmarks Launchers (SL6, Pixel M3E, Niagara, Paper & Focus) · `F13` Moteur UI 6 Couches, 4 Presets, P0–P4 & `.focuspack.json` | [Dossier 04](docs/04_ui_ux_ultra_personnalisable.md) |
| `F15` Roadmap 6 Phases, Spikes Techniques `adb`, Registre des Risques & Catalogue Ressources Web Vérifiées | [Dossier 05](docs/05_roadmap_risques_et_ressources_web.md) |
| `F16` Onboarding de Sélection des Applications Visibles & Masquage Anti-Tentation (modifiable à tout moment) | Modules `:feature:onboarding`, `:feature:home` & entité `AppTagMapping` |
| `F17` Section API IA (BYOK Gemini / OpenAI-compatible / Ollama local) & App Compagnon de Vérification Intelligente | Modules `:core:ai`, `:feature:ai-insights` & entité `AiAnalysisReport` |

---

## 8. Arbitrages Confirmés & Extensions Produit Validées (Phase 1 Active)

Les arbitrages initiaux ont été validés pour le démarrage de l'implémentation :
1. **Nom du projet & package ID** : **Focus Launcher** (`com.focuslauncher.app`), dépôt GitHub `darkfireeee/focus-launcher`.
2. **Canal de distribution prioritaire** : démarrage sur **Git / GitHub** (variante **`foss`** pleine puissance), avec variante **`play`** prévue ultérieurement pour le Google Play Store.
3. **Version minimale Android (`minSdk`)** : **`minSdk = 30` (Android 11+)** confirmé.
4. **Extension `F16` — Sélection Initiale des Applications Visibles (Anti-Tentation)** :
   - Dès le premier démarrage (onboarding), l'utilisateur choisit explicitement les applications qu'il souhaite **garder visibles sur le lanceur** (épinglées sur l'écran d'accueil ou visibles dans le tiroir) et laisse les applications de distraction **masquées** hors de sa vue.
   - Cette sélection reste **modifiable à tout moment** dans les réglages (avec friction optionnelle si une session Deep Focus est active).
5. **Extension `F17` — Section API IA & App de Vérification Intelligente** :
   - Permet de brancher une **API IA au choix (BYOK : Gemini API, endpoint OpenAI-compatible ou Ollama/serveur local)** avec clé chiffrée via `AndroidKeyStore`, **ou** une **application compagnon de vérification** via contrat local (`AiVerificationProvider`).
   - Produit des analyses intelligentes (opt-in explicite, aperçu & anonymisation avant envoi) sur les preuves (notes, OCR post-rédaction, photos/captures validées) et sur l'avancement global (tendances Focus Score, créneaux de distraction, objectifs en retard et recommandations de planning).

