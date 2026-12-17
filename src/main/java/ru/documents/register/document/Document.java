package ru.documents.register.document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.stream.Collectors;

public sealed interface Document permits Document.Invoice, Document.Payment, Document.PaymentRequest {
    DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    Header header();

    DocumentType type();

    Object additionalValue(DocumentField field);

    default Object value(DocumentField field) {
        return switch (field) {
            case NUMBER -> header().number();
            case DATE -> header().date();
            case USER -> header().user();
            case AMOUNT -> header().amount();
            default -> additionalValue(field);
        };
    }

    default String name() {
        return "%s от %s номер %s".formatted(type().label(), header().date().format(DISPLAY_DATE),
                header().number());
    }

    default String memo() {
        return type().fields().stream()
                .map(field -> field.label() + ": " + displayValue(field))
                .collect(Collectors.joining("\n"));
    }

    default String displayValue(DocumentField field) {
        return switch (value(field)) {
            case LocalDate date -> date.format(DISPLAY_DATE);
            case BigDecimal decimal -> decimal.toPlainString();
            case Object text -> text.toString();
            case null -> "";
        };
    }

    record Header(String number, LocalDate date, String user, BigDecimal amount) {}

    record Invoice(Header header, String currency, BigDecimal exchangeRate, String product,
                   BigDecimal quantity) implements Document {
        @Override
        public DocumentType type() {
            return DocumentType.INVOICE;
        }

        @Override
        public Object additionalValue(DocumentField field) {
            return switch (field) {
                case CURRENCY -> currency;
                case EXCHANGE_RATE -> exchangeRate;
                case PRODUCT -> product;
                case QUANTITY -> quantity;
                default -> null;
            };
        }
    }

    record Payment(Header header, String employee) implements Document {
        @Override
        public DocumentType type() {
            return DocumentType.PAYMENT;
        }

        @Override
        public Object additionalValue(DocumentField field) {
            return field == DocumentField.EMPLOYEE ? employee : null;
        }
    }

    record PaymentRequest(Header header, String counterparty, String currency, BigDecimal exchangeRate,
                          BigDecimal commission) implements Document {
        @Override
        public DocumentType type() {
            return DocumentType.PAYMENT_REQUEST;
        }

        @Override
        public Object additionalValue(DocumentField field) {
            return switch (field) {
                case COUNTERPARTY -> counterparty;
                case CURRENCY -> currency;
                case EXCHANGE_RATE -> exchangeRate;
                case COMMISSION -> commission;
                default -> null;
            };
        }
    }
}
