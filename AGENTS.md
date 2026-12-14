# AGENTS.md

Правила для ИИ-агента и разработчиков, работающих с этим репозиторием.
Проект учебный: приложение-каталог с списком приложений и детальным экраном.

- Устройство проекта и поток данных: [docs/architecture.md](docs/architecture.md)
- Общее описание и стек: [README.md](README.md)

## 1. Что это за проект

Одномодульное Android-приложение (`:app`) на Kotlin + Jetpack Compose (Material 3).
Слои: `data` / `domain` / `presentation` / `di`. Сеть — Retrofit + kotlinx.serialization,
локальное хранилище — Room, DI — Hilt (KSP), загрузка картинок — Coil,
навигация — Navigation Compose с type-safe маршрутами.

Технические параметры: `namespace = com.example.educationandroidproject`,
`minSdk = 24`, `targetSdk = 36`, `compileSdk = 37`, Java 11, Gradle 9.6, AGP 9.3.

## 2. Команды

Все команды выполняются из корня репозитория.

| Задача | Windows (PowerShell) | macOS / Linux |
| :--- | :--- | :--- |
| Собрать debug APK | `.\gradlew.bat :app:assembleDebug` | `./gradlew :app:assembleDebug` |
| Все unit-тесты | `.\gradlew.bat :app:testDebugUnitTest` | `./gradlew :app:testDebugUnitTest` |
| Один тест-класс | `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.educationandroidproject.data.mapper.AppMapperTest"` | `./gradlew :app:testDebugUnitTest --tests "..."` |
| Все тесты пакета | `.\gradlew.bat :app:testDebugUnitTest --tests "com.example.educationandroidproject.data.*"` | `./gradlew :app:testDebugUnitTest --tests "..."` |
| Lint | `.\gradlew.bat :app:lintDebug` | `./gradlew :app:lintDebug` |
| Instrumented-тесты (нужен эмулятор/устройство) | `.\gradlew.bat :app:connectedDebugAndroidTest` | `./gradlew :app:connectedDebugAndroidTest` |
| Полная очистка | `.\gradlew.bat clean` | `./gradlew clean` |
| Установить APK вручную | `adb install -r app\build\outputs\apk\debug\app-debug.apk` | `adb install -r app/build/outputs/apk/debug/app-debug.apk` |

Отчёты: `app/build/reports/tests/testDebugUnitTest/index.html`,
`app/build/reports/lint-results-debug.html`.

Перед сборкой нужен Android SDK и `local.properties` с `sdk.dir` (файл не коммитится).
Приложение ходит в сеть по HTTP к `http://185.103.109.134/`, без интернета список не загрузится.

## 3. Стиль кода

Базовое: Kotlin official style (`kotlin.code.style=official`), отступ 4 пробела,
осмысленные имена, без неиспользуемых импортов и мёртвого кода.

### Структура и пакеты

Фактическая раскладка (см. `app/src/main/java/com/example/educationandroidproject/`):

```
data/        api, dto, local (Room), mapper, repository (реализации)
domain/      model, repository (интерфейсы), usecase
di/          NetworkModule (+DatabaseModule), RepositoryModule
navigation/  AppNavHost, type-safe destinations
presentation/appdetails/  screens, components, viewModel (ListAppViewModel,
                          DetailViewModel, ListAppContract, AppDetailsState)
presentation/theme/       Color, Type, Theme
```

Важные особенности, которые нужно сохранять, а не «исправлять» попутно:

- Пакеты `presentation.appdetails` плоские: `screens/`, `components/`, `viewModel/` — это
  только папки, все файлы объявляют `package com.example.educationandroidproject.presentation.appdetails`.
  Исключение — `DetailViewModel` и `AppDetailsState`: у них пакет
  `presentation.appdetails.viewModel`.
