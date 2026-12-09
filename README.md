# Media CMS: бэкенд мультиформатного медиапортала

[![CI](https://github.com/anastasiia22koroleva/media-cms/actions/workflows/ci.yml/badge.svg)](https://github.com/anastasiia22koroleva/media-cms/actions/workflows/ci.yml)

Итоговый проект по дисциплине «Язык Java»: система управления контентом для медиапортала со статьями,
видео и подкастами.

Автор: Анастасия Королева.

- **CRUD** для трёх типов контента: статьи (заголовок, текст, автор, дата публикации), видео (заголовок,
  URL, длительность), подкасты (заголовок, URL аудиофайла, список эпизодов).
- **Регистрация и вход** по JWT, три роли с разными правами. Выход отзывает токен, смена роли - все
  токены пользователя.
- **Redis**: топ-10 популярного на Sorted Set, атомарные счётчики просмотров (INCR), кэш карточек
  через `@Cacheable`.
- **Документация API** в Swagger UI и файлом [`docs/openapi.yaml`](docs/openapi.yaml).
- **Развёртывание** одной командой через Docker Compose, [сценарий использования](docs/demo.md) скриптом.
- **54 теста** на настоящих Postgres и Redis (Testcontainers), покрытие строк 97,6 %.

## Стек

Java 17, Spring Boot 3.5 (Web, Data JPA, Data Redis, Cache, Security, OAuth2 Resource Server, Validation,
Actuator), PostgreSQL 17 + Flyway, Redis 7.2, springdoc-openapi, Gradle 9, JUnit 5, Testcontainers, JaCoCo,
Docker Compose, GitHub Actions.

## Запуск

Нужен Docker с Compose.

```bash
cp .env.example .env          # пароли, секрет JWT и первый администратор
docker compose up -d --build  # Postgres, Redis и приложение
```

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI: http://localhost:8080/v3/api-docs.yaml
- Состояние: http://localhost:8080/actuator/health

При первом запуске Flyway создаёт схему, а приложение заводит администратора из `ADMIN_USERNAME` и
`ADMIN_PASSWORD`. Сценарий использования целиком, от регистрации до выхода:

```bash
bash demo/demo.sh
```

Скрипт делает 33 запроса через `curl` и проверяет код каждого ответа. Вывод с пояснениями лежит в
[docs/demo.md](docs/demo.md).

Остановить стенд: `docker compose down` (данные остаются в томах) или `docker compose down --volumes`
(с удалением данных).

### Разработка без контейнера приложения

```bash
docker compose up -d postgres redis   # доступны на localhost:15432 и localhost:16379
set -a; . ./.env; set +a              # пароль базы, JWT_SECRET и администратор - те же, что у контейнеров
./gradlew bootRun
```

Адреса базы и Redis по умолчанию указывают на эти порты (`application.yml`). Порты 15432 и 16379 выбраны,
чтобы не конфликтовать с локально установленными Postgres и Redis. Без `JWT_SECRET` приложение не
запускается и пишет, какую переменную задать.

## Роли и доступ

| Действие | Аноним | READER | EDITOR | ADMIN |
|---|---|---|---|---|
| Читать контент, ленту, топ популярного | да | да | да | да |
| Создавать контент | - | - | да | да |
| Менять и удалять контент | - | - | только свой | любой |
| Аналитика по дням | - | - | да | да |
| Список пользователей, смена ролей | - | - | - | да |

Новый пользователь получает роль READER, роль EDITOR выдаёт администратор (`PATCH /api/admin/users/{id}/role`).

Токен - JWT (HS256) со сроком действия `JWT_TTL`, по умолчанию 1 час. В нём имя пользователя, его id, роль,
уникальный `jti` и версия токенов пользователя `ver`. Пароли хранятся в BCrypt.

- **Выход.** `POST /api/auth/logout` кладёт `jti` в Redis до конца срока токена, и этот токен больше не
  принимается.
- **Смена роли.** Администратор увеличивает версию токенов пользователя в Redis (INCR), и все выданные ему
  токены сразу перестают приниматься. Понижение редактора до читателя действует немедленно: старым токеном
  нельзя ни изменить, ни удалить контент. С новой ролью пользователь входит заново.

Ошибки возвращаются в формате RFC 9457 (`application/problem+json`) с понятным текстом в `detail`.
Непредвиденная ошибка возвращает 500 без деталей реализации, подробности уходят в лог. У ошибок валидации
есть поле `errors` с причиной по каждому полю или параметру:

```json
{"title":"Bad Request","status":400,"detail":"Проверьте поля запроса","instance":"/api/videos",
 "errors":{"title":"укажите заголовок","url":"нужна ссылка http:// или https://","durationSeconds":"длительность больше нуля"}}
```

## API

| Метод и путь | Доступ | Что делает |
|---|---|---|
| `POST /api/auth/register` | все | регистрация (роль READER) |
| `POST /api/auth/login` | все | вход, выдаёт JWT |
| `POST /api/auth/logout` | вошедшие | отзывает текущий токен |
| `GET /api/auth/me` | вошедшие | текущий пользователь |
| `GET /api/articles`, `/api/videos`, `/api/podcasts` | все | список типа, новые сверху, `page`, `size`, `sort` |
| `GET /api/articles/{id}` и т.д. | все | карточка, засчитывает просмотр |
| `POST /api/articles` и т.д. | EDITOR, ADMIN | создать |
| `PUT /api/articles/{id}` и т.д. | EDITOR (своё), ADMIN | изменить |
| `DELETE /api/articles/{id}` и т.д. | EDITOR (своё), ADMIN | удалить |
| `GET /api/content?type=` | все | общая лента всех типов |
| `GET /api/content/{id}` | все | карточка любого типа, поле `type` - ARTICLE, VIDEO или PODCAST |
| `DELETE /api/content/{id}` | EDITOR (своё), ADMIN | удалить контент любого типа |
| `GET /api/content/popular?period=&type=&limit=` | все | топ по просмотрам: `LAST_HOUR` или `ALL_TIME`, до 50 позиций |
| `GET /api/content/{id}/stats` | все | просмотры карточки: всего и за последний час |
| `GET /api/analytics/views/daily?days=` | EDITOR, ADMIN | просмотры всего контента по дням |
| `GET /api/admin/users` | ADMIN | пользователи |
| `PATCH /api/admin/users/{id}/role` | ADMIN | сменить роль (себе нельзя) |

Списки постраничные: `page` с нуля, `size` до 100, `sort` - только по полям `createdAt`, `updatedAt`,
`title`, `id`; у списка пользователей - `id`, `username`, `role`, `createdAt`. Сортировка по другому полю даёт 400.
Все коды ответов операций (201, 204, 400, 401, 403, 404, 409) описаны в Swagger.

Пример создания подкаста:

```bash
curl -X POST http://localhost:8080/api/podcasts \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"title":"Разговоры о медиа","audioUrl":"https://audio.example.com/talks.mp3",
       "episodes":[{"title":"Выпуск 1","durationSeconds":1830},{"title":"Выпуск 2","durationSeconds":2410}]}'
```

Эпизоды нумеруются по порядку в списке. `PUT` заменяет список целиком: существующие эпизоды обновляются,
лишние удаляются с конца, новые добавляются.

## Модель данных (Postgres)

Схема создаётся миграцией [`V1__init.sql`](src/main/resources/db/migration/V1__init.sql), Hibernate только
сверяет её с сущностями (`ddl-auto: validate`).

```
users (id, username, password_hash, role, created_at)
content (id, title, created_by -> users, created_at, updated_at)       общая часть, абстрактная сущность Content
 ├─ article (id -> content, text, author, published_at)
 ├─ video   (id -> content, url, duration_seconds)
 └─ podcast (id -> content, audio_url)
     └─ podcast_episode (id, podcast_id -> podcast, number, title, duration_seconds), unique (podcast_id, number)
```

Типы контента связаны наследованием JPA `JOINED`: общие поля лежат в `content`, у каждого типа своя таблица.
Поэтому id сквозной для всех типов, общая лента - один запрос, а у каждого типа свои NOT NULL-ограничения.

## Redis

| Ключ | Тип | Команды | Для чего |
|---|---|---|---|
| `views:total:{id}` | STRING | INCR | всего просмотров карточки |
| `views:day:{дата}` | STRING | INCR, EXPIRE 90 дней | просмотры всего контента за день |
| `popular:all-time:{scope}` | ZSET | ZINCRBY, ZREVRANGE | рейтинг за всё время |
| `popular:5m:{scope}:{корзина}` | ZSET | ZINCRBY, EXPIRE 65 минут | рейтинг за пятиминутную корзину |
| `popular:last-hour:{scope}:{корзина}` | ZSET | ZUNIONSTORE, EXPIRE 30 с | сумма 12 корзин для топа за час |
| `cms:content::{id}` | STRING (JSON) | через `@Cacheable` | кэш карточки контента, TTL 10 минут |
| `auth:revoked:{jti}` | STRING | SET с TTL | токены, отозванные при выходе |
| `auth:token-version:{userId}` | STRING | INCR | версия токенов пользователя, растёт при смене роли |

`scope` - `all` или тип контента (`article`, `video`, `podcast`).

- **Просмотр.** Каждый `GET` карточки отправляет в Redis одним пакетом (pipeline) INCR счётчиков и ZINCRBY
  рейтингов: общего и по типу, за всё время и в текущей пятиминутной корзине. Счётчики атомарные, параллельные
  просмотры не теряются (тест `parallelViewsAreCountedAtomically`: 200 просмотров из 8 потоков дают ровно 200).
- **Топ за последний час.** Окно скользящее: ZUNIONSTORE складывает 12 последних корзин, ZREVRANGE отдаёт
  первые `limit`. Ранжирует сам Redis. Старые корзины удаляются по TTL. Заголовки для топа приложение
  берёт из Postgres одним запросом по списку id.
- **Кэш.** `ContentService.getById` помечен `@Cacheable`, изменение - `@CachePut`, удаление - `@CacheEvict`.
  Кэш работает в режиме `transactionAware`: он меняется только после успешного commit. В кэше хранится JSON
  с полем `type`, поэтому из Redis восстанавливается нужный класс карточки. Если Redis недоступен, ошибка
  кэша пишется в лог, а карточка читается из Postgres.
- **Удаление контента.** После commit событие `ContentDeletedEvent` убирает id из счётчиков и рейтингов,
  чтобы удалённый контент не попадал в топ.

## Устройство кода

```
mediacms
├── auth        регистрация, вход, выход
├── user        пользователи, роли, создание администратора, админский API
├── security    Spring Security, выдача и проверка JWT, отозванные токены, ответы 401/403
├── content     сущности и репозитории, ContentService (CRUD + кэш), права, контроллеры
├── analytics   просмотры, топ и статистика в Redis, контроллер рекомендаций
├── config      кэш, OpenAPI, часы
└── common      ошибки API, страница списка
```

Слои: контроллеры принимают и проверяют запрос (`@Valid`), сервисы держат транзакции и правила, репозитории
Spring Data работают с базой. Наружу отдаются DTO (record), не сущности. Пакет `content` ничего не знает об
аналитике: просмотр и удаление он публикует как события (`ContentViewedEvent`, `ContentDeletedEvent`), а
`analytics` на них подписан.

## Тесты

```bash
./gradlew build   # компиляция, 54 теста, отчёт и проверка покрытия
```

Для тестов нужен запущенный Docker: интеграционные тесты сами поднимают Postgres 17 и Redis 7.2 через
Testcontainers - те же образы, что в Compose.

- `AuthApiTest`: регистрация, валидация, вход, неверный пароль, выход и отзыв токена.
- `ContentCrudApiTest`: CRUD всех трёх типов, эпизоды подкаста, проверка типа, ленты и страницы, ошибки
  валидации, белый список полей сортировки.
- `AccessControlApiTest`: права ролей, свой и чужой контент, смена ролей и немедленный отзыв старых
  токенов, сортировка списка пользователей.
- `RedisFeaturesTest`: счётчики, топ за час и за всё время, кэш (ответ из Redis после изменения строки в
  базе в обход API), очистка после удаления, атомарность при параллельных просмотрах, просмотры по дням.
- `OpenApiDocsTest`: описание API, коды ответов операций, схема ошибки, Swagger UI, health.
- Модульные тесты без Spring: права (`ContentPermissionsTest`), эпизоды (`PodcastTest`), JWT
  (`TokenServiceTest`), ключи Redis, создание администратора, ответ на непредвиденную ошибку (`ApiExceptionHandlerTest`).

Покрытие считает JaCoCo: отчёт в `build/reports/jacoco/test/html/index.html`. Сейчас покрыто 97,6 % строк и
83,4 % ветвлений. `./gradlew build` падает, если покрытие строк ниже 80 %.

## CI

`.github/workflows/ci.yml` запускается при push и pull request в `main`. В нём две задачи:

1. **Сборка, тесты, покрытие**: Java 17, `./gradlew clean build` с Testcontainers, таблица покрытия на
   странице запуска, отчёты и jar в артефактах.
2. **Docker Compose и сценарий использования**: собирает образ, поднимает стенд из `.env.example` и
   прогоняет `demo/demo.sh`.
