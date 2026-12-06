# Expense Budget (Разходи и бюджет)

Android приложение за следене на лични разходи и месечни бюджети по категории.

## Идея

Expense Budget помага на потребителя да записва разходите си, да ги групира в категории и да вижда дали се вписва в месечния си бюджет. Приложението работи изцяло офлайн, а данните се пазят локално в Room база.

## Как работи

Потребителят добавя разход (сума в евро, категория, дата, бележка) от екрана **Add expense**. Записът отива в локалната Room база, а списъкът се обновява автоматично чрез `Flow`. Разход се редактира с докосване и се трие с плъзване (с **Undo**). Категориите се управляват отделно; категория, към която има разходи, не може да се изтрие. За всяка категория се задава месечен бюджет. Екранът **Summary** показва общата сума за месеца и прогрес по категории: зелено под 80 %, оранжево от 80 %, червено над 100 %. Сумите се пазят като цели евроценти, без грешки от закръгляне. Бутонът **Share** в Expenses съставя текстов отчет за месеца и го изпраща през Android Share Intent към избрано приложение. Данните се запазват след рестарт. Поддържат се светла и тъмна тема.

## Архитектура

Приложението следва **MVVM + Repository** с ръчен dependency injection (`AppContainer` + `ViewModelFactory`). Има една `MainActivity` с `BottomNavigationView` и четири фрагмента (Navigation Component).

```mermaid
flowchart LR
    UI[Fragments + ViewBinding] --> VM[ViewModels<br/>StateFlow]
    VM --> REPO[Repositories]
    REPO --> DAO[Room DAO]
    DAO --> DB[(SQLite)]
    VM --> DOM[Domain: AmountParser,<br/>BudgetCalculator, ReportFormatter]
```

Примерна връзка между слоевете:

```kotlin
class ExpenseRepository(private val dao: ExpenseDao) {
    fun observeMonth(range: MonthRange): Flow<List<ExpenseWithCategory>> =
        dao.observeBetween(range.startMillis, range.endMillis)
}
```

## Потребителски поток

1. Старт → екран **Expenses** (списък за избрания месец).
2. **+** → **Add expense** → попълване → **Save** → връщане към списъка.
3. Докосване на разход → редакция; плъзване → изтриване (**Undo**).
4. **Categories** → добавяне, редакция, изтриване, задаване на месечен бюджет.
5. **Summary** → общо за месеца и прогрес по категории.
6. **Share** (в Expenses) → системният избор на приложение с отчета.

## Стъпки за стартиране

1. Клонирай: `git clone https://github.com/KristiyanMakedonski1020/MobileApps2025-2401321020.git`
2. Отвори папката в Android Studio (JDK 17) и изчакай Gradle sync.
3. Стартирай на емулатор или устройство с Android 7.0+ (API 24+).
4. Команди: `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, `./gradlew ktlintCheck`, `./gradlew connectedDebugAndroidTest`.

Готов подписан APK: [`/apk/app-release.apk`](apk/app-release.apk) (≈ 3 MB).

## Тестови акаунти

Не се изискват. Приложението няма вход и работи офлайн.

## Скрийншотове

| Expenses | Add expense | Categories | Summary |
|---|---|---|---|
| ![Expenses](docs/images/expenses.png) | ![Add](docs/images/add_expense.png) | ![Categories](docs/images/categories.png) | ![Summary](docs/images/summary.png) |

| Dark theme | Share | Unit test coverage |
|---|---|---|
| ![Dark](docs/images/dark.png) | ![Share](docs/images/share.png) | ![Coverage](docs/images/coverage.png) |

## Технологии и версии

| Технология | Версия |
|---|---|
| Kotlin / Java | Kotlin (built-in, AGP 9.5.1) / Java 17 |
| Android Gradle Plugin | 9.5.1 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 24 |
| Room + KSP | 2.8.4 + 2.3.10 |
| Navigation Component | 2.8.5 |
| Material Components (Material 3) | 1.14.0 |
| Coroutines / Flow / StateFlow | kotlinx-coroutines |
| Тестове | JUnit4, Turbine, Espresso |
| Качество | ktlint 14.2.0, LeakCanary (debug) |

## Тестове и качество

- Unit тестове: домейн клас-ове (parser, калкулатори, форматиране) и всички ViewModel-и с fake DAO.
- Покритие (Android Studio *Run with Coverage*): общо **28 %** (изискване ≥ 15 %); домейн ≈ 98 %, ViewModel ≈ 94 %.
- UI тест: Espresso `AddExpenseFlowTest` (добавяне на разход и проверка в списъка).
- Код стил: `./gradlew ktlintCheck` без грешки. LeakCanary в debug build, без открити течове.
- Release: R8/minify включен, подписан APK.

## Покритие на изискванията

| Ниво | Реализация |
|---|---|
| 3 | 4 екрана, Navigation Component, Material 3 light/dark |
| 4 | Room (Entity, DAO, Database), Repository, списък в RecyclerView |
| 5 | Пълен CRUD през UI, данните оцеляват след рестарт |
| 6 | Допълнителна функция: Share Intent (отчет за месеца) |

## Автор

Име: Кристиян Николай Македонски,<br>
Специалност: Софтуерно инженерство,<br>
ФН: 2401321020