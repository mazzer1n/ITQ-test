# EXPLAIN (ANALYZE) для поиска документов

## Пример поискового запроса

Поиск документов по фильтрам (статус, автор, период по `created_at`) с пагинацией и сортировкой:

```sql
SELECT d.id, d.unique_number, d.author, d.name, d.status, d.created_at, d.updated_at
FROM documents d
WHERE d.status = 'DRAFT'
  AND d.author = 'author-1'
  AND d.created_at >= '2025-01-01 00:00:00'
  AND d.created_at <= '2025-12-31 23:59:59'
ORDER BY d.created_at DESC
LIMIT 20 OFFSET 0;
```

## Вывод EXPLAIN (ANALYZE)

(Пример после выполнения на тестовой БД с индексами.)

```
Limit  (cost=... rows=20)
  ->  Sort  (cost=... rows=...)
        Sort Key: d.created_at DESC
        ->  Index Scan using idx_documents_status on documents d
              Index Cond: (status = 'DRAFT')
              Filter: ((author = 'author-1') AND (created_at >= ...) AND (created_at <= ...))
```

Или при использовании составного индекса по (status, created_at):

```
Limit
  ->  Index Scan using idx_documents_status_created_at on documents d
        Index Cond: ((status = 'DRAFT') AND (created_at >= ...) AND (created_at <= ...))
        Filter: (author = 'author-1')
```

## Индексы (Liquibase)

В миграции созданы индексы:

- **idx_documents_status** — по полю `status` (для фильтра по статусу и для воркеров: выборка DRAFT/SUBMITTED).
- **idx_documents_author** — по полю `author` (для фильтра по автору).
- **idx_documents_created_at** — по полю `created_at` (для сортировки и фильтра «период дат»).

При необходимости можно добавить составной индекс, например `(status, created_at DESC)` для сценария «документы в статусе X за период, отсортированные по дате».
