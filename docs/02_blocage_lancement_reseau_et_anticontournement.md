# Dossier 02 — Système de Concentration : Blocage par Lancement, Par le Réseau & Anti-Contournement

> **Navigation** : [← Dossier 01 : Stack & Architecture](01_stack_et_architecture_systeme.md) | [Plan Directeur](../PLAN_DETAILLE.md) | [Dossier 03 : Agenda, Alarme, Preuves & Notes →](03_agenda_horloge_alarme_preuves_et_notes.md)
> **Couverture fonctionnelle** : `F3` (Escalade anti-contournement 3 niveaux), `F4` (Blocage par lancement — 5 modes gradués), `F5` (Blocage par le réseau — `FocusVpnService` + v2 Rust), `F6` (Batching & filtrage de notifications).

---

## 1. Fondations Comportementales & Scientifiques : Pourquoi la Gradation surclasse le Blocage Rigide

Les études comportementales publiées et l'analyse du marché démontrent que les bloqueurs purement répressifs échouent à moyen terme pour deux raisons : la **réactance psychologique** (l'utilisateur se sent piégé et désinstalle l'outil) et le **vide motivationnel** (bloquer sans proposer d'action structurée de remplacement entraîne la rechute).

### 1.1 Preuves Scientifiques Vérifiées

