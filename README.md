# Community Service

Сервис сообществ, членства, постов, комментариев и ленты публикаций в рамках проекта Shelf.

Стек: Java 21, Spring Boot 4.1.2, Spring Data JPA, PostgreSQL 17, Flyway, AWS SDK for Java. Сборка - Gradle Wrapper. Для локального хранения изображений используется Garage.

## Локальный запуск

Требования: JDK 21, Docker Engine с Docker Compose и запущенные User Service и Catalog Service.

Команды для PowerShell из корня репозитория:

### 1. Переменные окружения

`.env`:

```dotenv
SERVICE_TOKEN=<токен Community Service для межсервисных запросов>
COMMUNITY_DB_PASSWORD=<пароль локальной БД>
GARAGE_RPC_SECRET=<64 HEX символа>
AWS_ACCESS_KEY_ID=GK<32 HEX символа>
AWS_SECRET_ACCESS_KEY=<64 HEX символа>
COMMUNITY_S3_PORT=13900
```

При необходимости для генерации значений необходимых S3 Garage можно выполнить:

```powershell
function New-HexSecret([int]$ByteCount) {
    $bytes = New-Object byte[] $ByteCount
    $random = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try {
        $random.GetBytes($bytes)
        return [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
    } finally {
        $random.Dispose()
    }
}

New-HexSecret 32                 # GARAGE_RPC_SECRET
'GK' + (New-HexSecret 16)        # AWS_ACCESS_KEY_ID
New-HexSecret 32                 # AWS_SECRET_ACCESS_KEY
```

Для запуска необходимо загрузить переменные окружения:

```powershell
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#=\s]+)\s*=(.*)$') {
        [Environment]::SetEnvironmentVariable(
            $matches[1], $matches[2].Trim().Trim('"').Trim("'"), 'Process'
        )
    }
}
```

### 2. Файлы уборки изображений

Подготовить каталог и файлы перед первым запуском:

```powershell
$cleanupDirectory = './storage/orphan-files-cleanup'
New-Item -ItemType Directory -Path $cleanupDirectory -Force | Out-Null

if (-not (Test-Path "$cleanupDirectory/keys.txt")) {
    New-Item -ItemType File -Path "$cleanupDirectory/keys.txt" | Out-Null
}
if (-not (Test-Path "$cleanupDirectory/cursor.txt")) {
    Set-Content -Path "$cleanupDirectory/cursor.txt" -Value '0' -Encoding ascii -NoNewline
}
```

`keys.txt` содержит ключи изображений для повторного удаления, по одному на строку. `cursor.txt` хранит позицию чтения; начальное значение — `0`.

Каталог должен быть доступен приложению для чтения и записи. Файлы сохраняются между запусками; существующий курсор не сбрасывается. При запуске приложения в контейнере каталог подключается как постоянный volume. Путь задаётся свойством `s3.orphan-cleanup.directory` относительно рабочей директории приложения.

### 3. Запуск приложения

```powershell
docker compose up -d
.\gradlew.bat bootRun
```

Compose запускает PostgreSQL и Garage. Приложение получает параметры подключения к БД через Spring Boot Docker Compose integration. Миграции Flyway применяются при запуске. Garage создаёт бакет `community-images` с указанными ключами доступа.

| Сервис | Адрес по умолчанию |
| --- | --- |
| Community Service | `http://localhost:8080` |
| User Service | `http://localhost:8081` |
| Catalog Service | `http://localhost:8082` |
| Garage | `http://localhost:13900` |

Порт PostgreSQL назначается Docker:

```powershell
docker compose port postgres 5432
```

Остановка контейнеров:

```powershell
docker compose down
```

## Конфигурация

Настройки приложения находятся в `src/main/resources/application.properties`.

| Свойство | Значение по умолчанию |
| --- | --- |
| `service.user-service.url` | `http://localhost:8081` |
| `service.catalog-service.url` | `http://localhost:8082` |
| `s3.base-url` | `http://localhost:${COMMUNITY_S3_PORT:13900}` |
| `s3.region` | `garage` |
| `s3.bucket` | `community-images` |
| `s3.download-url-ttl` | `15m` |
| `s3.cleanup.interval` | `PT3M` — пауза между запусками уборки задач из БД |
| `s3.orphan-cleanup.interval` | `PT5S` — пауза между запусками уборки из файла |
| `s3.orphan-cleanup.directory` | `./storage/orphan-files-cleanup` |
| `logging.file.name` | `logs/community.log` |
| `spring.servlet.multipart.max-file-size` | `10MB` |
| `spring.servlet.multipart.max-request-size` | `11MB` |

`SERVICE_TOKEN` используется для авторизации Community Service в соседних сервисах. `AWS_ACCESS_KEY_ID` и `AWS_SECRET_ACCESS_KEY` — ключи доступа к S3.

