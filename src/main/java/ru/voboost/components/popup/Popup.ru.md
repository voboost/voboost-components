# Компонент Popup

[Screen](../screen/Screen.ru.md) | [Tabs](../tabs/Tabs.ru.md) | [Panel](../panel/Panel.ru.md) | [Section](../section/Section.ru.md) | [Radio](../radio/Radio.ru.md) | [Checkbox](../checkbox/Checkbox.ru.md) | [Button](../button/Button.ru.md) | [Buttons](../buttons/Buttons.ru.md) | [Select](../select/Select.ru.md) | [Dialog](../dialog/Dialog.ru.md) | **Popup** | [Toast](../toast/Toast.ru.md) | [Text](../text/Text.ru.md) | [Hint](../hint/Hint.ru.md) | [Font](../font/Font.ru.md) | [Theme](../theme/Theme.ru.md) | [Language](../i18n/Language.ru.md)
[English](Popup.md) | **Русский**

## Архитектура

- **[Popup.java](Popup.java)** — подкласс `android.app.Dialog`, предоставляющий overlay-контейнер с анимациями
- **Нет обёртки для Compose** — базовая инфраструктура, используемая [Dialog](../dialog/Dialog.ru.md) и [Select](../select/Select.ru.md)

## Назначение

Popup — это **overlay-контейнер**, предоставляющий:
- Полупрозрачный затемняющий фон
- Скруглённую панель содержимого с цветами темы
- Анимации появления/исчезновения (масштаб + fade), 300мс / 150мс
- Закрытие по касанию вне панели (настраивается)

Dialog и Select агрегируют Popup как контейнер, подставляя собственное содержимое.

## API

```java
Popup popup = new Popup(context);
popup.setTheme(Theme.FREE_DARK);
popup.getCurrentTheme();
popup.setPopupContentView(myView);
popup.setDismissOnTouchOutside(true);
popup.setAnimationDuration(300);   // -1 восстанавливает значение по умолчанию
popup.setOnDismissAction(() -> { /* очистка */ });
popup.clearOnDismissAction();
popup.show();
popup.dismissWithAnimation();
popup.getOverlayViewForTest();     // только для тестов: полный overlay-view
```

Длительность анимации принимает `-1` или положительное число миллисекунд. Ноль и значения
меньше `-1` вызывают `IllegalArgumentException`.

### Управление жизненным циклом

Popup разворачивает вложенные `ContextWrapper` с защитой от циклов. Если найденная Activity
реализует `LifecycleOwner`, для текущей сессии показа регистрируется один observer: повторный
`show()` заменяет его, а любой путь закрытия удаляет ровно один раз. Уничтожение Activity
закрывает popup. Контекст без Activity поддерживается как явно непривязанная сессия без
автоматического lifecycle-закрытия.

Однозначный API callback-а — `setOnDismissAction`. Старый overload
`setOnDismissListener(Runnable)` сохранён для совместимости; для очистки используйте
`clearOnDismissAction()`, поскольку Java-вызов с `null` неоднозначен с platform overload.
Action вызывается один раз на закрытую сессию показа.

### Рекомендации

- Всегда вызывайте `dismissWithAnimation()` вместо `dismiss()` для единообразного UX
- Popup управляет собственным жизненным циклом — не храните ссылки после показа
- View содержимого добавляется в контейнер popup — не добавляйте его в другие родительские view

## Размеры

| Свойство | Значение |
|----------|-------|
| Ширина панели | 1300px |
| Радиус скругления | 20px |
| Padding | 0px |
| Длительность появления / скрытия | 300мс / 150мс |
| Диапазон масштаба | 0.8 → 1.0 |

## Структура файлов

```
popup/
├── Popup.java         # Основная реализация
├── PopupTheme.java    # Цвета, размеры
├── Popup.md           # Этот документ (English)
├── Popup.ru.md        # Русский перевод
├── Popup.test/
│   ├── PopupTestUnit.java
│   └── PopupTestVisual.java
└── Popup.screenshots/
```
