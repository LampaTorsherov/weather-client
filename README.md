# Yandex Weather Client

Клиент API Яндекс Погоды на Java с консольным и HTTP-режимами. Учебный проект, предназначенный для получения прогноза
погоды по географическим координатам.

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
.\gradlew.bat clean build shadowJar
```

**Linux / macOS:**

```bash
bash ./gradlew clean build shadowJar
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

| Параметр  | Назначение                                                                       |
|-----------|----------------------------------------------------------------------------------|
| `key`     | API-ключ Яндекс Погоды.                                                          |
| `timeout` | Таймаут HTTP-запроса в миллисекундах. При значении 0 таймаут не устанавливается. |

Если файл отсутствует, конфигурация считывается из переменных окружения:

| Переменная                   | Назначение                                                |
|------------------------------|-----------------------------------------------------------|
| `YANDEX_WEATHER_API_KEY`     | Обязательный API-ключ Яндекс Погоды.                      |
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

| Аргумент | Назначение                                            |
|----------|-------------------------------------------------------|
| `lat`    | Географическая широта.                                |
| `lon`    | Географическая долгота.                               |
| `limit`  | Количество дней прогноза (положительное целое число). |

В примере запрашивается прогноз для Москвы на три дня. Средняя температура рассчитывается по доступным в ответе дневным
температурам (`temp_avg`) в пределах указанного количества дней.

### HTTP-режим

Приложение может работать как HTTP-сервис:

```bash
java -jar build/libs/weather.jar serve
```

По умолчанию слушает порт 8080. Переменная окружения `WEATHER_PORT` позволяет изменить его. API-ключ и таймаут задаются
так же, как при консольном запуске.

```bash
curl -fsS http://127.0.0.1:8080/health
curl -fsS 'http://127.0.0.1:8080/weather?lat=55.75&lon=37.62&limit=3'
```

`GET /health` проверяет готовность процесса, не обращаясь к внешнему API.
`GET /weather` возвращает JSON с полями `currentTemperature` (°C),
`averageForecastTemperature` (°C) и `forecastDays` (фактическое число дней). Невалидные координаты и аргументы дают HTTP
400, ошибка внешнего API — HTTP 502.

Переменная `YANDEX_WEATHER_API_URL` позволяет подменить адрес API для тестирования. При обычном запуске используется
официальный HTTPS-адрес Яндекс Погоды.

## Тестирование

**Windows:**

```powershell
.\gradlew.bat test integrationTest
```

**Linux / macOS:**

```bash
bash ./gradlew test integrationTest
```

Тесты на JUnit проверяют разбор аргументов, конфигурацию, обработку JSON и вычисление средней температуры. Для
выполнения тестов не требуется действительный API-ключ.
`test` запускает unit-тесты; `integrationTest` отдельно проверяет реальный HTTP-обмен между Java-клиентом и локальной
заглушкой внешнего API (метод, параметры, заголовок, обработка данных и ошибки HTTP 403). Обе задачи входят в `check`.

E2E-тесты запускают именно собранный Docker-образ и обращаются к его HTTP API:
проверяют получение прогноза и среднюю температуру, неверные координаты и отказ внешнего API. В Linux, включая
GitHub-hosted runner:

```bash
docker build --platform linux/amd64 -t weather-client:test .
python3 tests/e2e.py weather-client:test
```

Отчёты JUnit (XML/HTML) находятся в `build/test-results/` и `build/reports/tests/`.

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

Ключ передаётся только при запуске контейнера и не включается в Docker-образ. Режим по умолчанию — HTTP-сервис (порт
8080), при передаче трёх координатных аргументов сохраняется консольный режим. Сервис работает от непривилегированного
пользователя.

```bash
docker run --rm -p 127.0.0.1:8080:8080 -e YANDEX_WEATHER_API_KEY weather-client:test
```

### Запуск опубликованного образа

