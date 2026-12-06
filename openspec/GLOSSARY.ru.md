# Словарь voboost-components

Этот проектный словарь [наследует общий словарь Voboost](../../voboost/GLOSSARY.ru.md)
и уточняет только семантику `voboost-components`. Точные имена API, файлов,
задач Gradle, форматов, полей и значений сохраняются без перевода.

- **Компонент, Java core, Primitive.** Компонент — самодостаточная публичная
  единица интерфейса со своим поведением, состоянием, тестами и документацией.
  Его Java core — публичный `View` или `ViewGroup`, который владеет отрисовкой,
  touch-обработкой и анимацией. Package-private `Primitive` может реализовывать
  часть этой работы, но не является отдельным компонентом, слоем или публичным
  API.
- **Builder и построенный объект.** `Builder` — Java API конфигурации Layer 1,
  обычно получаемый через `Component.create(...)`; `build()` создаёт
  настроенный native-объект. Построение не означает attachment, показ или
  начало lifecycle-сессии: эти действия выполняет владелец или host согласно
  контракту конкретного компонента.
- **Layer 1, Layer 2, Layer 3.** Layer 1 — единственный Java core вместе с его
  `Builder`. Layer 2 — Kotlin factory в `ComponentFactory.kt`, которая скрывает
  от non-Compose caller вызовы `.create()` и `.build()`. Layer 3 — Compose
  wrapper в `Component.compose.kt`, связывающий Java core с Compose через
  `AndroidView`. Layer 2 и Layer 3 — адаптеры: они передают параметры и callback
  в Layer 1, но не создают параллельную реализацию rendering, layout, state или
  animation.
- **Ownership, attachment, hosting.** Ownership означает ответственность за
  identity дочернего объекта, его inherited state, listener и cleanup;
  attachment означает физическую связь `View.getParent()`. Hosting добавляет
  управление показом и завершением сессии, например для `Toast` внутри
  `Screen`. Эти состояния связаны контрактом, но не взаимозаменяемы.
- **Lifecycle release, `onRelease`, release-вариант.** Lifecycle release —
  прекращение владения native-объектом: listener очищаются до detach, ресурсы и
  registry освобождаются, а `nativeView.onRelease` вызывается ровно один раз.
  `AndroidView.onRelease` завершает всю удерживаемую Compose-сессию. Это не
  release-вариант Gradle и не публикация или release продукта в смысле общего
  словаря.
- **Retained identity и keyed composition `Screen`.** Keyed overload `Screen`
  на каждой recomposition строит новое immutable description tree, валидирует
  его до native mutation и согласует с registry. Одинаковые stable key и node
  type сохраняют тот же native instance при update и reorder; тот же key с
  другим type сначала освобождает старый handle, затем создаёт новый. Identity
  задаётся key, а не позицией в списке. Array-based overload — отдельный
  compatibility API с переданными `Tabs` и `Panel[]`, а не keyed tree.
- **Propagation и inherited state.** Явный `setTheme` или `setLanguage` у
  container сохраняет значение и вызывает соответствующий setter ровно один
  раз у каждого непосредственно принадлежащего ему дочернего объекта; setter
  ребёнка владеет дальнейшей глубиной. `Panel` и `Section` используют immediate
  physical children, а `Screen` — logical `Tabs`, `Panel` и live `Toast` для
  theme. Plain wrapper останавливает обход `Panel`/`Section`. Late-attached child
  наследует только ещё не заданное состояние; его explicit state сохраняется
  до следующего явного setter родителя.
- **Reentrant mutation и last-request-wins.** Callback во время propagation,
  attach или detach может повторно вызвать структурный setter. `Screen.setTabs`
  и `Screen.setPanels` не выполняют вложенную mutation View hierarchy: они
  сохраняют последнюю pending request и применяют её после текущей операции.
  `null` здесь является запросом очистки, а не признаком отсутствия pending
  request.
- **Consumer listener, internal observer, stable adapter.** Consumer listener —
  публичный slot caller; internal observer обслуживает связь между компонентами
  и не должен заменять consumer listener. Multicast dispatch использует snapshot,
  поэтому add/remove влияет на последующие события. Compose adapter сохраняет
  identity native listener и направляет событие в latest callback; nullable
  callback физически очищает native listener slot и при восстановлении ставит
  тот же remembered adapter.
- **BEM-colocation.** Реализация и проверки одного компонента живут
  рядом; общие EN/RU usage guides находятся в `voboost/docs-dev`. `<Component>.test/` содержит `*TestUnit` и `*TestVisual`, а
  `<Component>.screenshots/` — его визуальные материалы. Это структура
  владения файлами; она не создаёт отдельный runtime-слой и не переносит тесты в
  `src/test/java`.
- **Unit test, visual test, demo-pixel test.** `*TestUnit` проверяет API,
  state, lifecycle и event semantics. `*TestVisual` создаёт или сверяет
  Roborazzi capture компонента под Robolectric. `demo-pixel` рендерит полный
  кадр 1920x720 и сравнивает его с изображением, снятым на реальном автомобиле.
  Поэтому visual test не называется hardware test, а успешный unit gate не
  доказывает pixel parity.
- **Roborazzi golden и источники сравнения.** PNG в
  `<Component>.screenshots/` — software golden для Roborazzi. По терминологии
  общего словаря `*_1original.png` в `demo-pixel` — immutable hardware
  reference, а значение в `expected-diff.json` — regression baseline для
  процента совпадения. Baseline не является reference image или абсолютным
  порогом визуального качества; общие значения reference, baseline и hardware
  evidence остаются определены только в унаследованном словаре.
- **`demo-pixel` actual, diff, magenta, report.** `*_2actual.png` — текущий
  render, `*_3diff.png` — визуализация различий, `*_4magenta.png` — их magenta
  channel, а `*.txt` — отчёт с `PixelComparison`.
  `PASS: Match IMPROVED!` и `PASS: Match unchanged` означают отсутствие
  регрессии относительно `expected-diff.json`, а не достижение абсолютного
  процента. Строка `Missing reference image` означает отсутствие проверяемого
  hardware comparison и остаётся unverified, даже если задача Gradle
  завершилась успешно.
