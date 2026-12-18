"""Формування та запис детермінованого текстового звіту в UTF-8."""

from __future__ import annotations

from pathlib import Path
from types import TracebackType
from typing import TextIO

from kzp_lab06.models import RouteSummary


class Utf8ReportWriter:
    """Власний контекстний менеджер для безпечного запису звіту в UTF-8."""

    def __init__(self, path: Path) -> None:
        self.path = path
        self._file: TextIO | None = None
        self.closed = False

    def __enter__(self) -> TextIO:
        self.path.parent.mkdir(parents=True, exist_ok=True)
        self._file = self.path.open("w", encoding="utf-8", newline="\n")
        return self._file

    def __exit__(
        self,
        exc_type: type[BaseException] | None,
        exc_val: BaseException | None,
        exc_tb: TracebackType | None,
    ) -> bool:
        if self._file is not None:
            self._file.close()
            self.closed = True
        return False


def format_report(summary: RouteSummary) -> str:
    """Форматує результати аналізу RouteSummary у стабільний текстовий звіт."""
    lines = [
        "=== ЗВІТ АНАЛІЗУ ТУРИСТИЧНИХ МАРШРУТІВ (ВАРІАНТ 26) ===",
        f"Усього записів у файлі: {summary.total_count}",
        f"Поріг складності (difficulty <= threshold): {summary.threshold:.1f}",
        f"Відібрано маршрутів: {summary.selected_count}",
    ]

    if summary.selected_names:
        lines.append(f"Відібрані маршрути: {', '.join(summary.selected_names)}")
    else:
        lines.append("Відібрані маршрути: немає")

    lines.append(
        f"Унікальні види (set): "
        f"{', '.join(summary.unique_kinds) if summary.unique_kinds else 'немає'}"
    )

    lines.append("Сумарна довжина за видами (км):")
    if summary.length_by_kind:
        for kind, total_length in summary.length_by_kind:
            lines.append(f"  - {kind}: {total_length:.2f}")
    else:
        lines.append("  - немає даних")

    if summary.longest_route is not None:
        lines.append(
            f"Найдовший маршрут: {summary.longest_route.name} "
            f"({summary.longest_route.length:.2f} км)"
        )
    else:
        lines.append("Найдовший маршрут: немає")

    if summary.max_elevation_route is not None:
        lines.append(
            f"Найбільший набір висоти: {summary.max_elevation_route.name} "
            f"({summary.max_elevation_route.elevation} м)"
        )
    else:
        lines.append("Найбільший набір висоти: немає")

    lines.append(
        f"Середня оцінка складності (difficulty_score): {summary.average_difficulty_score:.2f}"
    )
    lines.append(
        f"Підсумок метрик (RouteSummary): "
        f"довжина = {summary.selected_total_length:.2f} км, "
        f"тривалість = {summary.selected_total_days} дн."
    )
    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Записує текстовий звіт через власний контекстний менеджер."""
    with Utf8ReportWriter(path) as target:
        target.write(text)
