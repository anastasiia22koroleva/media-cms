#!/usr/bin/env bash
# Сценарий использования API от регистрации до выхода.
# Запуск: docker compose up -d --build, затем bash demo/demo.sh
# Нужны только bash и curl. Каждый шаг проверяет код ответа и останавливает сценарий при ошибке.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
if [ -f "$ROOT/.env" ]; then
  set -a
  # shellcheck disable=SC1091
  . "$ROOT/.env"
  set +a
fi

BASE="${BASE:-http://localhost:${APP_PORT:-8080}}"
ADMIN_USERNAME="${ADMIN_USERNAME:?задайте ADMIN_USERNAME (в .env)}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:?задайте ADMIN_PASSWORD (в .env)}"
RUN="$(date +%s)"
READER="reader_$RUN"
EDITOR="editor_$RUN"
TMP="$(mktemp)"
trap 'rm -f "$TMP"' EXIT

STATUS=""
BODY=""

step() {
  printf '\n### %s\n' "$*"
}

# call МЕТОД ПУТЬ [ТОКЕН] [JSON] - печатает запрос, код и начало ответа
call() {
  local method="$1" path="$2" token="${3:-}" body="${4:-}"
  local args=(-s -o "$TMP" -w '%{http_code}' -X "$method" "$BASE$path")
  if [ -n "$token" ]; then
    args+=(-H "Authorization: Bearer $token")
  fi
  if [ -n "$body" ]; then
    args+=(-H 'Content-Type: application/json' -d "$body")
  fi
  STATUS="$(curl "${args[@]}")"
  BODY="$(cat "$TMP")"
  printf '%s %s -> %s\n' "$method" "$path" "$STATUS"
  if [ -n "$BODY" ]; then
    printf '%s\n' "$BODY"
  fi
}

expect() {
  if [ "$STATUS" != "$1" ]; then
    printf 'ОШИБКА: ожидался код %s, получен %s\n' "$1" "$STATUS" >&2
    exit 1
  fi
}

# значение поля верхнего уровня из ответа: field accessToken
field() {
  sed -E 's/.*"'"$1"'":"?([^",}]*)"?.*/\1/' <<< "$BODY"
}

step "1. Регистрация: оба пользователя получают роль READER"
call POST /api/auth/register "" "{\"username\":\"$READER\",\"password\":\"reader-pass-1\"}"
expect 201
call POST /api/auth/register "" "{\"username\":\"$EDITOR\",\"password\":\"editor-pass-1\"}"
expect 201
EDITOR_ID="$(field id)"

step "2. Администратор выдаёт второму пользователю роль EDITOR"
call POST /api/auth/login "" "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}"
expect 200
ADMIN_TOKEN="$(field accessToken)"
call PATCH "/api/admin/users/$EDITOR_ID/role" "$ADMIN_TOKEN" '{"role":"EDITOR"}'
expect 200

step "3. Вход редактора и читателя"
call POST /api/auth/login "" "{\"username\":\"$EDITOR\",\"password\":\"editor-pass-1\"}"
expect 200
EDITOR_TOKEN="$(field accessToken)"
call POST /api/auth/login "" "{\"username\":\"$READER\",\"password\":\"reader-pass-1\"}"
expect 200
READER_TOKEN="$(field accessToken)"
call POST /api/auth/login "" "{\"username\":\"$READER\",\"password\":\"wrong-password\"}"
expect 401

