# Разработка и проверки

## Настройка окружения

1. Откройте корень Soft_Run в Android Studio с поддержкой настроенного Android Gradle Plugin.
2. Установите Android SDK 37. Путь `sdk.dir` задайте через Android Studio или игнорируемый `local.properties`.
3. Выполните синхронизацию Gradle, используя wrapper репозитория.
4. Подготовьте устройство или эмулятор с API 28 и выше.

Конфигурация содержит AGP 9.4.1, Gradle 9.6.0 и Kotlin Compose plugin 2.2.10. Gradle daemon запрашивает JDK 25; совместимость Java-кода установлена в 11. Это разные настройки. Версии проверяйте в `gradle/libs.versions.toml` и `gradle/wrapper/gradle-wrapper.properties`.

## Команды

Запускайте из корня проекта в PowerShell:

| Команда | Назначение |
|---|---|
| `.\gradlew.bat :app:assembleDebug` | Собрать debug APK |
| `.\gradlew.bat :app:installDebug` | Установить debug APK на устройство |
| `.\gradlew.bat :app:testDebugUnitTest` | Запустить JVM-тесты |
| `.\gradlew.bat :app:connectedDebugAndroidTest` | Запустить тесты на устройстве |
| `.\gradlew.bat :app:lintDebug` | Выполнить Android Lint |

На macOS/Linux используйте `./gradlew`. Для установки и инструментальных тестов требуется подключённое устройство или запущенный эмулятор. APK находится в `app/build/outputs/apk/debug/`. Запускайте приложение через Run в Android Studio или после установки с устройства.

## Тестирование

JVM-тесты используют JUnit 4; инструментальные — AndroidJUnit4. Также подключены Espresso и Compose UI Test. Существующие примеры проверяют сложение и имя пакета, но не взаимодействие с интерфейсом. Порог покрытия не установлен.

Именуйте классы `<Subject>Test`, методы — по проверяемому поведению. Добавляйте проверки новой логики и исправленных ошибок. Результаты выполненных команд записывайте в описание изменений и [STATUS.md](STATUS.md).

## Локальная конфигурация

Не сохраняйте SDK-пути, токены и ключи подписи в документации или коммитах. Изменения версий зависимостей выполняйте через каталог версий. При ошибке сборки фиксируйте команду, сообщение и условия воспроизведения.


После `:app:assembleDebug` задача `:app:updateDebugInstaller` автоматически обновляет `SoftRun-install.apk` в корне проекта. Этот файл исключён из Git. Для установки без удаления истории используйте `adb install -r SoftRun-install.apk`.
