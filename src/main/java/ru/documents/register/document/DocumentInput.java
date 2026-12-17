package ru.documents.register.document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.EnumMap;
import java.util.Map;
import java.util.regex.Pattern;

import static ru.documents.register.document.DocumentField.*;

public final class DocumentInput {
    private static final DateTimeFormatter DOTTED_DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(?:[0-9]+(?:[.,][0-9]*)?|[.,][0-9]+)");
    private static final int TEXT_LIMIT = 2048;
    private static final int DECIMAL_LIMIT = 128;

    private DocumentInput() {}

    public static Document parse(DocumentType type, Map<DocumentField, String> input) {
        if (!type.fields().containsAll(input.keySet())) {
            throw new IllegalArgumentException("Для этого типа переданы лишние реквизиты.");
        }
        var values = new EnumMap<DocumentField, Object>(DocumentField.class);
        for (DocumentField field : type.fields()) {
            String text = requiredText(field, input.get(field));
            Object value = switch (field) {
                case DATE -> parseDate(text);
                case AMOUNT, EXCHANGE_RATE, QUANTITY, COMMISSION -> parseDecimal(field, text);
                default -> text;
            };
            values.put(field, value);
        }

        var header = new Document.Header((String) values.get(NUMBER), (LocalDate) values.get(DATE),
                (String) values.get(USER), (BigDecimal) values.get(AMOUNT));
        return switch (type) {
            case INVOICE -> new Document.Invoice(header, (String) values.get(CURRENCY),
                    (BigDecimal) values.get(EXCHANGE_RATE), (String) values.get(PRODUCT),
                    (BigDecimal) values.get(QUANTITY));
            case PAYMENT -> new Document.Payment(header, (String) values.get(EMPLOYEE));
            case PAYMENT_REQUEST -> new Document.PaymentRequest(header, (String) values.get(COUNTERPARTY),
                    (String) values.get(CURRENCY), (BigDecimal) values.get(EXCHANGE_RATE),
                    (BigDecimal) values.get(COMMISSION));
        };
    }

    private static String requiredText(DocumentField field, String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Заполните поле «" + field.label() + "».");
        }
        String text = input.strip();
        if (text.length() > TEXT_LIMIT || text.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Поле «" + field.label() + "» должно содержать до "
                    + TEXT_LIMIT + " символов в одной строке.");
        }
        return text;
    }

    private static LocalDate parseDate(String text) {
        try {
            DateTimeFormatter formatter = text.contains(".") ? DOTTED_DATE : DateTimeFormatter.ISO_LOCAL_DATE;
            LocalDate date = LocalDate.parse(text, formatter);
            if (date.getYear() > 0 && date.getYear() <= 9999) {
                return date;
            }
        } catch (DateTimeParseException ignored) {
            // Показываем одинаковую подсказку для ошибок формата и календаря.
        }
        throw new IllegalArgumentException("Укажите действительную дату в формате ДД.ММ.ГГГГ.");
    }

    private static BigDecimal parseDecimal(DocumentField field, String text) {
        if (text.length() > DECIMAL_LIMIT || !DECIMAL.matcher(text).matches()) {
            throw new IllegalArgumentException("Укажите число в поле «" + field.label()
                    + "». Дробную часть можно отделить запятой или точкой.");
        }
        BigDecimal value = new BigDecimal(text.replace(',', '.')).stripTrailingZeros();
        value = value.scale() < 0 ? value.setScale(0) : value;
        if (value.toPlainString().length() > DECIMAL_LIMIT) {
            throw new IllegalArgumentException("Число в поле «" + field.label()
                    + "» должно помещаться в " + DECIMAL_LIMIT + " символов.");
        }
        return value;
    }
}