Образы публикуются
в [GitHub Container Registry](https://github.com/LampaTorsherov/weather-client/pkgs/container/weather-client)
под именем `ghcr.io/lampatorsherov/weather-client`. Тег имеет формат `sha-COMMIT_SHA`, где `COMMIT_SHA` — полный SHA
коммита, из которого собран образ.

Выберите существующий тег на странице пакета, замените `sha-COMMIT_SHA` на него и выполните:

```bash
docker pull ghcr.io/lampatorsherov/weather-client:sha-COMMIT_SHA
docker run --rm -e YANDEX_WEATHER_API_KEY -e YANDEX_WEATHER_API_TIMEOUT=10000 ghcr.io/lampatorsherov/weather-client:sha-COMMIT_SHA 55.75 37.62 3
```

Для запуска необходим действительный API-ключ, установленный в окружении хоста.

## CI/CD

Workflow [CI/CD](https://github.com/LampaTorsherov/weather-client/actions) описан в файле
`.github/workflows/ci-cd.yml`. Он запускается при push, pull request и вручную.

```mermaid
flowchart TD
    Start[Push / Pull request / Manual] --> SAST[sast: Semgrep]
    Start --> Secrets[secrets: Gitleaks]
    Start --> Build[build: Unit, integration, JAR]
    Build --> SCA[sca: Trivy]
    Build --> Docker[docker: Build and E2E]
    SAST --> Docker
    Secrets --> Docker
    SCA --> Docker
    Docker --> Main{Main, not PR?}
    Main -->|Yes| Push[Push tested image to GHCR]
    Main -->|No| Done[CI complete]
    Push --> Deploy[deploy: Ansible over SSH]
    Deploy --> Verify[HTTP verification and second deployment]
```

| Job       | Назначение                                                                                                                                                                       |
|-----------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `sast`    | Semgrep с набором правил Java; найденные замечания блокируют pipeline.                                                                                                           |
| `secrets` | Gitleaks проверяет историю Git; нарушения блокируют pipeline. В артефакт попадает обезличенная сводка, не сами секреты.                                                          |
| `build`   | JDK 25, кэш Gradle, unit- и интеграционные тесты, JAR, dependency lock.                                                                                                          |
| `sca`     | Trivy проверяет прямые и транзитивные зависимости из сгенерированного `gradle.lockfile`, включая тестовые. Уязвимости HIGH/CRITICAL блокируют pipeline; полный JSON сохраняется. |
| `docker`  | После всех проверок импортирует тот же dependency lock, выполняет multistage-сборку, E2E-тесты образа, затем на main публикует уже проверенный образ в GHCR.                     |
| `deploy`  | Только main без PR: подключается к приватной сети Tailscale, проверяет SSH host key, запускает Ansible, проверяет HTTP API и повторяет playbook без изменений.                   |

Проверки исходного кода, секретов и Java-тесты могут выполняться параллельно. SCA зависит от сборки, поскольку
анализирует реально разрешённые Gradle зависимости. Docker-образ собирается один раз, E2E выполняется до его публикации.
При ошибке обязательной проверки дальнейшие зависимые этапы не запускаются. На pull request и в других ветках образ
тестируется, но не публикуется и не разворачивается. Тег образа — `sha-COMMIT_SHA`; в Ansible передаётся digest
опубликованного образа.

В workflow artifacts сохраняются:

- `weather` — исполняемый JAR;
- `java-test-reports` — XML и HTML unit- и интеграционных тестов;
- `gradle-lock` — разрешённые версии зависимостей;
- `sast-report`, `secrets-report`, `sca-report` — результаты проверок безопасности;
- `e2e-report` — результаты сквозных тестов;
- `deployment-reports` — журналы двух запусков Ansible.

## Деплой

Удалённая Linux VM должна иметь Docker Engine, Python 3 и SSH-доступ через Tailscale из GitHub-hosted runner.
Пользователю деплоя нужен беспарольный sudo. GHCR-пакет публичный, поэтому сервер может скачивать образ без учётных
данных Registry.

В Actions Secrets необходимо добавить:

| Secret                   | Назначение                                                   |
|--------------------------|--------------------------------------------------------------|
| `TAILSCALE_AUTHKEY`      | Временное подключение runner к tailnet.                      |
| `DEPLOY_HOST`            | Адрес VM в tailnet.                                          |
| `DEPLOY_USER`            | SSH-пользователь.                                            |
| `DEPLOY_SSH_KEY`         | Приватный ключ SSH.                                          |
| `DEPLOY_KNOWN_HOSTS`     | Доверенный публичный host key сервера в формате known_hosts. |
| `YANDEX_WEATHER_API_KEY` | Действующий API-ключ Яндекс Погоды.                          |

Публикация использует штатный `GITHUB_TOKEN` с разрешением `packages: write`. Приватный SSH-ключ записывается только во
временный файл runner с правами 0600 и удаляется после работы. Адрес и пользователь передаются через переменные
окружения. Ansible задачи, содержащие API-ключ, используют `no_log: true`.

Playbook `ansible/deploy.yml` обеспечивает наличие зависимостей и запущенный Docker, поддерживает один контейнер
`weather-client` с фиксированным именем, политикой перезапуска
`unless-stopped` и образом по неизменяемому digest. Порт опубликован на loopback VM, поэтому сервис доступен с самой VM,
но не выставлен в интернет.

После установки контейнера Ansible запрашивает `/health` и настоящий прогноз через `/weather`, проверяет HTTP 200 и
числовые поля результата. Затем workflow повторно запускает тот же playbook с теми же параметрами и требует
`changed=0`, `unreachable=0`, `failed=0` в PLAY RECAP.

Проверка с сервера:

```bash
sudo docker ps --filter name=weather-client
curl -fsS http://127.0.0.1:8080/health
curl -fsS 'http://127.0.0.1:8080/weather?lat=55.75&lon=37.62&limit=3'
```

Для VM Multipass эти же команды можно выполнить через `multipass shell weather-deploy`. В CI настоящий ключ используется
только на этапе деплоя; тесты работают с локальной заглушкой. По истечении срока действия API-ключа обновите
соответствующий GitHub Secret и повторите pipeline на main: Ansible обновит конфигурацию контейнера. VM должна быть
запущена для деплоя.
