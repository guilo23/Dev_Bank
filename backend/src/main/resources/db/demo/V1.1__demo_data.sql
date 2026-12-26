-- Fictional customers for local demos. Everyone's password is demo1234.
-- Loaded only by the profiles that list db/demo in spring.flyway.locations.

INSERT INTO tb_customer (id, name, email, password, role, birthday, cpf, phone_number) VALUES
  (1, 'Ana Demo',   'ana@devbank.demo',   '$2a$10$Q5RmzwiHx60wyHsdmAJb3uMaU9Ogazh309Tf2lPLXRxLv2T0ou0YK', 'USER', '1995-03-10', '000.000.000-01', '11900000001'),
  (2, 'Bruno Demo', 'bruno@devbank.demo', '$2a$10$Q5RmzwiHx60wyHsdmAJb3uMaU9Ogazh309Tf2lPLXRxLv2T0ou0YK', 'USER', '1990-07-22', '000.000.000-02', '11900000002'),
  (3, 'Carla Demo', 'carla@devbank.demo', '$2a$10$Q5RmzwiHx60wyHsdmAJb3uMaU9Ogazh309Tf2lPLXRxLv2T0ou0YK', 'USER', '1988-11-05', '000.000.000-03', '11900000003');

INSERT INTO tb_account (account_number, customer_id, account_type, current_balance, date_opened) VALUES
  ('10000001-0', 1, 'CHECKING', 6180.10, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('10000002-9', 1, 'SAVINGS',  1500.00, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('20000001-2', 2, 'CHECKING', 2274.50, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('30000001-4', 3, 'CHECKING',  755.50, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE));

INSERT INTO tb_card (id, card_number, card_type, card_limit, card_billing, account_number) VALUES
  (1, '9999000000000012', 'CREDIT', 5000.00, 950.00, '10000001-0'),
  (2, '9999000000000020', 'DEBIT',  NULL,    0.00,   '10000001-0');

INSERT INTO tb_credit_purchase (id, product_name, amount, purchase_date, installment_number, card_id) VALUES
  (1, 'Cadeira de escritório', 1200.00, CAST(CURRENT_DATE - INTERVAL '1' MONTH AS DATE), 3, 1),
  (2, 'Livros técnicos',        150.00, CURRENT_DATE, 1, 1);

INSERT INTO tb_card_payments (id, product_name, total_buying, installment_number, installment_count, installment_amount, paid_amount, due_date, payment_date, paid, card_id) VALUES
  (1, 'Cadeira de escritório', 1200.00, 1, 3, 400.00, 400.00, CURRENT_DATE, CURRENT_DATE, 'PAYED',  1),
  (2, 'Cadeira de escritório', 1200.00, 2, 3, 400.00,   0.00, CAST(CURRENT_DATE + INTERVAL '1' MONTH AS DATE), NULL, 'TO_PAY', 1),
  (3, 'Cadeira de escritório', 1200.00, 3, 3, 400.00,   0.00, CAST(CURRENT_DATE + INTERVAL '2' MONTH AS DATE), NULL, 'TO_PAY', 1),
  (4, 'Livros técnicos',        150.00, 1, 1, 150.00,   0.00, CAST(CURRENT_DATE + INTERVAL '1' MONTH AS DATE), NULL, 'TO_PAY', 1),
  (5, 'Supermercado',            89.90, 1, 1,  89.90,  89.90, CURRENT_DATE - 5, CURRENT_DATE - 5, 'PAYED', 2);

INSERT INTO tb_loan (id, loan_type, start_date, loan_amount, installments, monthly_installment, total_payable, interest_rate, customer_id) VALUES
  (1, 'PERSONAL', CAST(CURRENT_DATE - INTERVAL '1' MONTH AS DATE), 3000.00, 3, 1100.00, 3300.00, 0.1000, 1);

INSERT INTO tb_loan_payments (loan_payment_id, installment_number, scheduled_payment_date, payed_status, payment_amount, principal_amount, interest_amount, paid_amount, paid_date, loan_id) VALUES
  (1, 1, CURRENT_DATE, 'PAYED',  1100.00, 1000.00, 100.00, 1100.00, CURRENT_DATE, 1),
  (2, 2, CAST(CURRENT_DATE + INTERVAL '1' MONTH AS DATE), 'TO_PAY', 1100.00, 1000.00, 100.00, 0.00, NULL, 1),
  (3, 3, CAST(CURRENT_DATE + INTERVAL '2' MONTH AS DATE), 'TO_PAY', 1100.00, 1000.00, 100.00, 0.00, NULL, 1);

INSERT INTO tb_transaction (type, amount, description, origin_account_id, destiny_account_id, loan_payment_id, card_payment_id, transaction_date) VALUES
  ('DEPOSIT',           5000.00, 'Depósito inicial',            NULL, '10000001-0', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('DEPOSIT',           1500.00, 'Depósito inicial',            NULL, '10000002-9', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('DEPOSIT',           2000.00, 'Depósito inicial',            NULL, '20000001-2', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('DEPOSIT',            800.00, 'Depósito inicial',            NULL, '30000001-4', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '3' MONTH AS DATE)),
  ('TRANSFER',           350.00, 'Transferência',               '10000001-0', '20000001-2', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '2' MONTH AS DATE)),
  ('LOAN_DISBURSEMENT', 3000.00, 'Empréstimo nº 1',             NULL, '10000001-0', NULL, NULL, CAST(CURRENT_DATE - INTERVAL '1' MONTH AS DATE)),
  ('TRANSFER',            75.50, 'Transferência',               '20000001-2', '30000001-4', NULL, NULL, CURRENT_DATE - 12),
  ('TRANSFER',           120.00, 'Transferência',               '30000001-4', '10000001-0', NULL, NULL, CURRENT_DATE - 9),
  ('DEBIT_PURCHASE',      89.90, 'Supermercado',                '10000001-0', NULL, NULL, 5, CURRENT_DATE - 5),
  ('CARD_PAYMENT',       400.00, 'Cadeira de escritório (1/3)', '10000001-0', NULL, NULL, 1, CURRENT_DATE),
  ('LOAN_PAYMENT',      1100.00, 'Empréstimo nº 1 (1/3)',       '10000001-0', NULL, 1, NULL, CURRENT_DATE);

-- The rows above chose their own ids; new ones start after them.
ALTER TABLE tb_customer ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tb_card ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tb_credit_purchase ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tb_card_payments ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tb_loan ALTER COLUMN id RESTART WITH 100;
ALTER TABLE tb_loan_payments ALTER COLUMN loan_payment_id RESTART WITH 100;
