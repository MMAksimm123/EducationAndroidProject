# Архитектура проекта

Приложение-каталог: список приложений с рейтингами и детальный экран.
Один Gradle-модуль `:app`, пакет `com.example.educationandroidproject`.

- Правила для агента и разработчиков: [../AGENTS.md](../AGENTS.md)
- Точка входа: [`MainActivity.kt`](../app/src/main/java/com/example/educationandroidproject/MainActivity.kt)
- Корневая разметка: [`AppNavHost.kt`](../app/src/main/java/com/example/educationandroidproject/navigation/AppNavHost.kt)

## 1. Общая схема

```mermaid
flowchart LR
    subgraph Presentation
        Screen[Compose Screen]
        VM[ViewModel]
        State[StateFlow / Channel]
    end
    subgraph Domain
        RepoI[Repository interface]
        Model[AppItem]
        UC[UseCase]
    end
    subgraph Data
        RepoImpl[Repository implementation]
        API[Retrofit CatalogApi]
        Mapper[AppMapper]
        Room[(Room DAO)]
        DTO[AppDto]
    end
    Screen -->|hiltViewModel| VM
    VM --> RepoI
    RepoI -. Hilt @Binds .-> RepoImpl
    RepoImpl --> API
    RepoImpl --> Room
    RepoImpl --> Mapper
    Mapper --> DTO
    Mapper --> Model
    VM --> State
    State -->|collectAsStateWithLifecycle| Screen
```

Направление зависимостей: `presentation → domain ← data`, связывание через Hilt.
На практике есть историческое исключение: доменная модель `AppItem` объявлена в пакете
`data` (см. раздел 10).

## 2. За что отвечают слои

### `presentation`

UI на Jetpack Compose и слой представления.

| Что | Где |
| :--- | :--- |
| Экраны | [`presentation/appdetails/screens/ListAppScreen.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/screens/ListAppScreen.kt), [`AppDetailScreen.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/screens/AppDetailScreen.kt) |
| Компоненты | [`presentation/appdetails/components/`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/components) |
| ViewModel | [`ListAppViewModel.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/viewModel/ListAppViewModel.kt), [`DetailViewModel.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/viewModel/DetailViewModel.kt) |
| Контракты состояния | [`ListAppContract.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/viewModel/ListAppContract.kt), [`AppDetailsState.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/viewModel/AppDetailsState.kt) |
| Тема | [`presentation/theme/`](../app/src/main/java/com/example/educationandroidproject/presentation/theme) |

Задачи слоя: держать состояние экрана, преобразовывать его в UI-модель, обрабатывать
пользовательские действия, показывать загрузку/ошибку/контент. Сеть и Room здесь не вызываются
напрямую — только через репозитории.

### `domain`

Бизнес-правила и контракты, не зависящие от Android.

| Что | Где |
| :--- | :--- |
| Модель | [`domain/model/AppItem.kt`](../app/src/main/java/com/example/educationandroidproject/domain/model/AppItem.kt) |
| Интерфейс каталога | [`domain/repository/AppRepository.kt`](../app/src/main/java/com/example/educationandroidproject/domain/repository/AppRepository.kt) |
| Интерфейс деталей | [`domain/repository/AppDetailsRepository.kt`](../app/src/main/java/com/example/educationandroidproject/domain/repository/AppDetailsRepository.kt) |
| Use case | [`domain/usecase/GetAppsUseCase.kt`](../app/src/main/java/com/example/educationandroidproject/domain/usecase/GetAppsUseCase.kt) |

`AppRepository` описывает получение списка, одного приложения и загрузку рейтингов
(последовательно и параллельно). `GetAppsUseCase` — тонкая обёртка над `repository.getApps()`;
сейчас она покрыта тестами, но во ViewModel не используется.

### `data`

Реализация доступа к данным: сеть, база, маппинг.

