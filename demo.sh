#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-admin12345}"
SUFFIX="$(date +%s)"
AUTHOR="author_${SUFFIX}"
READER="reader_${SUFFIX}"
PASSWORD="password123"

step() { printf '\n\033[1;34m==> %s\033[0m\n' "$*"; }

call() {
  local method="$1" path="$2" token="${3:-}" body="${4:-}"
  local args=(-s -w '\nHTTP %{http_code}\n' -X "$method" "$BASE_URL$path")
  if [[ -n "$token" ]]; then args+=(-H "Authorization: Bearer $token"); fi
  if [[ -n "$body" ]]; then args+=(-H "Content-Type: application/json" -d "$body"); fi
  curl "${args[@]}"
}

json_field() {
  grep -o "\"$1\":\"\{0,1\}[^\",}]*" | head -1 | sed -E "s/\"$1\":\"?//"
}

login() {
  call POST /api/auth/login "" "{\"username\":\"$1\",\"password\":\"$2\"}" | json_field accessToken
}

step "Waiting for the application at $BASE_URL"
for _ in $(seq 1 60); do
  if curl -sf "$BASE_URL/actuator/health" > /dev/null; then break; fi
  sleep 2
done

step "Register author and reader"
AUTHOR_ID=$(call POST /api/auth/register "" "{\"username\":\"$AUTHOR\",\"password\":\"$PASSWORD\"}" | tee /dev/stderr | json_field id)
call POST /api/auth/register "" "{\"username\":\"$READER\",\"password\":\"$PASSWORD\"}"

step "Reader (role USER) cannot create content -> 403"
READER_TOKEN=$(login "$READER" "$PASSWORD")
call POST /api/articles "$READER_TOKEN" '{"title":"x","text":"x","author":"x","publishedAt":"2025-12-01"}'

step "Admin grants AUTHOR role to $AUTHOR"
ADMIN_TOKEN=$(login "$ADMIN_USERNAME" "$ADMIN_PASSWORD")
call PATCH "/api/admin/users/$AUTHOR_ID/role" "$ADMIN_TOKEN" '{"role":"AUTHOR"}'
AUTHOR_TOKEN=$(login "$AUTHOR" "$PASSWORD")

step "Create article, video and podcast"
ARTICLE_ID=$(call POST /api/articles "$AUTHOR_TOKEN" \
  '{"title":"Spring Boot в продакшене","text":"Разбираем слои приложения","author":"Редакция","publishedAt":"2025-12-14"}' \
  | tee /dev/stderr | json_field id)
call POST /api/videos "$AUTHOR_TOKEN" \
  '{"title":"Docker Compose за 10 минут","url":"https://video.example.com/compose","durationSeconds":600}'
call POST /api/podcasts "$AUTHOR_TOKEN" \
  '{"title":"Backend Talks","audioUrl":"https://cdn.example.com/backend-talks.mp3","episodes":[{"number":1,"title":"PostgreSQL","durationSeconds":2400},{"number":2,"title":"MongoDB","durationSeconds":2100}]}'

step "Update article"
call PUT "/api/articles/$ARTICLE_ID" "$AUTHOR_TOKEN" \
  '{"title":"Spring Boot в продакшене (обновлено)","text":"Разбираем слои приложения и безопасность","author":"Редакция","publishedAt":"2025-12-14"}'

step "Public catalogue (no token)"
call GET "/api/articles?page=0&size=5"
call GET "/api/podcasts?page=0&size=5"

step "Reader comments the article, author replies"
COMMENT_ID=$(call POST /api/comments "$READER_TOKEN" \
  "{\"contentType\":\"ARTICLE\",\"contentId\":$ARTICLE_ID,\"text\":\"Отличная статья!\",\"metadata\":{\"device\":\"mobile\",\"rating\":5}}" \
  | tee /dev/stderr | json_field id)
call POST "/api/comments/$COMMENT_ID/replies" "$AUTHOR_TOKEN" '{"text":"Спасибо!","metadata":{"pinned":true}}'

step "Comments of the article and search of threads by reply author"
call GET "/api/comments?contentType=ARTICLE&contentId=$ARTICLE_ID"
call GET "/api/comments/search?author=$AUTHOR"

step "Reader cannot delete the article -> 403"
call DELETE "/api/articles/$ARTICLE_ID" "$READER_TOKEN"

step "Author deletes the article, its comments are removed too"
call DELETE "/api/articles/$ARTICLE_ID" "$AUTHOR_TOKEN"
call GET "/api/comments?contentType=ARTICLE&contentId=$ARTICLE_ID"

step "Active sessions of the reader (stored in MongoDB)"
call GET /api/auth/sessions "$READER_TOKEN"

step "Reader logs out, the same token is rejected -> 401"
call POST /api/auth/logout "$READER_TOKEN"
call GET /api/auth/me "$READER_TOKEN"

step "Done. Swagger UI: $BASE_URL/swagger-ui.html"
