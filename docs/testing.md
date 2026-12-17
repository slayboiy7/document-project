# Проверки

## Автоматические

Из корня проекта запустите PostgreSQL и полную проверку.

```bash
docker compose up -d --wait db
./mvnw --batch-mode --no-transfer-progress clean verify
```

| Тест | Что покрывает |
| --- | --- |
| [DocumentInputTest](../src/test/java/ru/documents/register/document/DocumentInputTest.java) | Реквизиты всех типов, обязательность, даты и числа |
| [DocumentPresentationTest](../src/test/java/ru/documents/register/ui/DocumentPresentationTest.java) | Названия строк и формат Memo для трёх типов |
| [DocumentRegisterIntegrationTest](../src/test/java/ru/documents/register/document/DocumentRegisterIntegrationTest.java) | PostgreSQL, порядок записей, удаление, повторное открытие, перенос UTF-8, отказ при повреждённом файле, создание схемы Hibernate и чтение записей прежней JDBC-схемы |

Unit-тесты можно запустить без Docker командой `./mvnw -Dtest=DocumentInputTest,DocumentPresentationTest test`. Интеграционные тесты создают отдельные временные схемы и удаляют их после проверки.

## Проверка в окне

1. В тестовой базе создайте накладную, платёжку и заявку на оплату. Сверьте порядок и название каждой строки.
2. Отметьте первую и третью строки, выделите вторую. Откройте Memo и экспортируйте вторую строку. Убедитесь, что в обоих случаях показана платёжка.
3. Удалите отмеченные. Загрузите файл платёжки и убедитесь, что его копия появилась последней строкой. Попробуйте загрузить повреждённый файл и проверьте, что список сохранился.
4. Измените размеры главного окна, формы создания и Memo. Перезапустите приложение и сверьте сохранившиеся записи.
