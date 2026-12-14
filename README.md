# Media CMS

Бэкенд системы управления контентом для мультиформатного медиа-портала: статьи, видео и подкасты, регистрация и роли пользователей, сессии, комментарии с вложенными ответами.

## Стек

| | |
|---|---|
| Язык | Java 21 |
| Фреймворк | Spring Boot 3.5 (Spring Web, Spring Data JPA, Spring Data MongoDB, Spring Security) |
| SQL | PostgreSQL 16, миграции Flyway |
| NoSQL | MongoDB 7: комментарии с ответами, пользовательские сессии |
| Аутентификация | JWT (HS256) с сессиями в MongoDB, пароли хранятся в BCrypt |
| Документация API | OpenAPI 3 / Swagger UI (springdoc) |
| Сборка | Gradle |
| Тесты | JUnit 5, Mockito, Spring MockMvc, H2, JaCoCo |
| Развёртывание | Docker, Docker Compose |

## Быстрый старт

Нужны Docker и Docker Compose.

```bash
git clone <url-репозитория>
cd media-cms
docker compose up --build
```

После запуска:

- API: http://localhost:8080
- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

При первом старте создаётся администратор `admin` / `admin12345`. Логин, пароль и секрет JWT задаются через переменные окружения (см. `.env.example`): скопируйте файл в `.env` и поменяйте значения.

Остановить и удалить данные:

```bash
docker compose down -v
```

## Демонстрация сценария использования

Скрипт `demo.sh` проходит полный сценарий через `curl` на запущенном приложении:

```bash
./demo.sh
```

Что происходит:

1. Регистрируются два пользователя: будущий автор и читатель (оба с ролью `USER`).
2. Читатель пытается создать статью и получает `403`.
3. Администратор выдаёт первому пользователю роль `AUTHOR`.
4. Автор создаёт статью, видео и подкаст с эпизодами, затем обновляет статью.
5. Каталог читается без авторизации, с пагинацией.
6. Читатель комментирует статью с произвольными метаданными, автор отвечает на комментарий.
7. Выводятся комментарии к статье и поиск веток, в которых участвовал автор.
8. Читатель не может удалить статью (`403`), автор удаляет её, и комментарии к ней удаляются автоматически.
9. Выводится список активных сессий читателя, читатель выходит из системы, и его токен перестаёт приниматься (`401`).

То же самое можно пройти вручную в Swagger UI: выполнить `POST /api/auth/login`, нажать **Authorize** и вставить `accessToken`.

## Роли и доступ

| Действие | Аноним | USER | AUTHOR | ADMIN |
|---|:-:|:-:|:-:|:-:|
| Регистрация, вход | ✓ | ✓ | ✓ | ✓ |
| Чтение контента и комментариев | ✓ | ✓ | ✓ | ✓ |
| Комментарии и ответы | | ✓ | ✓ | ✓ |
| Удаление своего комментария | | ✓ | ✓ | ✓ |
| Создание контента | | | ✓ | ✓ |
| Изменение и удаление своего контента | | | ✓ | ✓ |
| Изменение и удаление чужого контента и комментариев | | | | ✓ |
| Управление ролями пользователей | | | | ✓ |

При смене роли все сессии пользователя завершаются, и новую роль он получает при следующем входе.

## API

| Метод | Путь | Описание |
|---|---|---|
| POST | `/api/auth/register` | Регистрация |
| POST | `/api/auth/login` | Вход, возвращает JWT |
| GET | `/api/auth/me` | Текущий пользователь |
| POST | `/api/auth/logout` | Выход, завершает текущую сессию |
| GET | `/api/auth/sessions` | Активные сессии текущего пользователя |
| DELETE | `/api/auth/sessions/{id}` | Завершить одну из своих сессий |
| GET | `/api/articles`, `/api/videos`, `/api/podcasts` | Список с пагинацией (`page`, `size`, `sort`) |
| GET | `/api/{type}/{id}` | Элемент по id |
| POST | `/api/{type}` | Создание |
| PUT | `/api/{type}/{id}` | Обновление |
| DELETE | `/api/{type}/{id}` | Удаление |
| GET | `/api/comments?contentType=ARTICLE&contentId=1` | Комментарии к контенту |
| GET | `/api/comments/search?author=alice` | Ветки, где пользователь оставил комментарий или ответ |
| POST | `/api/comments` | Новый комментарий |
| POST | `/api/comments/{id}/replies` | Ответ на комментарий |
| DELETE | `/api/comments/{id}` | Удаление комментария |
| GET | `/api/admin/users` | Список пользователей |
| PATCH | `/api/admin/users/{id}/role` | Смена роли |
| DELETE | `/api/admin/users/{id}/sessions` | Завершить все сессии пользователя |

Ошибки возвращаются в формате RFC 7807 (`application/problem+json`), для ошибок валидации есть поле `errors` с сообщениями по полям.

### Примеры тел запросов

Статья:

```json
{ "title": "Java 21", "text": "Records и pattern matching", "author": "Иван Петров", "publishedAt": "2025-12-01" }
```

