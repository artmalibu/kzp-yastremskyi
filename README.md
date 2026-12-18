## Версія 0.2.0 (ЛР № 7 — ООП-обробка даних)

- Об'єктна модель маршрутів у `src/kzp_lab06/models.py`: базовий клас `Route` з `@property`-валідацією, спеціальними методами (`__str__`, `__repr__`, `__eq__`) та `sort_key()`.
- Підтипи `HikingRoute` і `CyclingRoute` зі спільною поліморфною операцією `difficulty_score()`.
- Протокол `RouteScorable` (`typing.Protocol`, `@runtime_checkable`) для поліморфного аналізу в `analysis.py` без перевірок `isinstance`.
- Незмінний підсумок `@dataclass(frozen=True) class RouteSummary`.
- Власний контекстний менеджер `Utf8ReportWriter` для безпечного запису текстових звітів у UTF-8.
