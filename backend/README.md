# Geopeople Backend

Backend local sans Docker : API Spring Boot (Kotlin) avec base H2 embarquee.

## Prerequis

- Java 25

## Lancement simple

```bash
./dev-up.sh
```

La base H2 est initialisee automatiquement au demarrage (schema + seeds).

## Si tu veux le faire a la main

```bash
cd api
./gradlew bootRun
```

## App Android

1. Lancer le backend (`./dev-up.sh`)
2. Telephone + PC sur le **meme Wi-Fi**
3. Run depuis Android Studio — l'IP du PC de dev est detectee au build (Mac, Windows, Linux)

Emulateur : `10.0.2.2` a l'execution, rien a configurer.

Si ton IP Wi-Fi change : relance un build (Run).

## Verification

```bash
curl http://localhost:8080/api/health
```

Reponse attendue :

```json
{"status":"ok"}
```

## Endpoints

Lecture :

- `GET /api/health`
- `GET /api/personnages`
- `GET /api/personnages/{id}/lieux`
- `GET /api/cartes/all`
- `GET /api/cartes/proches?lat=<lat>&lon=<lon>&rayon=<metres>`
- `GET /api/cartes/{id}`

Joueurs et capture :

- `POST /api/joueurs` (creation : pseudo + email, sans authentification)
- `GET /api/joueurs/{id}`
- `GET /api/joueurs/{id}/cartes` (inventaire)
- `PATCH /api/joueurs/{id}/position`
- `POST /api/cartes/{id}/capture` (body `{"joueurId": <id>}`)

Exemple :

```bash
curl "http://localhost:8080/api/cartes/proches?lat=48.8566&lon=2.3522&rayon=1000"
```

## Persistance

- Base H2 **fichier** : `api/data/geopeople.mv.db` (JDBC `jdbc:h2:file:./data/geopeople`).
- Les donnees survivent aux redemarrages. Les seeds (personnages, cartes) ne sont charges qu'une fois, si la base est vide.
- Les positions des joueurs sont en memoire uniquement (RGPD), jamais sur disque.

## Depannage rapide

- **Port 8080 occupe** : arreter le process en conflit ou changer `server.port` dans `api/src/main/resources/application.yml`.
  - Linux : `fuser -k 8080/tcp` ou `pkill -f bootRun`
- **Linux : `Database may be already in use` / `The file is locked`** (probleme OS H2, pas le port 8080) :
  - Sur Linux, H2 verrouille le fichier `.mv.db` differemment de macOS ; un crash laisse souvent un `.lock.db`.
  - `./dev-up.sh` supprime ces verrous et lance Gradle avec `--no-daemon`.
  - JDBC : `FILE_LOCK=FS` dans `application.yml` (verrou OS compatible Linux).
  - Manuel : `rm -f api/data/geopeople.lock.db api/data/geopeople.mv.db.lock.db` puis `./dev-up.sh`.
- **Warnings Java 25 / Gradle** (`restricted method`, `--enable-native-access`) : bruit sans gravite ; Java 21 LTS est plus stable si besoin.
- **Repartir d'une base vierge** : supprimer le fichier puis redemarrer (`rm -f api/data/geopeople.mv.db && ./dev-up.sh`).
- **Consulter la base** : ouvrir `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/geopeople`, user `sa`, mot de passe vide).

## Structure utile

- `api/src/main/resources/db/schema-h2.sql` : schema H2
- `api/src/main/resources/db/seed_personnages-h2.sql` : personnages et lieux
- `api/src/main/resources/db/seed_cartes-h2.sql` : cartes de jeu
- `api/` : application Spring Boot