- `AppItem` лежит в `domain/model/AppItem.kt`, но объявлен в пакете
  `com.example.educationandroidproject.data`; весь код импортирует его как `data.AppItem`.
  Не меняйте это в одиночку: переименование пакета затрагивает domain, data и presentation.
- `ListAppContract.kt` содержит `ListAppState` и `ListAppEvent` рядом с ViewModel.

### Именование

- Классы/файлы — `PascalCase`, имена файлов совпадают с главным объявлением.
- Composable-функции — `PascalCase`, колбэки — `onSomething` (`onAppClick`, `onBackClick`).
- ViewModel: `ListAppViewModel`, `DetailViewModel`; состояния — `ListAppState`, `AppDetailsState`.
- Приватные мутабельные потоки — `_uiState` / `_state`, публичные — `uiState` / `state`.
- Поля модели: `nameApp`, `iconUrl`, `isInWishlist` (исторические имена, не переименовывать без задачи).
- Тестовые методы — в backticks на английском: `` `getApps should return mapped list from api` ``.

### Compose

- Один экран = один файл в `screens/`, переиспользуемые блоки — в `components/`.
- Composable принимает состояние и колбэки параметрами, не ходит в репозиторий и не создаёт ViewModel,
  кроме экранного уровня, где допустим `viewModel: XViewModel = hiltViewModel()`.
- `modifier: Modifier = Modifier` передавайте снаружи. В существующем коде он стоит либо
  после обязательных параметров (`ListAppScreen`), либо в конце (`AppCard`) — не переставляйте
  параметры ради единообразия, но в новых функциях держите его после обязательных.
- Состояние читается через `collectAsStateWithLifecycle()`, а не `collectAsState()`.
- Одноразовые события — через `Channel` + `receiveAsFlow()` и `LaunchedEffect`, не через state.
- Пользовательские строки — в `res/values/strings.xml` + `stringResource(...)`.
  В старом коде ещё встречаются захардкоженные строки — новый код так не пишите.
- Для компонентов добавляйте `@Preview` с `EducationAndroidProjectTheme`;
- Тема и цвета — только из `MaterialTheme` / `presentation/theme`.

### ViewModel и корутины

- `@HiltViewModel class XViewModel @Inject constructor(...) : ViewModel()`.
- Работа только в `viewModelScope`; `GlobalScope` и `runBlocking` запрещены.
- Состояние — `MutableStateFlow` + `asStateFlow()`, обновление через `_uiState.value = ...`
  или `update { }`.
- Ошибки: `runCatching { ... }.onSuccess { }.onFailure { }`; `CancellationException`
  пробрасывать, а не показывать как ошибку.
- Долгие операции не блокируют main thread; для параллельных запросов — `coroutineScope` +
  `async`/`awaitAll` (см. `AppRepositoryImpl.loadRatingsInParallel`).
- Логи — с осмысленным тегом (`Log.d("RatingsTime", ...)`, `Log.e("DetailViewModel", ...)`).

### Слои и зависимости

- `domain` не должен знать про Android, Retrofit, Room и DTO. Интерфейсы репозиториев — в
  `domain/repository`, реализации — в `data/repository`.
- DTO (`data/dto`) не выходят за пределы `data`: наружу отдаются доменные модели через
  `AppMapper`.
- Hilt: провайдеры в `di/` (`@Provides` — объекты инфраструктуры, `@Binds` — интерфейсы),
  `@Singleton` — для репозиториев, API, БД.
- Новые зависимости добавляйте в `gradle/libs.versions.toml` и подключайте через `libs.*`,
  не хардкодьте версии в `build.gradle.kts`.
- Изменение `AppDetailsEntity` требует повышения `version` в `AppDatabase` и миграции
  (сейчас `version = 1`, `exportSchema = false`, `fallbackToDestructiveMigration` не настроен).

## 4. Порядок проверки изменений

Перед тем как считать задачу выполненной:

1. **Просмотрите diff.** `git status` и `git diff` — в коммит не должны попасть
   `local.properties`, `build/`, `.gradle/`, `.idea/`, APK, логи (`hs_err_pid*.log`).
2. **Соберите проект:** `.\gradlew.bat :app:assembleDebug`.
   Ошибки KSP/Hilt/Room чаще всего видны только на чистой сборке, поэтому после правок DI,
   сущностей Room или навигации дополнительно: `.\gradlew.bat clean :app:assembleDebug`.
3. **Прогоните unit-тесты:** `.\gradlew.bat :app:testDebugUnitTest`.
   Если меняли маппер, репозиторий или use case — добавьте/обновите тест в
   `app/src/test/java/...` (JUnit4 + Mockito-Kotlin + `runTest`).
4. **Прогоните lint:** `.\gradlew.bat :app:lintDebug`, новые ошибки не игнорируйте.
5. **Проверьте вручную на эмуляторе/устройстве:**
   - список приложений загружается, карточки отображаются;
   - тап по карточке открывает детальный экран, кнопка «назад» возвращает в список;
   - кнопки «Последовательно» / «Параллельно» показывают рейтинги и snackbar;
   - избранное на детальном экране переключается и сохраняется после повторного открытия;
   - установка показывает прогресс, повторный тап отменяет её;
   - поворот экрана не теряет состояние (ViewModel + SavedStateHandle).
6. **Проверьте логи:** Logcat, теги `DetailViewModel`, `RatingsTime`, OkHttp — нет
   необработанных исключений.
7. **Проверьте документацию:** если изменились слои, DI, поток данных или команды — обновите
   `docs/architecture.md` и этот файл; ссылки на файлы должны оставаться рабочими.

Минимальный Definition of Done: сборка зелёная, unit-тесты зелёные, lint без новых ошибок,
ручной сценарий проверен, документация актуальна.

## 5. Правила коммитов

История проекта ведётся по-русски, в прошедшем времени, от первого лица.

- Формат заголовка: `<Глагол в прошедшем времени> <что сделано>`.
  Примеры из истории: `Добавил возможность добавлять в избраное приложения`,
  `Доработал оптимизацию работы с БД и обработку ошибок во ViewModel по обратной связи`.
- Заголовок — до ~72 символов, без точки в конце, без префиксов `feat:`/`fix:`
  (Conventional Commits в проекте не используются).
- Один коммит — одно логическое изменение. Не смешивайте фичу, рефакторинг и форматирование.
- Не коммитьте `WIP`, `fix`, `update`, `правки` — сообщение должно объяснять суть.
- При необходимости добавьте тело через пустую строку: что и почему изменено, какие
  ограничения остались.
- Ветки — kebab-case (`ui-and-unit-tsts-1`, `work-with-an-AI-agent`).
- Не делайте force-push и не переписывайте общую историю без явной просьбы.

Примеры:

```
Добавил экран избранного
Исправил потерю прогресса установки при повороте экрана
Обновил README: команды сборки и запуска тестов
```

```
Добавил кэширование списка приложений

Список сохраняется в Room и показывается при отсутствии сети.
Кэш инвалидируется по кнопке обновления.
```

## 6. Чего не делать

- Не переименовывайте пакеты и не перемещайте файлы «заодно» — это ломает ссылки и историю.
- Не добавляйте библиотеки без записи в `gradle/libs.versions.toml`.
- Не коммитьте секреты, `local.properties`, сгенерированные файлы.
- Не вызывайте сеть и БД напрямую из Composable.
- Не заменяйте `StateFlow` на `LiveData`/`mutableStateOf` в ViewModel без причины.
- Не удаляйте существующие тесты и не отключайте проверки, чтобы «сборка прошла».
- Не считайте текущие отклонения (см. раздел «Известные особенности» в
  [docs/architecture.md](docs/architecture.md#10-известные-особенности-и-технический-долг))
  разрешением нарушать слои в новом коде.