step "4. Редактор создаёт статью, видео и подкаст"
call POST /api/articles "$EDITOR_TOKEN" '{"title":"Как устроен звук в подкастах","text":"Длинный текст статьи о микрофонах, комнате и сведении.","author":"Анна Иванова","publishedAt":"2026-12-01T09:00:00Z"}'
expect 201
ARTICLE_ID="$(field id)"
call POST /api/videos "$EDITOR_TOKEN" '{"title":"Экскурсия по студии","url":"https://video.example.com/studio.mp4","durationSeconds":754}'
expect 201
VIDEO_ID="$(field id)"
call POST /api/podcasts "$EDITOR_TOKEN" '{"title":"Разговоры о медиа","audioUrl":"https://audio.example.com/media-talks.mp3","episodes":[{"title":"Выпуск 1. Знакомство","durationSeconds":1830},{"title":"Выпуск 2. Монтаж","durationSeconds":2410},{"title":"Выпуск 3. Дистрибуция","durationSeconds":2045}]}'
expect 201
PODCAST_ID="$(field id)"

step "5. Права: читатель и аноним не могут создавать контент, ошибки валидации видны по полям"
call POST /api/articles "$READER_TOKEN" '{"title":"Попытка","text":"текст"}'
expect 403
call POST /api/articles "" '{"title":"Попытка","text":"текст"}'
expect 401
call POST /api/videos "$EDITOR_TOKEN" '{"title":"","url":"ftp://bad","durationSeconds":-5}'
expect 400

step "6. Чтение без входа: каждый GET карточки засчитывает просмотр"
for _ in 1 2 3 4 5; do call GET "/api/articles/$ARTICLE_ID" > /dev/null; expect 200; done
call GET "/api/articles/$ARTICLE_ID"
expect 200
for _ in 1 2 3; do call GET "/api/videos/$VIDEO_ID" > /dev/null; expect 200; done
call GET "/api/podcasts/$PODCAST_ID"
expect 200
call GET "/api/videos/$ARTICLE_ID"
expect 404

step "7. Лента: новые сверху, с фильтром по типу"
call GET "/api/content?size=3"
expect 200
call GET "/api/content?type=PODCAST&size=3"
expect 200

step "8. Топ-10 за последний час и за всё время (Redis Sorted Set), просмотры карточки (INCR)"
call GET "/api/content/popular?period=LAST_HOUR&limit=10"
expect 200
call GET "/api/content/popular?period=ALL_TIME&type=VIDEO"
expect 200
call GET "/api/content/$ARTICLE_ID/stats"
expect 200

step "9. Изменение: редактор правит своё видео и сокращает подкаст до двух эпизодов"
call PUT "/api/videos/$VIDEO_ID" "$EDITOR_TOKEN" '{"title":"Экскурсия по студии (режиссёрская версия)","url":"https://video.example.com/studio-dc.mp4","durationSeconds":980}'
expect 200
call PUT "/api/podcasts/$PODCAST_ID" "$EDITOR_TOKEN" '{"title":"Разговоры о медиа","audioUrl":"https://audio.example.com/media-talks.mp3","episodes":[{"title":"Выпуск 1. Знакомство","durationSeconds":1830},{"title":"Выпуск 2. Монтаж и звук","durationSeconds":2500}]}'
expect 200
call GET "/api/videos/$VIDEO_ID"
expect 200

step "10. Удаление: читателю нельзя, администратору можно любой контент"
call DELETE "/api/videos/$VIDEO_ID" "$READER_TOKEN"
expect 403
call DELETE "/api/videos/$VIDEO_ID" "$ADMIN_TOKEN"
expect 204
call GET "/api/videos/$VIDEO_ID"
expect 404
call GET "/api/content/popular?period=ALL_TIME"
expect 200

step "11. Аналитика по дням (EDITOR или ADMIN)"
call GET "/api/analytics/views/daily?days=3" "$EDITOR_TOKEN"
expect 200
call GET "/api/analytics/views/daily?days=3" "$READER_TOKEN"
expect 403

step "12. Выход: токен отзывается и больше не принимается"
call GET /api/auth/me "$EDITOR_TOKEN"
expect 200
call POST /api/auth/logout "$EDITOR_TOKEN"
expect 204
call GET /api/auth/me "$EDITOR_TOKEN"
expect 401

printf '\nСценарий пройден: все ответы с ожидаемыми кодами.\n'