Для переопределения адресов:

```powershell
.\gradlew.bat bootRun --args="--service.user-service.url=http://localhost:18081 --service.catalog-service.url=http://localhost:18082"
```

Для внешней БД задаются `spring.datasource.url`, `spring.datasource.username`, `spring.datasource.password` и `spring.docker.compose.enabled=false`.

Для Yandex Object Storage: `s3.base-url=https://storage.yandexcloud.net`, `s3.region=ru-central1`, `s3.bucket=<имя бакета>`. Бакет закрытый; ключ доступа должен разрешать чтение, загрузку и удаление объектов.

## API

Базовый путь: `/api/v1`.

[Swagger UI](http://localhost:8080/swagger-ui.html) · [OpenAPI JSON](http://localhost:8080/v3/api-docs)

Формат JSON-полей — `snake_case`. Идентификаторы сообществ, пользователей, постов и комментариев — UUID. Идентификаторы объектов каталога и категорий — целые числа. В multipart поле `catalog_object_id` передаётся строкой с положительным целым числом. Время — ISO 8601 UTC.

Для операций записи требуется access token User Service:

```http
Authorization: Bearer <access_token>
```

Чтение доступно без токена. Переданный недействительный токен возвращает `401`.

### Сообщества

| Метод | Путь | Назначение | Ответ |
| --- | --- | --- | --- |
| POST | `/communities` | Создать сообщество | `201`, сообщество |
| GET | `/communities` | Поиск по названию; параметры `q`, `limit`, `cursor` | `200`, страница сообществ |
| GET | `/communities/{id}` | Получить сообщество | `200`, сообщество |
| PATCH | `/communities/{id}` | Изменить название или политику публикации | `200`, сообщество |
| DELETE | `/communities/{id}` | Удалить сообщество | `204` |
| POST | `/communities/{id}/join` | Вступить в сообщество | `200`, `{"joined":true}` |
| DELETE | `/communities/{id}/membership` | Выйти из сообщества | `204` |
| GET | `/communities/{id}/members` | Список участников | `200`, массив участников |
| GET | `/users/{id}/communities` | Получить сообщества пользователя; параметры `limit`, `cursor` | `200`, страница сообществ |

Тело создания и редактирования (`application/json`):

```json
{
  "name": "Книжный клуб",
  "posting_policy": "all_members"
}
```

- Название: 3–64 символа после удаления пробелов по краям, уникальное без учёта регистра.
- Параметр `q` задаёт поиск по подстроке названия без учёта регистра. Пробелы по краям удаляются. Минимальная длина непустого запроса — 2 символа; иначе возвращается `400 QUERY_TOO_SHORT`. Без `q` или с пустым значением возвращается общий список.
- Владелец может иметь до 10 сообществ. При создании он получает членство с ролью `owner`.
- `posting_policy`: `all_members` — публикация участниками, `owner_only` — только владельцем. Значение по умолчанию при создании — `all_members`.
- Редактирование и удаление доступны владельцу. При редактировании пропущенные поля не изменяются.
- Повторное вступление не создаёт дубликат членства. Владелец не может выйти. Выход без членства возвращает `404`.
- Доступ к списку сообществ пользователя проверяется через User Service. Запрет просмотра и отсутствие пользователя возвращают `404`.
- При удалении сообщества удаляются его членства, посты и комментарии.

Ответ сообщества:

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "name": "Книжный клуб",
  "owner_id": "22222222-2222-4222-8222-222222222222",
  "visibility": "public",
  "posting_policy": "all_members",
  "member_count": 1,
  "my_membership": "owner"
}
```

Элемент списка сообществ:

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "name": "Книжный клуб",
  "image_url": null,
  "member_count": 1,
  "visibility": "public",
  "my_membership": "owner"
}
```

`my_membership`: `owner`, `member` или `null`. `visibility` — `public`, `image_url` сообщества — `null`.

Сообщество также содержит поле `rules` с правилами сообщества. Его можно передать при создании и изменении настроек, а GET `/communities/{id}` возвращает сохранённое значение. `GET /communities/{id}/members` возвращает `user_id`, `role` и `joined_at` для каждого участника.

### Посты и лента

| Метод | Путь | Назначение | Ответ |
| --- | --- | --- | --- |
| POST | `/communities/{id}/posts` | Создать пост | `201`, пост |
| GET | `/communities/{id}/posts` | Посты сообщества; параметры `limit`, `cursor` | `200`, страница постов |
| GET | `/posts/{id}` | Получить пост | `200`, пост |
| DELETE | `/posts/{id}` | Удалить пост | `204` |
| GET | `/feed` | Лента; параметры `limit`, `cursor` | `200`, страница постов |

