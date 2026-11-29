# UML-модель динамического поведения CarKeeper

Модель построена в лабораторной работе № 5 по SRS 0.3 и SDD 0.2 и описывает поведение CarKeeper 1.0 в нотации UML 2.5.1. Все диаграммы – текст PlantUML (решение ADR-0006) с общим оформлением `src/_style.iuml`; каждая помещена в рамку с видом и номером (`use case UCD-01`, `activity AD-01`, `state machine SM-01`, `sd SD-01`), по которому на неё ссылаются SDD, ADR и отчёт.

| Номер | Диаграмма | Исходник | Файлы | Что показывает | Представление SDD |
|-------|-----------|----------|-------|----------------|-------------------|
| UCD-01 | Варианты использования «Обслуживание автомобиля владельцем» | `src/uc-owner.puml` | [uc-owner.pdf](pdf/uc-owner.pdf) · [png](img/uc-owner.png) | UC-03…UC-12, UC-15…UC-19 | 001-context |
| UCD-02 | Варианты использования «Доступ, администрирование и напоминания» | `src/uc-access-reminders.puml` | [uc-access-reminders.pdf](pdf/uc-access-reminders.pdf) · [png](img/uc-access-reminders.png) | UC-01, UC-02, UC-06, UC-13, UC-14, UC-20, UC-21 | 001-context |
| AD-01 | Активность «Внесение записи обслуживания» | `src/act-service-record.puml` | [act-service-record.pdf](pdf/act-service-record.pdf) · [png](img/act-service-record.png) | UC-09, UC-10, UC-11, UC-12 | 006-interaction |
| AD-02 | Активность «Ежедневная проверка и напоминания» | `src/act-daily-check.puml` | [act-daily-check.pdf](pdf/act-daily-check.pdf) · [png](img/act-daily-check.png) | UC-13, UC-14 | 006-interaction |
| SM-01 | Состояния «Позиция плана ТО» | `src/st-plan-item.puml` | [st-plan-item.pdf](pdf/st-plan-item.pdf) · [png](img/st-plan-item.png) | REQ-FUNC-008, 010, ADR-0005 | 008-state-dynamics |
| SM-02 | Состояния «Задание на письмо» | `src/st-mail-job.puml` | [st-mail-job.pdf](pdf/st-mail-job.pdf) · [png](img/st-mail-job.png) | REQ-REL-001, 002, ADR-0003 | 008-state-dynamics |
| SD-01 | Последовательность «Сохранение записи обслуживания» | `src/seq-save-record.puml` | [seq-save-record.pdf](pdf/seq-save-record.pdf) · [png](img/seq-save-record.png) | UC-09, UC-10, UC-06; классы итерации I | 006-interaction |
| SD-02 | Последовательность «Ежедневная проверка и отправка письма» | `src/seq-reminders.puml` | [seq-reminders.pdf](pdf/seq-reminders.pdf) · [png](img/seq-reminders.png) | UC-13, UC-14 | 006-interaction |

Описания актёров и прецедентов (краткое описание, предусловия, основной и альтернативные потоки, постусловия) – [use-cases.md](use-cases.md); термины – `../docs/glossary.md`; сквозные требования – `../docs/supplementary-specification.md`.

## Как связаны диаграммы

1. Прецеденты UCD-01 и UCD-02 – источник остальных диаграмм: каждая диаграмма активности раскрывает поток событий одного или нескольких прецедентов (номера UC – в заголовке рамки).
2. Решения на диаграммах активности (ромбы со сторожевыми условиями) соответствуют альтернативным потокам А и Е в `use-cases.md`.
3. Диаграммы состояний описывают объекты, которые меняются в этих потоках: позицию плана (`PlanItem`, статусы `MaintenanceStatus`) и задание на письмо (`mail_job`). Входные действия `entry` состояний «Скоро» и «Просрочено» – это шаги 3–5 UC-13.
4. Диаграммы последовательности показывают, какие объекты выполняют действия активности: SD-01 построена по коду итерации I (имена классов совпадают с `app/src/main/java`), SD-02 – по проектным классам итерации II.

## Как обновить изображения

```bash
./uml/render.sh            # или MVN=/путь/к/mvn ./uml/render.sh
```

Скрипт берёт PlantUML 1.2024.8 из локального репозитория Maven (при отсутствии скачивает его), перерисовывает PNG и, если найден Google Chrome или Chromium (macOS или Linux), печатает векторные PDF через SVG. Graphviz не нужен – используется встроенная раскладка `smetana`.

## Правила

- Имена классов и методов на SD-01 совпадают с кодом; переименование класса меняет диаграмму в том же pull request.
- Новый прецедент получает следующий номер UC-NN и спецификацию в `use-cases.md`.
- PNG и PDF коммитятся вместе с исходником, чтобы диаграммы были видны на GitHub без сборки.
