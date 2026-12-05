# Сценарий использования

Вывод `bash demo/demo.sh` на стенде из `docker compose up -d --build` (чистые тома). Скрипт делает 33 запроса через `curl` и на каждом проверяет код ответа; при неожиданном коде он останавливается. Тот же сценарий выполняется в GitHub Actions после каждого push (задача «Docker Compose и сценарий использования»).

Длинные токены сокращены до начала строки. Имена пользователей содержат метку времени запуска, чтобы скрипт можно было запускать повторно.

## 1. Регистрация: оба пользователя получают роль READER

```text
POST /api/auth/register -> 201
{"id":2,"username":"reader_1796491000","role":"READER","createdAt":"2026-12-05T17:16:41.028561Z"}
POST /api/auth/register -> 201
{"id":3,"username":"editor_1796491000","role":"READER","createdAt":"2026-12-05T17:16:41.132642Z"}
```

## 2. Администратор выдаёт второму пользователю роль EDITOR

```text
POST /api/auth/login -> 200
{"accessToken":"eyJhbGciOiJ…","tokenType":"Bearer","expiresIn":3599,"role":"ADMIN"}
PATCH /api/admin/users/3/role -> 200
{"id":3,"username":"editor_1796491000","role":"EDITOR","createdAt":"2026-12-05T17:16:41.132642Z"}
```

## 3. Вход редактора и читателя

```text
POST /api/auth/login -> 200
{"accessToken":"eyJhbGciOiJ…","tokenType":"Bearer","expiresIn":3599,"role":"EDITOR"}
POST /api/auth/login -> 200
{"accessToken":"eyJhbGciOiJ…","tokenType":"Bearer","expiresIn":3599,"role":"READER"}
POST /api/auth/login -> 401
{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Неверное имя пользователя или пароль","instance":"/api/auth/login"}
```

## 4. Редактор создаёт статью, видео и подкаст

```text
POST /api/articles -> 201
{"id":1,"type":"ARTICLE","title":"Как устроен звук в подкастах","text":"Длинный текст статьи о микрофонах, комнате и сведении.","author":"Анна Иванова","publishedAt":"2026-12-01T09:00:00Z","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.700564Z","updatedAt":"2026-12-05T17:16:41.700569Z"}
POST /api/videos -> 201
{"id":2,"type":"VIDEO","title":"Экскурсия по студии","url":"https://video.example.com/studio.mp4","durationSeconds":754,"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.744249Z","updatedAt":"2026-12-05T17:16:41.744255Z"}
POST /api/podcasts -> 201
{"id":3,"type":"PODCAST","title":"Разговоры о медиа","audioUrl":"https://audio.example.com/media-talks.mp3","episodes":[{"number":1,"title":"Выпуск 1. Знакомство","durationSeconds":1830},{"number":2,"title":"Выпуск 2. Монтаж","durationSeconds":2410},{"number":3,"title":"Выпуск 3. Дистрибуция","durationSeconds":2045}],"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.784777Z","updatedAt":"2026-12-05T17:16:41.784782Z"}
```

## 5. Права: читатель и аноним не могут создавать контент, ошибки валидации видны по полям

```text
POST /api/articles -> 403
{"type":"about:blank","title":"Forbidden","status":403,"detail":"Недостаточно прав для этого действия","instance":"/api/articles"}
POST /api/articles -> 401
{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Нужен вход: передайте токен в заголовке Authorization: Bearer <token>","instance":"/api/articles"}
POST /api/videos -> 400
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Проверьте поля запроса","instance":"/api/videos","errors":{"url":"нужна ссылка http:// или https://","durationSeconds":"длительность больше нуля","title":"укажите заголовок"}}
```

## 6. Чтение без входа: каждый GET карточки засчитывает просмотр

```text
GET /api/articles/1 -> 200
{"id":1,"type":"ARTICLE","title":"Как устроен звук в подкастах","text":"Длинный текст статьи о микрофонах, комнате и сведении.","author":"Анна Иванова","publishedAt":"2026-12-01T09:00:00Z","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.700564Z","updatedAt":"2026-12-05T17:16:41.700569Z"}
GET /api/podcasts/3 -> 200
{"id":3,"type":"PODCAST","title":"Разговоры о медиа","audioUrl":"https://audio.example.com/media-talks.mp3","episodes":[{"number":1,"title":"Выпуск 1. Знакомство","durationSeconds":1830},{"number":2,"title":"Выпуск 2. Монтаж","durationSeconds":2410},{"number":3,"title":"Выпуск 3. Дистрибуция","durationSeconds":2045}],"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.784777Z","updatedAt":"2026-12-05T17:16:41.784782Z"}
GET /api/videos/1 -> 404
{"type":"about:blank","title":"Not Found","status":404,"detail":"Контент 1 не найден","instance":"/api/videos/1"}
```