1. **La friction consciente et le bouton de sortie explicite réduisent l'usage de 57 %** — Grüning, Riedel et al., *PNAS* (2023) ([article PNAS](https://www.pnas.org/doi/10.1073/pnas.2213114120), [PubMed](https://pubmed.ncbi.nlm.nih.gov/36795756/), [`one sec`](https://one-sec.app/research/)) : sur une étude de terrain de 6 semaines (N = 280) et un essai contrôlé randomisé préenregistré (N = 500), une pause avant ouverture conduit à **36 % d'abandons immédiats**, **-37 % de tentatives d'ouverture sur 6 semaines** et **-57 % d'ouvertures effectives**. En isolant les 3 leviers UX, l'étude prouve que **(a) proposer un bouton explicite « Fermer / Revenir »** a l'effet le plus fort, **(b) le délai temporel** réduit significativement la consommation, tandis que **(c) les messages moralisateurs seuls n'ont aucun effet statistiquement significatif**.
2. **Le batching des notifications (3×/jour) bat à la fois le flux continu et le silence total** — Fitz, Kushlev, Ariely et al., *Computers in Human Behavior* (2019) ([Duke Scholars](https://scholars.duke.edu/display/pub1402953), [Prosocial Design](https://www.prosocialdesign.org/citations/batching-smartphone-notifications-can-improve-well-being)) : dans un essai terrain randomisé (N = 237), regrouper les notifications en **3 fenêtres prévisibles par jour** améliore significativement l'attention, l'humeur et le sentiment de contrôle. À l'inverse, **tout couper en permanence échoue à produire ces gains et augmente l'anxiété (FoMO)**.
3. **Les verrouillages rigides sans soupape provoquent jusqu'à 40 % d'abandon en 3 jours** :
   - Revue basée sur la Théorie de l'Autodétermination (SDT), Oxford Academic *Interacting with Computers* (2024) ([article](https://academic.oup.com/iwc/article/38/3/447/7760010)) : ~53 % des applications de changement de comportement sont désinstallées sous 30 jours ; une contrainte trop rigide sans valve d'urgence déclenche frustration et abandon définitif.
   - Étude A/B MindGuard (*IJCA*, 2025) ([PDF](https://rspublication.com/ijca/2025/e6/21.pdf)) : sur 7 jours (N = 20), un blocage strict subit **40 % d'abandon dès le Jour 3**, contre **90 % de rétention à J7** (avec 35 % d'interruptions volontaires) pour une friction interruptive.
   - Essai randomisé d'abstinence de 21 jours (analysé sur [Routinery](https://www.routinery.app/blog/best-apps-dopamine-detox)) : les gains d'une abstinence pure s'estompent au suivi à 2 mois si aucune routine constructive ne remplace le temps libéré.

### 1.2 Enseignements Directs des Benchmarks Produits & Open-Source

| Référence Vérifiée | Mécanisme Clé Retenu | Intégration dans Notre Lanceur |
|---|---|---|
| [**AppBlock**](https://appblock.app/) ([Strict Mode](https://appblock.app/how-to-use-strict-mode-2/)) | Mode Strict modulaire (verrouillage règles, Paramètres, Récents, Split-Screen, ré-application sur apps réinstallées). | Mode Strict granulaire à la carte + écouteur `PACKAGE_ADDED` / `LauncherApps.Callback`. |
| [**Stay Focused**](https://www.stayfocused.me/) & [**Shorts-Blocker**](https://github.com/atick-faisal/Shorts-Blocker) | Blocage chirurgical des flux courts (YouTube Shorts, Instagram Reels) à l'intérieur d'apps utiles. | Mode 4 : chirurgie de surface via `AccessibilityNodeInfo`. |
| [**Lock Me Out**](https://www.teqtic.com/lock-me-out) | 3 modes (Blocklist, Allowlist, Écran verrouillé) + compteurs d'**ouvertures** et de **déverrouillages**. | Mode Allowlist pendant les blocs Deep Focus + quotas micro-consultations (`DailyQuotaUsage`). |
| [**ScreenZen**](https://screenzen.co/) | Délai d'ouverture progressif + « Practice » pour mériter une ouverture. | Mode 1 escaladant + Mode 5 **Déverrouillage Conditionnel par Preuve**. |
| [**Opal**](https://www.getfaithlock.com/resources/opal-app-review) & [**Digital Detox**](https://play.google.com/store/apps/details?id=com.urbandroid.ddc&hl=en) | Score de concentration quotidien + coût de sortie asymétrique (`DeviceAdminReceiver`). | Focus Score + valve de secours à friction élevée (zéro abandon impulsif). |
| [**NetGuard**](https://github.com/m66b/netguard), [**RethinkDNS**](https://github.com/celzero/rethink-app) & [**Mindful**](https://github.com/akaMrNagar/Mindful) | Pare-feu local `VpnService` sans root + batching notifications + blocage local-first 100 % hors-ligne. | Architecture `FocusVpnService` sans serveur distant + `NotificationListenerService`. |
| [**Cold Turkey**](https://getcoldturkey.com/) & [**Freedom**](https://freedom.to/) | Persistance au redémarrage + blocage réseau empêchant le contournement via navigateur. | Réarmement post-déverrouillage `ACTION_BOOT_COMPLETED` + coupure réseau / filtrage web v2. |

---

## 2. Blocage par Lancement : Les 5 Modes Gradués

Chaque profil de blocage (`BlockerProfile`, via `modeFlagsBitmask`) et chaque créneau d'agenda (`TimeBlock`) peut combiner un ou plusieurs des **5 modes gradués** ci-dessous. Par défaut à l'onboarding, l'application démarre en mode gradué (Modes 1 + 4 + 5) afin d'éviter la falaise de désinstallation des 3 premiers jours.

### 2.1 Les 5 Modes de Contrôle d'Accès

1. **Mode 1 — Pause de Friction Consciente *(défaut hors Deep Focus)*** :
   - Intercepte l'ouverture des applications classées `#Distraction` (ou liste grise) par une superposition calme de **5 à 15 secondes** avec anneau respiratoire et rappel factuel de l'objectif en cours.
   - **Escalade journalière** (`frictionDelaysSecJson` dans `BlockerProfile`, pattern ScreenZen) : 5 s à la 1re ouverture, 10 s à la 2e, 15 s ensuite.
   - **Bouton principal proéminent** : *« Revenir à mon objectif : [Nom du Bloc] »* (conformément à l'étude PNAS 2023) ; action secondaire discrète : *« Ouvrir 5 minutes »*. Aucun texte culpabilisant.
2. **Mode 2 — Quotas de Temps, d'Ouvertures & de Déverrouillages** :
   - Plafonds configurables par app ou par tag (`#RéseauxSociaux`, `#Jeux`, `#Vidéo`, persistés dans `BlockerProfile.quotaRulesJson` et suivis dans `DailyQuotaUsage`) : durée quotidienne (ex. 20 min/j), nombre maximal d'ouvertures (ex. 5/j), durée de rafale (ex. 5 min puis *cooldown* de 30 min), et compteur de **déverrouillages de l'appareil** pour stopper les micro-vérifications compulsives.
   - Mesuré en temps réel par le chronomètre de premier plan du service de garde et réconcilié avec `UsageStatsManager.queryEvents()`.
3. **Mode 3 — Blocage Planifié lié à l'Agenda (Blocklist ou Allowlist Stricte)** :
   - S'enclenche automatiquement dès qu'un `TimeBlock` passe à l'état `ACTIVE` (ou dès l'appui sur *« Démarrer la tâche maintenant »* sur une alarme).
   - Deux politiques :
     - **Liste Noire (Blocklist)** : bloque les catégories/tags de distraction (lancement + réseau).
     - **Liste Blanche Stricte (Allowlist — recommandée pour Deep Focus)** : autorise **uniquement** le Lanceur, les applications de travail déclarées pour la tâche (`launchPkgName` + outils liés), Téléphone/Urgences, Caméra/Preuves et le Bloc-Notes relié (pattern Lock Me Out / YPT). **Garde-fou utilitaire en cours de session** : un raccourci dédié permet d'ajouter ponctuellement un **outil essentiel oublié** (ex. authentificateur 2FA, lecteur PDF, dictionnaire hors `#Distraction`) avec une micro-friction calme de **15 s**, sans casser la session ni gaspiller une pause d'urgence.
4. **Mode 4 — Chirurgie de Surface : Blocage Shorts / Reels / Explore (`AccessibilityNodeInfo`)** :
   - Permet de conserver l'usage légitime d'une application hybride (ex. tutoriel technique sur YouTube, message privé sur Instagram) tout en neutralisant son flux infini dopaminergique.
   - `FocusAccessibilityService` inspecte la hiérarchie de vues (`AccessibilityNodeInfo` : identifiants de vues, `contentDescription`, classe de conteneur) et déclenche instantanément `performGlobalAction(GLOBAL_ACTION_BACK)` + bandeau neutre dès l'entrée dans **YouTube Shorts**, **Instagram Reels / Explore**, **Facebook Reels** ou **Snapchat Spotlight**.
   - Les sélecteurs de vues sont stockés dans une table de règles versionnée et facilement actualisable lors des mises à jour des apps tierces.
5. **Mode 5 — Déverrouillage Conditionnel par Preuve (« Earn-Your-Unlock »)** :
   - Les groupes d'applications de loisirs démarrent la journée **VERROUILLÉS** (au lancement **et** sur le réseau).
   - **Preuve d'Effort de Session vs Preuve de Jalon** : le déverrouillage d'un budget loisir (ex. *30 min disponibles après 18h00*, `unlockEffortCredits` & `rewardWindowJson` dans `BlockerProfile`) est automatiquement accordé lorsque l'utilisateur atteint son seuil quotidien de **crédits d'effort / preuves de session vérifiées** (pondérés par la durée de focus vérifiée — y compris en **profil Hors-Écran `screenOffSec`** pour le travail sur PC ou papier — cf. [Dossier 03](03_agenda_horloge_alarme_preuves_et_notes.md#3-moteur-de-vérification-des-preuves-3-niveaux-de-confiance--coffre-infalsifiable)). Ce découplage évite à la fois le blocage injuste d'un grand `Goal` multi-jours (ex. 3 h de Deep Work sans clôturer l'objectif entier) et le contournement via deux micro-tâches triviales de 5 minutes.
   - Transforme les distractions en récompense méritée et supprime le cycle culpabilité/rechute.

### 2.2 Pipeline Technique d'Interception Multi-Couches

1. **Porte 0 — Lanceur Natif (`ROLE_HOME`)** : zéro permission supplémentaire ; les icônes bloquées sont masquées ou grisées avec cadenas + indicateur « Réseau coupé », et tout appui ouvre directement l'écran de friction/blocage avant même qu'Android ne lance le processus cible.
2. **Porte 1 — `FocusAccessibilityService` (temps réel < 50 ms)** :
   - Intercepte les lancements hors lanceur (notifications, liens profonds, recherche Google, Play Store, raccourcis).
   - Requiert explicitement dans sa configuration XML **`android:canRetrieveWindowContent="true"`** et **`flagRetrieveInteractiveWindows`** (`FLAG_RETRIEVE_INTERACTIVE_WINDOWS`) — sans ces deux drapeaux, `getWindows()` renvoie une liste vide !
   - Parcourt tous les `AccessibilityWindowInfo` interactifs et utilise une superposition **`TYPE_ACCESSIBILITY_OVERLAY`** (en complément de `GLOBAL_ACTION_HOME`) pour occulter immédiatement les applications bloquées lancées en **Écran Partagé (Split-Screen)** ou **Image dans l'Image (PiP)** (car `GLOBAL_ACTION_HOME` ne ferme pas une fenêtre PiP flottante et une Activity de blocage peut s'ouvrir dans le mauvais panneau en Split-Screen).
3. **Porte 2 — Suivi Multi-Profils `(packageName, userSerialNumber)` & Réinstallations** :
   - Utilise **`LauncherApps.Callback`** (en plus de `ACTION_PACKAGE_ADDED`) et indexe les règles sur la clé composite **`(packageName, userSerialNumber)`** afin de réappliquer immédiatement catégories/tags (`AppTagMapping`) et blocages lors d'une désinstallation/réinstallation ou dans les **Dual Apps / Clone Profiles** OEM (Samsung Dual Messenger, Xiaomi Dual Apps) détectables.
4. **Porte 3 — Repli `UsageStatsManager` (si Accessibilité désactivée)** :
   - Un sondage léger (`queryEvents()`, 1–2 s) pendant les sessions actives fournit une protection dégradée avec bandeau explicatif. Pour afficher l'écran de friction depuis l'arrière-plan sur Android 10–15 (restrictions BAL / *Background Activity Launches*), ce mode de repli requiert la permission **opt-in `SYSTEM_ALERT_WINDOW`** (sinon repli sur notification haute priorité).

---

## 3. Blocage par le Réseau (« par le réseau ») : Pare-Feu Local `FocusVpnService`

Bloquer uniquement le lancement d'une application ne suffit pas : les applications bloquées continuent de synchroniser des flux en arrière-plan, de précharger des vidéos et de susciter des tentations via les navigateurs ou WebViews. Le pare-feu local **`FocusVpnService`** (inspiré de [`M66B/NetGuard`](https://github.com/m66b/netguard), [`celzero/rethink-app`](https://github.com/celzero/rethink-app) et [`akaMrNagar/Mindful`](https://github.com/akaMrNagar/Mindful)) coupe l'accès réseau **sans aucun accès root et sans aucun serveur distant**.

### 3.1 Architecture MVP 100 % Kotlin : Blackhole TUN par Application

`FocusVpnService` tourne dans le processus isolé `android:process=":vpn"` avec `foregroundServiceType="systemExempted"` **vérifié à l'exécution** (après `VpnService.prepare() == null` / VPN configuré, avec repli **`specialUse`** `local_vpn_firewall` pour la scission 2-APK Play ou états pré-consentement ; zéro permission `INTERNET` requise en mode blackhole pur MVP) ([`VpnService`](https://developer.android.com/reference/android/net/VpnService), [`VpnService.Builder`](https://developer.android.com/reference/kotlin/android/net/VpnService.Builder), [Guide Android VPN](https://developer.android.com/develop/connectivity/vpn)) :

```text
Apps Autorisées (IDE, Docs, Notes, Appels) ──► Pile réseau native Android (0 ms latence, 0 % surcoût)

Apps Bloquées (TikTok, Insta, Jeux...)     ──► addAllowedApplication(blockedPkg)
                                               [Invariant : liste résolue NON VIDE avant establish()]
                                                       │
                                                       ▼
                                           Interface TUN locale (10.215.0.1/32 & fd00::1/128)
                                           Routes : 0.0.0.0/0 et ::/0 · setMetered(false)
                                                       │
                                                       ▼
                                           Boucle Kotlin (~150 LOC drain pur ; ~350–500 LOC
                                           double pile IPv4/IPv6 TCP RST + ICMPv4/v6) :
                                           • Réponse rapide TCP RST / ICMP Port Unreachable
                                             (échec immédiat, évite les retries énergivores)
                                           • Drop silencieux UDP / autres protocoles
```

**Exigences techniques obligatoires (vérifiées sur le SDK Android)** :
1. **Exclusivité stricte `addAllowedApplication()`** : en mode blackhole par app, on ajoute **uniquement** les packages bloqués via `builder.addAllowedApplication(pkg)`. On **n'appelle jamais** `addDisallowedApplication()` sur le même `Builder` (lancerait `UnsupportedOperationException`).
2. **Invariant obligatoire pré-`establish()` (Anti-Coupure Totale)** : sur Android, un `VpnService.Builder` appelé sans aucun package dans `addAllowedApplication()` route **100 % des applications du téléphone** dans le TUN blackhole ! Avant tout appel à `builder.establish()`, il est impératif de vérifier la liste effectivement résolue : **`if (resolvedBlockedPkgs.isEmpty()) { stopVpnService(); return }`** (notamment lorsqu'un profil ne bloque aucune app ou que toutes les apps bloquées ont été désinstallées et capturées par `NameNotFoundException`).
3. **Double pile IPv4 + IPv6 explicite** : configurer une adresse locale IPv4 (`10.215.0.1/32` + route `0.0.0.0/0`) **ET** IPv6 (`fd00::1/128` + route `::/0`) pour garantir qu'aucune fuite IPv6 ne subsiste selon les surcouches OEM.
4. **`setMetered(false)` obligatoire (API 29+)** : par défaut depuis Android 10, un `VpnService` sans `setMetered(false)` marque la connexion comme *limitée (metered)*, étranglant les sauvegardes et téléchargements légitimes même en Wi-Fi.
5. **Résilience aux désinstallations** : chaque appel à `addAllowedApplication(pkg)` est encadré d'un `try/catch (PackageManager.NameNotFoundException)`, les règles sont purgées sur réception de `ACTION_PACKAGE_REMOVED` / `LauncherApps.Callback`, et l'invariant pré-`establish()` ci-dessus est réévalué à chaque reconsolidation.
6. **Échec rapide (*fail-fast*)** : renvoyer un paquet TCP RST (ou ICMP Unreachable) plutôt qu'un simple *blackhole* silencieux évite que les apps bloquées ne maintiennent la radio cellulaire/Wi-Fi éveillée pendant 30–60 s en attendant un timeout TCP.

### 3.2 Subtilités Critiques Réseau Android & Contremesures

| Subtilité Plateforme Vérifiée | Impact Réel | Contremesure Intégrée |
|---|---|---|
| **Notifications Push FCM via Google Play Services** | Firebase Cloud Messaging transite par la socket persistante de `com.google.android.gms`, et non par l'UID de l'app bloquée. Couper le réseau de TikTok/Instagram n'empêche pas la réception du push texte initial ! | **Couplage systématique** avec `FocusNotificationListener` (Section 4) qui intercepte, réduit au silence et regroupe les notifications des apps bloquées dans le digest. |
| **Périmètre Honnête MVP : Navigateurs, PWAs & WebViews + Private DNS** | En **MVP**, le blackhole par UID coupe **100 % des paquets** des apps bloquées (y compris DoT TCP/853, DoH/443 et QUIC). **Limite MVP transparente** : si un navigateur (Chrome/Firefox/Brave) reste autorisé pour travailler, ouvrir `youtube.com`/`x.com`/`reddit.com`, une PWA (`WebAPK`) ou une WebView intégrée (Gmail/Slack) contourne le blackhole par UID. | En MVP : recommander le blocage des navigateurs de loisir (ou profil Allowlist) et la chirurgie Shorts/Reels dans les apps natives ; **aucune promesse d'un scraping fragile de barre d'adresse via Accessibilité** (inefficace sur PWAs, WebViews et Custom Tabs repliés). Résolution réseau complète par domaine en **v2 Rust** (Section 3.3). |
| **Conflit du slot VPN unique & Invariant Tier 3 MVP (`lockdownEnabled = false`)** | Android n'autorise **qu'un seul `VpnService` actif à la fois** (ProtonVPN/WireGuard/Tailscale déclenchent `onRevoke()`). De plus, **`lockdownEnabled = true`** coupe tout trafic qui ne traverse pas le TUN — combiné au blackhole MVP (`addAllowedApplication(blockedPkg)`), il **couperait internet à toutes les apps de travail autorisées** ! | 1. **Tier 1** : détecte `onRevoke()`, journalise l'événement, affiche une bannière claire et maintient actifs le Blocage par Lancement, la chirurgie Shorts/Reels et le Batching Notifications.<br>2. **Tier 3 MVP (Device Owner)** : **`setAlwaysOnVpnPackage(admin, pkg, lockdownEnabled = false)`** + `UserManager.DISALLOW_CONFIG_VPN` + `setPackagesSuspended()` (l'utilisateur ne peut ni couper ni remplacer le VPN, et les apps de travail conservent 100 % de leur réseau !).<br>3. **v2 (Rust full-tunnel)** : active `addDisallowedApplication(ownPkg)` + client WireGuard (`boringtun`) intégré, débloquant enfin **`lockdownEnabled = true`** sans casser les apps de travail ! |
| **Isolation VPN du Private Space (Android 15), Work Profile & Dual Apps** | Chaque profil utilisateur Android possède sa propre table de routage VPN ; le `VpnService` personnel ne filtre pas les apps placées dans Private Space, un Work Profile ou des OEM Dual Apps / Clone Profiles (utilisateurs 95/999). | Alerte transparente en Tier 1 si des apps sont détectées dans un autre profil ; suivi `(packageName, userSerialNumber)` via `LauncherApps.Callback` ; en **Tier 3 (Device Owner)**, les appareils entièrement gérés bloquent par défaut les profils privés/clones ([Android 15 Enterprise](https://developer.android.com/work/versions/android-15)) et `DISALLOW_ADD_USER` empêche la création de profils secondaires. |

### 3.3 Évolution v2 : Moteur Paquets Rust (`smoltcp` + `boringtun` + Anti-DoH / QUIC / ECH / `netd`)

En v2, pour les utilisateurs souhaitant bloquer des **domaines spécifiques dans les navigateurs** (ex. `reddit.com`, `x.com`, `youtube.com` dans Chrome/Firefox/Brave sans bloquer le reste du web) ou **combiner pare-feu Focus + VPN WireGuard** :
- `FocusVpnService` bascule en mode *full-tunnel* **`addDisallowedApplication(ownPkg)`** (autorisant alors `lockdownEnabled = true` en Tier 3 !) et transmet le descripteur de fichier TUN (`fd`) à la bibliothèque Rust (`native/`, chargée via `UniFFI`, alignée 16 Ko).
- Pour résister aux protocoles des navigateurs Android modernes (où un simple filtrage TCP/853 + SNI échoue sur Chrome/YouTube/Cloudflare), le moteur Rust (`smoltcp` + `boringtun`) applique **4 mécanismes complémentaires** :
  1. **Blocage des résolveurs DoH / DoH3 connus (TCP/UDP 443)** : empêche le contournement DNS interne de Chrome/Firefox et du Private DNS DoH3 Android 13+, en plus du blocage TCP/853 (DoT) pour forcer la résolution via le résolveur local du TUN.
  2. **Rejet ciblé QUIC / HTTP/3 (`UDP/443`)** : pour les UIDs de navigateurs filtrés, le rejet de `UDP/443` force la négociation propre vers TCP/TLS, permettant à `smoltcp` d'inspecter les flux sans décodeur QUIC Initial complexe.
  3. **Stripping des enregistrements DNS `HTTPS` / `SVCB` (atténuation TLS 1.3 ECH)** : supprime les paramètres `ech=` dans les réponses DNS afin d'atténuer le chiffrement SNI (**TLS 1.3 ECH**, y compris le support natif ECH d'[Android 17](https://developer.android.com/about/versions/17/behavior-changes-17)), doublé du **filtrage DNS sinkhole (`NXDOMAIN`)** directement au niveau des requêtes DNS.
  4. **Gestion de l'attribution DNS `netd`/`dnsproxyd` (UID=0)** : sur Android, les requêtes DNS système sont émises par `netd` (`UID 0` / `AID_DNS`) et non par l'UID du navigateur ; `ConnectivityManager.getConnectionOwnerUid()` (API 29+, [`ConnectivityManager`](https://developer.android.com/reference/android/net/ConnectivityManager)) ne peut donc pas attribuer une requête DNS système à un UID applicatif (et renvoie `INVALID_UID` sur les sockets déjà fermés). Le moteur applique donc un **filtrage DNS global** pour les domaines bloqués, et réserve l'attribution par application via `getConnectionOwnerUid()` exclusivement aux **paquets TCP SYN initiaux et 5-uplets UDP actifs**, avant de relayer le trafic autorisé via `VpnService.protect()` ou à travers le tunnel WireGuard (`boringtun`).

---

## 4. Batching & Filtrage des Notifications (`NotificationListenerService`)

Complément indispensable du pare-feu réseau (pour capter les push FCM et neutraliser les **Réponses Directes `RemoteInput` / Bulles de chat** qui s'exécutent dans `com.android.systemui` sans lancer l'Activity de l'app bloquée) et directement calibré sur l'étude Fitz et al. (2019), le module **`FocusNotificationListener`** ([`NotificationListenerService`](https://developer.android.com/reference/android/service/notification/NotificationListenerService)) applique une architecture à double posture inspirée de **Niagara Launcher** et **Before Launcher** :

1. **Liste Blanche d'Urgence à 3 Niveaux (toujours livrée immédiatement)** :
   - *Niveau A (Sécurité & Humain)* : Appels entrants, SMS/messages des contacts favoris/d'urgence, alertes gouvernementales.
   - *Niveau B (Contexte d'Exécution)* : Notifications issues de l'application de travail liée au `TimeBlock` actif.
   - *Niveau C (Système & Alarmes)* : Canaux système critiques, minuteries, alarmes de tâches, notifications en cours liées à une action active (ex. enregistrement vocal, navigation GPS).
2. **Capture & Mise en File (`BatchedNotificationLog`)** :
   - Durant un bloc de concentration ou pour toute app marquée « Batchée », `onNotificationPosted()` enregistre `packageName`, `title`, `text`, `postedAtMs` et le lien d'action dans Room, puis appelle `cancelNotification(sbn.key)` (ou `snoozeNotification()` selon le profil).
3. **Livraison Calme en 2 Formats au Choix** :
   - **Digest Planifié (3×/jour par défaut : 12h30, 17h30, 20h30 — ou cycle de 6 h après clôture type Niagara)** : présente une carte récapitulative propre sur le Lanceur / Agenda à la fin du bloc.
   - **Tiroir Filtré Silencieux (type Before Launcher)** : page dédiée accessible par un geste vers le haut/gauche, consultable uniquement à l'initiative de l'utilisateur, sans sonnerie, sans vibration et sans pastille rouge anxiogène.
4. **Dégradation Gracieuse** : si l'utilisateur refuse `BIND_NOTIFICATION_LISTENER_SERVICE`, le système bascule proprement sur le mode Ne Pas Déranger système (`NotificationManager.setInterruptionFilter()`) pendant les blocs de Deep Focus — conditionné explicitement à la permission **`ACCESS_NOTIFICATION_POLICY`** (`NotificationManager.isNotificationPolicyAccessGranted()`).

---

## 5. Escalade Anti-Contournement à 3 Niveaux & Valve de Secours Déterministe

Un seul niveau de verrouillage ne convient jamais à tous les profils : il convient de distinguer honnêtement la **friction comportementale renforcée (Tier 1)** — très efficace contre l'impulsion quotidienne mais contournable par un utilisateur technique résolu — du **verrouillage natif par l'OS (Tier 3 Device Owner)**. Tous les niveaux s'exécutent derrière une unique interface Kotlin `EnforcementEngine` (`:core:control-contract`).

### 5.1 Matrice des 3 Niveaux de Contrôle (Couverture Honnête & Limites Explicites)

| Vecteur / Capacité | **Tier 1 — Standard (Friction forte, zéro ADB)** | **Tier 2 — Power User (`Shizuku`, ADB sans fil)** | **Tier 3 — Hardcore (Verrouillage OS Device Owner `dpm` / `Dhizuku`)** |
|---|---|---|---|
| **Prérequis & Modèle de Menace** | Aucun (**Android 11–16+**, `minSdk = 30` recommandé, repli API 29 ; guide *Restricted Settings* si sideload). | App [`Shizuku`](https://github.com/rikkaapps/shizuku) + débogage sans fil (aucune suppression de comptes, pas de root). | Provisioning unique `adb shell dpm set-device-owner` (recommandé) ou partage [`Dhizuku`](https://github.com/iamr0s/Dhizuku). **Avertissement `Dhizuku`** : si l'app Dhizuku reste accessible, l'utilisateur peut révoquer l'autorisation en 2 s ; la bloquer supprime un secours tiers tout en élargissant la surface d'attaque globale. |
| **Blocage de lancement & Profils** | Porte Lanceur + `FocusAccessibilityService` (`TYPE_WINDOW_STATE_CHANGED` + `getWindows()`) + clé `(packageName, userSerialNumber)` via `LauncherApps.Callback`. *Limites honnêtes : navigateurs/PWAs/WebViews autorisés (MVP), Direct-Reply/Bubbles si NotificationListener refusé, Dual Apps OEM hors VPN.* | `pm suspend` / `am force-stop` / `appops` via [`Shizuku-API`](https://github.com/RikkaApps/Shizuku-API). | **`DevicePolicyManager.setPackagesSuspended(admin, pkgs, true)`** — bloqué par l'OS depuis *tous* les points d'entrée (icônes grisées, notifications, Assistant, Play Store, Split-Screen, PiP). |
| **Blocage réseau** | `FocusVpnService` (blackhole par app, invariant anti-liste-vide). *Contournable via `com.android.vpndialogs` si Accessibilité coupée.* | Identique Tier 1 + règles réseau renforcées. | **MVP** : **`setAlwaysOnVpnPackage(admin, pkg, lockdownEnabled = false)`** + `UserManager.DISALLOW_CONFIG_VPN` + `setPackagesSuspended()` (préserve 100 % du réseau des apps de travail). **v2 Rust full-tunnel** : `lockdownEnabled = true`. |
| **Anti-désinstallation, VPN Dialog & Paramètres** | `DeviceAdminReceiver` (bloque désinstallation 1-clic) + garde Accessibilité sur `com.android.settings`, **`com.android.vpndialogs`** (dialogue déconnexion VPN), centres de sécurité OEM (**`com.miui.securitycenter`**, **`com.samsung.android.lool`**, **`com.coloros.safecenter`**) et **`ACTION_HOME_SETTINGS`** (changement de lanceur). *Friction Tier 1 — contournable par Mode Sans Échec.* | Identique + réactivation/contrôle via Binder privilégié. | **`setUninstallBlocked(admin, ownPkg, true)`** + **`DISALLOW_APPS_CONTROL`** (désactive nativement Force Stop / Effacer données / Désactiver dans les Paramètres et centres OEM). |
| **Anti-Split-Screen & PiP** | `AccessibilityService.getWindows()` (`canRetrieveWindowContent="true"` + `flagRetrieveInteractiveWindows`) + superposition **`TYPE_ACCESSIBILITY_OVERLAY`** occultant directement PiP et Split-Screen. | Identique + suspension OS. | Suspension native OS (impossible d'ouvrir en Split-Screen/PiP). |
| **Anti-Manipulation d'Horloge & Fuseau** | Double échéance + **`SystemClock.elapsedRealtime()`** + écouteurs `ACTION_TIME_CHANGED` et **`ACTION_TIMEZONE_CHANGED`**. *Limite honnête Tier 1/2 : le scénario « Mode Avion + avance horloge + redémarrage » remet `elapsedRealtime()` à 0 et reste indiscernable d'un appareil éteint.* | Identique (même limite au redémarrage hors ligne). | **`setAutoTimeEnabled(admin, true)` + `setAutoTimeZoneEnabled(admin, true)` + `UserManager.DISALLOW_CONFIG_DATE_TIME`** (ferme définitivement toute triche d'heure et de fuseau, même hors ligne après reboot). |
| **Résistance au Reboot & Mode Sans Échec** | **`DirectBootAlarmReceiver`** (`:alarm`, `directBootAware="true"`, `ACTION_LOCKED_BOOT_COMPLETED`) réarme les alarmes depuis le stockage **DE** (`createDeviceProtectedStorageContext()`) ; **`UserUnlockedBootReceiver`** (Main, `ACTION_BOOT_COMPLETED` + `ACTION_USER_UNLOCKED`) réarme VPN & Garde **après déverrouillage**. *Limite : Mode Sans Échec désactive les services tiers.* | *Limite vérifiée : sur appareil non rooté, Shizuku s'arrête au reboot → **repli automatique Tier 1** jusqu'au relancement sans fil.* | **Persistant à vie aux reboots** + **`DISALLOW_SAFE_BOOT`** + `DISALLOW_ADD_USER` + blocage par défaut Private Space / profils clones ([Cookbook Dedicated Devices](https://developer.android.com/work/dpc/dedicated-devices/cookbook)). **INTERDICTION FERME de `DISALLOW_DEBUGGING_FEATURES` et `DISALLOW_FACTORY_RESET`** en Tier 3 grand public *local-first* (sans MDM distant, risque de perte de données irréversible). |

### 5.2 Valve de Secours d'Urgence Déterministe (Anti-Burnout & Anti-Brick)

Conformément aux données scientifiques sur la réactance (Section 1.1) et aux exigences de sûreté d'un contrôleur Device Owner, **le système ne bloque jamais l'utilisateur de manière aveugle ou irréversible** :

1. **Exemptions vitales inconditionnelles & Mode Accès Sûr Batterie Critique (< 10 %)** :
   - Les appels téléphoniques, les numéros d'urgence (112/911/15/17/18) et l'écran d'appel entrant ne peuvent **jamais** être bloqués, quel que soit le Tier ou le profil.
   - **Mode Accès Sûr Batterie Critique (`batterie < 10 %`)** : si le téléphone tombe sous 10 % de batterie hors secteur, le système court-circuite l'attente de 60 s écran allumé, coupe les effets GPU et exempte immédiatement **SMS, Cartes/Navigation, Transport et Authentificateurs 2FA** afin de ne jamais laisser un utilisateur bloqué en déplacement avec une batterie mourante.
2. **Pause d'Urgence à Friction Asymétrique (Anti-Impulsion)** :
   - Si un imprévu ponctuel survient en Mode Strict, l'utilisateur peut déclencher une *Sortie d'Urgence* exigeant : **(a) 60 secondes d'attente silencieuse écran allumé** (brise 90 % des impulsions), **(b) saisie d'une justification ≥ 20 caractères**, et **(c) optionnellement un code PIN confié à un binôme de responsabilité**.
   - Accorde une fenêtre unique de **5 minutes**, inscrite de façon indélébile dans `FocusSessionLog.emergencyBreaks` (journal d'imputabilité) avec pénalité transparente sur le *Focus Score*. *(Distinct de l'ajout d'utilitaire essentiel 2FA/PDF de 15 s en Mode 3 Allowlist.)*
3. **Architecture Anti-Brick Tier 3 (`:recovery` pré-init & Interdictions Fermes)** :
   - **Watchdog Crash-Loop pré-init (`Application.attachBaseContext()`)** : exécuté en **ligne 1** avant Hilt, Room, SQLCipher, WorkManager ou Compose via un compteur atomique en stockage DE. Si `≥ 3` crashs surviennent en `60 s`, le Watchdog court-circuite l'initialisation normale, lève immédiatement `DISALLOW_APPS_CONTROL`, `DISALLOW_SAFE_BOOT`, `DISALLOW_CONFIG_VPN` et `setAlwaysOnVpnPackage(null, false)`, et lance **`EmergencyRecoveryActivity`** dans le processus isolé sans dépendance **`android:process=":recovery"` (`android:directBootAware="true"`)** hébergeant la clé de récupération hors-ligne et le retrait propre du Tier 3.
   - **Interdiction ferme de `DISALLOW_DEBUGGING_FEATURES` et `DISALLOW_FACTORY_RESET`** en usage grand public local-first : ADB et la réinitialisation matérielle restent des filets de sécurité de dernier recours en l'absence de serveur MDM distant.
   - **Verrous toujours bornés & Dépréciation API 26 de `clearDeviceOwnerApp()`** : tout verrou Tier 3 possède une date d'expiration maximale, un mécanisme *fail-open* VPN après 3 crashs en 60 s, et documente explicitement que `DevicePolicyManager.clearDeviceOwnerApp()` est **déprécié depuis API 26** ([API Diff 26 DPM](https://developer.android.com/sdk/api_diff/26/changes/android.app.admin.DevicePolicyManager) — toujours fonctionnel pour l'auto-retrait d'un Device Owner provisionné via ADB, comportement validé dans le Spike S6, avec procédure de décommissionnement ADB documentée).
4. **Jours de Repos Planifiés (`RespiteSchedule`) & Passe Journée Imprévue / Maladie** :
   - *Jours de Repos Planifiés* (modèle Beeminder) : programmables à l'avance pour les vacances ou repos afin de préserver les séries.
   - *Passe Journée Imprévue / Maladie (plafonné à 1–2/mois)* : permet une pause instantanée de la journée en Mode 5 contre une unique entrée de réflexion journalisée dans `RespiteSchedule` (`UNPLANNED_SICK_PASS`), évitant à l'utilisateur en crise médicale ou familiale imprévue de subir 12 cycles de sortie d'urgence de 5 minutes.

---

> **Suite du Plan** : [Dossier 03 — Agenda Organisé & Annoncé, Horloge à Vraie Alarme, Vérification de Preuves & Bloc-Notes Relié →](03_agenda_horloge_alarme_preuves_et_notes.md)
