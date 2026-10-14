-- =====================================================================
-- MIGRATION V9: Update Student Monthly plan price to 20,000 VND for live testing
-- =====================================================================

UPDATE payment.subscription_plans 
SET price_monthly = 20000.00,
    badge = 'Ưu đãi 20k',
    updated_at = NOW()
WHERE id = 'S-PLAN-MONTHLY';
