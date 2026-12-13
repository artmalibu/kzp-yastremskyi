"""Функції аналізу та агрегування туристичних маршрутів (Варіант 26)."""

from __future__ import annotations

from collections.abc import Iterable

DEFAULT_DIFFICULTY_THRESHOLD = 3.0


def filter_by_difficulty(
    records: Iterable[dict[str, object]],
    threshold: float = DEFAULT_DIFFICULTY_THRESHOLD,
) -> list[dict[str, object]]:
    """Відбирає маршрути зі складністю difficulty <= threshold."""
    return [record for record in records if float(record["difficulty"]) <= threshold]


def unique_kinds(records: Iterable[dict[str, object]]) -> set[str]:
    """Повертає множину унікальних видів маршрутів."""
    return {str(record["kind"]) for record in records}


def length_by_kind(records: list[dict[str, object]]) -> dict[str, float]:
    """Обчислює сумарну довжину маршрутів за кожним видом у детермінованому порядку."""
    kinds = unique_kinds(records)
    return {
        kind: round(
            sum(float(record["length"]) for record in records if str(record["kind"]) == kind),
            2,
        )
        for kind in sorted(kinds)
    }


def summarize_routes(
    records: Iterable[dict[str, object]],
    *metrics: str,
    max_difficulty: float = DEFAULT_DIFFICULTY_THRESHOLD,
    **labels: str,
) -> dict[str, object]:
    """Обчислює довільні сумарні метрики для відібраних маршрутів."""
    record_list = list(records)
    selected = filter_by_difficulty(record_list, threshold=max_difficulty)
    result: dict[str, object] = {"count": len(selected)}

    for metric in metrics:
        if record_list and any(metric not in record for record in record_list):
            raise ValueError(f"Невідома метрика маршруту: {metric}")
        label = labels.get(metric, metric)
        result[label] = round(sum(float(record[metric]) for record in selected), 2)

    return result


def analyze_routes(
    records: list[dict[str, object]],
    threshold: float = DEFAULT_DIFFICULTY_THRESHOLD,
) -> dict[str, object]:
    """Формує повний словник аналітичних показників для звіту Варіанта 26."""
    selected = filter_by_difficulty(records, threshold=threshold)
    kinds = sorted(unique_kinds(selected))
    totals_by_kind = length_by_kind(selected)
    metrics_summary = summarize_routes(
        selected,
        "length",
        "days",
        max_difficulty=threshold,
        length="selected_total_length",
        days="selected_total_days",
    )

    longest_route: dict[str, object] | None = None
    max_elevation_route: dict[str, object] | None = None
    if selected:
        longest_route = max(selected, key=lambda r: (float(r["length"]), str(r["name"])))
        max_elevation_route = max(selected, key=lambda r: (int(r["elevation"]), str(r["name"])))

    return {
        "total_count": len(records),
        "threshold": threshold,
        "selected_count": len(selected),
        "selected_names": [str(record["name"]) for record in selected],
        "unique_kinds": kinds,
        "length_by_kind": totals_by_kind,
        "longest_route": longest_route,
        "max_elevation_route": max_elevation_route,
        "metrics_summary": metrics_summary,
    }
