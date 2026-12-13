"""Пакет обробки даних туристичних маршрутів (ЛР № 6, Варіант 26)."""

from kzp_lab06.analysis import (
    DEFAULT_DIFFICULTY_THRESHOLD,
    analyze_routes,
    filter_by_difficulty,
    length_by_kind,
    summarize_routes,
    unique_kinds,
)
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records

__all__ = [
    "DEFAULT_DIFFICULTY_THRESHOLD",
    "DataError",
    "analyze_routes",
    "filter_by_difficulty",
    "length_by_kind",
    "load_records",
    "summarize_routes",
    "unique_kinds",
]
