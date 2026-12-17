package ru.documents.register.document;

public enum DocumentField {
    NUMBER("Номер"),
    DATE("Дата"),
    USER("Пользователь"),
    AMOUNT("Сумма"),
    CURRENCY("Валюта"),
    EXCHANGE_RATE("Курс валюты"),
    PRODUCT("Товар"),
    QUANTITY("Количество"),
    EMPLOYEE("Сотрудник"),
    COUNTERPARTY("Контрагент"),
    COMMISSION("Комиссия");

    private final String label;

    DocumentField(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
