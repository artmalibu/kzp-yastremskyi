"""Інтерфейс командного рядка (CLI) для обробки CSV туристичних маршрутів."""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from kzp_lab06.analysis import DEFAULT_DIFFICULTY_THRESHOLD, analyze_routes
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.reporting import format_report, write_report


def _configure_stdio() -> None:
    """Налаштовує UTF-8 для стандартних потоків виведення та помилок."""
    for stream in (sys.stdout, sys.stderr):
        try:
            stream.reconfigure(encoding="utf-8")
        except (AttributeError, ValueError):
            pass


def main(argv: list[str] | None = None) -> int:
    """Точка входу CLI: читає CSV, виконує аналіз і записує звіт."""
    _configure_stdio()
    parser = argparse.ArgumentParser(
        prog="kzp-lab06",
        description="Обробка CSV туристичних маршрутів (ЛР № 6, Варіант 26)",
    )
    parser.add_argument("input_csv", type=Path, help="Шлях до вхідного CSV-файлу")
    parser.add_argument("output_report", type=Path, help="Шлях до вихідного текстового звіту")
    parser.add_argument(
        "--threshold",
        type=float,
        default=DEFAULT_DIFFICULTY_THRESHOLD,
        help="Поріг складності маршруту (за замовчуванням 3.0)",
    )
    args = parser.parse_args(argv)

    try:
        records = load_records(args.input_csv)
        summary = analyze_routes(records, threshold=args.threshold)
        report_text = format_report(summary)
        write_report(args.output_report, report_text)
    except DataError as error:
        print(f"Помилка даних: {error}", file=sys.stderr)
        return 2

    print(f"Звіт успішно сформовано: {args.output_report}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
