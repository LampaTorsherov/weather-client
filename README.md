# Yandex Weather Client

Консольный клиент API Яндекс Погоды на Java. Учебный проект, предназначенный для получения прогноза погоды по
географическим координатам.

Приложение выводит исходный JSON-ответ API, текущую температуру и среднюю дневную температуру за указанный период
прогноза.

## Требования

- JDK 25.
- Доступ к Maven Central, Gradle Plugin Portal и серверу дистрибутивов Gradle для первой сборки.
- API-ключ Яндекс Погоды и доступ к сети для запуска приложения.

Отдельно устанавливать Gradle не требуется: в проекте используется Gradle Wrapper (9.6.0).

## Сборка

**Windows:**

```powershell
.\gradlew.bat clean test shadowJar
```

**Linux / macOS:**

```bash
bash ./gradlew clean test shadowJar
```

Исполняемый JAR со всеми зависимостями будет создан по пути `build/libs/weather.jar`.

## Конфигурация

Создайте файл `config.json` в рабочей директории приложения:

```json
{
  "key": "YOUR_API_KEY",
  "timeout": 5000
}
```

| Параметр | Назначение |
|---|---|
| `key` | API-ключ Яндекс Погоды. |
| `timeout` | Таймаут HTTP-запроса в миллисекундах. При значении 0 таймаут не устанавливается. |

Если файл отсутствует, конфигурация считывается из переменных окружения:

| Переменная | Назначение |
|---|---|
| `YANDEX_WEATHER_API_KEY` | Обязательный API-ключ Яндекс Погоды. |
| `YANDEX_WEATHER_API_TIMEOUT` | Таймаут HTTP-запроса в миллисекундах (по умолчанию 5000). |

Если файл `config.json` существует, он имеет приоритет над переменными окружения.

**Windows (PowerShell):**

```powershell
$env:YANDEX_WEATHER_API_KEY = "YOUR_API_KEY"
$env:YANDEX_WEATHER_API_TIMEOUT = "10000"
```

**Linux / macOS:**

```bash
export YANDEX_WEATHER_API_KEY="YOUR_API_KEY"
export YANDEX_WEATHER_API_TIMEOUT=10000
```

Не добавляйте файл с действительным API-ключом в репозиторий.

## Запуск

```bash
java -jar build/libs/weather.jar 55.75 37.62 3
```

Аргументы передаются в следующем порядке:

| Аргумент | Назначение |
|---|---|
| `lat` | Географическая широта. |
| `lon` | Географическая долгота. |
| `limit` | Количество дней прогноза (положительное целое число). |

В примере запрашивается прогноз для Москвы на три дня. Средняя температура рассчитывается по доступным в ответе
дневным температурам (`temp_avg`) в пределах указанного количества дней.

## Тестирование

**Windows:**

```powershell
.\gradlew.bat test
```

**Linux / macOS:**

```bash
bash ./gradlew test
```

Тесты на JUnit проверяют разбор аргументов, конфигурацию, обработку JSON и вычисление средней температуры. Для
выполнения тестов не требуется действительный API-ключ или обращение к погодному API.

## Docker

Dockerfile использует многоэтапную сборку:

1. В образе Eclipse Temurin 25 JDK компилируется приложение и собирается исполняемый JAR.
2. С помощью `jdeps` определяются необходимые Java-модули, а `jlink` формирует минимальный Java Runtime.
3. В финальный образ на базе Debian Trixie Slim копируются только Java Runtime и `weather.jar`.

Исходники, Gradle и JDK не входят в финальный образ. По умолчанию таймаут HTTP-запроса составляет 5000 мс.

### Локальная сборка и запуск

Для контейнеризации требуется Docker с поддержкой Linux-контейнеров. Собирать JAR на хосте предварительно не нужно:

```bash
docker build --platform linux/amd64 -t weather-client:test .
```

Установите переменную `YANDEX_WEATHER_API_KEY` в окружении хоста (см. раздел «Конфигурация»), затем запустите контейнер:

```bash
docker run --rm -e YANDEX_WEATHER_API_KEY -e YANDEX_WEATHER_API_TIMEOUT=10000 weather-client:test 55.75 37.62 3
```

Ключ передаётся только при запуске контейнера и не включается в Docker-образ.

### Запуск опубликованного образа

Образы публикуются в [GitHub Container Registry](https://github.com/LampaTorsherov/weather-client/pkgs/container/weather-client)
под именем `ghcr.io/lampatorsherov/weather-client`. Тег имеет формат `sha-COMMIT_SHA`, где `COMMIT_SHA` — полный
SHA коммита, из которого собран образ.

Выберите существующий тег на странице пакета, замените `sha-COMMIT_SHA` на него и выполните:

```bash
docker pull ghcr.io/lampatorsherov/weather-client:sha-COMMIT_SHA
docker run --rm -e YANDEX_WEATHER_API_KEY -e YANDEX_WEATHER_API_TIMEOUT=10000 ghcr.io/lampatorsherov/weather-client:sha-COMMIT_SHA 55.75 37.62 3
```

Для запуска необходим действительный API-ключ, установленный в окружении хоста.

## CI/CD

Workflow [CI/CD](https://github.com/LampaTorsherov/weather-client/actions) описан в файле
`.github/workflows/ci-cd.yml` и запускается при push, pull request и вручную:

- `build` — сборка Java-приложения, автоматические тесты, кэширование Gradle и выгрузка исполняемого JAR.
- `docker` — после успешного выполнения `build` на ветке `main` собирает Docker-образ архитектуры
  `linux/amd64`, присваивает ему тег по SHA коммита и публикует в GHCR. Для авторизации используется
  встроенный `GITHUB_TOKEN` с разрешением `packages: write`. При pull request публикация не выполняется.

Действительный API-ключ Яндекс Погоды для выполнения workflow не требуется.
