INSERT INTO carte (id_personnage, id_lieu, latitude, longitude, puissance, statut)
SELECT
    pl.id_personnage,
    pl.id_lieu,
    l.latitude
        + (
            ((ABS(RANDOM()) / 9223372036854775807.0) - 0.5) * 2.0
            * CASE WHEN l.est_zone THEN 0.18 ELSE 0.0045 END
        ),
    l.longitude
        + (
            ((ABS(RANDOM()) / 9223372036854775807.0) - 0.5) * 2.0
            * CASE WHEN l.est_zone THEN 0.18 ELSE 0.0045 END
        ),
    ROUND(0.1 + (ABS(RANDOM()) / 9223372036854775807.0) * 9.9, 2),
    'disponible'
FROM personnage_lieu pl
JOIN lieu l ON l.id = pl.id_lieu;

DELETE FROM carte_geo_index;

INSERT INTO carte_geo_index(id, min_lat, max_lat, min_lon, max_lon)
SELECT id, latitude, latitude, longitude, longitude
FROM carte;
