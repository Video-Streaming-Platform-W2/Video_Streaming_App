-- Run this once against an existing video_streaming_db database.
-- Back up the database first. This migration preserves existing payment rows.

USE video_streaming_db;

ALTER TABLE payments MODIFY COLUMN subscription_id INT NULL;

ALTER TABLE payments
    ADD COLUMN plan_id INT NULL AFTER user_id,
    ADD COLUMN auto_renew BOOLEAN NOT NULL DEFAULT FALSE AFTER plan_id,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'INR' AFTER amount,
    ADD COLUMN receipt VARCHAR(40) NULL AFTER transaction_id,
    ADD COLUMN razorpay_order_id VARCHAR(120) NULL AFTER receipt,
    ADD COLUMN razorpay_payment_id VARCHAR(120) NULL AFTER razorpay_order_id,
    ADD COLUMN razorpay_signature VARCHAR(512) NULL AFTER razorpay_payment_id,
    ADD COLUMN failure_code VARCHAR(120) NULL AFTER razorpay_signature,
    ADD COLUMN failure_description VARCHAR(1000) NULL AFTER failure_code,
    ADD COLUMN verified_at DATETIME NULL AFTER failure_description,
    ADD COLUMN webhook_processed BOOLEAN NOT NULL DEFAULT FALSE AFTER verified_at;

UPDATE payments p
JOIN subscriptions s ON s.subscription_id = p.subscription_id
SET p.plan_id = s.plan_id,
    p.auto_renew = s.auto_renew,
    p.receipt = CONCAT('legacy_', p.payment_id)
WHERE p.plan_id IS NULL;

ALTER TABLE payments
    MODIFY COLUMN plan_id INT NOT NULL,
    MODIFY COLUMN receipt VARCHAR(40) NOT NULL,
    MODIFY COLUMN payment_method ENUM('UPI', 'CARD', 'NET_BANKING', 'WALLET', 'CASH', 'RAZORPAY') NOT NULL;

ALTER TABLE payments
    ADD CONSTRAINT fk_payments_plan
        FOREIGN KEY (plan_id) REFERENCES subscription_plans(plan_id),
    ADD CONSTRAINT uq_payments_receipt UNIQUE (receipt),
    ADD CONSTRAINT uq_payments_razorpay_order UNIQUE (razorpay_order_id),
    ADD CONSTRAINT uq_payments_razorpay_payment UNIQUE (razorpay_payment_id);
