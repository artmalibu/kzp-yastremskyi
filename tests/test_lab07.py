"""Поведінкові тести об'єктної моделі, властивостей, підтипів та CLI (ЛР № 7)."""

from __future__ import annotations

import dataclasses
from pathlib import Path

import pytest

from kzp_lab06.analysis import (
    analyze_routes,
    hardest_by_score,
    length_by_kind,
    unique_kinds,
)
from kzp_lab06.cli import main
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.models import (
    CyclingRoute,
    HikingRoute,
    RouteScorable,
    RouteSummary,
)
from kzp_lab06.reporting import Utf8ReportWriter


def test_property_setter_validation() -> None:
    route = HikingRoute("Озеро Несамовите", 14.0, 650, 1.0, 1)
    route.elevation = 0
    assert route.elevation == 0
    route.difficulty = 5.0
    assert route.difficulty == 5.0

    with pytest.raises(ValueError):
        route.name = "   "
    with pytest.raises(ValueError):
        route.length = 0
    with pytest.raises(ValueError):
        route.elevation = -1
    with pytest.raises(ValueError):
        route.difficulty = 5.1
    with pytest.raises(ValueError):
        route.days = 0


def test_dunder_methods_and_equality() -> None:
    r1 = HikingRoute("Спиці", 18.2, 950, 2.0, 1)
    r2 = HikingRoute("Спиці", 18.2, 950, 2.0, 1)
    r3 = CyclingRoute("Спиці", 18.2, 950, 2.0, 1)

    assert r1 == r2
    assert r1 != r3
    assert (r1 == "not a route") is False
    assert "HIKING" in str(r1)
    assert "HikingRoute(name='Спиці'" in repr(r1)


def test_subtypes_and_protocol() -> None:
    hiking = HikingRoute("Мармароси", 42.0, 1600, 3.0, 2)
    cycling = CyclingRoute("Боржава", 64.0, 1450, 3.0, 2)

    assert isinstance(hiking, RouteScorable)
    assert isinstance(cycling, RouteScorable)
    assert hiking.difficulty_score() != cycling.difficulty_score()
    assert hardest_by_score([hiking, cycling]) == cycling


def test_summary_dataclass_is_frozen() -> None:
    summary = analyze_routes([])
    assert isinstance(summary, RouteSummary)
    assert summary.selected_count == 0
    assert summary.longest_route is None

    with pytest.raises(dataclasses.FrozenInstanceError):
        summary.selected_count = 1  # type: ignore[misc]


def test_load_records_valid_and_empty(tmp_path: Path) -> None:
    csv_file = tmp_path / "routes.csv"
    csv_file.write_text(
        "name,kind,length,elevation,difficulty,days\n"
        '"Мармароси, Гуцульські Альпи",hiking,42.0,1600,3.0,2\n'
        "Боржавський траверс,CYCLING,64.0,1450,3.0,2\n",
        encoding="utf-8",
    )
    routes = load_records(csv_file)
    assert len(routes) == 2
    assert isinstance(routes[0], HikingRoute)
    assert isinstance(routes[1], CyclingRoute)
    assert unique_kinds(routes) == {"HIKING", "CYCLING"}
    assert length_by_kind(routes) == {"CYCLING": 64.0, "HIKING": 42.0}

    empty_file = tmp_path / "empty.csv"
    empty_file.write_text("", encoding="utf-8")
    assert load_records(empty_file) == []


@pytest.mark.parametrize(
    ("content", "expected"),
    [
        ("name,kind,length,elevation,difficulty\nA,HIKING,10,500,2,1\n", "заголовок"),
        ("name,kind,length,elevation,difficulty,days\nA,SWIM,10,500,2,1\n", "невідомий"),
        ("name,kind,length,elevation,difficulty,days\n,HIKING,10,500,2,1\n", "name"),
        ("name,kind,length,elevation,difficulty,days\nA,HIKING,abc,500,2,1\n", "length"),
        ("name,kind,length,elevation,difficulty,days\nA,HIKING,10,-5,2,1\n", "elevation"),
        ("name,kind,length,elevation,difficulty,days\nA,HIKING,10,500,6.0,1\n", "difficulty"),
        ("name,kind,length,elevation,difficulty,days\nA,HIKING,10,500,2,0\n", "days"),
    ],
)
def test_load_records_invalid_raises_data_error(
    tmp_path: Path, content: str, expected: str
) -> None:
    bad = tmp_path / "bad.csv"
    bad.write_text(content, encoding="utf-8")
    with pytest.raises(DataError) as exc_info:
        load_records(bad)
    assert expected in str(exc_info.value)


def test_context_manager_closes_on_exception(tmp_path: Path) -> None:
    target = tmp_path / "nested" / "out.txt"
    writer = Utf8ReportWriter(target)
    with pytest.raises(RuntimeError), writer as stream:
        stream.write("test")
        raise RuntimeError("boom")
    assert writer.closed is True


def test_write_report_and_cli_exit_codes(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    ok = tmp_path / "ok.csv"
    ok.write_text(
        "name,kind,length,elevation,difficulty,days\nОзеро Несамовите,HIKING,14.0,650,1.0,1\n",
        encoding="utf-8",
    )
    out = tmp_path / "report.txt"
    assert main([str(ok), str(out)]) == 0
    assert "Озеро Несамовите" in out.read_text(encoding="utf-8")

    bad = tmp_path / "bad.csv"
    bad.write_text(
        "name,kind,length,elevation,difficulty,days\nX,HIKING,bad,100,2,1\n",
        encoding="utf-8",
    )
    assert main([str(bad), str(tmp_path / "fail.txt")]) == 2
    assert "Рядок 2: поле 'length'" in capsys.readouterr().err