Создание: `multipart/form-data`, обязательный заголовок `Idempotency-Key`.

| Поле | Содержимое | Ограничение |
| --- | --- | --- |
| `text` | Текст поста | До 10 000 символов Unicode |
| `image` | Изображение | Один файл JPEG, PNG, GIF или WebP, до 10 МиБ и 16 000 000 пикселей (`width × height`) |
| `catalog_object_id` | ID объекта каталога | Один опубликованный объект |

Обязателен непустой текст или изображение. Пустой файл отклоняется. Формат изображения определяется по содержимому. Общий размер multipart-запроса — до 11 МиБ.

```powershell
curl.exe -X POST "http://localhost:8080/api/v1/communities/<community_id>/posts" `
  -H "Authorization: Bearer <access_token>" `
  -H "Idempotency-Key: <unique_request_key>" `
  -F "text=Обсуждаем новую книгу" `
  -F "image=@C:/images/cover.png"
```

- Создавать посты могут участники с правом публикации согласно `posting_policy`.
- Лимит: 10 постов за последний час на пользователя. Удаление постов не сбрасывает лимит.
- Перед сохранением поста Community Service проверяет наличие объекта в ответе Catalog resolve. По контракту resolve возвращает только опубликованные объекты.
- Повтор с тем же ключом и содержимым возвращает созданный пост; с другим содержимым — `409 IDEMPOTENCY_CONFLICT`. Ключ привязан к пользователю и удаляется вместе с постом.
- Изображение загружается до завершения создания поста. При откате транзакции создаётся задача его удаления; резервная обработка описана в разделе «Удаление изображений».
- Удаление доступно автору поста и владельцу сообщества. Комментарии удаляются вместе с постом, задача удаления изображения сохраняется в той же транзакции. Изображение удаляется из S3 фоновым обработчиком.
- Для гостя лента содержит посты открытых сообществ. Для пользователя — посты сообществ, в которых он состоит, за исключением заблокированных им авторов.

Ответ поста:

```json
{
  "id": "33333333-3333-4333-8333-333333333333",
  "community_id": "11111111-1111-4111-8111-111111111111",
  "author_id": "22222222-2222-4222-8222-222222222222",
  "author": {
    "id": "22222222-2222-4222-8222-222222222222",
    "username": "reader",
    "avatar_url": null
  },
  "text": "Обсуждаем новую книгу",
  "image_url": null,
  "catalog_object": {
    "id": 42,
    "title": "Название книги",
    "category_id": 1,
    "image_url": null,
    "rating_summary": {
      "average": 4.5,
      "count": 12
    }
  },
  "created_at": "2026-12-08T10:00:00Z",
  "comment_count": 0
}
```

В списках используется тот же формат, текст сокращается до 300 символов Unicode, включая `...`. Отдельный пост возвращается с полным текстом. `image_url` — подписанная ссылка со сроком действия 15 минут по умолчанию.

Без соответствующих данных `text`, `image_url`, `catalog_object`, `rating_summary` и `author` могут быть `null`.

### Комментарии

| Метод | Путь | Назначение | Ответ |
| --- | --- | --- | --- |
| POST | `/posts/{id}/comments` | Создать комментарий | `201`, комментарий |
| GET | `/posts/{id}/comments` | Комментарии поста; параметры `limit`, `cursor` | `200`, страница комментариев |
| DELETE | `/comments/{id}` | Удалить комментарий | `204` |

Тело создания (`application/json`):

```json
{
  "text": "Мой комментарий"
}
```

- Комментирование доступно авторизованным пользователям независимо от членства и политики публикации.
- Текст обязателен, не может состоять только из пробелов. Максимальная длина — 2000 единиц UTF-16.
- Комментарии плоские, без вложенных ответов.
- Лимит: один комментарий за 10 секунд на пользователя. Удаление не сбрасывает лимит.
- Удаление доступно автору комментария и владельцу сообщества.

Ответ создания и элемент списка:

```json
{
  "id": "44444444-4444-4444-8444-444444444444",
  "post_id": "33333333-3333-4333-8333-333333333333",
  "author_id": "22222222-2222-4222-8222-222222222222",
  "text": "Мой комментарий",
  "created_at": "2026-12-08T10:00:00Z"
}
```

### Пагинация

| Параметр | Значение |
| --- | --- |
| `limit` | 1–20, по умолчанию 20 |
| `cursor` | Значение `next_cursor` предыдущего ответа; для первой страницы отсутствует |

Все списки возвращают объект:

```json
{
  "items": [],
  "next_cursor": null
}
```

`items` содержит элементы соответствующего типа. `next_cursor: null` означает конец списка. При переходе между страницами параметры поиска сохраняются.

