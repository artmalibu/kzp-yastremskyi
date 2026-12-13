"""Завантаження та типізована валідація CSV-даних туристичних маршрутів."""

from __future__ import annotations

import csv
from pathlib import Path

from kzp_lab06.errors import DataError

REQUIRED_FIELDS = ("name", "kind", "length", "elevation", "difficulty", "days")


def _parse_float(raw: str | None, field: str, row_number: int, *, allow_zero: bool) -> float:
    """Перетворює текстове поле на число з плаваючою комою з перевіркою діапазону."""
    if raw is None or not raw.strip():
        raise DataError(f"Рядок {row_number}: порожнє значення поля '{field}'")
    try:
        value = float(raw.strip())
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле '{field}' має бути дійсним числом (отримано {raw!r})"
        ) from error

    if allow_zero and value < 0:
        raise DataError(f"Рядок {row_number}: поле '{field}' не може бути від'ємним")
    if not allow_zero and value <= 0:
        raise DataError(f"Рядок {row_number}: поле '{field}' має бути додатним")
    return value


def _parse_int(raw: str | None, field: str, row_number: int, *, allow_zero: bool) -> int:
    """Перетворює текстове поле на ціле число з перевіркою діапазону."""
    if raw is None or not raw.strip():
        raise DataError(f"Рядок {row_number}: порожнє значення поля '{field}'")
    try:
        value = int(raw.strip())
    except ValueError as error:
        raise DataError(
            f"Рядок {row_number}: поле '{field}' має бути цілим числом (отримано {raw!r})"
        ) from error

    if allow_zero and value < 0:
        raise DataError(f"Рядок {row_number}: поле '{field}' не може бути від'ємним")
    if not allow_zero and value <= 0:
        raise DataError(f"Рядок {row_number}: поле '{field}' має бути додатним")
    return value


def load_records(path: Path) -> list[dict[str, object]]:
    """Читає CSV-файл маршрутів у UTF-8 та повертає список типізованих записів."""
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

            records: list[dict[str, object]] = []
            for row_number, row in enumerate(reader, start=2):
                if None in row:
                    raise DataError(f"Рядок {row_number}: зайві значення без заголовка стовпця")

                name = (row.get("name") or "").strip()
                if not name:
                    raise DataError(f"Рядок {row_number}: поле 'name' не може бути порожнім")

                kind = (row.get("kind") or "").strip().upper()
                if not kind:
                    raise DataError(f"Рядок {row_number}: поле 'kind' не може бути порожнім")

                length = _parse_float(row.get("length"), "length", row_number, allow_zero=False)
                elevation = _parse_int(
                    row.get("elevation"), "elevation", row_number, allow_zero=True
                )
                difficulty = _parse_float(
                    row.get("difficulty"), "difficulty", row_number, allow_zero=False
                )
                if not 1.0 <= difficulty <= 5.0:
                    raise DataError(
                        f"Рядок {row_number}: поле 'difficulty' має бути в межах 1.0..5.0"
                    )

                days = _parse_int(row.get("days"), "days", row_number, allow_zero=False)

                records.append(
                    {
                        "name": name,
                        "kind": kind,
                        "length": length,
                        "elevation": elevation,
                        "difficulty": difficulty,
                        "days": days,
                    }
                )
            return records
    except OSError as error:
        raise DataError(f"Не вдалося відкрити файл '{path}': {error}") from error
