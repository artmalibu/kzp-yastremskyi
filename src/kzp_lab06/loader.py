"""Завантаження CSV-даних та створення екземплярів туристичних маршрутів."""

from __future__ import annotations

import csv
from pathlib import Path

from kzp_lab06.errors import DataError
from kzp_lab06.models import CyclingRoute, HikingRoute, Route

REQUIRED_FIELDS = ("name", "kind", "length", "elevation", "difficulty", "days")


def _parse_float(raw: str | None, field: str, row_number: int) -> float:
    if raw is None or not raw.strip():
        raise DataError(f"Рядок {row_number}: порожнє значення поля '{field}'")
    try:
        return float(raw.strip())
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле '{field}' має бути дійсним числом (отримано {raw!r})"
        ) from error


def _parse_int(raw: str | None, field: str, row_number: int) -> int:
    if raw is None or not raw.strip():
        raise DataError(f"Рядок {row_number}: порожнє значення поля '{field}'")
    try:
        return int(raw.strip())
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле '{field}' має бути цілим числом (отримано {raw!r})"
        ) from error


def build_route(row: dict[str, str], row_number: int) -> Route:
    """Фабрика, яка перетворює один рядок CSV на підтип Route."""
    if None in row:
        raise DataError(f"Рядок {row_number}: зайві значення без заголовка стовпця")

    name = (row.get("name") or "").strip()
    kind = (row.get("kind") or "").strip().upper()
    if not kind:
        raise DataError(f"Рядок {row_number}: поле 'kind' не може бути порожнім")

    length = _parse_float(row.get("length"), "length", row_number)
    elevation = _parse_int(row.get("elevation"), "elevation", row_number)
    difficulty = _parse_float(row.get("difficulty"), "difficulty", row_number)
    days = _parse_int(row.get("days"), "days", row_number)

    try:
        if kind == "HIKING":
            return HikingRoute(name, length, elevation, difficulty, days)
        if kind == "CYCLING":
            return CyclingRoute(name, length, elevation, difficulty, days)
    except ValueError as error:
        raise DataError(f"Рядок {row_number}: {error}") from error

    raise DataError(f"Рядок {row_number}: невідомий вид маршруту '{kind}'")


def load_records(path: Path) -> list[Route]:
    """Читає CSV-файл маршрутів у UTF-8 та повертає список об'єктів Route."""
    try:
        with path.open("r", encoding="utf-8", newline="") as source:
            reader = csv.DictReader(source)
            if reader.fieldnames is None:
                return []

            normalized_headers = [header.strip() for header in reader.fieldnames]
            if set(normalized_headers) != set(REQUIRED_FIELDS) or len(normalized_headers) != len(
                REQUIRED_FIELDS
            ):
                raise DataError(
                    f"Некоректний заголовок CSV: очікуються стовпці {', '.join(REQUIRED_FIELDS)}"
                )

            return [build_route(row, row_number) for row_number, row in enumerate(reader, start=2)]
    except OSError as error:
        raise DataError(f"Не вдалося відкрити файл '{path}': {error}") from error
