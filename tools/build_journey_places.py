#!/usr/bin/env python3
"""Generate the intermediate places used by the journey route planner.

Source: Natural Earth 1:50m Populated Places and 1:110m Admin 0 Countries
(public domain, https://www.naturalearthdata.com/).

The generated Kotlin file is intentionally checked in: the route planner is a
pure shared-domain component, so it must not depend on a UI resource loader.
Run from the repository root:

    python3 tools/build_journey_places.py
"""

from __future__ import annotations

import json
import math
import subprocess
import sys
import urllib.request
from pathlib import Path

PLACES_URL = (
    "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/"
    "master/geojson/ne_50m_populated_places.geojson"
)
COUNTRIES_URL = (
    "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/"
    "master/geojson/ne_110m_admin_0_countries.geojson"
)
OUTPUT = Path("shared/src/commonMain/kotlin/com/mailventure/app/data/JourneyPlaces.kt")
COASTAL_KM = 45.0


def load(url: str, local: str | None) -> dict:
    if local:
        return json.loads(Path(local).read_text())
    try:
        with urllib.request.urlopen(url, timeout=90) as response:
            return json.load(response)
    except Exception as error:  # noqa: BLE001
        print(f"urllib failed ({error}); retrying with curl")
        result = subprocess.run(
            ["curl", "-sL", "--max-time", "90", url],
            check=True,
            capture_output=True,
            text=True,
        )
        return json.loads(result.stdout)


def km_between(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    radius = 6371.0
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    d_phi = math.radians(lat2 - lat1)
    d_lambda = math.radians(lon2 - lon1)
    a = (
        math.sin(d_phi / 2) ** 2
        + math.cos(phi1) * math.cos(phi2) * math.sin(d_lambda / 2) ** 2
    )
    return radius * 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))


def point_segment_km(
    lat: float,
    lon: float,
    lat1: float,
    lon1: float,
    lat2: float,
    lon2: float,
) -> float:
    if abs(lon2 - lon1) > 180:
        return 10_000.0
    scale_x = 111.32 * math.cos(math.radians(lat))
    scale_y = 110.57
    ax, ay = (lon1 - lon) * scale_x, (lat1 - lat) * scale_y
    bx, by = (lon2 - lon) * scale_x, (lat2 - lat) * scale_y
    dx, dy = bx - ax, by - ay
    if dx == 0 and dy == 0:
        return math.hypot(ax, ay)
    t = max(0.0, min(1.0, -(ax * dx + ay * dy) / (dx * dx + dy * dy)))
    return math.hypot(ax + t * dx, ay + t * dy)


def coastline_segments(countries: dict):
    for feature in countries.get("features", []):
        geometry = feature.get("geometry") or {}
        if geometry.get("type") == "Polygon":
            polygons = [geometry.get("coordinates", [])]
        elif geometry.get("type") == "MultiPolygon":
            polygons = geometry.get("coordinates", [])
        else:
            continue
        for polygon in polygons:
            for ring in polygon:
                for index in range(len(ring) - 1):
                    yield ring[index], ring[index + 1]


def is_coastal(lat: float, lon: float, segments) -> bool:
    for (lon1, lat1), (lon2, lat2) in segments:
        if point_segment_km(lat, lon, lat1, lon1, lat2, lon2) < COASTAL_KM:
            return True
    return False


def main() -> None:
    places_path = sys.argv[1] if len(sys.argv) > 1 else None
    countries_path = sys.argv[2] if len(sys.argv) > 2 else None
    places = load(PLACES_URL, places_path)
    countries = load(COUNTRIES_URL, countries_path)
    segments = list(coastline_segments(countries))

    entries = []
    for feature in places.get("features", []):
        properties = feature.get("properties") or {}
        name = properties.get("NAME")
        country = properties.get("ADM0NAME") or properties.get("SOV0NAME")
        coordinates = (feature.get("geometry") or {}).get("coordinates")
        if not name or not country or not coordinates:
            continue
        longitude, latitude = float(coordinates[0]), float(coordinates[1])
        rank = int(properties.get("SCALERANK") or 8)
        population = int(properties.get("POP_MAX") or 0)
        coastal = is_coastal(latitude, longitude, segments)
        entries.append(
            {
                "name": name,
                "country": country,
                "latitude": round(latitude, 4),
                "longitude": round(longitude, 4),
                "coastal": coastal,
                "rank": rank,
                "population": population,
            }
        )

    entries.sort(key=lambda item: (item["rank"], -item["population"], item["name"]))
    lines = [
        "package com.mailventure.app.data",
        "",
        "import com.mailventure.app.domain.RoutePlace",
        "",
        "/**",
        " * Major intermediate places used to shape journeys and name the stops.",
        " *",
        " * Generated from Natural Earth 1:50m Populated Places and 1:110m Admin 0",
        " * Countries (public domain) by `tools/build_journey_places.py`.",
        " * Do not edit this file by hand.",
        " */",
        "object JourneyPlaces {",
        "    val all: List<RoutePlace> = listOf(",
    ]
    for entry in entries:
        lines.append(
            "        RoutePlace("
            f"name = \"{entry['name']}\", "
            f"country = \"{entry['country']}\", "
            f"latitude = {entry['latitude']}, "
            f"longitude = {entry['longitude']}, "
            f"coastal = {str(entry['coastal']).lower()}, "
            f"rank = {entry['rank']}"
            "),"
        )
    lines += ["    )", "}", ""]
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text("\n".join(lines))
    coastal_count = sum(1 for entry in entries if entry["coastal"])
    print(f"Wrote {OUTPUT} with {len(entries)} places ({coastal_count} coastal)")


if __name__ == "__main__":
    main()
