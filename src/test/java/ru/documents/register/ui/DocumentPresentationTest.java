package ru.documents.register.ui;

import org.junit.jupiter.api.Test;
import ru.documents.register.document.Document;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentPresentationTest {
    @Test
    void formatsRegistryNamesAndMemoForAllThreeDocumentTypes() {
        var header = new Document.Header("К45", LocalDate.of(2008, 7, 13), "Самоделкин",
                new BigDecimal("-10364.8900123456789"));
        var payment = new Document.Payment(header, "Умельцев");
        var invoice = new Document.Invoice(header, "RUB", BigDecimal.ONE, "Кабель", new BigDecimal("2.5"));
        var request = new Document.PaymentRequest(header, "ООО Вектор", "EUR", BigDecimal.ONE, BigDecimal.ZERO);

        assertEquals("Платёжка от 13.07.2008 номер К45", DocumentPresentation.name(payment));
        assertEquals("Накладная от 13.07.2008 номер К45", DocumentPresentation.name(invoice));
        assertEquals("Заявка на оплату от 13.07.2008 номер К45", DocumentPresentation.name(request));
        assertEquals("""
                Номер: К45
                Дата: 13.07.2008
                Пользователь: Самоделкин
                Сумма: -10364.8900123456789
                Сотрудник: Умельцев""", DocumentPresentation.memo(payment));
        assertTrue(DocumentPresentation.memo(invoice).lines().anyMatch("Товар: Кабель"::equals));
        assertTrue(DocumentPresentation.memo(request).lines().anyMatch("Контрагент: ООО Вектор"::equals));
    }
}
