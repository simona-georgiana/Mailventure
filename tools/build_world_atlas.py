#!/usr/bin/env python3
"""Build the compact world atlas used by the Mailventure map.

Sources: Natural Earth 1:50m Admin 0 Countries and 1:50m Coastline (public
domain). https://www.naturalearthdata.com/

The script downloads both GeoJSON layers, simplifies them for a hand-drawn
atlas, unwraps them across the antimeridian and writes one small JSON file that
the shared Compose code can read without shipping a full GIS stack. Countries
and coastlines are kept apart so the renderer can draw a darker coastal edge
and a lighter inland border.

Run from the repository root:

    python3 tools/build_world_atlas.py

Local GeoJSON files can also be supplied:

    python3 tools/build_world_atlas.py countries.geojson coastline.geojson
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
    "master/geojson/ne_50m_admin_0_countries.geojson"
)
COASTLINE_URL = (
    "https://raw.githubusercontent.com/nvkelso/natural-earth-vector/"
    "master/geojson/ne_50m_coastline.geojson"
)
OUTPUT = Path("shared/src/commonMain/composeResources/files/world_atlas.json")
# 0.05 degrees is roughly 5 km at the equator: dense enough for the maximum
# in-app zoom while keeping the bundled atlas reasonably small.
TOLERANCE_DEGREES = 0.05
# The coastline is a separate stroked layer, so it can be slightly coarser
# without looking blocky; this keeps the duplicated geometry affordable.
COASTLINE_TOLERANCE_DEGREES = 0.08
MIN_RING_AREA = 0.02  # square degrees; drops specks that cannot be seen
ROUND_TO = 3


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


def lines_for_feature(feature: dict) -> list[list[tuple[float, float]]]:
    """Simplify one LineString/MultiLineString coastline feature."""
    geometry = feature.get("geometry") or {}
    if geometry.get("type") == "LineString":
        lines = [geometry.get("coordinates", [])]
    elif geometry.get("type") == "MultiLineString":
        lines = geometry.get("coordinates", [])
    else:
        return []

    result: list[list[tuple[float, float]]] = []
    for line in lines:
        raw = [(float(x), float(y)) for x, y in line]
        if len(raw) < 2:
            continue
        simplified = simplify(raw, COASTLINE_TOLERANCE_DEGREES)
        if len(simplified) < 2:
            continue
        unwrapped = unwrap_ring(simplified)
        result.append(
            [(round(x, ROUND_TO), round(y, ROUND_TO)) for x, y in unwrapped]
        )
    return result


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


def load_collection(source_url: str, local_path: str | None) -> dict:
    """Read a source GeoJSON, downloading it with curl when needed.

    Python on macOS often lacks the system CA bundle, while curl uses the
    Keychain, so curl is the more reliable downloader here.
    """
    if local_path:
        return json.loads(Path(local_path).read_text())

    try:
        with urllib.request.urlopen(source_url, timeout=90) as response:
            return json.load(response)
    except Exception as error:  # noqa: BLE001 - fall back to the platform curl
        print(f"urllib failed ({error}); retrying with curl")
        result = subprocess.run(
            ["curl", "-sL", "--max-time", "90", source_url],
            check=True,
            capture_output=True,
            text=True,
        )
        return json.loads(result.stdout)


def main() -> None:
    country_path = sys.argv[1] if len(sys.argv) > 1 else None
    coastline_path = sys.argv[2] if len(sys.argv) > 2 else None

    print(f"Reading {SOURCE_URL}")
    collection = load_collection(SOURCE_URL, country_path)

    countries = []
    total_points = 0
    for feature in collection.get("features", []):
        properties = feature.get("properties") or {}
        # NAME is the short cartographic name ("Russia", "United States"),
        # which reads better on a map than NAME_LONG/ADMIN.
        name = properties.get("NAME") or properties.get("NAME_LONG") or properties.get("ADMIN")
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

    print(f"Reading {COASTLINE_URL}")
    coastline_collection = load_collection(COASTLINE_URL, coastline_path)
    coastlines = []
    coastline_points = 0
    for feature in coastline_collection.get("features", []):
        for line in lines_for_feature(feature):
            flat: list[float] = []
            for x, y in line:
                flat.append(x)
                flat.append(y)
            coastlines.append(flat)
            coastline_points += len(line)

    payload = {
        "source": "Natural Earth 1:50m Admin 0 Countries and Coastline (public domain)",
        "countries": countries,
        "coastlines": coastlines,
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(payload, separators=(",", ":"), ensure_ascii=False))
    size = OUTPUT.stat().st_size
    print(
        f"Wrote {OUTPUT} with {len(countries)} countries ({total_points} points), "
        f"{len(coastlines)} coastlines ({coastline_points} points), "
        f"{size / 1024:.0f} KiB"
    )


if __name__ == "__main__":
    main()
