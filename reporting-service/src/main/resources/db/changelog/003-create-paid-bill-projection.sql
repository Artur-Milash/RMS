CREATE TABLE IF NOT EXISTS reported_paid_bills (
    bill_id BIGINT PRIMARY KEY,
    total_amount NUMERIC(12, 2) NOT NULL,
    payment_time TIMESTAMP WITHOUT TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS IDX_REPORTED_PAID_BILLS_PAYMENT_TIME
    ON reported_paid_bills (payment_time);

INSERT INTO reported_paid_bills (bill_id, total_amount, payment_time)
SELECT DISTINCT ON ((payload::jsonb #>> '{data,billId}')::BIGINT)
    (payload::jsonb #>> '{data,billId}')::BIGINT,
    (payload::jsonb #>> '{data,amount}')::NUMERIC(12, 2),
    (payload::jsonb #>> '{data,paymentTime}')::TIMESTAMP WITHOUT TIME ZONE
FROM consumed_business_events
WHERE event_type = 'BILL_PAID'
  AND payload::jsonb #>> '{data,billId}' ~ '^[0-9]+$'
  AND payload::jsonb #>> '{data,amount}' ~ '^[0-9]+([.][0-9]+)?$'
  AND payload::jsonb #>> '{data,paymentTime}' ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}([.][0-9]+)?$'
ORDER BY (payload::jsonb #>> '{data,billId}')::BIGINT, received_at
ON CONFLICT (bill_id) DO NOTHING;
