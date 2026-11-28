# GeoPeople

Application Android de géolocalisation permettant de découvrir et capturer des cartes de personnalités historiques liées à des lieux réels. En vous approchant d'un point sur la carte (moins de 50 m), vous déclenchez un mini-jeu : en cas de victoire, la carte rejoint votre inventaire.

## Fonctionnement

1. **Connexion** — création de compte ou connexion (pseudo / email).
2. **Carte** — affichage OpenStreetMap (OSMDroid) avec votre position et les cartes à proximité.
3. **Proximité** — feedback visuel, sonore et vibration lorsque vous entrez dans la zone d'une carte ; déclenchement du mini-jeu sous 50 m.
4. **Mini-jeux** — tirage aléatoire parmi trois jeux :
   - *Téléphone brûlant* — secouer le téléphone sans surchauffer ;
   - *Avelune* — plateforme 2D ;
   - *Dino Dash* — course avec détection de pas.
   - *Memory*  — Jeu de carte
5. **Capture** — victoire : carte ajoutée à l'inventaire et enregistrée côté serveur ; échec ou abandon : verrouillage temporaire de la carte.
6. **Inventaire & collections** — consultation des cartes acquises, regroupement par type, alphabet ou critères biographiques.

### Architecture

| Composant | Technologie | Rôle |
|-----------|-------------|------|
| Application mobile | Kotlin, Jetpack Compose, OSMDroid | Interface, carte, mini-jeux |
| API | Spring Boot (Kotlin), H2 | Personnages, cartes, joueurs, capture |
| Données | Wikidata / Wikipedia | Fiches détaillées des personnalités |

## Prérequis

- **Android** : Android Studio (Giraffe ou plus récent), SDK 36, appareil ou émulateur Android 7.0+ (API 24)
- **Backend** : Java 21 ou 25
- **Réseau** : téléphone et PC sur le même Wi-Fi (appareil physique), ou émulateur Android

## Installation

### 1. Cloner le dépôt

```bash
git clone https://gitlab.com/onybrunella/geopeople.git
cd geopeople
```

### 2. Démarrer le backend

```bash
cd backend
./dev-up.sh
```

Vérification :

```bash
curl http://localhost:8080/api/health
# {"status":"ok"}
```

Documentation détaillée du backend : [`backend/README.md`](backend/README.md).

### 3. Lancer l'application Android

1. Ouvrir le dossier racine `geopeople` dans Android Studio.
2. Synchroniser Gradle.
3. Lancer sur un émulateur ou un téléphone (**Run**).

L'adresse IP du serveur est injectée au build dans `BuildConfig.API_HOST` (détection automatique du réseau local).

## Configuration

### Connexion app ↔ API

| Contexte | Configuration |
|----------|---------------|
| **Émulateur** | Aucune action : l'app utilise `10.0.2.2` (alias de `localhost` sur la machine hôte). |
| **Téléphone (Wi-Fi)** | PC et téléphone sur le **même réseau**. Relancer un build si l'IP du PC change. |
| **Téléphone (USB)** | Optionnel dans `local.properties` à la racine : |

```properties
geopeople.api.host=127.0.0.1
```

Puis activer le redirection de port :

```bash
adb reverse tcp:8080 tcp:8080
```

### Permissions Android

L'application demande la localisation (y compris en arrière-plan pour les alertes de proximité), Internet, notifications, vibration et reconnaissance d'activité (mini-jeu Dino Dash).

### Port du serveur

Par défaut : **8080**. Modifiable dans `backend/api/src/main/resources/application.yml` (`server.port`).

### Mode debug (build debuggable uniquement)

Un panneau de test de proximité permet de simuler une distance sans se déplacer. Il est désactivé automatiquement après un échec ou un abandon de mini-jeu.

## Structure du projet

```
geopeople/
├── app/                 # Application Android (Kotlin / Compose)
├── backend/
│   ├── api/             # API Spring Boot
│   └── dev-up.sh        # Script de démarrage du backend
├── AUTHORS              # Auteurs du projet
└── LICENSE              # Licence MIT
```

## Auteurs

Voir le fichier [`AUTHORS`](AUTHORS).

## Licence

Ce projet est distribué sous licence **MIT** (open source). Voir le fichier [`LICENSE`](LICENSE).
