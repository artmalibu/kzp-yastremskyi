"""Об'єктна модель туристичних маршрутів (ЛР № 7, Варіант 26)."""

from __future__ import annotations

from dataclasses import dataclass
from typing import Protocol, runtime_checkable


@runtime_checkable
class RouteScorable(Protocol):
    """Протокол маршруту зі спільними властивостями та оцінкою складності."""

    @property
    def name(self) -> str: ...

    @property
    def kind(self) -> str: ...

    @property
    def length(self) -> float: ...

    @property
    def elevation(self) -> int: ...

    @property
    def difficulty(self) -> float: ...

    @property
    def days(self) -> int: ...

    def difficulty_score(self) -> float:
        """Повертає інтегральну оцінку складності маршруту."""
        ...


class Route:
    """Базовий туристичний маршрут з інкапсульованим станом та @property-валідацією."""

    def __init__(
        self,
        name: str,
        length: float,
        elevation: int,
        difficulty: float,
        days: int,
    ) -> None:
        self.name = name
        self.length = length
        self.elevation = elevation
        self.difficulty = difficulty
        self.days = days

    @property
    def name(self) -> str:
        """Назва маршруту."""
        return self._name

    @name.setter
    def name(self, value: str) -> None:
        cleaned = value.strip()
        if not cleaned:
            raise ValueError("поле 'name' не може бути порожнім")
        self._name = cleaned

    @property
    def kind(self) -> str:
        """Машинний код виду маршруту (перевизначається в підтипах)."""
        return "ROUTE"

    @property
    def length(self) -> float:
        """Довжина маршруту в км."""
        return self._length

    @length.setter
    def length(self, value: float) -> None:
        if value <= 0:
            raise ValueError("поле 'length' має бути додатним")
        self._length = float(value)

    @property
    def elevation(self) -> int:
        """Набір висоти в метрах."""
        return self._elevation

    @elevation.setter
    def elevation(self, value: int) -> None:
        if value < 0:
            raise ValueError("поле 'elevation' не може бути від'ємним")
        self._elevation = int(value)

    @property
    def difficulty(self) -> float:
        """Складність маршруту в межах 1.0..5.0."""
        return self._difficulty

    @difficulty.setter
    def difficulty(self, value: float) -> None:
        val = float(value)
        if not 1.0 <= val <= 5.0:
            raise ValueError("поле 'difficulty' має бути в межах 1.0..5.0")
        self._difficulty = val

    @property
    def days(self) -> int:
        """Тривалість маршруту в днях."""
        return self._days

    @days.setter
    def days(self, value: int) -> None:
        if value <= 0:
            raise ValueError("поле 'days' має бути додатним")
        self._days = int(value)

    def difficulty_score(self) -> float:
        """Оголошує поліморфну операцію оцінки складності для підтипів."""
        raise NotImplementedError("Підтипи мають реалізувати difficulty_score()")

    def sort_key(self) -> tuple[float, str]:
        """Детермінований ключ впорядкування за складністю та назвою."""
        return (self.difficulty, self.name)

    def __str__(self) -> str:
        return (
            f"{self.name} ({self.kind}): {self.length:.1f} км, "
            f"{self.elevation} м, складність {self.difficulty:.1f}"
        )

    def __repr__(self) -> str:
        return (
            f"{type(self).__name__}(name={self.name!r}, length={self.length!r}, "
            f"elevation={self.elevation!r}, difficulty={self.difficulty!r}, "
            f"days={self.days!r})"
        )

    def __eq__(self, other: object) -> bool:
        if not isinstance(other, Route):
            return NotImplemented
        return type(self) is type(other) and (
            self.name,
            self.length,
            self.elevation,
            self.difficulty,
            self.days,
        ) == (
            other.name,
            other.length,
            other.elevation,
            other.difficulty,
            other.days,
        )


class HikingRoute(Route):
    """Пішохідний маршрут."""

    @property
    def kind(self) -> str:
        return "HIKING"

    def difficulty_score(self) -> float:
        """Оцінка складності пішохідного маршруту за набором висоти."""
        return round(self.difficulty + self.elevation / 1000.0, 2)


class CyclingRoute(Route):
    """Велосипедний маршрут."""

    @property
    def kind(self) -> str:
        return "CYCLING"

    def difficulty_score(self) -> float:
        """Оцінка складності веломаршруту з урахуванням висоти та дистанції."""
        return round(self.difficulty + self.elevation / 1500.0 + self.length / 100.0, 2)


@dataclass(frozen=True)
class RouteSummary:
    """Незмінний підсумок аналізу доступних туристичних маршрутів."""

    total_count: int
    threshold: float
    selected_count: int
    selected_names: tuple[str, ...]
    unique_kinds: tuple[str, ...]
    length_by_kind: tuple[tuple[str, float], ...]
    longest_route: RouteScorable | None
    max_elevation_route: RouteScorable | None
    average_difficulty_score: float
    selected_total_length: float
    selected_total_days: int
