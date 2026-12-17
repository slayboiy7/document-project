# Текстовый файл документа

В файл UTF-8 сохраняется один документ. Первая строка задаёт версию формата, вторая — тип. Далее идут реквизиты в порядке, заданном в [DocumentType](../src/main/java/ru/documents/register/document/DocumentType.java).

Пример файла платёжки.

```text
DOCUMENT-REGISTER 1
TYPE=PAYMENT
NUMBER=B-2
DATE=2026-12-17
USER=Алексей Орлов
AMOUNT=8100.125
EMPLOYEE=Ирина Белова
```

Файл хранит дату в виде `ГГГГ-ММ-ДД`, а дробные числа с точкой. В окне дата показывается как `ДД.ММ.ГГГГ`. При импорте [DocumentTextFile](../src/main/java/ru/documents/register/document/transfer/DocumentTextFile.java) проверяет кодировку, заголовок, тип и ожидаемые строки, после чего разбирает реквизиты через `DocumentInput`. Сервис добавляет запись только после успешной проверки. Внутренний ID выдаёт база при вставке.
