"""Поліморфний аналіз туристичних маршрутів через протокол RouteScorable."""

from __future__ import annotations

from collections.abc import Iterable

from kzp_lab06.models import RouteScorable, RouteSummary

DEFAULT_DIFFICULTY_THRESHOLD = 3.0


def filter_by_difficulty(
    routes: Iterable[RouteScorable],
    threshold: float = DEFAULT_DIFFICULTY_THRESHOLD,
) -> list[RouteScorable]:
    """Відбирає маршрути зі складністю difficulty <= threshold."""
    return [route for route in routes if route.difficulty <= threshold]


def unique_kinds(routes: Iterable[RouteScorable]) -> set[str]:
    """Повертає множину унікальних видів маршрутів."""
    return {route.kind for route in routes}


def length_by_kind(routes: Iterable[RouteScorable]) -> dict[str, float]:
    """Обчислює сумарну довжину маршрутів за кожним видом у детермінованому порядку."""
    route_list = list(routes)
    kinds = unique_kinds(route_list)
    return {
        kind: round(sum(r.length for r in route_list if r.kind == kind), 2)
        for kind in sorted(kinds)
    }


def hardest_by_score(routes: Iterable[RouteScorable]) -> RouteScorable | None:
    """Повертає маршрут із найбільшою інтегральною оцінкою difficulty_score()."""
    return max(routes, key=lambda r: (r.difficulty_score(), r.name), default=None)


def analyze_routes(
    routes: list[RouteScorable],
    threshold: float = DEFAULT_DIFFICULTY_THRESHOLD,
) -> RouteSummary:
    """Формує незмінний підсумок RouteSummary без перевірок конкретного підтипу."""
    selected = filter_by_difficulty(routes, threshold=threshold)
    kinds = tuple(sorted(unique_kinds(selected)))
    totals = length_by_kind(selected)

    longest = max(selected, key=lambda r: (r.length, r.name)) if selected else None
    highest = max(selected, key=lambda r: (r.elevation, r.name)) if selected else None
    avg_score = (
        round(sum(r.difficulty_score() for r in selected) / len(selected), 2) if selected else 0.0
    )

    return RouteSummary(
        total_count=len(routes),
        threshold=threshold,
        selected_count=len(selected),
        selected_names=tuple(r.name for r in selected),
        unique_kinds=kinds,
        length_by_kind=tuple(sorted(totals.items())),
        longest_route=longest,
        max_elevation_route=highest,
        average_difficulty_score=avg_score,
        selected_total_length=round(sum(r.length for r in selected), 2),
        selected_total_days=sum(r.days for r in selected),
    )