| Что | Где |
| :--- | :--- |
| Retrofit-контракт | [`data/api/CatalogApi.kt`](../app/src/main/java/com/example/educationandroidproject/data/api/CatalogApi.kt) |
| DTO | [`data/dto/AppDto.kt`](../app/src/main/java/com/example/educationandroidproject/data/dto/AppDto.kt) |
| Маппер | [`data/mapper/AppMapper.kt`](../app/src/main/java/com/example/educationandroidproject/data/mapper/AppMapper.kt) |
| Репозиторий каталога | [`data/repository/AppRepositoryImpl.kt`](../app/src/main/java/com/example/educationandroidproject/data/repository/AppRepositoryImpl.kt) |
| Репозиторий деталей | [`data/repository/AppDetailsRepositoryImpl.kt`](../app/src/main/java/com/example/educationandroidproject/data/repository/AppDetailsRepositoryImpl.kt) |
| Room | [`data/local/`](../app/src/main/java/com/example/educationandroidproject/data/local) |

- `CatalogApi` — Retrofit-интерфейс: `GET catalog` и `GET catalog/{id}`.
  Метод `getRating(id)` — не HTTP-запрос, а локальная заглушка с `delay(1500)` и случайной оценкой.
- `AppDto` — `@Serializable`-модель ответа API.
- `AppMapper` переводит `AppDto ↔ AppItem` и `AppDetailsEntity ↔ AppItem`.
- `AppRepositoryImpl` — сеть + маппинг; рейтинги грузятся либо циклом, либо через
  `coroutineScope { async { ... }.awaitAll() }`.
- `AppDetailsRepositoryImpl` — сеть → Room → `Flow`; детали экрана читаются из БД, поэтому
  изменения (например, избранное) приходят реактивно.
- `AppDetailsDao` — `Flow`-запрос, `@Upsert`, `UPDATE ... NOT isInWishlist`.

### `di`

Модули Hilt, собирающие граф зависимостей.

| Модуль | Что предоставляет |
| :--- | :--- |
| [`di/NetworkModule.kt`](../app/src/main/java/com/example/educationandroidproject/di/NetworkModule.kt) | `Json`, `OkHttpClient`, `Retrofit`, `CatalogApi`; там же `DatabaseModule` с `AppDatabase` и `AppDetailsDao` |
| [`di/RepositoryModule.kt`](../app/src/main/java/com/example/educationandroidproject/di/RepositoryModule.kt) | `@Binds` интерфейсов `AppRepository` и `AppDetailsRepository` на реализации |

`MyApplication` помечен `@HiltAndroidApp`, `MainActivity` — `@AndroidEntryPoint`;
без этого `hiltViewModel()` не сможет создать ViewModel.

## 3. Как карточка приложения получает данные

