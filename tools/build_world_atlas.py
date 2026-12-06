#!/usr/bin/env python3
"""Build the compact world atlas used by the Mailventure map.

Source: Natural Earth 1:110m Admin 0 Countries (public domain).
https://www.naturalearthdata.com/

The script downloads the GeoJSON, simplifies the coastlines for a hand-drawn
atlas, unwraps rings across the antimeridian and writes a small JSON file that
the shared Compose code can read without shipping a full GIS stack.

Run from the repository root:

    python3 tools/build_world_atlas.py
"""

from __future__ import annotations

import json
import math
import subprocess
import sys
import urllib.request
from pathlib import Path

SOURCE_URL = (
    "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/"
    "master/geojson/ne_110m_admin_0_countries.geojson"
)
OUTPUT = Path("shared/src/commonMain/composeResources/files/world_atlas.json")
TOLERANCE_DEGREES = 0.18
MIN_RING_AREA = 0.08  # square degrees; drops specks that cannot be seen
ROUND_TO = 2


def ring_area(points: list[tuple[float, float]]) -> float:
    if len(points) < 3:
        return 0.0
    total = 0.0
    for index, (x1, y1) in enumerate(points):
        x2, y2 = points[(index + 1) % len(points)]
        total += x1 * y2 - x2 * y1
    return abs(total) / 2.0


def perpendicular_distance(
    point: tuple[float, float],
    start: tuple[float, float],
    end: tuple[float, float],
) -> float:
    px, py = point
    ax, ay = start
    bx, by = end
    dx, dy = bx - ax, by - ay
    if dx == 0.0 and dy == 0.0:
        return math.hypot(px - ax, py - ay)
    t = ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)
    t = max(0.0, min(1.0, t))
    return math.hypot(px - (ax + t * dx), py - (ay + t * dy))


def simplify(points: list[tuple[float, float]], tolerance: float) -> list[tuple[float, float]]:
    """Douglas-Peucker simplification that keeps the ring closed."""
    if len(points) <= 4:
        return points

    closed = points + [points[0]]
    keep = [False] * len(closed)
    keep[0] = keep[-1] = True
    stack = [(0, len(closed) - 1)]
    while stack:
        start, end = stack.pop()
        if end <= start + 1:
            continue
        farthest = -1.0
        index = -1
        for candidate in range(start + 1, end):
            distance = perpendicular_distance(closed[candidate], closed[start], closed[end])
            if distance > farthest:
                farthest = distance
                index = candidate
        if farthest > tolerance and index != -1:
            keep[index] = True
            stack.append((start, index))
            stack.append((index, end))

    result = [closed[i] for i in range(len(closed) - 1) if keep[i]]
    if len(result) < 3:
        return points
    return result


def unwrap_ring(points: list[tuple[float, float]]) -> list[tuple[float, float]]:
    """Make longitudes continuous so a ring never jumps across the seam."""
    result: list[tuple[float, float]] = []
    previous = points[0][0]
    for longitude, latitude in points:
        while longitude - previous > 180.0:
            longitude -= 360.0
        while longitude - previous < -180.0:
            longitude += 360.0
        result.append((longitude, latitude))
        previous = longitude
    return result


def rings_for_feature(feature: dict) -> list[list[tuple[float, float]]]:
    geometry = feature.get("geometry") or {}
    if geometry.get("type") == "Polygon":
        polygons = [geometry.get("coordinates", [])]
    elif geometry.get("type") == "MultiPolygon":
        polygons = geometry.get("coordinates", [])
    else:
        return []

    rings: list[list[tuple[float, float]]] = []
    for polygon in polygons:
        for ring in polygon:
            raw = [(float(x), float(y)) for x, y in ring]
            if len(raw) < 4:
                continue
            simplified = simplify(raw, TOLERANCE_DEGREES)
            if ring_area(simplified) < MIN_RING_AREA:
                continue
            unwrapped = unwrap_ring(simplified)
            rings.append(
                [(round(x, ROUND_TO), round(y, ROUND_TO)) for x, y in unwrapped]
            )
    return rings


def label_point(feature: dict, rings: list[list[tuple[float, float]]]) -> tuple[float, float]:
    properties = feature.get("properties") or {}
    longitude = properties.get("LABEL_X")
    latitude = properties.get("LABEL_Y")
    if longitude is not None and latitude is not None:
        return float(longitude), float(latitude)

    # Fallback: average of the largest ring.
    if not rings:
        return 0.0, 0.0
    largest = max(rings, key=lambda ring: ring_area([tuple(p) for p in ring]))
    return (
        sum(point[0] for point in largest) / len(largest),
        sum(point[1] for point in largest) / len(largest),
    )


def load_collection() -> dict:
    """Read a source GeoJSON, downloading it with curl when needed.

    Python on macOS often lacks the system CA bundle, while curl uses the
    Keychain, so curl is the more reliable downloader here.
    """
    if len(sys.argv) > 1:
        return json.loads(Path(sys.argv[1]).read_text())

    try:
        with urllib.request.urlopen(SOURCE_URL, timeout=90) as response:
            return json.load(response)
    except Exception as error:  # noqa: BLE001 - fall back to the platform curl
        print(f"urllib failed ({error}); retrying with curl")
        result = subprocess.run(
            ["curl", "-sL", "--max-time", "90", SOURCE_URL],
            check=True,
            capture_output=True,
            text=True,
        )
        return json.loads(result.stdout)


def main() -> None:
    print(f"Reading {SOURCE_URL}")
    collection = load_collection()

    countries = []
    total_points = 0
    for feature in collection.get("features", []):
        properties = feature.get("properties") or {}
        name = properties.get("NAME_LONG") or properties.get("NAME") or properties.get("ADMIN")
        if not name:
            continue
        rings = rings_for_feature(feature)
        if not rings:
            continue
        longitude, latitude = label_point(feature, rings)
        rank = int(properties.get("LABELRANK") or 6)
        flat_rings = []
        for ring in rings:
            flat: list[float] = []
            for x, y in ring:
                flat.append(x)
                flat.append(y)
            flat_rings.append(flat)
            total_points += len(ring)
        countries.append(
            {
                "n": name,
                "lx": round(longitude, 2),
                "ly": round(latitude, 2),
                "r": rank,
                "p": flat_rings,
            }
        )

    countries.sort(key=lambda item: item["n"])
    payload = {"source": "Natural Earth 1:110m Admin 0 Countries (public domain)", "countries": countries}
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(payload, separators=(",", ":"), ensure_ascii=False))
    size = OUTPUT.stat().st_size
    print(f"Wrote {OUTPUT} with {len(countries)} countries, {total_points} points, {size / 1024:.0f} KiB")


if __name__ == "__main__":
    main()