## 7. Лента: новые сверху, с фильтром по типу

```text
GET /api/content?size=3 -> 200
{"items":[{"id":3,"type":"PODCAST","title":"Разговоры о медиа","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.784777Z"},{"id":2,"type":"VIDEO","title":"Экскурсия по студии","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.744249Z"},{"id":1,"type":"ARTICLE","title":"Как устроен звук в подкастах","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.700564Z"}],"page":0,"size":3,"totalElements":3,"totalPages":1}
GET /api/content?type=PODCAST&size=3 -> 200
{"items":[{"id":3,"type":"PODCAST","title":"Разговоры о медиа","createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.784777Z"}],"page":0,"size":3,"totalElements":1,"totalPages":1}
```

## 8. Топ-10 за последний час и за всё время (Redis Sorted Set), просмотры карточки (INCR)

```text
GET /api/content/popular?period=LAST_HOUR&limit=10 -> 200
[{"rank":1,"id":1,"type":"ARTICLE","title":"Как устроен звук в подкастах","createdBy":"editor_1796491000","views":6},{"rank":2,"id":2,"type":"VIDEO","title":"Экскурсия по студии","createdBy":"editor_1796491000","views":3},{"rank":3,"id":3,"type":"PODCAST","title":"Разговоры о медиа","createdBy":"editor_1796491000","views":1}]
GET /api/content/popular?period=ALL_TIME&type=VIDEO -> 200
[{"rank":1,"id":2,"type":"VIDEO","title":"Экскурсия по студии","createdBy":"editor_1796491000","views":3}]
GET /api/content/1/stats -> 200
{"contentId":1,"totalViews":6,"viewsLastHour":6}
```

## 9. Изменение: редактор правит своё видео и сокращает подкаст до двух эпизодов

```text
PUT /api/videos/2 -> 200
{"id":2,"type":"VIDEO","title":"Экскурсия по студии (режиссёрская версия)","url":"https://video.example.com/studio-dc.mp4","durationSeconds":980,"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.744249Z","updatedAt":"2026-12-05T17:16:42.421319Z"}
PUT /api/podcasts/3 -> 200
{"id":3,"type":"PODCAST","title":"Разговоры о медиа","audioUrl":"https://audio.example.com/media-talks.mp3","episodes":[{"number":1,"title":"Выпуск 1. Знакомство","durationSeconds":1830},{"number":2,"title":"Выпуск 2. Монтаж и звук","durationSeconds":2500}],"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.784777Z","updatedAt":"2026-12-05T17:16:41.784782Z"}
GET /api/videos/2 -> 200
{"id":2,"type":"VIDEO","title":"Экскурсия по студии (режиссёрская версия)","url":"https://video.example.com/studio-dc.mp4","durationSeconds":980,"createdBy":"editor_1796491000","createdAt":"2026-12-05T17:16:41.744249Z","updatedAt":"2026-12-05T17:16:42.421319Z"}
```

## 10. Удаление: читателю нельзя, администратору можно любой контент

```text
DELETE /api/videos/2 -> 403
{"type":"about:blank","title":"Forbidden","status":403,"detail":"Недостаточно прав для этого действия","instance":"/api/videos/2"}
DELETE /api/videos/2 -> 204
GET /api/videos/2 -> 404
{"type":"about:blank","title":"Not Found","status":404,"detail":"Контент 2 не найден","instance":"/api/videos/2"}
GET /api/content/popular?period=ALL_TIME -> 200
[{"rank":1,"id":1,"type":"ARTICLE","title":"Как устроен звук в подкастах","createdBy":"editor_1796491000","views":6},{"rank":2,"id":3,"type":"PODCAST","title":"Разговоры о медиа","createdBy":"editor_1796491000","views":1}]
```

## 11. Аналитика по дням (EDITOR или ADMIN)

```text
GET /api/analytics/views/daily?days=3 -> 200
[{"date":"2026-12-05","views":11},{"date":"2026-12-04","views":0},{"date":"2026-12-03","views":0}]
GET /api/analytics/views/daily?days=3 -> 403
{"type":"about:blank","title":"Forbidden","status":403,"detail":"Недостаточно прав для этого действия","instance":"/api/analytics/views/daily"}
```

## 12. Выход: токен отзывается и больше не принимается

```text
GET /api/auth/me -> 200
{"id":3,"username":"editor_1796491000","role":"EDITOR","createdAt":"2026-12-05T17:16:41.132642Z"}
POST /api/auth/logout -> 204
GET /api/auth/me -> 401
{"type":"about:blank","title":"Unauthorized","status":401,"detail":"Токен недействителен: истёк, отозван при выходе или подписан не этим сервером. Войдите заново","instance":"/api/auth/me"}
```

**Сценарий пройден: все ответы с ожидаемыми кодами.**