Видео:

```json
{ "title": "Docker Compose", "url": "https://video.example.com/1", "durationSeconds": 600 }
```

Подкаст:

```json
{
  "title": "Backend Talks",
  "audioUrl": "https://cdn.example.com/backend-talks.mp3",
  "episodes": [
    { "number": 1, "title": "PostgreSQL", "durationSeconds": 2400 },
    { "number": 2, "title": "MongoDB", "durationSeconds": 2100 }
  ]
}
```

Комментарий:

```json
{ "contentType": "ARTICLE", "contentId": 1, "text": "Отличная статья!", "metadata": { "device": "mobile", "rating": 5 } }
```

## Архитектура

```
ru.mipt.mediacms
├── auth        регистрация, вход, выход
├── session     сессии пользователей в MongoDB
├── user        пользователи, роли, создание администратора при старте
├── security    Spring Security, выпуск и проверка JWT
├── content     общая логика контента
│   ├── article
│   ├── video
│   └── podcast
├── comment     комментарии в MongoDB
├── common      исключения и единый обработчик ошибок
└── config      настройки приложения и OpenAPI
```

Слои: `Controller → Service → Repository`. Контроллеры работают только с DTO (`record`), сущности наружу не отдаются.

CRUD-логика для трёх типов контента вынесена в обобщённый `AbstractContentService<E, Q, R>`. Наследники задают только создание сущности, перенос полей из запроса и формирование ответа. Права проверяются в одном месте: изменять контент может создатель или администратор.

### Хранение данных

**PostgreSQL** хранит пользователей и контент. Схема создаётся миграциями Flyway (`src/main/resources/db/migration`), Hibernate работает в режиме `validate`. Эпизоды подкаста лежат в отдельной таблице `podcast_episodes` (`@ElementCollection`).

**MongoDB** хранит сессии пользователей и комментарии.

#### Сессии (`user_sessions`)

При входе создаётся документ сессии, и его `id` записывается в JWT как claim `jti`:

```json
{ "_id": "7c1e...", "username": "reader", "role": "USER", "userAgent": "curl/8.5",
  "createdAt": "...", "expiresAt": "...", "revokedAt": null }
```

- При каждом запросе, помимо подписи и срока токена, проверяется, что сессия существует и не завершена (`ActiveSessionValidator`). Поэтому токен можно отозвать до истечения срока: при выходе, по запросу пользователя или администратором.
- При смене роли все сессии пользователя завершаются, чтобы старый токен со старой ролью перестал действовать.
- TTL-индекс по `expiresAt` удаляет истёкшие сессии автоматически. Составной индекс `(username, expiresAt)` нужен для выборки активных сессий пользователя.

#### Комментарии (`comments`)

Документы с гибкой схемой:

```json
{
  "_id": "6750...",
  "contentType": "ARTICLE",
  "contentId": 1,
  "author": "reader",
  "text": "Отличная статья!",
  "createdAt": "2025-12-14T10:00:00Z",
  "metadata": { "device": "mobile", "rating": 5 },
  "replies": [
    { "id": "1f0c...", "author": "author", "text": "Спасибо!", "createdAt": "...", "metadata": { "pinned": true } }
  ]
}
```

- Ответы вложены в документ комментария, поэтому вся ветка читается одним запросом.
- Ответ добавляется атомарной операцией `$push` через `MongoTemplate.findAndModify`.
- Поле `metadata` принимает произвольные ключи без изменения схемы.
- Индексы: составной `(contentType, contentId, createdAt)` для выборки комментариев к контенту и `replies.author` для поиска по авторам ответов.
- При удалении контента публикуется событие `ContentDeletedEvent`. После коммита транзакции комментарии к этому контенту удаляются.

## Тесты

```bash
./gradlew check
```

- `ApiIntegrationTest`: поднимает приложение целиком (H2 в режиме PostgreSQL, те же Flyway-миграции) и проверяет через MockMvc регистрацию, вход, права доступа, CRUD всех типов контента, валидацию и документацию.
- `CommentServiceTest`, `SessionServiceTest`: модульные тесты логики комментариев и сессий с Mockito.

`check` также проверяет покрытие JaCoCo, минимум 80% строк. Отчёт: `build/reports/jacoco/test/html/index.html`. Текущее покрытие около 99% строк.

## Локальный запуск без Docker для приложения

```bash
docker compose up -d postgres mongo
./gradlew bootRun
```

## Переменные окружения

| Переменная | По умолчанию | Назначение |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/mediacms` | Адрес PostgreSQL |
| `DB_USER` / `DB_PASSWORD` | `cms` / `cms` | Учётные данные PostgreSQL |
| `MONGO_URI` | `mongodb://localhost:27017/mediacms` | Адрес MongoDB |
| `JWT_SECRET` | dev-значение | Секрет подписи JWT, не короче 32 символов |
| `ADMIN_USERNAME` / `ADMIN_PASSWORD` | `admin` / `admin12345` | Первый администратор |
