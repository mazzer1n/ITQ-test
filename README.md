# Сервис управления документами

## Требования

- Java 21
- PostgreSQL 16 (или через Docker Compose)

## Запуск PostgreSQL

```bash
docker compose up -d postgres
```

Схема создаётся при старте приложения через Liquibase.

## Запуск сервиса

```bash
./gradlew bootRun
```

Или с указанием профиля и БД:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

Сервис доступен по умолчанию на `http://localhost:8080`.

## API

- **Создать документ:** `POST /api/document` — тело: `{ "name": "...", "author": "..." }`. Заголовок **обязателен:** `x-user-id: <число>` (инициатор).
- **Получить по id:** `GET /api/document?ids=1,2,3`
- **Поиск:** `GET /api/document/search?status=DRAFT&author=...&dateFrom=...&dateTo=...&page=0&size=20&sort=createdAt,desc`
- **Отправить на согласование:** `POST /api/document/submit` — тело: `{ "ids": [1,2,...] }` (1–1000 id). Заголовок `x-user-id` обязателен.
- **Утвердить:** `POST /api/document/approve` — тело: `{ "ids": [1,2,...] }`. Заголовок `x-user-id` обязателен.
- **Проверка конкурентного утверждения:** `POST /api/document/concurrent-approval` — тело: `{ "documentId": 1, "threads": 5, "attempts": 10 }`. Заголовок `x-user-id` обязателен.

### Период дат при поиске

Фильтры `dateFrom` и `dateTo` в поиске применяются к полю **дата создания документа** (`created_at`). Формат: ISO-8601 (например, `2025-01-01T00:00:00`).

## Утилита генерации документов

Читает число **N** из конфига и создаёт N документов через сервис. Запуск в режиме «только генерация» (сервис поднимается, создаёт документы и завершает работу):

```bash
./gradlew bootRun --args='--spring.profiles.active=generator -Dapp.generator.count=500'
```
либо нужно указать Active profile напрямую в конфигурации

![img.png](img.png)

В логах будет видно: задано N, прогресс создания (каждые 100 и в конце), время выполнения.

## Фоновые воркеры (SUBMIT / APPROVE)

Включение в `application.properties`:

```properties
app.workers.enabled=true
app.workers.batch-size=100
app.workers.user-id=0
app.workers.submit-interval-ms=5000
app.workers.approve-interval-ms=5000
```

- **SUBMIT-worker:** периодически выбирает документы в статусе DRAFT пачками по `batch-size` и отправляет их на согласование через пакетное API.
- **APPROVE-worker:** то же для документов в статусе SUBMITTED — отправляет на утверждение.

В логах: по каждой пачке — сколько обработано, сколько успешно, сколько с конфликтом/ошибкой. Частичные ошибки не останавливают обработку.

## Проверка прогресса по логам

- **Утилита:** при запуске с профилем `generator` в логах: «Задано к созданию документов: N = …», «Прогресс создания: …/N», «Создание завершено: … документов за … мс».
- **Воркеры:** при `app.workers.enabled=true` в логах: «SUBMIT-worker: обработано … документов, успешно …, конфликт/ошибка …», «APPROVE-worker: …».

## Единый формат ошибок

Ответ при ошибке: JSON с полями `code` и `message`, например:

```json
{ "code": "BAD_REQUEST", "message": "Список id должен содержать от 1 до 1000 элементов" }
```

Отсутствующий документ в пакетных операциях возвращается как результат по id (успешно / конфликт / не найдено / ошибка регистрации в реестре), а не как HTTP 404.
