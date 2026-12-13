"""Модульні та інтеграційні тести для ЛР № 6 (Варіант 26)."""

from __future__ import annotations

from pathlib import Path

import pytest

from kzp_lab06.analysis import (
    analyze_routes,
    filter_by_difficulty,
    length_by_kind,
    summarize_routes,
    unique_kinds,
)
from kzp_lab06.cli import main
from kzp_lab06.errors import DataError
from kzp_lab06.loader import load_records
from kzp_lab06.reporting import format_report, write_report


def test_load_records_valid_with_comma_and_boundary(tmp_path: Path) -> None:
    """Перевіряє читання UTF-8 CSV із комою в лапках, дублікатами та граничним порогом."""
    csv_file = tmp_path / "routes.csv"
    csv_file.write_text(
        "name,kind,length,elevation,difficulty,days\n"
        '"Мармароси, Гуцульські Альпи",hiking,42.0,1600,3.0,2\n'
        "Боржавський траверс,CYCLING,64.0,1450,3.0,2\n"
        "Чорногірський хребет,HIKING,55.5,2050,4.0,3\n",
        encoding="utf-8",
    )

    records = load_records(csv_file)
    assert len(records) == 3
    assert records[0]["name"] == "Мармароси, Гуцульські Альпи"
    assert records[0]["kind"] == "HIKING"
    assert records[0]["length"] == 42.0
    assert records[0]["elevation"] == 1600
    assert records[0]["difficulty"] == 3.0
    assert records[0]["days"] == 2


def test_load_records_empty_file_returns_empty_list(tmp_path: Path) -> None:
    """Порожній CSV-файл або файл лише із заголовком повертає порожній список."""
    empty_file = tmp_path / "empty.csv"
    empty_file.write_text("", encoding="utf-8")
    assert load_records(empty_file) == []

    header_only = tmp_path / "header_only.csv"
    header_only.write_text("name,kind,length,elevation,difficulty,days\n", encoding="utf-8")
    assert load_records(header_only) == []


@pytest.mark.parametrize(
    ("content", "expected_fragment"),
    [
        ("name,kind,length,elevation,difficulty\nА,HIKING,10,500,2,1\n", "Некоректний заголовок"),
        (
            "name,kind,length,elevation,difficulty,days\n,HIKING,10,500,2,1\n",
            "Рядок 2: поле 'name'",
        ),
        (
            "name,kind,length,elevation,difficulty,days\nА,HIKING,abc,500,2,1\n",
            "Рядок 2: поле 'length'",
        ),
        (
            "name,kind,length,elevation,difficulty,days\nА,HIKING,10,-5,2,1\n",
            "Рядок 2: поле 'elevation'",
        ),
        (
            "name,kind,length,elevation,difficulty,days\nА,HIKING,10,500,,1\n",
            "Рядок 2: порожнє значення поля 'difficulty'",
        ),
        (
            "name,kind,length,elevation,difficulty,days\nА,HIKING,10,500,6.0,1\n",
            "Рядок 2: поле 'difficulty'",
        ),
        (
            "name,kind,length,elevation,difficulty,days\nА,HIKING,10,500,2,0\n",
            "Рядок 2: поле 'days'",
        ),
    ],
)
def test_load_records_invalid_csv_raises_data_error(
    tmp_path: Path, content: str, expected_fragment: str
) -> None:
    """Перевіряє явний DataError з номером рядка та назвою поля для пошкодженого CSV."""
    bad_file = tmp_path / "bad.csv"
    bad_file.write_text(content, encoding="utf-8")

    with pytest.raises(DataError) as exc_info:
        load_records(bad_file)

    assert expected_fragment in str(exc_info.value)


def test_analysis_collections_and_deterministic_order() -> None:
    """Перевіряє відбір, множину унікальних видів, словник довжин і максимуми."""
    records = [
        {
            "name": "Маршрут B",
            "kind": "HIKING",
            "length": 20.0,
            "elevation": 1200,
            "difficulty": 2.0,
            "days": 1,
        },
        {
            "name": "Маршрут A",
            "kind": "CYCLING",
            "length": 35.5,
            "elevation": 900,
            "difficulty": 3.0,
            "days": 2,
        },
        {
            "name": "Маршрут C",
            "kind": "HIKING",
            "length": 15.0,
            "elevation": 1500,
            "difficulty": 3.0,
            "days": 1,
        },
        {
            "name": "Складний",
            "kind": "ALPINE",
            "length": 50.0,
            "elevation": 2500,
            "difficulty": 4.5,
            "days": 3,
        },
    ]

    selected = filter_by_difficulty(records, threshold=3.0)
    assert len(selected) == 3
    assert unique_kinds(selected) == {"CYCLING", "HIKING"}
    assert list(length_by_kind(selected).keys()) == ["CYCLING", "HIKING"]
    assert length_by_kind(selected) == {"CYCLING": 35.5, "HIKING": 35.0}

    summary = analyze_routes(records, threshold=3.0)
    assert summary["longest_route"]["name"] == "Маршрут A"
    assert summary["max_elevation_route"]["name"] == "Маршрут C"


def test_analysis_empty_selection() -> None:
    """Перевіряє випадок, коли жоден маршрут не проходить поріг складності."""
    records = [
        {
            "name": "Екстрим",
            "kind": "ALPINE",
            "length": 40.0,
            "elevation": 2400,
            "difficulty": 5.0,
            "days": 3,
        }
    ]
    summary = analyze_routes(records, threshold=2.0)
    assert summary["selected_count"] == 0
    assert summary["unique_kinds"] == []
    assert summary["length_by_kind"] == {}
    assert summary["longest_route"] is None
    assert summary["max_elevation_route"] is None


def test_summarize_routes_args_defaults_and_kwargs() -> None:
    """Перевіряє функцію з типовим порогом, *args та **kwargs."""
    records = [
        {
            "name": "A",
            "kind": "HIKING",
            "length": 12.5,
            "elevation": 500,
            "difficulty": 2.0,
            "days": 1,
        },
        {
            "name": "B",
            "kind": "HIKING",
            "length": 30.0,
            "elevation": 1100,
            "difficulty": 4.0,
            "days": 2,
        },
    ]
    res = summarize_routes(records, "length", "days", length="Довжина", days="Дні")
    assert res == {"count": 1, "Довжина": 12.5, "Дні": 1.0}

    with pytest.raises(ValueError):
        summarize_routes(records, "unknown_metric")


def test_write_report_and_cli_exit_codes(
    tmp_path: Path, capsys: pytest.CaptureFixture[str]
) -> None:
    """Перевіряє запис UTF-8 звіту через with і коди завершення CLI (0 та 2)."""
    output_file = tmp_path / "nested" / "report.txt"
    write_report(output_file, format_report(analyze_routes([])))
    text = output_file.read_text(encoding="utf-8")
    assert "Усього записів у файлі: 0" in text

    valid_csv = tmp_path / "ok.csv"
    valid_csv.write_text(
        "name,kind,length,elevation,difficulty,days\nОзеро Несамовите,HIKING,14.0,650,1.0,1\n",
        encoding="utf-8",
    )
    cli_out = tmp_path / "out.txt"
    assert main([str(valid_csv), str(cli_out)]) == 0
    assert cli_out.exists()

    broken_csv = tmp_path / "broken.csv"
    broken_csv.write_text(
        "name,kind,length,elevation,difficulty,days\nX,HIKING,bad,100,2,1\n", encoding="utf-8"
    )
    assert main([str(broken_csv), str(tmp_path / "fail.txt")]) == 2
    captured = capsys.readouterr()
    assert "Рядок 2: поле 'length'" in captured.err
