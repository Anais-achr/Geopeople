# Checklist routes

## 1) Deja en place

- `GET /api/health`
- `GET /api/personnages`
- `GET /api/personnages/{id}/lieux`
- `GET /api/cartes/all`
- `GET /api/cartes/proches?lat=&lon=&rayon=`
- `GET /api/cartes/{id}s`

## 2) A faire en priorite

- `POST /api/joueurs` (creation compte joueur : pseudo + email, sans authentification)
- `GET /api/joueurs/{joueurId}` (profil joueur)
- `PATCH /api/joueurs/{joueurId}/position` (mise a jour localisation)
- `GET /api/joueurs/{joueurId}/cartes` (inventaire)
- `POST /api/cartes/{carteId}/tentatives-capture` (enregistrer tentative mini-jeu + verrou si echec)
- `POST /api/cartes/{carteId}/capture` (si mini-jeu reussi: attribuer la carte au joueur, maj statut et ajout inventaire)
- `GET /api/cartes/{carteId}/historique` (historique de possession)

## 3) Score et competition

- `GET /api/joueurs/{joueurId}/collections`
- `GET /api/joueurs/{joueurId}/score`
- `GET /api/classement`

## 4) Rencontre et echange de cartes

- `PATCH /api/joueurs/{joueurId}/decouvrable` (activation + duree)
- `GET /api/joueurs/proches?lat=&lon=&rayon=`
- `POST /api/echanges` (proposer un echange)
- `POST /api/echanges/{echangeId}/accepter`
- `POST /api/echanges/{echangeId}/refuser`

## 5) RGPD et compte

- `GET /api/joueurs/{joueurId}/export` (export des donnees utilisateur)
- `DELETE /api/joueurs/{joueurId}` (suppression compte)

