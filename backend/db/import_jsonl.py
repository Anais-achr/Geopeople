#!/usr/bin/env python3
"""
Convertit un fichier people-places.jsonl en seed SQL H2.

Usage:
  python3 db/import_jsonl.py
  python3 db/import_jsonl.py --input ~/Downloads/people-places.jsonl \
      --output api/src/main/resources/db/seed_personnages-h2.sql
  python3 db/import_jsonl.py --limit 50000
"""

from __future__ import annotations

import argparse
import json
from collections import OrderedDict
from pathlib import Path


REPO_ROOT = Path(__file__).resolve().parent.parent


def resolve_cli_path(raw_path: str) -> Path:
    path = Path(raw_path).expanduser()
    if not path.is_absolute():
        path = REPO_ROOT / path
    return path.resolve()


def sql_str(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"


def pick_name(obj: dict, fallback: str) -> str:
    name_obj = obj.get("name")
    if isinstance(name_obj, dict):
        return (
            (name_obj.get("fr") or "").strip()
            or (name_obj.get("en") or "").strip()
            or fallback
        )
    if isinstance(name_obj, str):
        return name_obj.strip() or fallback
    return fallback


def split_name(full_name: str, fallback: str) -> tuple[str | None, str]:
    parts = full_name.strip().split()
    if not parts:
        return None, fallback
    if len(parts) == 1:
        return None, parts[0]
    return parts[0], " ".join(parts[1:])


def normalize_type_lien(relation: dict, relation_id: int | None) -> str:
    text = " ".join(
        [
            str((relation.get("fr") if isinstance(relation, dict) else "") or ""),
            str((relation.get("en") if isinstance(relation, dict) else "") or ""),
        ]
    ).lower()

    if "naissance" in text or "birth" in text:
        return "naissance"
    if "deces" in text or "décès" in text or "death" in text:
        return "deces"
    if "residence" in text or "résidence" in text or "residence" in text:
        return "residence"
    if "travail" in text or "work" in text or "employer" in text:
        return "travail"
    if "sepulture" in text or "sépulture" in text or "burial" in text or "grave" in text:
        return "sepulture"
    if "scolarit" in text or "education" in text or "school" in text or "university" in text or "educated" in text:
        return "scolarite"

    if relation_id is not None:
        return f"rel_{relation_id}"
    return "autre"


def write_values_insert(
    out_file,
    table_sql: str,
    rows_sql: list[str],
    chunk_size: int = 2000,
) -> None:
    if not rows_sql:
        return
    for i in range(0, len(rows_sql), chunk_size):
        chunk = rows_sql[i : i + chunk_size]
        out_file.write(f"{table_sql}\n")
        out_file.write(",\n".join(chunk))
        out_file.write(";\n\n")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--input",
        default="db/people-places.jsonl",
        help="Chemin du fichier JSONL source",
    )
    parser.add_argument(
        "--output",
        default="api/src/main/resources/db/seed_personnages-h2.sql",
        help="Chemin du fichier SQL de sortie",
    )
    parser.add_argument(
        "--limit",
        type=int,
        default=0,
        help="Limite du nombre de lignes source a lire (0 = pas de limite)",
    )
    parser.add_argument(
        "--progress-every",
        type=int,
        default=50000,
        help="Afficher la progression toutes les N lignes",
    )
    args = parser.parse_args()

    source = resolve_cli_path(args.input)
    output = resolve_cli_path(args.output)
    output.parent.mkdir(parents=True, exist_ok=True)

    if not source.exists():
        raise FileNotFoundError(f"Fichier introuvable: {source}")

    persons: "OrderedDict[str, tuple[str | None, str]]" = OrderedDict()
    places: "OrderedDict[str, tuple[str, float, float, bool]]" = OrderedDict()
    links: set[tuple[str, str, str]] = set()

    read_lines = 0
    skipped_invalid_json = 0
    skipped_no_location = 0

    with source.open("r", encoding="utf-8", errors="replace") as f:
        for line in f:
            line = line.strip()
            if not line:
                continue
            read_lines += 1
            if args.limit and read_lines > args.limit:
                break

            try:
                obj = json.loads(line)
            except json.JSONDecodeError:
                skipped_invalid_json += 1
                continue

            person_id = obj.get("id")
            if person_id is None:
                continue

            person_wiki = f"P-{person_id}"
            person_name = pick_name(obj, person_wiki)
            prenom, nom = split_name(person_name, person_wiki)
            if person_wiki not in persons:
                persons[person_wiki] = (prenom, nom)

            for place in obj.get("places", []):
                loc = place.get("location")
                if not (isinstance(loc, list) and len(loc) >= 2):
                    skipped_no_location += 1
                    continue
                try:
                    lat = float(loc[0])
                    lon = float(loc[1])
                except (TypeError, ValueError):
                    skipped_no_location += 1
                    continue

                place_id = place.get("id")
                if place_id is None:
                    continue
                place_wiki = f"L-{place_id}"
                place_name = pick_name(place, place_wiki)
                zone = bool(place.get("zone", True))
                if place_wiki not in places:
                    places[place_wiki] = (place_name, lat, lon, zone)

                relation_name = place.get("relation_name", {})
                relation_id = place.get("relation_id")
                try:
                    relation_id_int = int(relation_id) if relation_id is not None else None
                except (TypeError, ValueError):
                    relation_id_int = None
                type_lien = normalize_type_lien(relation_name, relation_id_int)
                links.add((person_wiki, place_wiki, type_lien))

            if args.progress_every and read_lines % args.progress_every == 0:
                print(
                    f"[progress] lines={read_lines} "
                    f"persons={len(persons)} places={len(places)} links={len(links)}"
                )

    person_id_map: dict[str, int] = {}
    place_id_map: dict[str, int] = {}

    person_rows: list[str] = []
    for i, (p_wiki, (prenom, nom)) in enumerate(persons.items(), start=1):
        person_id_map[p_wiki] = i
        prenom_sql = "NULL" if prenom is None else sql_str(prenom)
        person_rows.append(
            f"  ({i}, {sql_str(p_wiki)}, {prenom_sql}, {sql_str(nom)}, NULL, NULL)"
        )

    place_rows: list[str] = []
    for i, (l_wiki, (nom, lat, lon, zone)) in enumerate(places.items(), start=1):
        place_id_map[l_wiki] = i
        place_rows.append(
            f"  ({i}, {sql_str(l_wiki)}, {sql_str(nom)}, {lat}, {lon}, {'TRUE' if zone else 'FALSE'})"
        )

    link_rows: list[str] = []
    for p_wiki, l_wiki, type_lien in sorted(links):
        p_id = person_id_map.get(p_wiki)
        l_id = place_id_map.get(l_wiki)
        if p_id is None or l_id is None:
            continue
        link_rows.append(f"  ({p_id}, {l_id}, {sql_str(type_lien)})")

    with output.open("w", encoding="utf-8") as out:
        out.write("-- Genere par db/import_jsonl.py depuis people-places.jsonl\n")
        out.write("-- Ne pas editer a la main: regenerer si le JSONL change.\n\n")
        out.write("DELETE FROM personnage_lieu;\n")
        out.write("DELETE FROM lieu;\n")
        out.write("DELETE FROM personnage;\n\n")

        write_values_insert(
            out,
            "INSERT INTO personnage (id, id_wiki, prenom, nom, date_naissance, date_deces) VALUES",
            person_rows,
        )
        write_values_insert(
            out,
            "INSERT INTO lieu (id, id_wiki, nom, latitude, longitude, est_zone) VALUES",
            place_rows,
        )
        write_values_insert(
            out,
            "INSERT INTO personnage_lieu (id_personnage, id_lieu, type_lien) VALUES",
            link_rows,
        )

        out.write(
            f"-- Stats source: lines={read_lines}, invalid_json={skipped_invalid_json}, "
            f"skipped_no_location={skipped_no_location}\n"
        )

    print(f"Ecrit: {output}")
    print(
        f"Stats: lines={read_lines}, persons={len(person_rows)}, places={len(place_rows)}, "
        f"links={len(link_rows)}, invalid_json={skipped_invalid_json}, skipped_no_location={skipped_no_location}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