Без поиска сообщества сортируются по названию без учёта регистра, затем по UUID по возрастанию. При поиске сначала возвращаются полные совпадения, затем совпадения начала названия, затем остальные вхождения. Внутри каждой группы — название без учёта регистра и UUID по возрастанию. При переходе между страницами нужно сохранять тот же `q`.

Посты и комментарии сортируются по времени создания и UUID по убыванию.

Курсор постов фиксирует время начала просмотра. Новые посты доступны при повторном запросе первой страницы.

### Ошибки

```json
{
  "error": {
    "code": "POST_NOT_FOUND",
    "message": "Post not found"
  },
  "request_id": "55555555-5555-4555-8555-555555555555"
}
```

`code` — код ошибки, `message` — описание, `request_id` — идентификатор запроса для сопоставления с логами.

| HTTP | Коды |
| --- | --- |
| `400` | `QUERY_TOO_SHORT`, `VALIDATION_FAILED`, `INVALID_REQUEST_BODY`, `INVALID_REQUEST_HEADER`, `INVALID_CURSOR`, `POST_TEXT_TOO_LONG`, `POST_CONTENT_REQUIRED`, `INVALID_CATALOG_OBJECT_ID`, `CATALOG_OBJECT_UNAVAILABLE`, `INVALID_POST_IMAGE` |
| `401` | `UNAUTHORIZED` |
| `403` | `FORBIDDEN` |
| `404` | `COMMUNITY_NOT_FOUND`, `POST_NOT_FOUND`, `COMMENT_NOT_FOUND`, `MEMBERSHIP_NOT_FOUND`, `NOT_FOUND` |
| `409` | `COMMUNITY_NAME_TAKEN`, `IDEMPOTENCY_CONFLICT` |
| `413` | `PAYLOAD_TOO_LARGE` |
| `429` | `COMMUNITY_OWNER_LIMIT`, `POST_CREATION_LIMIT_EXCEEDED`, `COMMENT_CREATION_LIMIT_EXCEEDED` |
| `500` | `INTERNAL_SERVER_ERROR` |
| `503` | `SERVICE_UNAVAILABLE` |

## Удаление изображений

При удалении поста или сообщества задачи удаления изображений сохраняются в БД в одной транзакции с удалением данных. Фоновый обработчик выбирает до 1000 задач и выполняет пакетное удаление из S3. При частичном успехе задачи для удалённых объектов убираются из таблицы, для остальных увеличивается счётчик попыток. При ошибке запроса целиком все задачи остаются для повтора. Пауза между запусками — 3 минуты.

После отката создания поста задача удаления загруженного изображения сохраняется в отдельной транзакции. Если открыть транзакцию не удалось или произошёл отказ доступа к ресурсу БД, выполняется одна попытка прямого удаления из S3. При её неудаче ключ дописывается в `keys.txt`. Ошибки регистрируются в `logs/community.log`.

Файловый обработчик читает один ключ с сохранённой позиции и удаляет соответствующий объект из S3. После успеха курсор продвигается; при ошибке остаётся прежним для повторной попытки. Пауза между запусками — 5 секунд.

## Интеграции

Внутренние запросы авторизуются заголовком `Authorization: Bearer <SERVICE_TOKEN>`.

| Сервис | Endpoint | Назначение |
| --- | --- | --- |
| User Service | `POST /internal/auth/introspect` | Проверка access token |
| User Service | `POST /internal/users/previews` | Получение данных авторов по `user_ids` |
| User Service | `POST /internal/users/access-check` | Проверка доступа к списку сообществ пользователя |
| User Service | `GET /internal/users/{id}/blocked-user-ids` | Получение заблокированных авторов |
| Catalog Service | `POST /internal/catalog/objects/resolve` | Проверка объектов и получение карточек по `object_ids` |

При получении блокировок дополнительно передаётся `X-User-Authorization: Bearer <access_token>`. Данные авторов и объектов каталога запрашиваются наборами для страницы.

## Структура проекта

```text
src/main/java/ru/nsu/community/
├── domain/model/       Доменные модели
├── application/
│   ├── port/in/        Входные порты, команды и результаты
│   ├── port/out/       Выходные порты
│   ├── service/        Бизнес-логика
│   └── support/        Вспомогательные компоненты
└── adapter/
    ├── in/web/         HTTP API, DTO, маппинг, обработка ошибок
    ├── in/security/    Аутентификация и авторизация
    └── out/            БД, внешние сервисы, S3, проверка изображений

src/main/resources/db/migration/  Миграции Flyway
src/test/                         Тесты
compose.yaml                      PostgreSQL и Garage
garage.toml                       Настройки Garage
```

## Сборка и тесты

```powershell
.\gradlew.bat test
.\gradlew.bat bootJar
```

Собранный JAR находится в `build/libs`.