Речь про `AppCard` в списке (файл
[`AppCard.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/components/AppCard.kt)).
Сама карточка **не загружает данные**: это stateless-Composable, который получает готовые
`AppItem` и рейтинг параметрами.

Пошаговая цепочка:

1. **Навигация.** [`AppNavHost.kt`](../app/src/main/java/com/example/educationandroidproject/navigation/AppNavHost.kt)
   на стартовом `ListDestination` вызывает `ListAppScreen(...)` (строки 24–30).
2. **Получение ViewModel.** [`ListAppScreen.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/screens/ListAppScreen.kt)
   объявляет `viewModel: ListAppViewModel = hiltViewModel()` (строка 37) — Hilt создаёт
   ViewModel и внедряет в неё репозиторий.
3. **Запуск загрузки.** [`ListAppViewModel.kt`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/viewModel/ListAppViewModel.kt)
   в `init` вызывает `loadApps()` (строки 30–32). Внутри `viewModelScope.launch` выполняется
   `repository.getApps()` (строка 38).
4. **Репозиторий.** Hilt подставляет `AppRepositoryImpl`
   ([`RepositoryModule.kt`](../app/src/main/java/com/example/educationandroidproject/di/RepositoryModule.kt),
   строки 16–20). [`AppRepositoryImpl.getApps()`](../app/src/main/java/com/example/educationandroidproject/data/repository/AppRepositoryImpl.kt)
   (строки 19–21) вызывает `api.getCatalog()` и маппит ответ.
5. **Сеть.** [`CatalogApi.getCatalog()`](../app/src/main/java/com/example/educationandroidproject/data/api/CatalogApi.kt)
   (строки 9–10) — Retrofit `GET catalog`, возвращает `List<AppDto>` с сервера
   `http://185.103.109.134/`.
6. **Маппинг.** [`AppMapper.mapToDomainList()`](../app/src/main/java/com/example/educationandroidproject/data/mapper/AppMapper.kt)
   (строки 21–25) превращает `List<AppDto>` в `List<AppItem>`.
7. **Запись состояния.** ViewModel кладёт результат в `MutableStateFlow`:
   `_uiState.value = ListAppState.Content(apps)` (строка 40). Публично отдаётся
   `uiState: StateFlow<ListAppState>` (строки 24–25).
8. **Подписка Compose.** В экране: `val state by viewModel.uiState.collectAsStateWithLifecycle()`
   (строка 41). Поток превращается в Compose-`State`.
9. **Передача в карточку.** В ветке `ListAppState.Content` `LazyColumn` перебирает
   `currentState.apps` и для каждого элемента вызывает
   `AppCard(app = app, rating = currentState.ratings[app.id], onClick = { onAppClick(app) })`
   (строки 102–115).
10. **Отрисовка.** [`AppCard`](../app/src/main/java/com/example/educationandroidproject/presentation/appdetails/components/AppCard.kt)
    (строки 35–98) показывает иконку через Coil `AsyncImage`, название, категорию, описание
    и — если рейтинг уже загружен — звезду и число. Клик поднимается наверх через `onClick`.

Коротко:

```
AppNavHost → ListAppScreen → (hiltViewModel) ListAppViewModel
           → AppRepository (interface) --Hilt--> AppRepositoryImpl
           → CatalogApi → HTTP → AppDto → AppMapper → AppItem
           → MutableStateFlow<ListAppState> → collectAsStateWithLifecycle
           → LazyColumn → AppCard(app, rating, onClick)
```

Рейтинг приходит отдельно: кнопки «Последовательно» / «Параллельно» вызывают
`loadRatingsSequentially()` / `loadRatingsInParallel()`, репозиторий возвращает
`Map<String, Float>`, ViewModel делает `currentState.copy(ratings = rating)`, и карточки
перерисовываются с новыми значениями.

### Как Compose узнаёт об изменении состояния

1. ViewModel меняет значение `MutableStateFlow` (`_uiState.value = ...` или `update { }`).
2. `StateFlow` эмитит новое значение подписчикам.
3. `collectAsStateWithLifecycle()` в Composable подписывается на поток с учётом жизненного
   цикла и обновляет локальный Compose-`State`; подписка приостанавливается, когда экран
   не виден.
4. Compose помечает читающие состояние функции как «грязные» и выполняет рекомпозицию.
   `LazyColumn` пересчитывает видимые элементы, `AppCard` получает новые параметры.
5. Одноразовые события (snackbar) идут не через state, а через
   `Channel<ListAppEvent>` → `events.receiveAsFlow()` → `LaunchedEffect` в экране
   (`ListAppScreen.kt`, строки 27–28 и 45–53). Это защищает от повторного показа события
   после поворота экрана.

Важно: Composable не хранит «источник правды» для списка. Любое изменение данных должно
пройти через ViewModel и `StateFlow`, иначе UI и состояние разойдутся.

## 4. Как ViewModel получает зависимости

Пример — `ListAppViewModel`:

```kotlin
// presentation/appdetails/viewModel/ListAppViewModel.kt
@HiltViewModel
class ListAppViewModel @Inject constructor(
    private val repository: AppRepository
) : ViewModel() { ... }
```

Что происходит под капотом:

1. `@HiltViewModel` + `@Inject constructor` говорят Hilt, как создать ViewModel.
2. `hiltViewModel()` в `ListAppScreen` запрашивает её у графа Hilt, а не вызывает конструктор.
3. `AppRepository` — интерфейс, поэтому Hilt нужен binding. Его даёт
   [`RepositoryModule`](../app/src/main/java/com/example/educationandroidproject/di/RepositoryModule.kt):

   ```kotlin
   @Module
   @InstallIn(SingletonComponent::class)
   abstract class RepositoryModule {
       @Binds
       @Singleton
       abstract fun bindAppRepository(impl: AppRepositoryImpl): AppRepository
   }
   ```

4. `AppRepositoryImpl` создаётся через `@Inject constructor(api: CatalogApi, mapper: AppMapper)`.
   `CatalogApi` приходит из
   [`NetworkModule`](../app/src/main/java/com/example/educationandroidproject/di/NetworkModule.kt)
   (`Retrofit.create(...)`), `AppMapper` — через собственный `@Inject constructor()`.
5. `@Singleton` гарантирует один экземпляр репозитория, API и БД на всё приложение.
6. `MyApplication` (`@HiltAndroidApp`) создаёт корневой компонент, `MainActivity`
   (`@AndroidEntryPoint`) — точку внедрения для экранов.

Итоговый граф:

```
ListAppViewModel
  └── AppRepository (interface)
        └── AppRepositoryImpl        @Singleton, @Inject constructor
              ├── CatalogApi          @Provides в NetworkModule
              │     └── Retrofit       @Provides
              │           ├── OkHttpClient @Provides
              │           └── Json     @Provides
              └── AppMapper           @Singleton, @Inject constructor
```

### Второй пример: `DetailViewModel` и аргументы навигации

```kotlin
// presentation/appdetails/viewModel/DetailViewModel.kt
@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: AppDetailsRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val destination = savedStateHandle.toRoute<DetailDestination>()
    private val appId = destination.appId
    ...
}
```

Здесь Hilt внедряет не только репозиторий, но и `SavedStateHandle`. Благодаря type-safe
навигации (`DetailDestination(val appId: String)` в `AppNavHost.kt`) `appId` читается
типизированно, без ручного разбора строки маршрута.

Поток данных детального экрана:

1. `AppDetailScreen` получает `DetailViewModel` через `hiltViewModel()` и подписывается на
   `state` (строки 36–41).
2. `init` вызывает `fetchAppDetails(appId)` и `observeAppDetails(appId)`.
3. `fetchAppDetails` идёт в `CatalogApi.getAppById(id)`, маппит в `AppItem`, сохраняет в Room
   (`@Upsert`), сохраняя текущее значение `isInWishlist`.
4. `observeAppDetails` возвращает `Flow<AppItem>` из Room.
5. ViewModel собирает поток и обновляет `AppDetailsState.Content`; Compose перерисовывается.
6. `toggleWishlist()` делает `UPDATE ... NOT isInWishlist`; Room эмитит новую строку, и UI
   обновляется сам — вручную состояние избранного менять не нужно.

## 5. Навигация

[`AppNavHost.kt`](../app/src/main/java/com/example/educationandroidproject/navigation/AppNavHost.kt):

- `ListDestination` — стартовый экран со списком.
- `DetailDestination(appId: String)` — детальный экран; аргумент передаётся type-safe.
- Клик по карточке: `navController.navigate(DetailDestination(app.id))`.
- Клик по элементу витрины: переход на другую деталь с `popUpTo<ListDestination>` и
  `launchSingleTop`, чтобы не копить одинаковые экраны в back stack.

## 6. Состояние и контракты

`ListAppContract.kt`:

```kotlin
sealed interface ListAppState {
    data object Loading : ListAppState
    data class Content(val apps: List<AppItem>, val ratings: Map<String, Float> = emptyMap()) : ListAppState
    data class Error(val message: String) : ListAppState
}

sealed interface ListAppEvent {
    data object ShowSnackbar : ListAppEvent
}
```

`AppDetailsState.kt` аналогично описывает `Loading / Error / Content(app, showcaseApps, installState)`,
плюс `InstallState: NotInstalled / Installing(progress) / Installed`.

Правило: экран должен исчерпывающе обработать все ветки `sealed interface`; добавление новой
ветки — повод проверить все `when`.

## 7. Тесты

| Тест | Что проверяет |
| :--- | :--- |
| [`AppMapperTest.kt`](../app/src/test/java/com/example/educationandroidproject/data/mapper/AppMapperTest.kt) | маппинг DTO → домен, пустые строки, списки |
| [`AppRepositoryImplTest.kt`](../app/src/test/java/com/example/educationandroidproject/data/repository/AppRepositoryImplTest.kt) | `getApps`, `getAppById`, последовательные и параллельные рейтинги (Mockito) |
| [`GetAppsUseCaseTest.kt`](../app/src/test/java/com/example/educationandroidproject/domain/usecase/GetAppsUseCaseTest.kt) | делегирование в репозиторий, пустой список, проброс исключения |
| [`ExampleUnitTest.kt`](../app/src/test/java/com/example/educationandroidproject/ExampleUnitTest.kt) | шаблонный smoke-тест |
| [`ExampleInstrumentedTest.kt`](../app/src/androidTest/java/com/example/educationandroidproject/ExampleInstrumentedTest.kt) | проверка package name на устройстве |

Стек тестов: JUnit4, Mockito + Mockito-Kotlin, `kotlinx-coroutines-test` (`runTest`).
Команды запуска — в [AGENTS.md](../AGENTS.md#2-команды).

## 8. Сборка и конфигурация

- Версии зависимостей — [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).
- Модуль — [`app/build.gradle.kts`](../app/build.gradle.kts): Compose, Hilt/KSP, Room/KSP,
  Retrofit, Coil, сериализация, тесты.
- `BASE_URL` и таймауты — в `NetworkModule`; `usesCleartextTraffic="true"` в
  [`AndroidManifest.xml`](../app/src/main/AndroidManifest.xml) нужен из-за HTTP.
- Разрешение `INTERNET` объявлено там же.

## 9. Правила изменения архитектуры

- Новый экран: destination в `AppNavHost`, `Screen` в `screens/`, ViewModel + state/event
  в `viewModel/`, компоненты в `components/`.
- Новый источник данных: интерфейс в `domain/repository`, реализация в `data/repository`,
  binding в `RepositoryModule`, DTO и маппинг в `data`.
- Новый use case: класс в `domain/usecase` с `@Inject constructor` и `operator fun invoke`.
- Не тяните `Context`, `Retrofit`, `Room` или DTO в `presentation` и `domain`.
- Меняя модель/сущность, обновите маппер и тесты; для Room — версию БД и миграцию.

## 10. Известные особенности и технический долг

Это не инструкция «так правильно», а честное описание текущего состояния. Новый код не должен
тиражировать эти отклонения.

1. **`AppItem` в пакете `data`.** Файл лежит в `domain/model/`, но объявляет
   `package com.example.educationandroidproject.data`; domain-интерфейсы импортируют
   `data.AppItem`. Формально это нарушает направление зависимостей. Исправление требует
   согласованного переименования пакета во всех слоях.
2. **`GetAppsUseCase` не используется.** `ListAppViewModel` вызывает репозиторий напрямую;
   use case существует и покрыт тестами. Либо подключите его, либо удалите — но не оставляйте
   «третью ветку» логики.
3. **Витрина на детальном экране пуста.** `DetailViewModel` всегда кладёт
   `showcaseApps = emptyList()` и нигде их не загружает, поэтому `AppShowcase` не отображает
   приложения.
4. **Рейтинги — заглушка.** `CatalogApi.getRating()` не ходит в сеть, а ждёт 1,5 секунды и
   возвращает случайное число. Замеры из
   [`ANSWERS.md`](../app/src/main/java/com/example/educationandroidproject/ANSWERS.md)
   относятся к этой имитации.
5. **Строки.** Часть текста захардкожена в Composable (`"Ошибка загрузки"`,
   `"Отменить (...)"`, `contentDescription = "Wishlist"`); новые строки добавляйте в
   `strings.xml`.
6. **Ошибка загрузки деталей.** Если `fetchAppDetails` упал, а в Room ещё нет записи,
   показывать нечего: `observeAppDetails` не отдаёт `AppItem`, поэтому экран останется в
   `Loading` (либо `catch` переведёт его в `Error("Ошибка БД: ...")`). Сетевая ошибка при уже
   загруженном `Content` состояние не затирает — это сделано намеренно.
7. **Неиспользуемые импорты.** В `ListAppViewModel` импортированы `CancellationException`,
   `Dispatchers`, `withContext`, но не используются. Чистите при правках файла.
8. **Плоские пакеты presentation.** Папки `screens/`, `components/`, `viewModel/` не отражены
   в package-декларациях (кроме `DetailViewModel`/`AppDetailsState`). Ориентируйтесь на
   `package` в файле, а не на путь.
