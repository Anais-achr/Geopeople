PRAGMA foreign_keys = ON;

DROP TABLE IF EXISTS capture;
DROP TABLE IF EXISTS historique_carte;
DROP TABLE IF EXISTS carte_geo_index;
DROP TABLE IF EXISTS carte;
DROP TABLE IF EXISTS joueur;
DROP TABLE IF EXISTS personnage_lieu;
DROP TABLE IF EXISTS lieu;
DROP TABLE IF EXISTS personnage;

CREATE TABLE personnage (
    id INTEGER PRIMARY KEY,
    id_wiki TEXT NOT NULL UNIQUE,
    prenom TEXT,
    nom TEXT NOT NULL,
    date_naissance TEXT,
    date_deces TEXT
);

CREATE TABLE lieu (
    id INTEGER PRIMARY KEY,
    id_wiki TEXT UNIQUE,
    nom TEXT NOT NULL,
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    est_zone INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE personnage_lieu (
    id_personnage INTEGER NOT NULL,
    id_lieu INTEGER NOT NULL,
    type_lien TEXT NOT NULL,
    PRIMARY KEY (id_personnage, id_lieu, type_lien),
    FOREIGN KEY (id_personnage) REFERENCES personnage(id) ON DELETE CASCADE,
    FOREIGN KEY (id_lieu) REFERENCES lieu(id) ON DELETE CASCADE
);

CREATE TABLE joueur (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    pseudo TEXT NOT NULL UNIQUE,
    email TEXT NOT NULL UNIQUE,
    mot_de_passe TEXT,
    score INTEGER NOT NULL DEFAULT 0,
    est_testeur INTEGER NOT NULL DEFAULT 0,
    visible_jusqu_a TEXT,
    message_visible TEXT,
    latitude REAL,
    longitude REAL,
    position_updated_at TEXT
);

CREATE TABLE carte (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_personnage INTEGER NOT NULL,
    id_lieu INTEGER NOT NULL,
    latitude REAL NOT NULL,
    longitude REAL NOT NULL,
    puissance REAL NOT NULL DEFAULT 0,
    date_apparition TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    statut TEXT NOT NULL DEFAULT 'disponible',
    id_joueur INTEGER,
    date_obtention TEXT,
    mode_obtention TEXT,
    CONSTRAINT carte_statut_chk CHECK (statut IN ('disponible', 'capturee', 'retiree')),
    CONSTRAINT un_joueur_par_personnage UNIQUE (id_joueur, id_personnage),
    FOREIGN KEY (id_personnage) REFERENCES personnage(id) ON DELETE CASCADE,
    FOREIGN KEY (id_lieu) REFERENCES lieu(id),
    FOREIGN KEY (id_joueur) REFERENCES joueur(id)
);

CREATE INDEX carte_joueur_idx ON carte(id_joueur);
CREATE INDEX carte_statut_personnage_idx ON carte(statut, id_personnage);

-- Spatial index (R-Tree) for fast bounding-box searches on coordinates.
CREATE VIRTUAL TABLE carte_geo_index USING rtree(
    id,
    min_lat, max_lat,
    min_lon, max_lon
);

CREATE TABLE capture (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_joueur INTEGER NOT NULL,
    id_carte INTEGER NOT NULL,
    code_minijeu TEXT NOT NULL,
    reussi INTEGER NOT NULL,
    date_tentative TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    verrou_jusqu_a TEXT,
    FOREIGN KEY (id_joueur) REFERENCES joueur(id) ON DELETE CASCADE,
    FOREIGN KEY (id_carte) REFERENCES carte(id) ON DELETE CASCADE
);

CREATE TABLE historique_carte (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    id_carte INTEGER NOT NULL,
    id_joueur_avant INTEGER,
    id_joueur_apres INTEGER,
    type_evenement TEXT NOT NULL,
    date_evenement TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT historique_type_chk CHECK (type_evenement IN ('capture', 'echange', 'bataille', 'retour_carte')),
    FOREIGN KEY (id_carte) REFERENCES carte(id) ON DELETE CASCADE,
    FOREIGN KEY (id_joueur_avant) REFERENCES joueur(id) ON DELETE SET NULL,
    FOREIGN KEY (id_joueur_apres) REFERENCES joueur(id) ON DELETE SET NULL
);

CREATE INDEX historique_carte_idx ON historique_carte(id_carte, date_evenement);
