INSERT INTO carte (id_personnage, id_lieu, latitude, longitude, puissance, statut)
SELECT
    pl.id_personnage,
    pl.id_lieu,
    l.latitude
        + (
            (RANDOM() - 0.5) * 2.0
            * CASE WHEN l.est_zone THEN 20000.0 ELSE 500.0 END
            / 111320.0
        ),
    l.longitude
        + (
            (RANDOM() - 0.5) * 2.0
            * CASE WHEN l.est_zone THEN 20000.0 ELSE 500.0 END
            / (111320.0 * COS(RADIANS(l.latitude)))
        ),
    ROUND(0.1 + RANDOM() * 9.9, 2),
    'disponible'
FROM personnage_lieu pl
JOIN lieu l ON l.id = pl.id_lieu;
