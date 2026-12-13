"""Формування та запис детермінованого текстового звіту у UTF-8."""

from __future__ import annotations

from pathlib import Path


def format_report(summary: dict[str, object]) -> str:
    """Форматує результати аналізу маршрутів у стабільний текстовий звіт."""
    lines = [
        "=== ЗВІТ АНАЛІЗУ ТУРИСТИЧНИХ МАРШРУТІВ (ВАРІАНТ 26) ===",
        f"Усього записів у файлі: {summary['total_count']}",
        f"Поріг складності (difficulty <= threshold): {float(summary['threshold']):.1f}",
        f"Відібрано маршрутів: {summary['selected_count']}",
    ]

    selected_names = summary["selected_names"]
    if selected_names:
        lines.append(f"Відібрані маршрути: {', '.join(str(name) for name in selected_names)}")
    else:
        lines.append("Відібрані маршрути: немає")

    kinds = summary["unique_kinds"]
    lines.append(f"Унікальні види (set): {', '.join(str(k) for k in kinds) if kinds else 'немає'}")

    lines.append("Сумарна довжина за видами (км):")
    totals_by_kind = summary["length_by_kind"]
    if totals_by_kind:
        for kind, total_length in sorted(totals_by_kind.items()):
            lines.append(f"  - {kind}: {float(total_length):.2f}")
    else:
        lines.append("  - немає даних")

    longest = summary["longest_route"]
    if longest is not None:
        lines.append(f"Найдовший маршрут: {longest['name']} ({float(longest['length']):.2f} км)")
    else:
        lines.append("Найдовший маршрут: немає")

    highest = summary["max_elevation_route"]
    if highest is not None:
        lines.append(f"Найбільший набір висоти: {highest['name']} ({int(highest['elevation'])} м)")
    else:
        lines.append("Найбільший набір висоти: немає")

    metrics = summary["metrics_summary"]
    lines.append(
        f"Підсумок метрик (summarize_routes): "
        f"довжина = {float(metrics['selected_total_length']):.2f} км, "
        f"тривалість = {int(metrics['selected_total_days'])} дн."
    )

    return "\n".join(lines) + "\n"


def write_report(path: Path, text: str) -> None:
    """Створює цільову директорію та записує текстовий звіт у кодуванні UTF-8."""
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="\n") as target:
        target.write(text)
