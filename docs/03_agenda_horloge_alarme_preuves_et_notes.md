# Dossier 03 — Agenda Organisé & Annoncé, Horloge à Vraie Alarme, Vérification de Preuves & Bloc-Notes Relié

> **Navigation** : [← Dossier 02 : Blocage & Réseau](02_blocage_lancement_reseau_et_anticontournement.md) | [Plan Directeur](../PLAN_DETAILLE.md) | [Dossier 04 : Moteur UI Ultra-Personnalisable →](04_ui_ux_ultra_personnalisable.md)
> **Couverture fonctionnelle** : `F7` (Agenda organisé & annoncé), `F8` (Horloge à vraie alarme), `F9` (Vérification de preuves multi-niveaux + coffre cryptographique), `F10` (Bloc-notes relié), `F11` (Modèle de données unifié Room + SQLCipher + `@Fts4`).

---

## 1. Agenda Organisé & Annoncé (Planning clair et annoncé)

Bloquer les distractions crée un espace vide ; sans un **plan d'exécution immédiatement visible et annoncé au bon moment**, cet espace est rapidement réinvesti par la procrastination. L'agenda est intégré nativement dans le lanceur en fusionnant les meilleurs standards ergonomiques vérifiés ([**Structured**](https://play.google.com/store/apps/details?id=io.unorderly.structured&hl=en), [**Sunsama**](https://www.sunsama.com/), [**Akiflow**](https://akiflow.com/), [**TimeBloc**](https://play.google.com/store/apps/details?id=com.foruslabs.timebloc&hl=en), [**TickTick**](https://ticktick.com/?language=en_US), [**YPT**](https://www.yeolpumta.com/en/)).

### 1.1 Hiérarchie d'Exécution à 3 Niveaux (`Goal` → `Task` → `TimeBlock`)

1. **Niveau 1 — Objectif (`Goal`)** : résultat visé à moyen/long terme (ex. *« Obtenir la certification AWS »*, *« Livrer le MVP Android »*, *« Courir 10 km »*), muni d'une couleur dédiée, d'un budget hebdomadaire (`weeklyMinGoal`), d'une échéance (`deadlineMs`), d'une **Note Hub liée optionnelle** (`hubNoteId`, `FK?`), d'un profil de blocage par défaut optionnel (`blockerProfId`, `FK?`), d'une série (`streakDays`) et d'une politique de preuve.
2. **Niveau 2 — Tâche / Jalon (`Task`)** : livrable concret rattaché à un `Goal`, avec durée estimée (`estMinutes`), liste de sous-étapes (checklist), priorité et critère de preuve précis (`proofPolicyJson`, ex. *« Capture d'écran Anki + note de synthèse 100 mots »*).
3. **Niveau 3 — Créneau Planifié (`TimeBlock`)** : tranche horaire posée sur la timeline quotidienne, dotée d'une **politique de fuseau horaire explicite** (`timeZonePolicy` + `zoneId`) :
   - **`FLOATING_LOCAL`** (défaut pour les routines et habitudes personnelles) : stocke `localStartTime` / `localEndTime` afin qu'un bloc *Deep Work 09h00* reste calé sur **09h00 heure locale** en cas de voyage ou de changement d'heure (DST), sans jamais sonner à 03h00 du matin à New York ou à 17h00 à Tokyo !
   - **`FIXED_INSTANT`** (réunions et événements synchronisés) : stocke les instants UTC exacts (`startEpochMs` → `endEpochMs`).
   - Sur réception de **`ACTION_TIMEZONE_CHANGED`** (et `ACTION_TIME_CHANGED`), le moteur recalcule immédiatement les `PendingIntent` `setAlarmClock()`, réaligne le reset minuit de `DailyQuotaUsage` / Digest, et applique une **fenêtre de grâce voyage de 36 h** sur `streakDays` afin qu'un vol long-courrier ne brise jamais une série.

### 1.2 Expérience Timeline Visuelle Native au Lanceur

- **Bandeau d'Accueil « Maintenant + Suivant »** (inspiré Structured & Niagara) : affiche en permanence sur l'écran d'accueil le bloc actif (**Maintenant** : titre, pastille couleur de l'Objectif, anneau/barre de progression en temps réel, boutons rapides *« Capturer Preuve »* et *« Note »*) et le bloc à venir (**Suivant** : heure et compte à rebours).
- **Page Agenda Dédiée** (accès par balayage latéral depuis le Page Manager) :
  - **Timeline verticale unique** fusionnant tâches et événements calendrier, avec glisser-déposer pour replanifier.
  - **Boîte de Réception (*Inbox*)** non planifiée pour vider rapidement ses idées sans quitter le flux (pattern Structured/Akiflow).
  - **Modèles de Routines Réutilisables** (pattern TimeBloc) : *Deep Work Matinal*, *Session Étude Soir*, *Entraînement* appliqués en un clic sur la journée.
  - **Garde-fou de Capacité (pattern Sunsama)** : alerte visuellement dès que le volume de travail profond planifié dépasse le budget réaliste configuré (ex. > 6 h/jour), évitant le syndrome de la « liste de souhaits irréalisable ».
  - **Superposition Réalisé vs Planifié (pattern YPT)** : affiche en parallèle du créneau prévu la durée réellement exécutée issue de `FocusSessionLog` et des cartes de chaleur (*heatmaps*) par objectif pour calibrer ses estimations.

### 1.3 Rituels & 5 Points d'Annonce Proactifs

| Moment | Déclencheur | Contenu & Interaction |
|---|---|---|
| **1. Briefing Matinal** | Réveil ou 1er déverrouillage après l'heure configurée | Carte visuelle + résumé vocal optionnel (~30 s) : *« Bonjour. Aujourd'hui 3 blocs prioritaires (3h30) : Deep Work à 09h00, Sport à 12h30, Révision à 18h00. »* Invite à un **Engagement Quotidien en 60 s** (ajuster ou verrouiller le plan). |
| **2. Pré-avertissement (T-5 min)** | 5 minutes avant un `TimeBlock` | Carillon doux / vibration brève + bannière + annonce vocale optionnelle : *« Dans 5 minutes : Spécification Architecture (45 min). Les réseaux se verrouillent à 09h00. »* Bouton *« Démarrer en avance »* (qui **annule immédiatement le `PendingIntent` T=0**). |
| **3. Déclenchement (T-0)** | Heure exacte du créneau | Déclenche soit une **invite douce**, soit la **Vraie Alarme Plein Écran** (Section 2) pour les Tâches Ancres critiques. |
| **4. Bilan de Fin de Bloc (T-End)** | Fin du `TimeBlock` | Annonce la fin du créneau et ouvre le tiroir 1-tap **Preuve & Note de Session**, avec bouton **« Prolonger +15 min »** afin de ne jamais briser brutalement un état de *flow*. |
| **5. Clôture du Soir & Revue Hebdo** | Heure de fin de journée (rituel Sunsama) | Bilan *Validés vs Reportés*, galerie des preuves du jour, *Focus Score*, **Report (*Rollover*) en 1 clic** des tâches inachevées, et préparation des 3 blocs clés du lendemain. |

### 1.4 Garde-Fous Audio & `TextToSpeech` Contextuel

Avant chaque synthèse vocale via [`TextToSpeech`](https://developer.android.com/reference/kotlin/android/speech/tts/TextToSpeech), le moteur applique une chaîne de vérification stricte pour ne **jamais** provoquer de gêne sociale :

1. **Détection d'appel actif** : vérifie `AudioManager.getMode()`. Si `MODE_IN_CALL`, `MODE_IN_COMMUNICATION` ou `MODE_RINGTONE` → **suppression totale du TTS**, repli sur notification visuelle discrète uniquement.
2. **Respect du mode Ne Pas Déranger** : vérifie `NotificationManager.getCurrentInterruptionFilter()` ([`NotificationManager`](https://developer.android.com/reference/kotlin/android/app/NotificationManager)). Si DND actif (`PRIORITY` / `ALARMS` / `NONE`) → suppression des annonces de routine (Briefing / T-5) ; seules les alarmes critiques marquées `bypassDnd = true` passent.
3. **Routage de sortie intelligent ([`AudioDeviceInfo`](https://developer.android.com/reference/kotlin/android/media/AudioDeviceInfo)) & Horaires Calmes sans localisation obligatoire** : inspecte `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` (`TYPE_WIRED_HEADSET`, `TYPE_BLUETOOTH_A2DP`, `TYPE_BLE_HEADSET`, `TYPE_USB_HEADSET`). En **Mode Confidentialité Intelligente (défaut)** : la voix parle automatiquement si un casque/écouteur est connecté **ou** en dehors des **Horaires Calmes planifiés** (et hors Mode Calme manuel / événement `BUSY` de l'agenda) — **aucune permission `ACCESS_FINE_LOCATION` / `ACCESS_BACKGROUND_LOCATION` n'est requise par défaut** (la règle par SSID Wi-Fi « Domicile / Bureau » demeure strictement opt-in). En période calme sans écouteurs, dégradation automatique en **vibration + bannière visuelle**.
4. **Focus Audio propre** : utilise `AudioFocusRequest` avec `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK` pour baisser doucement la musique ou un podcast pendant l'annonce puis restaurer le volume.

### 1.5 Synchronisation Bidirectionnelle `CalendarContract` (Google Calendar & DAVx⁵)

Inspiré de [`FossifyOrg/Calendar`](https://github.com/FossifyOrg/Calendar), [`Etar-Group/Etar-Calendar`](https://github.com/Etar-Group/Etar-Calendar) et [`bitfireAT/davx5-ose`](https://github.com/bitfireAT/davx5-ose) ([davx5.com](https://www.davx5.com/)) :
- **Source de vérité locale** : la base chiffrée **Room** détient 100 % des métadonnées riches (`Goal`, preuves, règles de blocage, liens notes). Le système fonctionne entièrement hors-ligne si `READ_CALENDAR` / `WRITE_CALENDAR` ne sont pas accordées.
- **Synchronisation Entrante (*Pull*)** : un `ContentObserver` sur `CalendarContract.Events.CONTENT_URI` doublé d'une réconciliation périodique `WorkManager` importe les événements externes (Google Calendar, CalDAV via DAVx⁵, Exchange) en `TimeBlock` (`extCalendarId`, `extEventId`, `syncEtag`, `lastSyncedAtMs`). Les descriptions sont **nettoyées du HTML brut** (corrigeant le défaut connu des événements Outlook/Exchange observé dans Fossify Calendar).
- **Synchronisation Sortante (*Push* — Pattern Outbox non-cascadante)** : toute création, modification ou suppression d'un `TimeBlock` synchronisable écrit une opération dans `CalendarSyncOutbox` — qui **n'a aucune FK en cascade sur `timeBlockId`** et embarque directement `extCalendarId` & `extEventId` afin qu'une suppression locale (`opType = DEL`) ne détruise jamais l'entrée d'outbox avant sa propagation — applique la mise à jour dans `CalendarContract.Events` avec marqueur dans `EXTENDED_PROPERTIES`, puis invoque explicitement **`ContentResolver.requestSync()`** sur le compte cible pour déclencher la poussée immédiate vers DAVx⁵ / Google Calendar (résolvant le problème documenté dans [`FossifyOrg/Calendar#656`](https://github.com/FossifyOrg/Calendar/issues/656)).

---

## 2. Horloge à Vraie Alarme (Vraie alarme pour accomplir la tâche)

Une notification classique (*« 14h00 — Réviser Kotlin »*) se balaie en 0,4 seconde sans interrompre une boucle de scroll. Notre **Horloge à Vraie Alarme de Tâche** réquisitionne l'écran, le canal audio alarme et l'haptique pour imposer une bifurcation comportementale explicite : **démarrer l'action immédiatement** ou **justifier un report avec friction**.

> **Règle anti-fatigue d'alarme** : réserver les alarmes à pleine puissance aux **Tâches Ancres prioritaires (recommandation : ≤ 2 à 3 par jour)** ; les créneaux mineurs utilisent la timeline visuelle et le pré-avertissement discret.

### 2.1 Machine à États Finis (FSM) à 10 États — Sans Deadlock ni Livelock

La FSM formalise **10 états** (`SCHEDULED`, `PRE_WARNING`, `RINGING_FULLSCREEN`, `MISSION_GATE`, `SNOOZE_PENALTY`, `SNOOZED`, `TASK_ACTIVE_LOCKED`, `COMPLETED_VERIFIED`, `DEFERRED_LOGGED`, `MISSED`) garantissant formellement l'absence de tout blocage infini (zéro deadlock en `MISSION_GATE`, `MISSED` atteignable après timeout auto-silence 3 min ou extinction batterie, annulation T=0 sur démarrage anticipé, snooze borné sans collision de créneaux, re-sonnerie T+5 min plafonnée à 1×, et préemption immédiate en cas d'appel entrant) :

```text
  ┌────────────────────── (Replanification d'un nouveau créneau) ───────────────────────────────┐
  ▼                                                                                             │
[SCHEDULED] ──(Extinction batterie dépassant fin créneau → boot)──► [MISSED]                    │
  │                                                                    ▲                        │
  │ (T - 5 min)                                                        │                        │
  ▼                                                               (Timeout 3 min                │
[PRE_WARNING] ──(CTA « Démarrer en avance » : annule T=0)──┐       auto-silence /               │
  │                                                        │       appel dépassant              │
  │ (T = 0 via setAlarmClock() + Arbitre séquentiel)       │       fin - 5 min)                 │
  ▼                                                        │           │                        │
[RINGING_FULLSCREEN] ──────────────────────────────────────┼───────────┘                        │
  ▲   ▲  • Processus :alarm (directBootAware, miroir DE)   │                                    │
  │   │  • Rampe USAGE_ALARM (0 → 85 % / 30 s) + Haptique  │                                    │
  │   │  • Appel mid-ring → pause + relance +60 s si       │                                    │
  │   │    now < fin - 5 min (sinon MISSED)                │                                    │
  │   │                                                    │                                    │
  │   │  ├─ CTA 1 « DÉMARRER » ──► [MISSION_GATE]          │                                    │
  │   │  │                         • QR/NFC/Photo / 0-fric │                                    │
  │   │  │                         ├─(Hors bureau/échec)───┼────────────► [DEFERRED_LOGGED] ────┘
  │   │  │                         └─(Mission validée)─┐   │               ▲         ▲
  │   │  │                                             ▼   ▼               │         │
  │   │  │                                    [TASK_ACTIVE_LOCKED]         │         │
  │   │  │                                    • requestDismissKeyguard()   │         │
  │   │  │                                    • Blocker + P1 + ckpt 60 s   │         │
  │   │  │                                    ├─(Échec T+5 min, MAX 1× si  │         │
  │   │  │                                    │ now<fin-5m,pkg,a11y,!tel)  │         │
  │   └──┼────────────────────────────────────┘                            │         │
  │      │                                    ├─(Preuve/fin)               │         │
  │      │                                    │  ► [COMPLETED_VERIFIED]    │         │
  │      │                                    └─(Inachevé reporté)─────────┘         │
  │      │                                                                           │
  │      ├─ CTA 2 « Snooze » (≤ max) ──► [SNOOZE_PENALTY]                            │
  │      │                               (#1: 5m ; #2: défi ; #3: masqué)            │
  │      │                                     │                                     │
  │      │                                (Borné min(fin-2m, suiv-1m))               │
  │      │                                     ▼                                     │
  │      │                                 [SNOOZED]                                 │
  │      │                                     │ (Expiration snooze)                 │
  └──────┼─────────────────────────────────────┘                                     │
         │                                                                           │
         └─ CTA 3 « Reporter / Passer » (friction + Tag de raison) ──────────────────┘
```

### 2.2 Architecture Technique Android 14 / 15 / 16+, Direct Boot & Pré-Vol de Santé

- **Planification immune au mode Doze & Résistance aux Décalages d'Heure** : utilisation exclusive de [`AlarmManager.setAlarmClock()`](https://developer.android.com/reference/android/app/AlarmManager) avec `AlarmClockInfo` (affiche l'icône de prochaine alarme dans la barre d'état, réveille le CPU à la seconde exacte même en Doze profond). Comme `setAlarmClock()` s'appuie sur l'horloge murale RTC, `UserUnlockedBootReceiver` replanifie systématiquement les alarmes sur **`ACTION_TIME_CHANGED`** et **`ACTION_TIMEZONE_CHANGED`**. Un **Arbitre d'Alarme séquentiel** empêche deux créneaux contigus de collisionner sur `HardAlarmRingingService`.
- **Sonnerie Plein Écran isolée (`:alarm`), Direct Boot DE & Écriture de Retour** :
  - `DirectBootAlarmReceiver`, `HardAlarmRingingService` (`foregroundServiceType="systemExempted"`) et `HardAlarmActivity` s'exécutent dans `android:process=":alarm"` avec **`android:directBootAware="true"`** ([Guide Direct Boot](https://developer.android.com/privacy-and-security/direct-boot)). **`:alarm` n'ouvre jamais Room+SQLCipher directement** : il reçoit un snapshot immutable `AlarmPayload` via le `PendingIntent` ou lit le miroir non sensible `AlarmScheduleShadow` en stockage **Device-Encrypted (DE)** (`createDeviceProtectedStorageContext()` + `MultiProcessDataStoreFactory`), puis renvoie ses mutations (`START_TASK`, `SNOOZE`, `DEFER_WITH_REASON`, `MISSED`, `POST_CHECK_FAILED`) vers l'écrivain unique Room (Main) via Binder interne non exporté / outbox DE.
  - `HardAlarmRingingService` acquiert un `PARTIAL_WAKE_LOCK` borné (couplé au **timeout auto-silence 3 min → `MISSED`**), lit l'audio sur [`AudioAttributes.USAGE_ALARM`](https://developer.android.com/reference/android/media/AudioAttributes.Builder) avec rampe progressive (0 → 85 % sur 30 s) et déclenche une vibration attentionnelle [`USAGE_ALARM`](https://developer.android.com/develop/ui/views/haptics/haptics-apis).
  - **Contournement DND & Écran Verrouillé Sécurisé** : l'audibilité sous Ne Pas Déranger repose prioritairement sur `AudioAttributes.USAGE_ALARM` + `Notification.CATEGORY_ALARM` (le drapeau [`NotificationChannel.setBypassDnd(true)`](https://developer.android.com/reference/kotlin/android/app/NotificationChannel) n'est honoré par Android que si l'app détient `ACCESS_NOTIFICATION_POLICY` et que l'utilisateur n'a pas modifié le canal, sinon un lien guide l'utilisateur vers les réglages du canal). `HardAlarmActivity` active `setShowWhenLocked(true)` et `setTurnScreenOn(true)` ([`Activity`](https://developer.android.com/reference/android/app/Activity)), et invoque impérativement **`KeyguardManager.requestDismissKeyguard()`** lors du clic sur *« Démarrer la tâche maintenant »* pour déverrouiller l'appareil avant d'ouvrir l'application cible `launchPkgName`.
- **Résilience Extinction Batterie & Reboots** : pendant un bloc actif, `FocusSessionLog` est sauvegardé par **checkpoint toutes les 60 s**. Si la batterie tombe à 0 % pendant ou avant une alarme, au redémarrage toute alarme dont la fenêtre est dépassée est automatiquement classée **`MISSED_POWER_OFF`** (elle ne sonne jamais des heures en retard).
- **Contrôle Pré-Vol de Santé Obligatoire (leçon [`FossifyOrg/Clock#89`](https://github.com/FossifyOrg/Clock/issues/89?timeline_page=1))** : sur Android 14+, si `POST_NOTIFICATIONS` est refusée, les alarmes plein écran peuvent échouer silencieusement ; et `SCHEDULE_EXACT_ALARM` / `USE_FULL_SCREEN_INTENT` peuvent être révoqués. Avant d'activer une alarme de tâche, le module vérifie les **4 feux verts** :
  1. `POST_NOTIFICATIONS` accordée,
  2. `AlarmManager.canScheduleExactAlarms() == true` (+ récepteur `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`),
  3. `NotificationManager.canUseFullScreenIntent() == true` (sinon redirection guidée vers `ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT`),
  4. Exemption d'optimisation batterie active (`dontkillmyapp.com`).

### 2.3 Voies de Sortie Orientées Action & Garde-Fous Contextuels

1. **Voie Principale — « Démarrer la tâche maintenant » *(friction minimale)*** :
   - Déclenche `KeyguardManager.requestDismissKeyguard()` si l'écran est verrouillé, coupe la sonnerie **en lançant immédiatement le contexte de travail** (`launchPkgName` ou la Note de Session), enclenche le `BlockerProfile` (Lancement + VPN + Batching) et bascule le lanceur en preset Focus (P0 → P1). Depuis `PRE_WARNING`, le bouton *« Démarrer en avance »* **annule le `PendingIntent` T=0** afin d'éviter toute double sonnerie.
   - **Option Mission Physique de Démarrage sans Impasse** (inspirée d'[**Alarmy**](https://alar.my/en/blog/alarmy-wake-up-mission), [**Sleep as Android**](https://sleep.urbandroid.org/docs/alarms/captcha.html) et [**Challenges Alarm Clock**](https://play.google.com/store/apps/details?id=com.garageapp.alarmchallenges&hl=en)) : scan d'un QR code / tag **NFC** collé sur le bureau ou photo rapide de l'espace de travail. Si l'utilisateur est hors bureau ou que le QR/NFC est endommagé, `MISSION_GATE` expose toujours une sortie **« Abandonner / Reporter avec friction »** vers **`DEFERRED_LOGGED`** (zéro deadlock).
   - **Contrôle d'Engagement Silencieux T+5 min Borné** (inspiré d'[**AMdroid**](https://amdroidapp.com/)) : 5 minutes après démarrage, vérifie silencieusement que l'utilisateur est bien dans `launchPkgName` ou la Note de Session. Pour exclure tout livelock, la re-sonnerie est **plafonnée à 1 seule tentative maximum** (`postCheckRetryCount < 1`) et strictement conditionnée à **`now < endEpochMs - 5 min && launchPkgName != null && accessibilityActive && !inCall`** (avec avertissement calme de 15 s avant re-sonnerie).
2. **Voie Secondaire — Budget de Snooze Plafonné (≤ 2) & Borné** :
   - Snooze #1 : 5 min direct. Snooze #2 : micro-défi (calcul mental ou saisie du nom de la tâche). Après épuisement du budget, le bouton Snooze disparaît totalement.
   - **Borne anti-collision** : l'échéance d'un snooze est toujours bornée à **`min(block.endEpochMs - 2 min, nextBlock.startEpochMs - 1 min)`** (si la marge est insuffisante, le bouton Snooze est masqué au profit de *Démarrer* ou *Reporter*).
3. **Voie Tertiaire — « Reporter / Passer » à Friction + Analytique** :
   - Accessible directement depuis `RINGING_FULLSCREEN`, depuis `MISSION_GATE` ou en clôture inachevée de `TASK_ACTIVE_LOCKED` : requiert une courte épreuve (saisie d'une phrase de motif ou calcul) + sélection obligatoire d'un **Tag de Raison** (`Dépassement tâche précédente`, `Conflit externe / Réunion`, `Fatigue / Santé`, `Mauvaise estimation`) + choix d'un nouveau créneau (`DEFERRED_LOGGED` → `SCHEDULED`). Ces données nourrissent le coaching hebdomadaire (ex. *« 80 % des blocs de 14h00 reportés pour fatigue → déplacer le Deep Work à 09h30 »*).
4. **Garde-Fous Silencieux Automatiques (Anti-Gêne, Préemption Mid-Ring & Permissions Opt-In)** :
   - **Préemption Appel / VoIP actif ou entrant en cours de sonnerie** : au déclenchement *et* pendant `RINGING_FULLSCREEN`, un écouteur `TelephonyCallback` (permission **opt-in `READ_PHONE_STATE`**) couplé à `AudioManager.OnModeChangedListener` (API 31+ pour VoIP, repli polling léger sur API 30) met immédiatement en pause `USAGE_ALARM`, rétrograde en bannière silencieuse et programme une relance **+60 s après la fin de l'appel uniquement si `now < endEpochMs - 5 min`** (sinon transition propre vers `MISSED`).
   - **Conduite / Bluetooth voiture / Android Auto** : détecté via permission **opt-in `BLUETOOTH_CONNECT`** (API 31+, sans dépendance obligatoire Google Play Services `ActivityRecognition` en variante `foss`) ; supprime les missions caméra/puzzles et passe en annonce TTS mains libres + unique bouton géant *« Reporter une fois garé »*.
   - **Réunion (`BUSY` dans l'agenda) ou Horaires Calmes planifiés** : bascule en **vibration progressive + carte plein écran muette** (ou audio routé exclusivement dans le casque), sans requérir de localisation en arrière-plan par défaut.

---

## 3. Moteur de Vérification des Preuves (3 Niveaux de Confiance + Coffre Infalsifiable)

Comme le souligne l'analyse 2026 de FineStreak sur les apps à preuve photo ([analyse](https://finestreak.com/blog/habit-tracker-with-photo-proof), benchmarks [**Forfeit**](https://www.forfeit.app/) et [**Beeminder**](https://beeminder.com/)), *« la plupart des applications se contentent de stocker une photo sans rien vérifier »*. Notre moteur combine **capture en direct non falsifiable**, **corroboration locale multi-signaux** et **conséquence concrète locale (Déverrouillage Conditionnel par Crédits d'Effort)**, le tout 100 % hors-ligne.

### 3.1 Les 3 Niveaux de Confiance

| Niveau | Types de Preuves | Pipeline Local de Capture & Validation (100 % Hors-Ligne) | Cas d'Usage Idéaux |
|---|---|---|---|
| **Niveau 1 — Auto-Attestation Structurée** | **Note-comme-Preuve**, Checklist complétée, Réflexion structurée, Chrono hors-écran | Validé localement dans Room (`wordCount >= minWords`, `checklistDone / checklistTotal >= seuil`, sections obligatoires remplies), empreinte canonique UTF-8 (`contentSha256`) chaînée. | Lecture papier, brainstorming, méditation, écriture libre, routines domestiques. |
| **Niveau 2 — Artefact Visuel en Direct (Coffre)** | **Photo live `CameraX`** *(galerie bloquée en mode strict ; paire Avant/Après optionnelle)* **OU Capture d'écran 1-tap sur une app** | **Photo** : capture directe via Jetpack [`CameraX` `ImageCapture`](https://developer.android.com/media/camera/camerax/take-photo) (`CameraXViewfinder` Compose), métadonnées EXIF/horodatage vérifiées, `contentSha256` + empreinte perceptuelle **`dHash`** anti-doublon, compression WebP en stockage privé.<br>**Capture d'écran** : déclenchée en 1 clic dans l'app de travail après fermeture préalable du volet système via API 34+ `takeScreenshotOfWindow()` (ou `takeScreenshot()` API 30–33, repli `MediaProjection`), étiquetée automatiquement avec `sourcePkgName` au premier plan + horodatage. | Bureau/cahier/tableau blanc, séance de sport ; écran de fin de leçon Duolingo, commit Git/terminal, progression Kindle/Anki, résumé Strava. |
| **Niveau 3 — Corroboration Multi-Signaux Automatisée** | **Télémétrie d'usage active + Capture live + OCR Post-Rédaction Hors-Ligne + Partage pair optionnel** | Agrège **3 signaux indépendants** en un **Score de Confiance (0–100)** :<br>1. **Durée active vérifiée (`UsageStatsManager.queryEvents()`)** : confirme que l'utilisateur a passé ≥ *X* % du créneau dans `launchPkgName`, corroborée par la densité d'événements **`UsageEvents.Event.USER_INTERACTION`** et la vérification d'une fenêtre unique focalisée (bloque le laisser-allumé inactif et le Split-Screen 20 % Anki / 80 % YouTube). Pour le travail sur PC ou papier, un **Profil Hors-Écran explicite** substitue `screenOffSec` (téléphone verrouillé/écran éteint) à `targetPkgSec`.<br>2. **OCR Hors-Ligne strictement POST-rédaction (`OcrEngine` pluggable)** : **`Tesseract4Android`** (variante `foss`, Apache 2.0) ou **`ML Kit Text Recognition v2`** (variante `play`, ~4 Mo/ABI hors-ligne) analyse uniquement l'image **déjà floutée/recadrée** et vérifie des règles regex/mots-clés (`"Leçon terminée"`, `"100%"`, `"merged"`, `"km"`) ou une **progression numérique** (différentiel OCR vs preuve précédente).<br>3. **Intégrité & Partage optionnel** : contrôle `sourcePkgName == task.launchPkgName`, unicité `contentSha256` + `dHash`, et export optionnel d'une carte recadrée/floutée vers un binôme. | Préparation d'examens, objectifs de code, apprentissage de langues, sport exigeant, déblocage du quota loisir en Mode Strict. |

> **Preuve d'Effort de Session vs Preuve de Jalon & Modèle de Menace Honnête** :
> - Le déverrouillage quotidien Mode 5 / P4 est pondéré par les **Crédits d'Effort / Preuves de Session** (`ProofArtifact.effortCredits`), distincts de la **Preuve de Jalon** clôturant une `Task` ou un `Goal` multi-jours — garantissant qu'une séance de 3 h sur un projet multi-semaines récompense justement l'effort sans pouvoir être détournée par deux micro-tâches triviales de 5 min.
> - *Modèle de menace hors-ligne transparent* : l'architecture vise l'auto-imputabilité locale anti-impulsion ; sans serveur ni attestation matérielle distante, la re-photographie volontaire d'un second écran ne peut pas être éliminée cryptographiquement à 100 %, mais est fortement découragée par la friction asymétrique, `dHash` et le différentiel de texte OCR.

### 3.2 Flux UX de Capture d'Écran 1-Tap sur une App (« Capture d'écran de la preuve sur une app »)

1. L'utilisateur termine sa session dans son application de travail (ex. Anki, Duolingo, Kindle, Termux, GitHub). Le système met continuellement en cache le **dernier package premier plan hors `com.android.systemui`**.
2. Il déclenche la capture via l'un des **3 points d'entrée sans friction** :
   - **Pilule Flottante Mini** (discrète, déplaçable au bord d'écran, affichée *uniquement* durant les blocs exigeant une preuve ; requiert `SYSTEM_ALERT_WINDOW` opt-in),
   - **Tuile Quick Settings ([`ProofCaptureTileService`](https://developer.android.com/reference/kotlin/android/service/quicksettings/TileService))** (glisser le panneau rapide → *« Capturer Preuve »*, zéro permission spéciale),
   - **Bouton d'action sur la notification Focus** (*« 📸 Preuve »*).
3. **Fermeture préalable du volet système & Capture sécurisée** :
   - Avant la capture depuis la Tuile ou la Notification, le moteur masque sa pilule et replie obligatoirement le panneau système via **`GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE`** (API 31+, délai de stabilisation ~450 ms) ou via un **trampoline transparent `TileService.startActivityAndCollapse()`** (API 30 et repli `MediaProjection`) — empêchant de capturer `com.android.systemui`.
   - Sur **Android 14+ (API 34+)**, invoque **`AccessibilityService.takeScreenshotOfWindow()`** ([API Diff 34 AccessibilityService](https://developer.android.com/sdk/api_diff/34/changes/android.accessibilityservice.AccessibilityService), qui cible directement la fenêtre applicative et retourne explicitement **`ERROR_TAKE_SCREENSHOT_SECURE_WINDOW`** si protégée) ; sur API 30–33, utilise **`AccessibilityService.takeScreenshot()`** (`android:canTakeScreenshot="true"`, cooldown sécurisé 1,5 s contre `ERROR_TAKE_SCREENSHOT_INTERVAL_TIME_SHORT`).
   - *Repli si Accessibilité désactivée* : invoque **`MediaProjection`** en mode capture d'une seule application (Android 14+, jeton strictement à usage unique, `ProofMediaProjectionService` détruit immédiatement après la trame).
4. **Étape de Rédaction AVANT OCR (Anti-Fuite Vie Privée)** :
   - Ouvre la **Feuille de Rédaction & Confirmation** avec l'aperçu, le badge de `sourcePkgName` vérifié et l'**outil 1-tap Floutage / Recadrage** (permettant de masquer instantanément OTP, coordonnées bancaires ou messages privés) + champ légende (ajoutée automatiquement à la Note de Session liée).
   - **Règle d'or — OCR strictement POST-rédaction** : l'OCR final (`OcrEngine`) s'exécute **strictement APRÈS** confirmation du Floutage / Recadrage, uniquement sur le bitmap WebP déjà caviardé. Aucun texte pré-rédaction n'est jamais écrit dans `ProofArtifact.ocrExtractedText` ni dans `ProofArtifactFts` !
   - **Respect strict `FLAG_SECURE` & Garde Anti-Contournement Incognito** (conformité [politique Play `FLAG_SECURE`](https://support.google.com/googleplay/android-developer/answer/14554661?hl=en-GB)) : détecté nativement via `ERROR_TAKE_SCREENSHOT_SECURE_WINDOW` (API 34+) ou par analyse du seul rectangle de la fenêtre applicative (hors barres système, API 30–33, évitant les faux positifs sur apps AMOLED comme Termux). Le repli `FLAG_SECURE` n'est autorisé **que si `sourcePkgName == task.launchPkgName`** (empêchant d'ouvrir Chrome Navigation Privée pour esquiver une preuve Mode 5) et bascule vers **Télémétrie `UsageStatsManager` (`USER_INTERACTION`) + Note de Session substantielle** (jamais une auto-attestation triviale en 1 clic).
5. Un appui sur **« Valider la preuve »** calcule le hachage à 2 niveaux, signe et archive l'artefact, met à jour la série, les crédits d'effort et le *Focus Score*, et déclenche le **Déverrouillage Conditionnel** si le seuil journalier est atteint.

### 3.3 Sécurité & Intégrité Cryptographique du Coffre de Preuves (Chaîne à 2 Niveaux Résistante à la Purge)

Pour empêcher la triche par manipulation de date ou recyclage d'anciennes images, survivre à la purge automatique des médias et protéger la vie privée :
1. **Empreinte Contenu Indexée (`contentSha256`) + Déduplication Perceptuelle (`dHash`)** :
   - `contentSha256 = SHA256(canonicalPayloadBytes)` : calculé sur les octets du WebP **déjà caviardé** pour L2 (`PHOTO`/`SCREENSHOT`), ou sur le **payload JSON UTF-8 canonique** pour L1 (`NOTE`) et L3 (`TELEMETRY`). Indexé (`@Index`) pour rejeter instantanément tout doublon exact.
   - Une **empreinte perceptuelle `dHash`** (distance de Hamming) et un différentiel de texte OCR sur le même `Goal`/`Task` détectent également les recadrages de 1 pixel ou les captures répétées à 1 minute d'intervalle.
2. **Horloge Monotone & Compteur de Redémarrages (`bootCount`)** :
   - Associe chaque preuve à **`SystemClock.elapsedRealtime()`** ([`SystemClock`](https://developer.android.com/reference/kotlin/android/os/SystemClock)) **ET** à **`bootCount` (`Settings.Global.BOOT_COUNT`)** afin de distinguer formellement un redémarrage légitime (batterie vide / mise à jour OTA remettant `elapsedRealtime()` à 0) d'une régression d'horloge suspecte.
3. **Chaîne de Hachage à 2 Niveaux (`chainHash`) & Signature Matérielle ECDSA ([`AndroidKeyStore`](https://developer.android.com/privacy-and-security/keystore))** :
   - `chainHash = SHA256(contentSha256 || prevChainHash || bootCount || monotonicElapsedMs || capturedAtMs || goalId || taskId || sourcePkgName)`, signée via clé ECDSA non exportable générée par `KeyGenParameterSpec` (**StrongBox** via `setIsStrongBoxBacked(true)` si `FEATURE_STRONGBOX_KEYSTORE` est disponible, repli **TEE**).
   - **Intégrité permanente post-purge** : comme `chainHash` dépend de `contentSha256` (conservé en base) et non des octets bruts du fichier supprimé, **toute la chaîne cryptographique demeure 100 % vérifiable indéfiniment même après la purge automatique des fichiers WebP à 30 ou 90 jours !**
4. **Stockage Privé Chiffré, Auto Backup & Rétention** : base Room chiffrée AES-256 via [`sqlcipher-android`](https://github.com/sqlcipher/sqlcipher-android) (`android:allowBackup="false"` / `data_extraction_rules.xml` + gestion `KeyPermanentlyInvalidatedException`), médias WebP conservés dans `filesDir` privé avec `.nomedia` (invisibles dans la Galerie publique), verrou biométrique optionnel et **purge automatique configurable** (30 j / 90 j / illimité, conservant `contentSha256`, `dHash`, `chainHash`, signature et résumé OCR post-rédaction).

---

## 4. Bloc-Notes Relié au Système (« Bloc note relié au système »)

Inspiré de la portabilité d'[**Obsidian**](https://obsidian.md/), du point d'entrée journalier de [**Logseq**](https://logseq.com/), de la rigueur open-source de [**Joplin**](https://github.com/laurent22/joplin) et des relations typées d'[**Anytype**](https://github.com/anyproto/anytype-ts), le bloc-notes est un composant de première classe du lanceur, pas une app annexe isolée.

### 4.1 Architecture Hybride : Room + Double `@Fts4` (`NoteFts` & `ProofArtifactFts`) & Miroir Obsidian

- **Stockage Principal Runtime (conforme à la contrainte Room 1-entité par `@Fts4`)** : dans Android Room, `@Fts4(contentEntity = ...)` ne génère des déclencheurs automatiques que pour **une seule entité** (jointure sur `rowid` entier, [Room Defining Data](https://developer.android.com/training/data-storage/room/defining-data)). Le moteur déploie donc **deux tables virtuelles `@Fts4` dédiées** dans la base chiffrée : **`NoteFts`** (`@Fts4(contentEntity = Note::class)`) pour les notes Markdown **ET** **`ProofArtifactFts`** (`@Fts4(contentEntity = ProofArtifact::class)`) pour le texte OCR **post-rédaction** des preuves, interrogées conjointement en < 50 ms sur 5 000 entrées, aux côtés du graphe `EntityLink`.
- **Rendu Markdown Natif Compose** : [`mikepenz/multiplatform-markdown-renderer`](https://github.com/mikepenz/multiplatform-markdown-renderer) (pur Compose + JetBrains Markdown) ou alternative [`enriched-markdown-android`](https://docs.swmansion.com/enriched-markdown/android/basics/installation/).
- **Miroir Optionnel Obsidian (`.md` via SAF)** : l'utilisateur peut lier un dossier local via le Storage Access Framework ; chaque note s'y reflète en fichier `.md` lisible avec en-tête YAML et liens standards `[[wikilinks]]`, synchronisable sur PC via Syncthing ou Git :

```markdown
---
id: note_2026_12_29_0900
goal_id: goal_aws_cert
time_block_id: tb_2026_12_29_0900
proof_ids: [proof_2026_12_29_0945]
tags: [DeepWork, AWS, Session]
created_at: 2026-12-29T09:00:00Z
---
# Session : Architectures Réseau VPC — [[Goal: Certification AWS]]

## Travail accompli
- [x] Schéma sous-réseaux publics/privés et NAT Gateway
- [x] Quiz pratique (score 92 %)

## Preuve associée
![[proof_2026_12_29_0945.webp]]
```

### 4.2 Couplage Bidirectionnel Profond avec les Autres Sous-Systèmes

1. **Note Hub d'Objectif (`HUB`)** : chaque `Goal` possède une Note Hub épinglée qui agrège automatiquement ses jalons, son historique de sessions et la galerie des preuves liées.
2. **Note de Session Auto-Liée (`SESSION`)** : cliquer *« Démarrer la tâche maintenant »* sur une alarme peut ouvrir/pré-créer la Note de Session pré-remplie (`## Objectif`, `## Avancement`, `## Checklist`, `## Prochaine étape`).
3. **Preuve-dans-la-Note & Note-comme-Preuve** :
   - Toute photo ou capture d'écran validée s'intègre en syntaxe `![[proof_...webp]]` dans la note active.
   - Réciproquement, une Note satisfaisant les critères de la tâche (`wordCount >= 80`, `checklistDone >= 3` ou réflexion remplie) **valide directement la Preuve Niveau 1** et participe aux Crédits d'Effort du Déverrouillage Conditionnel.
4. **Capture Éclair depuis le Lanceur (`SCRATCH`)** : un geste dédié ou une puce `+ Note` sur l'écran d'accueil ouvre un bloc-notes modal en < 200 ms ; la pensée capturée se rattache automatiquement au `TimeBlock` actif (ou à l'Inbox), évitant de sortir vers une app tierce.

---

## 5. Modèle de Données Unifié Room + SQLCipher + `@Fts4` (16 Tables)

Les 6 sous-systèmes partagent un **schéma relationnel unique 100 % local-first** composé de **14 entités métier relationnelles + 2 tables virtuelles `@Fts4` (`NoteFts` & `ProofArtifactFts`) = 16 tables** (avec déclaration `@Index` systématique sur toutes les colonnes FK, sur `ProofArtifact.contentSha256`, et sur les paires polymorphiques `EntityLink(srcType, srcId)` et `(dstType, dstId)` ; écrivain unique dans le processus Principal `com.focuslauncher.app`) :

```text
┌─────────────────────┐ 1    N ┌──────────────────────┐ 1    N ┌──────────────────────────────┐
│        Goal         ├───────►│         Task         ├───────►│          TimeBlock           │
├─────────────────────┤        ├──────────────────────┤        ├──────────────────────────────┤
│ id (PK)             │        │ id (PK)              │        │ id (PK)                      │
│ title               │        │ goalId (FK, @Index)  │        │ goalId (FK?, @Index)         │
│ colorHex            │        │ title                │        │ taskId (FK?, @Index)         │
│ weeklyMinGoal       │        │ estMinutes           │        │ timeZonePolicy (FLOATING /   │
│ deadlineMs          │        │ proofPolicyJson      │        │   FIXED_INSTANT), zoneId     │
│ blockerProfId (FK?) │        │ priority             │        │ localStartTime / EndTime     │
│ hubNoteId (FK?)     │        │ status               │        │ startEpochMs / endEpochMs    │
│ streakDays          │        └──────────┬───────────┘        │ alarmConfigId (FK?)          │
│ status              │                   │                    │ blockerProfId (FK?)          │
└──────────┬──────────┘                   │                    │ launchPkgName, status        │
           │                              │                    │ extCalendarId, extEventId    │
           │                              │                    │ syncEtag, lastSyncedAtMs     │
           │                              │                    │ deferReasonTag               │
           │                              ▼ 1:N                └────┬───────────────────┬───┬─┘
           │         ┌──────────────────────────────────┐           │ 1:1               │1:N└───────────────┐ logique
           │         │ ProofArtifact + ProofArtifactFts │           ▼                   ▼                   ▼ (non-FK)
           │         ├──────────────────────────────────┤  ┌──────────────────┐ ┌─────────────────────┐ ┌───────────────────────┐
           │         │ id (PK)                          │  │   AlarmConfig    │ │   FocusSessionLog   │ │  CalendarSyncOutbox   │
           │         │ goalId (FK), taskId (FK?)        │  ├──────────────────┤ ├─────────────────────┤ ├───────────────────────┤
           │         │ timeBlockId (FK?), noteId (FK?)  │  │ id (PK)          │ │ id (PK)             │ │ id (PK)               │
           │         │ type, trustTier (1..3), fileUri  │  │ profileId        │ │ timeBlockId (FK)    │ │ timeBlockId (non-FK?) │
           │         │ contentSha256 (@Index), dHash    │  │ fsmState         │ │ actualStartMs       │ │ extCalendarId         │
           │         │ bootCount, monotonicElapsedMs    │  │ nextTriggerMs    │ │ actualEndMs         │ │ extEventId            │
           │         │ capturedAtMs, prevChainHash      │  │ triggerMode      │ │ lastCheckpointMs    │ │ opType (UPSERT/DEL)   │
           │         │ chainHash, keystoreSignature     │  │ missionType      │ │ targetPkgSec        │ │ payloadJson           │
           │         │ sourcePkgName, confidenceScore   │  │ maxSnoozes       │ │ screenOffSec        │ │ retryCount            │
           │         │ effortCredits, status            │  │ snoozesUsed      │ │ userInteractionCnt  │ │ nextRetryAtMs         │
           │         │ ocrExtractedText (post-rédac.)   │  │ bypassDnd        │ │ blockedAttempts     │ └───────────────────────┘
           │         │ → ProofArtifactFts (@Fts4)       │  │ publicSafe       │ │ emergencyBreaks     │
           │         └────────────────┬─────────────────┘  │ postCheckRetries │ │ focusScoreDelta     │
           │                          │                    │ ttsScript        │ └─────────────────────┘
           │                          │                    └──────────────────┘
           ▼ N:M (EntityLink)         ▼                    ┌────────────────────────────────────────────┐ ┌───────────────────────┐
┌───────────────────────────────────────────────────────┐  │               BlockerProfile               │ │    DailyQuotaUsage    │
│                 Note + NoteFts (@Fts4)                │  ├────────────────────────────────────────────┤ ├───────────────────────┤
├───────────────────────────────────────────────────────┤  │ id (PK), name, modeFlagsBitmask            │ │ id (PK), localDate    │
│ id (PK), title, markdownBody, wordCount               │  │ frictionDelaysSecJson, quotaRulesJson      │ │ pkgName, userSerial   │
│ checklistDone, checklistTotal, isPinned               │  │ unlockEffortCredits, rewardWindowJson      │ │ usedSec, openCount    │
│ noteType (HUB/SESSION/DAILY/SCRATCH)                  │  │ targetAppUsersJson [(pkg, userSerial)]     │ │ unlockCount           │
│ externalMdPath, updatedAtMs                           │  │ tagFilter, networkCutEnabled               │ │ lastBurstEndMs        │
├───────────────────────────────────────────────────────┤  │ dnsBlocklistDomainsJson, blockShortsReels  │ └───────────────────────┘
│ EntityLink(id, srcType, srcId, dstType, dstId,        │  │ batchNotifications, strictFlagsBitmask     │ ┌───────────────────────┐
│   relationType, createdAtMs)                          │  └────────────────────────────────────────────┘ │     AppTagMapping     │
│ @Index(srcType, srcId) · @Index(dstType, dstId)       │  ┌────────────────────────────────────────────┐ ├───────────────────────┤
└───────────────────────────────────────────────────────┘  │           BatchedNotificationLog           │ │ pkgName, userSerial   │
                                                           ├────────────────────────────────────────────┤ │ autoCategory          │
┌───────────────────────────────────────────────────────┐  │ id (PK), pkgName, title, text              │ │ customTagsJson        │
│                    RespiteSchedule                    │  │ postedAtMs, deliverAtMs, isDelivered       │ │ isHidden              │
├───────────────────────────────────────────────────────┤  │ deepLinkUri                                │ └───────────────────────┘
│ id (PK), localDate, reasonNote, createdAtMs           │  └────────────────────────────────────────────┘
│ type (PLANNED_REST / UNPLANNED_SICK_PASS)             │
└───────────────────────────────────────────────────────┘
```

### Récapitulatif des 16 Tables Room + SQLCipher (14 Entités + 2 `@Fts4`)

| # | Table / Entité | Rôle Principal & Index Clés | Flux Inter-Modules |
|---|---|---|---|
| 1 | **`Goal`** | Objectifs majeurs, budgets hebdo, séries (`streakDays`), liens optionnels `hubNoteId (FK?)` & `blockerProfId (FK?)` | Alimente Agenda, Focus Spine, Score, Preuves |
| 2 | **`Task`** | Jalons actionnables & politique de preuve (`proofPolicyJson`) ; `@Index(goalId)` | Alimente `TimeBlock` et validation `ProofArtifact` |
| 3 | **`TimeBlock`** | Créneaux horaires (`timeZonePolicy` `FLOATING_LOCAL`/`FIXED_INSTANT`, `localStartTime`/`localEndTime`, `zoneId`, `syncEtag`, `lastSyncedAtMs`, statut incluant `MISSED_POWER_OFF`) ; `@Index(goalId, taskId)` | Orchestre Alarme, Blocker, Morphing UI (P0–P4), Sync Calendrier |
| 4 | **`AlarmConfig`** | Profil & état FSM alarme (`fsmState`, `nextTriggerEpochMs`, `postCheckRetryCount`, mission, snoozes, DND, TTS) | Écrit par Main ; **miroir DE `AlarmScheduleShadow` lu par `:alarm`** (write-back via Binder/outbox DE vers Main) |
| 5 | **`FocusSessionLog`** | Télémétrie réelle (checkpoint 60 s, `targetPkgSec`, `screenOffSec`, `userInteractionCount`, tentatives bloquées, pauses d'urgence) ; `@Index(timeBlockId)` | Alimente superposition Réalisé/Planifié, Crédits d'Effort, *Focus Score* et coaching |
| 6 | **`BlockerProfile`** | Profil multi-modes (`modeFlagsBitmask`, délais Mode 1, quotas Mode 2, crédits/fenêtre Mode 5, `(pkg, userSerial)` Dual Apps, VPN, Shorts/Reels, batching, Mode Strict) | Consommé par `EnforcementEngine`, `FocusAccessibilityService` et snapshot CE `:vpn` |
| 7 | **`DailyQuotaUsage`** | Compteurs journaliers réinitialisés en heure locale (`localDate`, `pkgName`, `userSerial`, `usedSec`, `openCount`, `unlockCount`, `lastBurstEndMs`) | Alimente et applique en temps réel les plafonds du Mode 2 |
| 8 | **`AppTagMapping`** | Persistance des auto-catégories et multi-tags partagés par `(pkgName, userSerial)` (`autoCategory`, `customTagsJson`, `isHidden`) | Partagé entre le Tiroir d'Apps (`feature:launcher`) et `BlockerProfile.tagFilter` |
| 9 | **`RespiteSchedule`** | Jours de repos planifiés (`PLANNED_REST`) et Passes Journée Imprévue/Maladie (`UNPLANNED_SICK_PASS`, plafonné 1–2/mois) | Protège `streakDays` et met en pause Mode 5 sans 12 sorties d'urgence |
| 10 | **`ProofArtifact`** | Preuves signées ECDSA + chaîne à 2 niveaux (`contentSha256` `@Index`, `dHash`, `bootCount`, `monotonicElapsedMs`, `capturedAtMs`, `chainHash`, `effortCredits`, texte OCR post-rédaction) ; `@Index(goalId, taskId, timeBlockId)` | Déclenche validation tâche, Crédits d'Effort, séries et Déverrouillage Conditionnel |
| 11 | **`ProofArtifactFts`** (`@Fts4`) | Table virtuelle `@Fts4(contentEntity = ProofArtifact::class)` indexant le texte OCR **post-rédaction** (jointure `rowid` entier) | Recherche universelle instantanée (< 50 ms) sur les preuves sans fuite de secret |
| 12 | **`Note`** | Notes Markdown locales + métadonnées checklist/mots + chemin miroir SAF `.md` | Reliée aux Objectifs/Blocs ; agit comme Preuve Niveau 1 |
| 13 | **`NoteFts`** (`@Fts4`) | Table virtuelle `@Fts4(contentEntity = Note::class)` indexant `title` & `markdownBody` (jointure `rowid` entier) | Recherche universelle instantanée (< 50 ms) depuis le Lanceur |
| 14 | **`EntityLink`** | Graphe bidirectionnel typé (`Goal` ↔ `Note` ↔ `TimeBlock` ↔ `ProofArtifact`) ; **`@Index(srcType, srcId)` & `@Index(dstType, dstId)`** | Backlinks temps réel et navigation sans friction |
| 15 | **`BatchedNotificationLog`** | File d'attente des notifications interceptées en blocage/digest | Rempli par `FocusNotificationListener`, rendu dans Digest / Tiroir filtré |
| 16 | **`CalendarSyncOutbox`** | File transactionnelle sortante vers `CalendarContract` (**sans FK en cascade** sur `timeBlockId` ; embarque `extCalendarId` & `extEventId` pour `DELETE`) | Traité par `CalendarSyncWorker` + `ContentResolver.requestSync()` |

---

> **Suite du Plan** : [Dossier 04 — Moteur UI/UX Ultra-Personnalisable (Smart Launcher 6, Pixel M3E, Niagara, Paper & Launchers Focus) →](04_ui_ux_ultra_personnalisable.md)
