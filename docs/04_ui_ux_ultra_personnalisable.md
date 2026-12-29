# Dossier 04 — Moteur UI/UX Ultra-Personnalisable (Smart Launcher 6, Pixel M3E, Niagara, Paper & Launchers Focus)

> **Navigation** : [← Dossier 03 : Agenda, Alarme, Preuves & Notes](03_agenda_horloge_alarme_preuves_et_notes.md) | [Plan Directeur](../PLAN_DETAILLE.md) | [Dossier 05 : Feuille de Route, Risques & Ressources Web →](05_roadmap_risques_et_ressources_web.md)
> **Couverture fonctionnelle** : `F12` (Benchmarks UI/UX launchers), `F13` (Moteur UI 6 couches, 4 presets morphables, basculement contextuel P0–P4, `.focuspack.json`, packs d'icônes, `AppWidgetHostView`, auto-catégories + multi-tags).

---

## 1. Benchmarks Vérifiés des Launchers de Référence

L'utilisateur souhaite une **UI ultra-personnalisable** couvrant le spectre complet allant de toutes les fonctionnalités riches de **Smart Launcher 6** aux interfaces **Google Pixel**, **Niagara Launcher**, **Paper Launcher** et autres lanceurs focus. L'étude détaillée de 11 références vérifiées montre comment réconcilier **expressivité maximale** et **calme anti-distraction** dans un moteur unique.

### 1.1 Smart Launcher 6 (jusqu'à v6.6) — Puissance Modulaire & Esthétique Glass

Sources vérifiées : [smartlauncher.net](https://www.smartlauncher.net/), [SL 6.5](https://www.smartlauncher.net/blog/introducing-smart-launcher-6-5), [SL 6.6 Wrap-up](https://www.smartlauncher.net/blog/2025wrapupsl66), [Changelog 6.0](https://docs.smartlauncher.net/products/faq/changelog/6.0), [Changelog 6.6](https://docs.smartlauncher.net/products/faq/changelog/6.6), [Gestes](https://docs.smartlauncher.net/products/faq/personalization/gestures), [Icon Pack Studio 2.0](https://www.iconpackstudio.com/whats-new/).

| Pilier Smart Launcher 6 | Mécaniques Vérifiées à Reprendre dans Notre Moteur |
|---|---|
| **Tiroir Auto-Catégorisé** | Classement automatique dans 6 catégories par défaut + catégories personnalisées illimitées (nom & icône). **Barre de catégories positionnable** (*Bas*, *Gauche*, *Droite*, *Côté*) pour l'ergonomie une main / gaucher. |
| **Icon Groups Modulaires** | Arrangés comme des widgets repositionnables sur l'écran d'accueil : géométries **Flower**, **Honeycomb**, **Arch** et **Grid** ; multiples groupes par page ; mode **« Rotate on place »** en paysage. |
| **Dock Multi-Pages v6.6** | Dock multi-lignes / multi-colonnes acceptant des **widgets directement dans le dock** et plusieurs pages balayables (retour page 1 sur appui Accueil). |
| **Moteur de Surfaces Visuelles** | **Ambient Theme** (extraction palette adaptative selon la zone d'écran), **Dark / AMOLED Black**, **Frosted Glass**, **Opaque Glass** (v6.5) et **Liquid Glass** (v6.6, Android 13+ : réfraction de fond d'écran + liseré lumineux teinté). |
| **Widget Stacks, Popup Widgets & Fine Positioning** | Sous-grille libre, redimensionnement fin, **superposition / z-order**, rayon d'angle et police configurables par widget ; **Widget Stacks** (4 formes, balayage horizontal) ; **Popup Widgets** (double-tap sur icône pour ouvrir un widget lié sans encombrer l'accueil). |
| **Page Manager Directionnel & Smart Search** | Graphe directionnel de pages autour de l'Accueil (Pages extra, Tiroir, Recherche, Hub) activables/désactivables à volonté ; recherche universelle (apps, contacts, fichiers, calculatrice, suggestions contextuelles horaires) ; gestes 1 et 2 doigts ; **Ultra Immersive Mode** ; masquage apps par PIN ; sauvegardes exportables. |
| **Icon Pack Studio 2.0** | Génération procédurale d'icônes à l'exécution garantissant **100 % de couverture** (25 formes adaptatives, teinte dynamique Material You, filtres). |

### 1.2 Google Pixel Launcher, Material 3 Expressive (M3E) & Lawnchair 16

Sources vérifiées : [M3 Expressive](https://m3.material.io/blog/building-with-m3-expressive), [M3E Motion](https://m3.material.io/blog/m3-expressive-motion-theming), [Compose Material 3](https://developer.android.com/jetpack/androidx/releases/compose-material3), [Material Color Utilities](https://github.com/material-foundation/material-color-utilities), [Predictive Back](https://developer.android.com/develop/ui/compose/system/predictive-back-setup), [Lawnchair 16](https://lawnchair.app/blog/lawnchair-16/), [Lawnicons](https://github.com/LawnchairLauncher/lawnicons).

- **Material 3 Expressive (`MaterialExpressiveTheme`)** :
  - **Physique par ressorts (`MotionScheme`)** : remplace les courbes de durée par deux familles — **Spatial Springs** (position, taille, échelle, forme : autorise un rebond naturel subtil en mode Expressif) et **Effects Springs** (couleur, opacité : amortissement critique, zéro dépassement).
  - **35 formes expressives (`MaterialShapes`)** avec morphing fluide entre états.
  - **Système Couleur HCT (CAM16 × CIE L\*) & Quantification Celebi** (`material-color-utilities`) : garantit mathématiquement les contrastes WCAG via paires tonales (`surfaceContainerLowest` → `surfaceContainerHighest`), compatible dynamique Monet (API 31+) et graines personnalisées (API < 31).
  - **Typographie accentuée** + **28 composants M3E** (`FloatingToolbar`, `ButtonGroup`, `FloatingActionButtonMenu`, `Carousel`, `LoadingIndicator`).
- **Ergonomie Pixel & Lawnchair 16** :
  - **Bandeau « At a Glance »** sans bordure en haut d'écran (corrigé chez nous en le rendant **configurable, désactivable et connecté aux Objectifs/Alarmes** !), pilule de recherche en zone pouce sous le dock 5 icônes, tiroir propre avec rangée prédictive, **Predictive Back** (`android:enableOnBackInvokedCallback="true"`), **App Pairs**, support natif **Android 15 Private Space**, et **Lawnchair 16** (Caddy auto-catégorisation + icônes monochromes open-source Apache 2.0 **Lawnicons**).

### 1.3 Niagara Launcher (v1.16 / Niagara Next) — Ergonomie Une Main & Calme des Notifications

Sources vérifiées : [niagaralauncher.com](https://niagaralauncher.com/), [Pop-ups](https://help.niagaralauncher.app/article/115-pop-ups), [Notification Summary](https://help.niagaralauncher.app/article/122-notification-summary), [Anycons](https://help.niagaralauncher.app/article/149-anycons), [Niagara Button](https://help.niagaralauncher.app/article/116-niagara-button), [Releases](https://github.com/NiagaraLauncher/Niagara-Issues/releases).

- **Rail Alphabet à Onde (*Wave Alphabet*)** : index vertical A–Z ambidextre en bord d'écran avec déformation radiale au doigt permettant d'atteindre n'importe quelle application sans pagination.
- **Liste Verticale de Favoris (5–8 apps)** + **Notifications Inline avec Réponses Rapides** (texte lisible plutôt que pastilles rouges anxiogènes) + **Notification Summary** (regroupement toutes les ~6 h / ~3 fois par jour, excluant les tâches actives).
- **Pop-up Folders & Pop-up Widgets** (balayage à droite sur un favori) + **Widget Stack supérieur** (jusqu'à 4 widgets rotatifs) + **Niagara Button** (recherche native avancée — l'intégration Sesame ayant été arrêtée suite à la fin de Sesame) + **Usage Breaker** + **Anycons** / Niagara Dots + **dialogues ergonomiques mi-hauteur** accessibles au pouce.

### 1.4 Paper Launcher (v1.14) — Poster Typographique & Surface E-Ink Calme

Sources vérifiées : [paperlauncher.app](https://paperlauncher.app/), [Minimalist Launcher](https://paperlauncher.app/minimalist-launcher), [Play Store](https://play.google.com/store/apps/details?id=com.paperlauncher), [Notes créateur](https://www.reddit.com/r/AndroidHomescreen/comments/1xfqkes/paper_launcher_final_version/).

- **Esthétique Papier / Encre** : fond papier os/texturé (ou encre sombre), typographie noire contrastée, **une seule couleur d'accent éditoriale**, filets fins, conversion N&B journal automatique.
- **Grille à Cellules Fixes à Espace Négatif** : chaque tuile occupe `(col, row, spanX, spanY)` **sans jamais pousser automatiquement les tuiles voisines**, préservant le vide visuel intentionnel.
- **Effet Profondeur Horloge** (segmentation sujet premier plan devant les grands chiffres d'horloge — **isolé par variante** : `ML Kit Subject Segmentation` sur `play`, désactivé ou modèle ouvert en `foss` pour garantir la pureté F-Droid), modes icônes (**Texte seul**, **Mono**, **Encre**, **Accent**), police **Bebas Neue** (embarquée SIL OFL dans `res/font/`) + import `.ttf`/`.otf` via SAF sans permission stockage, widgets calmes intégrés (Horloge, Agenda, Notes, To-do, Batterie à 5 paliers) et l'excellente astuce **« Match Wallpaper »** (applique un fond d'écran papier uni pour éviter le flash coloré de l'ancien fond d'écran lors du passage par les Récents Android).

### 1.5 Synthèse des 7 Launchers Focus & Open-Source Complémentaires

| Launcher | Licence / Modèle | Enseignements Clés Vérifiés |
|---|---|---|
| [**Olauncher**](https://github.com/tanujnotes/olauncher) / [**Olauncher CF**](https://github.com/OlauncherCF/OlauncherCF) / [**mLauncher**](https://github.com/CodeWorksCreativeHub/mLauncher) | GPLv3 (FOSS) | Minimalisme texte pur, double-tap verrouillage ; **mLauncher** apporte le **verrouillage biométrique des réglages** (crucial anti-procrastination/anti-contournement) et zéro permission internet. |
| [**Before Launcher**](https://beforelabs.com/) | Freemium | **Tiroir de Notifications Filtrées à 2 niveaux** + mode e-ink zéro animation + suivi des déverrouillages quotidiens. |
| [**minimalist phone**](https://www.minimalistphone.com/android) | Payant | Délai de réflexion de 15 s avant ouverture, niveaux de gris, anneau batterie minimal. |
| [**Ratio (Blloc)**](https://blloc-test.webflow.io/) | Propriétaire (réf.) | Tuiles monochromes auto-catégorisées verrouillables + panneau latéral utilitaire **Root** (source d'inspiration pour notre page *Focus Hub*). |
| [**Kvaesitso**](https://github.com/MM2-0/Kvaesitso) | GPLv3 / Apache 2.0 SDK | **Référence de production 100 % Kotlin + Jetpack Compose** : pile verticale de widgets, **Multi-Tags** sur les apps, recherche universelle, Plugin SDK, retour terrain précieux sur la quarantaine des crashs `AppWidgetHost` ([`Kvaesitso#1692`](https://github.com/MM2-0/Kvaesitso/issues/1692)). |
| [**KISS Launcher**](https://github.com/Neamar/KISS) | GPLv3 (FOSS) | < 250 Ko, ouverture clavier immédiate cassant la mémoire musculaire de tapotement machinal sur les icônes. |
| [**Nova Launcher**](https://play.google.com/store/apps/details?id=com.teslacoilsw.launcher) & [**Supernova**](https://tanujnotes.github.io/) | Propriétaire / AGPL | Référence historique du positionnement sous-grille et des gestes. **Alerte 2025–2026 vérifiée** : départ du fondateur (sept. 2025) puis rachat de Nova par **Instabridge** en 2026 avec ajout rapporté de publicités et trackers dans les versions gratuites ; **Supernova** (`tanujnotes/Supernova`, AGPL) émerge comme successeur open-source. |

---

## 2. Architecture du Moteur UI Unifié en 6 Couches (Jetpack Compose)

Plutôt que de coder quatre lanceurs disjoints impossibles à maintenir, les 4 paradigmes manipulent les **6 mêmes primitives orthogonales** pilotées par un moteur unique **Jetpack Compose + `AndroidView`** (exclusivement pour `AppWidgetHostView`) :

```text
┌────────────────────────────────────────────────────────────────────────────┐
│  COUCHE 1 — ORCHESTRATEUR DE PRESET CONTEXTUEL (Focus ↔ UI Bridge)         │
│  Entrées : FocusScheduleState · ActiveAlarm · Override Manuel · Batterie   │
│  Sortie  : StateFlow<ResolvedUiConfig> (PresetId + Politique Calme P0–P4)  │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │
┌────────────────────────────────────▼───────────────────────────────────────┐
│  COUCHE 2 — MOTEUR DE TOKENS & THÈMES (.focuspack.json)                    │
│  • ColorEngine   : Monet (API 31+) · Ambient Zone · HCT/Celebi · Paper Ink │
│  • SurfaceEngine : Solide · M3 · Papier · Haze 2 (SAF) / Blur fenêtre OS   │
│  • TypeEngine    : Polices SIL OFL (res/font) · SAF .ttf/.otf · Play Fonts │
│  • MotionEngine  : M3E MotionScheme (Expressive / Standard / E-Ink 0 ms)   │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │ CompositionLocals (LocalLauncherTokens)
┌────────────────────────────────────▼───────────────────────────────────────┐
│  COUCHE 3 — COQUE MODULAIRE & PAGE MANAGER DIRECTIONNEL                    │
│  Graphe configurable autour de [Centre : Accueil] :                        │
│  [Gauche / Droite / Haut / Bas] → Focus Hub (Agenda+Preuves+Notes) ·       │
│  Tiroir d'Apps · Recherche Universelle · Tiroir Notifications Filtrées     │
├────────────────────────────────────────────────────────────────────────────┤
│  COUCHE 4 — STRATÉGIES CANVAS D'ACCUEIL (Renderers Compose Pluggables)     │
│  ├─ NiagaraListCanvas    : Favoris verticaux + Wave Alphabet + Notifs      │
│  ├─ SmartFreeformCanvas  : Sous-grille 0.5x + Icon Groups + Dock multi-pg  │
│  ├─ PixelGridCanvas      : Grille M3E propre + At-a-Glance + Search Pill   │
│  └─ PaperPosterCanvas    : Grille fixe espace négatif + Horloge Poster     │
├────────────────────────────────────────────────────────────────────────────┤
│  COUCHE 5 — ÉPINE DORSALE FOCUS SACRÉE & SOUS-SYSTÈMES PARTAGÉS            │
│  • Focus Spine (invariant) : Bandeau Objectif/Alarme · Couche Friction ·   │
│                              Tiroir Preuve & Bloc-Notes Instantané         │
│  • Pipeline Icônes : ADW/Nova appfilter.xml + Générateur Runtime 100 %     │
│  • Routeur Gestes  : 1/2 doigts · Double-tap 2e app/Popup · Swipe droit    │
│  • Auto-Catégoriseur + Multi-Tags : partagé entre Tiroir et Bloqueur !     │
├────────────────────────────────────────────────────────────────────────────┤
│  COUCHE 6 — INTEROP ANDROID NATIF (AndroidView / Plateforme)               │
│  • AppWidgetHost singleton + InterceptingAppWidgetHostView (Widget Stacks) │
│  • Quarantaine Crash Widgets · setColorResources() · Popup Widgets lazy    │
└────────────────────────────────────────────────────────────────────────────┘
```

### L'Épine Dorsale Focus Sacrée (*Cross-Preset Focus Spine*)
Quel que soit le preset esthétique choisi par l'utilisateur, **3 emplacements fonctionnels sacrés** restent présents mais **épousent le langage visuel du preset actif** au lieu de paraître greffés :
1. **Bandeau Objectif Actif & Prochaine Alarme** : ligne *At-a-Glance* en Pixel M3E, en-tête Agenda épuré en Niagara, Widget Stack en verre dépoli en SL6, ou grande tuile poster typographique en Paper.
2. **Couche Blocage, Friction & Digest Notifications** : tiroir filtré Before / résumé 6 h Niagara + badges cadenas/réseau coupé sur les apps bloquées + écran de pause 5–15 s cohérent avec le thème actif.
3. **Accès Instantané Preuves & Bloc-Notes Relié** : page latérale *Focus Hub* (style Ratio Root) ou geste/Pop-up direct sur l'objectif en cours pour prendre une photo, une capture d'écran ou une note liée.

---

## 3. Matrice Détaillée des 4 Presets Natifs Morphables en Direct

Chaque preset est une configuration déclarative du même moteur : l'utilisateur peut partir d'un preset en 1 clic puis **mixer librement** ses briques (ex. *Rail Wave Alphabet de Niagara* + *Typographie Poster de Paper* + *Popup Widgets de Smart Launcher 6*).

| Dimension | 1. **Focus Niagara** | 2. **Smart Launcher 6 Pro** | 3. **Pixel Material 3 Expressive** | 4. **Paper / Calm E-Ink** |
|---|---|---|---|---|
| **Inspirations** | Niagara Launcher + Before Launcher | Smart Launcher 6.6 + Nova + Kvaesitso | Google Pixel Launcher + Lawnchair 16 | Paper Launcher + Olauncher + minimalist phone |
| **Contexte optimal** | Journée active, usage une main, zéro désordre | Temps libre, tableau de bord riche, personnalisation spatiale | Défaut quotidien équilibré, fluidité Android native | **Blocs Deep Focus**, révisions/examens, soirée, économie batterie |
| **Canvas d'Accueil** | Liste verticale Favoris (5–8) + **Wave Alphabet** latéral | Sous-grille libre (`0.5x`) + **Icon Groups** (Flower, Honeycomb, Arch, Grid) + **Dock multi-lignes/pages** | Grille uniforme (4×5 ou 5×5) + Dock 5 icônes + Pilule Recherche basse | **Grille à cellules fixes** préservant l'espace négatif + Horloge poster géante |
| **Tiroir d'Apps** | Index A–Z Wave intégré (pas de page tiroir séparée) | **Tiroir Auto-Catégorisé** (6 catégories + perso) + Barre Bas/Gauche/Droite/Côté | Grille verticale + rangée prédictive + onglets Perso / Travail / Private Space | Liste texte A–Z minimale (ouverture clavier automatique optionnelle) |
| **Surface & Couleurs** | Voile clair/sombre propre sur fond cadré POI | **Ambient Theme** + **Frosted Blur** / **Opaque Glass** / **Liquid Glass** (Haze 2 SAF / Blur OS) | **Material You Monet** tonal (`surfaceContainer*`) + palette dynamique | **Papier os / Sépia / Encre sombre**, texte noir, **1 accent unique**, *Match Wallpaper* |
| **Typographie (SIL OFL `res/font/`)** | `Josefin Sans` / `Space Grotesk` + `JetBrains Mono` | `Plus Jakarta Sans` + `JetBrains Mono` + polices par widget | `Inter` / `Inter Tight` (ou police système) à échelle M3E accentuée | `Bebas Neue` (horloge) + `Newsreader` / `Fraunces` + `JetBrains Mono` |
| **Traitement Icônes** | Icônes propres, **Minimal Dots** ou glyphes monochromes | **Packs `appfilter.xml`** + **Générateur Runtime** + 25 formes adaptatives | Icônes adaptatives + **Lawnicons** / auto-thème monochrome Android 16 | **Texte seul (icônes masquées)** OU icônes filaires **Mono / Encre / Accent** |
| **Physique Mouvement** | Onde radiale souple + dialogues mi-hauteur | Transitions de pages + redimensionnement ressort + Ultra Immersive | **`MotionScheme` Expressive** complet (rebond spatial + morphing formes) | **Zéro animation / Coupe instantanée** (sensation e-ink, coût GPU minimal) |
| **Rendu Focus Spine** | En-tête Agenda + **Notifs Inline** + **Résumé 6 h** + Pop-up Note/Preuve | **Widget Stack Glass Objectif** + Page gauche **Focus Hub** (Agenda/Preuves/Notes) | Bandeau **At-a-Glance Objectif/Alarme** + raccourci Preuve rapide | Tuile éditoriale **Objectif & Compte à rebours** + tuile Notes/Checklist filets fins |
| **Widgets** | **Widget Stack** supérieur (max 4) + **Popup Widgets** (swipe droit) | Superposition libre, z-order, coins/polices perso, **Widget Stacks**, **Popup Widgets** | Widgets M3 alignés, coins arrondis (`16–28 dp`), `setColorResources()` | Widgets calmes intégrés (Horloge, Agenda, Notes, Batterie 5 paliers, Photo Profondeur N&B `play` uniquement) |

---

## 4. Basculement Contextuel Dynamique Automatique (Priorités P0 → P4)

Pour résoudre la tension entre **plaisir visuel** et **sobriété comportementale**, l'Orchestrateur Contextuel (`autoSwitchEnabled`, opt-in configurable) pilote automatiquement le preset actif selon l'état réel de l'Agenda, des Alarmes, des Preuves et de la Batterie :

| Priorité | Condition de Déclenchement | Morphing UI Automatique | Politique Visuelle Blocage & Notifications |
|---|---|---|---|
| **P0 *(Maximale, bornée)*** | **Alarme de Tâche qui sonne / Preuve en attente** | Verrouille sur l'**Overlay Focus Paper** (ou écran Alarme/Preuve plein écran) : Objectif, Temps écoulé, boutons 1-tap **[Photo] / [Capture App] / [Note]**. **Garde-fou anti-impasse** : si la preuve n'est pas soumise dans la fenêtre de grâce (`p0GraceMinutes`, 15–30 min), P0 est **automatiquement rétrogradé** en badge persistant **`PROOF_OVERDUE`** sur le Focus Spine (ne fige jamais P1–P4 indéfiniment !). | Toutes les apps non essentielles visuellement verrouillées ; Studio de personnalisation verrouillé. |
| **P1** | **Bloc Deep Focus Planifié** (`TimeBlock` actif) | Bascule automatiquement vers **Paper / Calm E-Ink** (ou preset Focus choisi par l'utilisateur) : palette monochrome/sépia, zéro animation. | Apps de distraction masquées (ou grisées + cadenas/réseau coupé) ; notifications redirigées silencieusement vers le **Tiroir Filtré**. |
| **P2** | **Fenêtre de Travail Léger / Étude** | Bascule automatiquement vers **Focus Niagara** (liste verticale une main limitée aux outils utiles, agenda épinglé). | Notifications non urgentes regroupées dans le **Digest Planifié** aux pauses. |
| **P3** | **Soirée / Préparation au Sommeil** | Bascule vers **Paper Encre Sombre / AMOLED Monochrome**, contraste adouci, aperçu de la 1re alarme du lendemain. | Tiroir filtré actif ; pause consciente de 15 s sur les apps de loisirs. |
| **P4 *(Défaut)*** | **Temps Libre / Crédits d'Effort du Jour Validés** | Restaure le preset expressif choisi (**Smart Launcher 6 Pro** ou **Pixel Material 3 Expressive**), déclenché par les **Crédits d'Effort / Preuves de Session** validés (sans exiger la clôture d'un objectif multi-semaines). | Flux normal rétabli ; richesse visuelle (verre, couleur, widgets) débloquée comme **récompense positive** de l'exécution ! |

> **Garde-fous UX fondamentaux** :
> - **Layouts séparés sans perte** : la transition s'opère par fondu discret avec bannière informative (*« Mode Focus actif jusqu'à 16h00 — UI Paper activée »*), et les **agencements de widgets du Mode Libre (`freeLayout`) et du Mode Focus (`focusLayout`) sont stockés séparément** afin qu'aucune bascule ne détruise jamais le placement personnalisé des widgets.
> - **Mode Accès Sûr Batterie Critique (`Batterie < 10 %`)** : l'entrée `Batterie` de la Couche 1 coupe instantanément le flou GPU Haze 2, bascule sur une surface sombre économe, exempte SMS/Cartes/Transport/2FA et contourne le compte à rebours écran allumé de 60 s de la valve d'urgence.

---

## 5. Schéma Complet, Sans Perte & Valide d'Export `.focuspack.json`

L'état complet du moteur UI est sérialisé via `kotlinx.serialization` en un fichier JSON ouvert, lisible, versionné et partageable sans perte. Il sépare strictement `themeTokens` (apparence, polices, fond d'écran) et `layoutConfig` (contenant les instantanés distincts **`freeLayout`** et **`focusLayout`**, les widgets, piles de widgets, popup widgets, docks et l'union discriminée **`canvasSpecific`** couvrant les 4 presets). Les politiques de blocage comportemental (délais Mode 1, quotas Mode 2, règles Mode 5) restent exclusivement dans la table Room `BlockerProfile` afin qu'un pack UI partagé ne puisse jamais altérer les règles de discipline de l'utilisateur :

```json
{
  "schemaVersion": 1,
  "packId": "preset.smart_glass_focus",
  "meta": {
    "name": "Smart Glass Pro",
    "author": "User",
    "basePreset": "SMART_6"
  },
  "themeTokens": {
    "colorSource": "DYNAMIC_WALLPAPER_MONET",
    "seedHex": "#2D5BFF",
    "paperAccentHex": "#D9381E",
    "darkMode": "SYSTEM",
    "wallpaper": {
      "mode": "IN_APP_SAF_IMAGE",
      "safUri": null,
      "matchPaperWallpaper": false,
      "systemBlurFallbackRadiusPx": 48
    },
    "surfaceStyle": {
      "type": "FROSTED_BLUR",
      "blurRadiusDp": 24,
      "noiseAlpha": 0.04,
      "tintAlpha": 0.65,
      "performanceMode": "DEFAULT",
      "cornerRadiusDp": 24
    },
    "typography": {
      "displayFont": {
        "source": "BUNDLED_OFL",
        "family": "Plus Jakarta Sans",
        "safUri": null
      },
      "bodyFont": {
        "source": "BUNDLED_OFL",
        "family": "Plus Jakarta Sans",
        "safUri": null
      },
      "monoFont": {
        "source": "BUNDLED_OFL",
        "family": "JetBrains Mono",
        "safUri": null
      },
      "scaleMultiplier": 1.0,
      "applyToWidgets": true
    },
    "icons": {
      "visibility": "ICON_AND_LABEL",
      "packPackage": "app.iconpack.smartglass",
      "fallbackGenerator": {
        "enabled": true,
        "mode": "ADAPTIVE_MONET",
        "shapeMask": "SQUIRCLE",
        "scale": 0.85
      }
    },
    "motion": {
      "scheme": "M3_EXPRESSIVE",
      "predictiveBackEnabled": true,
      "matchPaperWallpaper": false
    }
  },
  "layoutConfig": {
    "freeLayout": {
      "homeCanvasType": "SMART_FREEFORM",
      "grid": {
        "columns": 5,
        "rows": 8,
        "subgridSnap": 0.5,
        "allowOverlap": true,
        "preserveWhitespace": false
      },
      "widgets": [
        {
          "id": "w_focus_agenda",
          "appWidgetId": 101,
          "providerComponent": "com.focuslauncher.app/.widget.FocusAgendaWidget",
          "bounds": [0.0, 0.04, 1.0, 0.24],
          "zOrder": 1,
          "cornerRadiusDp": 24,
          "fontOverride": null
        }
      ],
      "widgetStacks": [
        {
          "id": "stack_1",
          "bounds": [0.0, 0.26, 1.0, 0.48],
          "shape": "ROUNDED_RECT",
          "widgetIds": ["w_focus_agenda", "w_notes_quick"]
        }
      ],
      "popupWidgets": [
        {
          "triggerComponent": "com.focuslauncher.app/.AgendaAlias",
          "appWidgetId": 104,
          "providerComponent": "com.focuslauncher.app/.widget.TimelineWidget",
          "heightFraction": 0.45
        }
      ],
      "dock": {
        "enabled": true,
        "rows": 1,
        "columns": 5,
        "pages": 2,
        "allowWidgets": true,
        "surface": "FROSTED_BLUR",
        "items": [
          {
            "page": 0,
            "slot": 0,
            "type": "APP",
            "target": "com.focuslauncher.app/.NotesAlias"
          }
        ]
      },
      "pageManager": {
        "left": "FOCUS_HUB_AGENDA_NOTES",
        "right": "APP_DRAWER_CATEGORIZED",
        "top": "FILTERED_NOTIFICATIONS",
        "bottom": "SMART_SEARCH"
      },
      "drawer": {
        "mode": "AUTO_CATEGORIES",
        "categoryBarPosition": "BOTTOM",
        "showWorkAndPrivateProfiles": true,
        "autoOpenKeyboard": false
      },
      "gestures": {
        "doubleTapEmpty": "LOCK_SCREEN_ACCESSIBILITY",
        "swipeDownCenter": "OPEN_SMART_SEARCH",
        "twoFingerSwipeUp": "QUICK_PROOF_CAPTURE",
        "iconDoubleTapDefault": "POPUP_WIDGET_OR_SECOND_APP",
        "iconSwipeRight": "OPEN_POPUP_FOLDER"
      },
      "canvasSpecific": {
        "type": "SMART_FREEFORM",
        "iconGroups": [
          {
            "id": "grp_1",
            "geometry": "FLOWER",
            "rotateOnPlace": true,
            "bounds": [0.0, 0.55, 1.0, 0.85],
            "apps": ["com.focuslauncher.app/.NotesAlias"]
          }
        ],
        "ultraImmersive": false
      }
    },
    "focusLayout": {
      "homeCanvasType": "PAPER_POSTER",
      "grid": {
        "columns": 4,
        "rows": 6,
        "subgridSnap": 1.0,
        "allowOverlap": false,
        "preserveWhitespace": true
      },
      "widgets": [
        {
          "id": "w_paper_clock",
          "appWidgetId": -1,
          "providerComponent": "builtin://paper_clock_poster",
          "bounds": [0.0, 0.0, 1.0, 0.32],
          "zOrder": 0,
          "cornerRadiusDp": 0,
          "fontOverride": "Bebas Neue"
        }
      ],
      "widgetStacks": [],
      "popupWidgets": [],
      "dock": {
        "enabled": false,
        "rows": 1,
        "columns": 4,
        "pages": 1,
        "allowWidgets": false,
        "surface": "PAPER_TEXTURE",
        "items": []
      },
      "pageManager": {
        "left": "FOCUS_HUB_AGENDA_NOTES",
        "right": "NONE",
        "top": "FILTERED_NOTIFICATIONS",
        "bottom": "SMART_SEARCH"
      },
      "drawer": {
        "mode": "TEXT_LIST",
        "categoryBarPosition": "SIDE",
        "showWorkAndPrivateProfiles": true,
        "autoOpenKeyboard": true
      },
      "gestures": {
        "doubleTapEmpty": "LOCK_SCREEN_ACCESSIBILITY",
        "swipeDownCenter": "OPEN_SMART_SEARCH",
        "twoFingerSwipeUp": "QUICK_PROOF_CAPTURE",
        "iconDoubleTapDefault": "NONE",
        "iconSwipeRight": "NONE"
      },
      "canvasSpecific": {
        "type": "PAPER_POSTER",
        "paletteVariant": "BONE",
        "newsprintBwFilter": true,
        "posterDepthClockEnabled": false,
        "posterDepthPhotoUri": null,
        "tiles": [
          {
            "id": "tile_goal",
            "col": 0,
            "row": 2,
            "spanX": 4,
            "spanY": 2,
            "tileType": "GOAL_COUNTDOWN"
          },
          {
            "id": "tile_battery",
            "col": 0,
            "row": 4,
            "spanX": 2,
            "spanY": 1,
            "tileType": "BATTERY_5_STEP"
          }
        ]
      }
    },
    "focusBindings": {
      "autoSwitchEnabled": true,
      "p0AlarmProofPresetId": "preset.paper_alarm_overlay",
      "p0GraceMinutes": 20,
      "p1DeepFocusPresetId": "preset.paper_calm_eink",
      "p2WorkWindowPresetId": "preset.focus_niagara",
      "p3EveningWindDownPresetId": "preset.paper_dark_amoled",
      "p4FreeTimePresetId": "preset.smart_glass_focus",
      "lockCustomizationDuringFocus": true
    }
  }
}
```

*(Note sur l'exemple ci-dessus : `icons.packPackage` référence n'importe quel pack ADW/Nova installé, par exemple `app.iconpack.smartglass` pour un pack verre ou `app.lawnchair.lawnicons` pour le preset Pixel M3E ; si le pack est absent lors d'un import, `fallbackGenerator` prend le relais automatiquement.)*

### Union Discriminée `canvasSpecific` (Couverture Sans Perte des 4 Presets)

| Discriminant `canvasSpecific.type` | Champs Spécifiques Sérialisés (Kotlin `@Serializable sealed interface`) |
|---|---|
| **`SMART_FREEFORM`** (*Smart Launcher 6 Pro*) | `iconGroups[]` (`id`, `geometry`, `rotateOnPlace`, `bounds`, `apps[]`), `ultraImmersive` (bool) — complété par `grid.subgridSnap`, `grid.allowOverlap`, `widgets[]` (`zOrder`, `cornerRadiusDp`, `fontOverride`), `widgetStacks[]`, `popupWidgets[]` et `dock.items[]` multi-pages. |
| **`NIAGARA_LIST`** (*Focus Niagara*) | `waveRailSide` (`LEFT` / `RIGHT` / `BOTH`), `favorites[]` (5–8 composants), `popupFolders[]` (`anchorComponent`, `label`, `items[]`), `inlineNotifications` (bool), `notificationSummaryHours` (int, défaut `6`), `niagaraButtonAction` (`OPEN_SMART_SEARCH` / `QUICK_PROOF_CAPTURE` / `QUICK_NOTE` / `NONE`). |
| **`PIXEL_GRID`** (*Pixel Material 3 Expressive*) | `atAGlanceEnabled` (bool), `atAGlanceShowObjectives` (bool), `bottomSearchPill` (bool), `drawerPredictiveRow` (bool), `appPairs[]` (`id`, `firstComponent`, `secondComponent`, `label`). |
| **`PAPER_POSTER`** (*Paper / Calm E-Ink*) | `paletteVariant` (`BONE` / `SEPIA` / `DARK_INK`), `newsprintBwFilter` (bool), `posterDepthClockEnabled` (bool, actif sur variante `play`), `posterDepthPhotoUri` (`String?` SAF), `tiles[]` (`id`, `col`, `row`, `spanX`, `spanY`, `tileType`) — complété par `drawer.autoOpenKeyboard`. |

### Référence Exhaustive des Valeurs d'Énumération Autorisées (100 % des Champs Enum)

| Chemin Complet du Champ JSON | Valeurs Autorisées |
|---|---|
| `meta.basePreset` | `FOCUS_NIAGARA`, `SMART_6`, `PIXEL_M3E`, `PAPER_EINK`, `CUSTOM` |
| `themeTokens.colorSource` | `DYNAMIC_WALLPAPER_MONET`, `AMBIENT_SCREEN_ZONE`, `HCT_SEED`, `PAPER_INK`, `AMOLED_BLACK` |
| `themeTokens.darkMode` | `SYSTEM`, `LIGHT`, `DARK`, `AMOLED` |
| `themeTokens.wallpaper.mode` | `IN_APP_SAF_IMAGE`, `SYSTEM_LIVE_BLUR_FALLBACK`, `SOLID_PAPER_MATCH` |
| `themeTokens.surfaceStyle.type` | `SOLID`, `M3_TONAL`, `PAPER_TEXTURE`, `FROSTED_BLUR`, `OPAQUE_GLASS`, `LIQUID_GLASS` |
| `themeTokens.surfaceStyle.performanceMode` | `DEFAULT`, `BALANCED`, `PERFORMANCE`, `OFF_ON_BATTERY_SAVER` *(note : `DEFAULT` remplace l'alias déprécié `ADAPTIVE` de Haze 2)* |
| `themeTokens.typography.*.source` | `BUNDLED_OFL`, `LOCAL_SAF_URI`, `GOOGLE_FONT_PLAY`, `SYSTEM` *(champ `safUri` requis uniquement si `LOCAL_SAF_URI`, sinon `null`)* |
| `themeTokens.icons.visibility` | `ICON_AND_LABEL`, `ICON_ONLY`, `TEXT_ONLY_PAPER`, `MINIMAL_DOTS` |
| `themeTokens.icons.fallbackGenerator.mode` | `ADAPTIVE_MONET`, `MONO_INK`, `ACCENT_TINT`, `GLASS_BADGE` |
| `themeTokens.icons.fallbackGenerator.shapeMask` | Registre complet de 25 formes adaptatives : `SQUIRCLE`, `CIRCLE`, `ROUNDED_SQUARE`, `TEARDROP`, `TEARDROP_FLIP`, `HEXAGON`, `OCTAGON`, `PENTAGON`, `DIAMOND`, `PILL`, `PEBBLE`, `LEAF`, `FLOWER`, `CLOVER_4`, `CLOVER_8`, `ARCH`, `SHIELD`, `EGG`, `OVAL`, `SCALLOP`, `SOFT_BURST`, `SUNNY`, `HEART`, `SLANTED`, `SQUARE` |
| `themeTokens.motion.scheme` | `M3_EXPRESSIVE`, `M3_STANDARD`, `E_INK_INSTANT` |
| `layoutConfig.*.homeCanvasType` | `NIAGARA_LIST`, `SMART_FREEFORM`, `PIXEL_GRID`, `PAPER_POSTER` |
| `layoutConfig.*.widgetStacks[].shape` | `ROUNDED_RECT`, `PILL`, `SQUIRCLE`, `SHARP_PAPER` |
| `layoutConfig.*.dock.surface` | `SOLID`, `M3_TONAL`, `PAPER_TEXTURE`, `FROSTED_BLUR`, `OPAQUE_GLASS`, `LIQUID_GLASS`, `TRANSPARENT` |
| `layoutConfig.*.dock.items[].type` | `APP`, `WIDGET`, `FOLDER`, `SHORTCUT` |
| `layoutConfig.*.pageManager.*` (`left`, `right`, `top`, `bottom`) | `FOCUS_HUB_AGENDA_NOTES`, `APP_DRAWER_CATEGORIZED`, `APP_DRAWER_LIST`, `FILTERED_NOTIFICATIONS`, `SMART_SEARCH`, `EXTRA_WIDGET_PAGE`, `NONE` |
| `layoutConfig.*.drawer.mode` | `WAVE_ALPHABET`, `AUTO_CATEGORIES`, `PREDICTIVE_GRID`, `TEXT_LIST` |
| `layoutConfig.*.drawer.categoryBarPosition` | `BOTTOM`, `LEFT`, `RIGHT`, `SIDE` |
| `layoutConfig.*.gestures.doubleTapEmpty` | `LOCK_SCREEN_ACCESSIBILITY`, `OPEN_SMART_SEARCH`, `QUICK_NOTE`, `QUICK_PROOF_CAPTURE`, `NONE` |
| `layoutConfig.*.gestures.swipeDownCenter` | `OPEN_SMART_SEARCH`, `EXPAND_NOTIFICATIONS`, `OPEN_FILTERED_NOTIFICATIONS`, `QUICK_NOTE`, `NONE` |
| `layoutConfig.*.gestures.twoFingerSwipeUp` | `QUICK_PROOF_CAPTURE`, `OPEN_FOCUS_HUB`, `TOGGLE_FOCUS_PRESET`, `OPEN_STUDIO`, `NONE` |
| `layoutConfig.*.gestures.iconDoubleTapDefault` | `POPUP_WIDGET_OR_SECOND_APP`, `OPEN_APP_INFO`, `QUICK_PROOF_CAPTURE`, `NONE` |
| `layoutConfig.*.gestures.iconSwipeRight` | `OPEN_POPUP_FOLDER`, `OPEN_POPUP_WIDGET`, `OPEN_SECOND_APP`, `NONE` |
| `layoutConfig.*.canvasSpecific.type` | `SMART_FREEFORM`, `NIAGARA_LIST`, `PIXEL_GRID`, `PAPER_POSTER` |
| `layoutConfig.*.canvasSpecific.iconGroups[].geometry` | `FLOWER`, `HONEYCOMB`, `ARCH`, `GRID` |
| `layoutConfig.*.canvasSpecific.waveRailSide` | `LEFT`, `RIGHT`, `BOTH` |
| `layoutConfig.*.canvasSpecific.niagaraButtonAction` | `OPEN_SMART_SEARCH`, `QUICK_PROOF_CAPTURE`, `QUICK_NOTE`, `NONE` |
| `layoutConfig.*.canvasSpecific.paletteVariant` | `BONE`, `SEPIA`, `DARK_INK` |
| `layoutConfig.*.canvasSpecific.tiles[].tileType` | `CLOCK_POSTER`, `GOAL_COUNTDOWN`, `AGENDA_NEXT`, `NOTES_CHECKLIST`, `BATTERY_5_STEP`, `APP_SHORTCUT`, `BLANK_WHITESPACE` |

---

## 6. Pipelines Techniques Clés, Performances GPU & Ergonomie Anti-Procrastination

### 6.1 Pipeline Packs d'Icônes & Générateur Procédural 100 % Couverture
1. **Découverte standard** : interroge `PackageManager.queryIntentActivities()` sur les intents `org.adw.launcher.THEMES`, `com.novalauncher.THEME`, `com.gau.go.launcherex.theme`, `com.anddoes.launcher.THEME` (compatibilité universelle avec des milliers de packs, dont [`Lawnicons`](https://github.com/LawnchairLauncher/lawnicons) et les packs [`Blueprint`](https://github.com/jahirfiquitiva/Blueprint)).
2. **Parsing & Cache** : lit `res/xml/appfilter.xml` (repli `assets/appfilter.xml`) pour `<item component="ComponentInfo{pkg/cls}" drawable="..."/>`, `<calendar prefix="..."/>`, raccourcis mots-clés (`:PHONE`, `:SMS`, `:CAMERA`, `:BROWSER`, `:CLOCK`, `:CALENDAR`), masques de repli (`<iconback>`, `<iconmask>`, `<iconupon>`, `<scale>`) et `grayscale_icon_map.xml`. Le résultat est mis en cache dans un cache disque dédié indexé par `(packPackage, versionCode)` (hors tables métier Room).
3. **Générateur Procédural Runtime (100 % des apps stylisées)** : pour toute application absente du pack (ou en mode *Paper Ink* / *Monet*), extrait la couche monochrome de `AdaptiveIconDrawable` (API 33+) ou la silhouette de premier plan, applique le `shapeMask` actif (25 formes adaptatives énumérées ci-dessus) et teinte via des tons HCT à contraste WCAG garanti — éliminant définitivement les icônes disparates.

### 6.2 Hébergement Robuste des Widgets (`AppWidgetHostView` dans Compose)
- **Cycle de vie strict** : singleton [`AppWidgetHost`](https://developer.android.com/reference/kotlin/android/appwidget/AppWidgetHost) à ID fixe (`startListening()` dans `onStart`, `stopListening()` dans `onStop`) ; suppression impérative via `deleteAppWidgetId()` si l'utilisateur annule `ACTION_APPWIDGET_BIND` ou `ACTION_APPWIDGET_CONFIGURE` ([Guide Widget Host](https://developer.android.com/develop/ui/views/appwidgets/host)).
- **Arbitrage Tactile & Widget Stacks** : sous-classe `InterceptingAppWidgetHostView` distinguant l'appui long (édition/redimensionnement), le balayage horizontal (navigation dans le `HorizontalPager` d'un **Widget Stack**) et le défilement vertical interne du widget ; appel dynamique à `updateAppWidgetSize()` lors de tout redimensionnement et `setColorResources()` (Android 12+) pour la coloration dynamique.
- **Quarantaine de Crash (leçon [`Kvaesitso#1692`](https://github.com/MM2-0/Kvaesitso/issues/1692))** : chaque `AppWidgetHostView` est isolé dans un conteneur *error-boundary*. Si un `RemoteViews` tiers lève une exception d'inflation, l'`appWidgetId` fautif est mis en quarantaine (carte *« Widget en erreur — Recharger / Retirer »*) sans jamais faire planter le lanceur.
- **Popup Widgets Paresseux** : gonflés uniquement à l'ouverture de la `ModalBottomSheet` ou du `Popup` ancré, maintenant une empreinte RAM quasi nulle au repos.

### 6.3 Auto-Catégorisation Intelligente + Multi-Tags Partagés (Tiroir ↔ Bloqueur)
Fusionne les **Auto-Catégories** de Smart Launcher (`ApplicationInfo.category` API 26+ : `CATEGORY_SOCIAL`, `CATEGORY_GAME`, `CATEGORY_PRODUCTIVITY`, `CATEGORY_AUDIO`, `CATEGORY_VIDEO`, `CATEGORY_MAPS`, `CATEGORY_NEWS` + table heuristique offline pour apps non classées) et les **Multi-Tags** de Kvaesitso (`#DeepWork`, `#Distraction`, `#ProofTools`, `#Loisirs`), persistés dans l'entité Room **`AppTagMapping`** (`(pkgName, userSerial)`). **Bénéfice majeur** : classer une application dans `#Distraction` organise à la fois le Tiroir d'Apps **et** l'inclut instantanément dans les règles de blocage Lancement + VPN !

### 6.4 Stratégie Fond d'Écran Android 14+, Budget GPU Haze 2, Polices Hors-Ligne & Limites Quickstep
- **Stratégie Fond d'Écran Duale Android 14+ & Budget GPU Haze 2 ([`chrisbanes/haze`](https://github.com/chrisbanes/haze), [docs 2.2.0](https://chrisbanes.github.io/haze/2.2.0/blur/usage/), [docs 2.3.0](https://chrisbanes.github.io/haze/2.3.0/))** :
  - *Contrainte Android 14+ vérifiée* : Haze 2 (`Modifier.hazeBlur` / `Modifier.hazeGlass`, `RenderEffect` API 31+, réfraction AGSL API 33+) ne peut flouter que des couches **appartenant à la même fenêtre Compose** (il ne capture pas un fond d'écran animé système derrière une Activity transparente), et `WallpaperManager.getDrawable()` lève **`SecurityException`** dès Android 14 sans `MANAGE_EXTERNAL_STORAGE` (interdit sur Play pour un lanceur).
  - *Voie 1 — Fond d'Écran In-App SAF / Photo Picker (Défaut recommandé, zéro permission stockage)* : l'image choisie via Photo Picker / SAF est dessinée directement dans la fenêtre Compose en tant que **`Modifier.hazeSource`** — débloquant 100 % du Frosted / Opaque / Liquid Glass Haze 2 et le fond pré-flouté du tiroir scrollable sur Android 11–16+ !
  - *Voie 2 — Repli Fond d'Écran Système Live* : lorsque l'utilisateur conserve un fond animé système, le moteur bascule automatiquement sur le flou natif de fenêtre Android 12+ (**`Window.setBackgroundBlurRadius()`** / `FLAG_BLUR_BEHIND`) couplé aux voiles chromatiques de **`WallpaperManager.getWallpaperColors()`** (option `MANAGE_EXTERNAL_STORAGE` strictement opt-in sur variante `foss` si capture de fond statique système souhaitée).
  - *Versions & Performance* : utiliser **`HazePerformanceMode.Default`** (`Balanced`, qui remplace l'alias déprécié `Adaptive`), couper automatiquement le flou en Économie d'énergie / Batterie < 10 % / Transparence réduite / Preset *Paper*, et **épingler Haze `2.2.0` sur `compileSdk = 36`** (ou monter à `compileSdk = 37+` pour **Haze `2.3.0`** qui requiert `compileSdk 37.1`).
- **Polices 100 % Hors-Ligne (`foss`) & Isolation de Profondeur *Paper*** :
  - Les **9 polices SIL OFL** des 4 presets (`Inter`, `Inter Tight`, `Plus Jakarta Sans`, `Josefin Sans`, `Space Grotesk`, `Bebas Neue`, `Fraunces`, `Newsreader`, `JetBrains Mono`) sont **embarquées directement dans `res/font/`** — fonctionnant à 100 % hors-ligne et sur appareils dé-Googlisés / F-Droid sans dépendre de `com.google.android.gms.fonts` (`ui-text-google-fonts:1.13.1` reste strictement optionnel sur la variante `play`, en complément de l'import SAF `.ttf`/`.otf`).
  - L'effet *Profondeur Horloge* de *Paper* (ML Kit Subject Segmentation) est **isolé sur la variante `play`** (désactivé ou modèle ouvert en `foss`, à l'identique d'`OcrEngine`).
- **UX Réglages à 2 Niveaux (Anti-« Procrastination par Customisation »)** :
  - *Niveau 1 (Rapide)* : choix d'un des 4 Presets en 1 clic + association aux créneaux Focus.
  - *Niveau 2 (Studio Avancé)* : éditeur granulaire de tokens, grilles, gestes et polices — **verrouillable par biométrie / PIN pendant les blocs de Focus** (`lockCustomizationDuringFocus: true`, pattern `mLauncher`) pour empêcher l'utilisateur de passer 45 minutes à ajuster ses icônes au lieu de travailler.
- **Limites Plateforme Quickstep / Navigation Gestuelle** : sur **Android 11–16** non rooté (`minSdk = 30` recommandé, repli API 29 / Android 10), l'écran des Récents et l'animation de fermeture d'application appartiennent au lanceur système OEM (`Quickstep`, [doc Lawnchair](https://docs.lawnchair.app/troubleshooting/gesture-navigation-issues)). Contremesures : **« Match Wallpaper »** (zéro flash visuel au retour Accueil), **Predictive Back** natif dans tous les écrans internes, zéro recomposition superflue sur `onNewIntent()`, et documentation claire du repli navigation 3 boutons sur HyperOS / ColorOS si nécessaire.

---

> **Suite du Plan** : [Dossier 05 — Feuille de Route Détaillée, Validation Technique, Registre des Risques & Catalogue des Ressources Web Vérifiées →](05_roadmap_risques_et_ressources_web.md)
