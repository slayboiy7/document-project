CREATE TABLE documents (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind TEXT NOT NULL,
    number_text TEXT NOT NULL,
    document_date DATE NOT NULL,
    author_name TEXT NOT NULL,
    amount NUMERIC NOT NULL,
    currency TEXT,
    exchange_rate NUMERIC,
    product TEXT,
    quantity NUMERIC,
    employee TEXT,
    counterparty TEXT,
    commission NUMERIC,
    CONSTRAINT documents_fields_match_kind CHECK (
        (kind = 'INVOICE' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
            AND product IS NOT NULL AND quantity IS NOT NULL
            AND employee IS NULL AND counterparty IS NULL AND commission IS NULL)
        OR
        (kind = 'PAYMENT' AND employee IS NOT NULL AND currency IS NULL AND exchange_rate IS NULL
            AND product IS NULL AND quantity IS NULL AND counterparty IS NULL AND commission IS NULL)
        OR
        (kind = 'PAYMENT_REQUEST' AND currency IS NOT NULL AND exchange_rate IS NOT NULL
            AND counterparty IS NOT NULL AND commission IS NOT NULL AND employee IS NULL
            AND product IS NULL AND quantity IS NULL)
    )
)
