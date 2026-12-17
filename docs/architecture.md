# Архитектура

## Что происходит при запуске

1. [DocumentsApplication](../src/main/java/ru/documents/register/DocumentsApplication.java) загружает настройки через [DatabaseSettings](../src/main/java/ru/documents/register/DatabaseSettings.java).
2. Настройки читаются из файла внутри JAR, затем из необязательного `application.properties` в рабочем каталоге. Переменные `DOCUMENTS_DB_*` имеют приоритет для соответствующих параметров. Из настроек формируется адрес JDBC или используется заданный полный адрес `db.url`.
3. [HibernateConfiguration](../src/main/java/ru/documents/register/document/persistence/HibernateConfiguration.java) создаёт фабрику сессий. `DocumentsApplication` создаёт Hibernate-репозиторий и обработчик текстовых файлов и передаёт их сервису. Hibernate подключается к PostgreSQL и создаёт таблицу при необходимости. При закрытии окна приложение закрывает фабрику. Сервис запрашивает список, после чего главное окно открывается в потоке событий Swing.

## За что отвечают классы

| Где смотреть | Ответственность |
| --- | --- |
| [RegisterFrame](../src/main/java/ru/documents/register/ui/RegisterFrame.java) | Главное окно, кнопки, выбор текущей строки, диалоги файлов и результат операции |
| [DocumentDialogs](../src/main/java/ru/documents/register/ui/DocumentDialogs.java) | Форма создания и окно просмотра. Memo реализован через многострочный `JTextArea`, доступный для копирования |
| [RegisterTableModel](../src/main/java/ru/documents/register/ui/RegisterTableModel.java) | Строки, столбцы и ID документов, отмеченных галочками |
| [RegisterTable](../src/main/java/ru/documents/register/ui/RegisterTable.java) | Отрисовка таблицы, клавиши и независимый выбор строки и чекбоксов |
| [DocumentPresentation](../src/main/java/ru/documents/register/ui/DocumentPresentation.java) | Названия строк, формат дат и сумм, текст Memo |
| [DocumentType](../src/main/java/ru/documents/register/document/DocumentType.java), [DocumentInput](../src/main/java/ru/documents/register/document/DocumentInput.java), [Document](../src/main/java/ru/documents/register/document/Document.java) | Набор и порядок реквизитов, проверка ввода и типизированная модель |
| [DocumentService](../src/main/java/ru/documents/register/document/service/DocumentService.java) | Создание, получение списка, импорт, экспорт и удаление через интерфейсы `DocumentRepository` и `DocumentFile` |
| [HibernateDocumentRepository](../src/main/java/ru/documents/register/document/persistence/HibernateDocumentRepository.java), [DocumentEntity](../src/main/java/ru/documents/register/document/persistence/DocumentEntity.java) | Транзакции и запросы Hibernate, описание столбцов PostgreSQL и преобразование в доменные документы |
| [DocumentTextFile](../src/main/java/ru/documents/register/document/transfer/DocumentTextFile.java) | Чтение и запись одного документа в UTF-8 |
| [UiTask](../src/main/java/ru/documents/register/ui/UiTask.java) | Фоновые операции через `SwingWorker` и передача исключений общему обработчику |
| [GlobalExceptionHandler](../src/main/java/ru/documents/register/exception/GlobalExceptionHandler.java) | Сообщения об ошибках запуска, Swing и фоновых задач. Ошибки ввода показываются в форме, детали неожиданных ошибок пишутся в журнал |

Кнопка «Просмотр» берёт документ из текущей строки таблицы. «Сохранить в файл» передаёт ID этой строки сервису, который читает запись из базы. «Удалить отмеченные» передаёт набор ID из чекбоксов. Такой выбор позволяет просмотреть один документ и одновременно подготовить к удалению другие.
