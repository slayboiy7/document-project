package ru.documents.register.document;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static ru.documents.register.document.DocumentField.*;
import static ru.documents.register.document.DocumentType.*;

class DocumentInputTest {
    @ParameterizedTest
    @EnumSource(DocumentType.class)
    void definesExactlyTheFieldsFromTheSpecification(DocumentType type) {
        assertEquals(DocumentSamples.fields(type), type.fields());

        var document = DocumentInput.parse(type, DocumentSamples.values(type));
        assertEquals(type, document.type());
        assertEquals(LocalDate.of(2008, 7, 13), document.value(DATE));
        assertEquals(new BigDecimal("-10364.8900123456789"), document.value(AMOUNT));
    }

    @ParameterizedTest
    @MethodSource("requiredFields")
    void rejectsBlankOrMissingRequiredField(DocumentType type, DocumentField field) {
        var values = DocumentSamples.values(type);
        values.put(field, "   ");
        assertThrows(IllegalArgumentException.class, () -> DocumentInput.parse(type, values));

        values.remove(field);
        assertThrows(IllegalArgumentException.class, () -> DocumentInput.parse(type, values));
    }

    static Stream<Arguments> requiredFields() {
        return Arrays.stream(DocumentType.values()).flatMap(type -> DocumentSamples.fields(type).stream()
                .map(field -> Arguments.of(type, field)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"29.02.2023", "31.04.2008", "тринадцатое июля"})
    void rejectsInvalidDates(String input) {
        var values = DocumentSamples.values(PAYMENT);
        values.put(DATE, input);
        assertThrows(IllegalArgumentException.class, () -> DocumentInput.parse(PAYMENT, values));
    }

    @ParameterizedTest
    @ValueSource(strings = {"∞", "NaN", "1,2.3", "3 руб."})
    void rejectsInvalidNumbers(String input) {
        var values = DocumentSamples.values(PAYMENT);
        values.put(AMOUNT, input);
        assertThrows(IllegalArgumentException.class, () -> DocumentInput.parse(PAYMENT, values));
    }

    @Test
    void rejectsNumbersWhosePlainRepresentationExceedsTheTransferLimit() {
        var values = DocumentSamples.values(PAYMENT);
        values.put(AMOUNT, "." + "1".repeat(127));

        assertThrows(IllegalArgumentException.class, () -> DocumentInput.parse(PAYMENT, values));
    }

    @Test
    void namesAndDisplaysTheDocumentUsingItsOwnProperties() {
        var payment = DocumentInput.parse(PAYMENT, DocumentSamples.values(PAYMENT));
        assertEquals("Платёжка от 13.07.2008 номер К45", payment.name());
        var lines = payment.memo().lines().toList();
        assertEquals(5, lines.size());
        assertTrue(lines.contains("Номер: К45"));
        assertTrue(lines.contains("Дата: 13.07.2008"));
        assertTrue(lines.contains("Пользователь: Самоделкин"));
        assertTrue(lines.contains("Сотрудник: Умельцев"));
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("Сумма: ")));

        var invoice = DocumentInput.parse(INVOICE, DocumentSamples.values(INVOICE));
        assertEquals("Накладная от 13.07.2008 номер К45", invoice.name());
        assertEquals(new BigDecimal("2.5"), invoice.value(QUANTITY));
        assertTrue(invoice.memo().lines().anyMatch(line -> line.startsWith("Товар: Кабель")));

        var request = DocumentInput.parse(PAYMENT_REQUEST, DocumentSamples.values(PAYMENT_REQUEST));
        assertEquals("Заявка на оплату от 13.07.2008 номер К45", request.name());
        assertEquals(BigDecimal.ZERO, request.value(COMMISSION));
        assertTrue(request.memo().lines().anyMatch(line -> line.startsWith("Контрагент: ООО Вектор")));
    }
}
