# API Spring Boot

Guide complet au niveau projet : `../README.md`.
Demarrage one-shot depuis la racine : `../dev-up.sh`.

## Prerequis

- Java 25 (`java -version`)
- Aucun PostgreSQL requis (H2 embarquee)

## Lancer l'API simplement

Depuis la racine du projet :

```bash
./dev-up.sh
```

Ou depuis ce dossier (`api/`) :

```bash
./gradlew bootRun
```

## Variables BDD (optionnel)

Aucune variable requise.

## Route de verif

```bash
curl http://localhost:8080/api/health
```

## Endpoints

- `GET /api/health`
- `GET /api/personnages`
- `GET /api/personnages/{id}/lieux`
- `GET /api/cartes/all`
- `GET /api/cartes/proches?lat=<lat>&lon=<lon>&rayon=<metres>`
- `GET /api/cartes/{id}`
- `POST /api/joueurs` (pseudo + email)
- `GET /api/joueurs/{id}`
- `GET /api/joueurs/{id}/cartes`
- `PATCH /api/joueurs/{id}/position`
- `POST /api/cartes/{id}/capture`

Liste complete et statut d'avancement : `../ROUTES_CHECKLIST.md`.

## Outils utiles

- Swagger UI : `http://localhost:8080/swagger-ui/index.html`
- H2 Console : `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:file:./data/geopeople`)
