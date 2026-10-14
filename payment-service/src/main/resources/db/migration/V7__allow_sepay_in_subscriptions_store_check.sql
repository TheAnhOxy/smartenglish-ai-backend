-- =====================================================================
-- MIGRATION V7: Allow SEPAY in payment.subscriptions store check constraint
-- =====================================================================

ALTER TABLE payment.subscriptions DROP CONSTRAINT IF EXISTS subscriptions_store_check;
ALTER TABLE payment.subscriptions ADD CONSTRAINT subscriptions_store_check 
    CHECK (store IN ('STRIPE', 'APPLE_APPSTORE', 'GOOGLE_PLAYSTORE', 'SEPAY'));
