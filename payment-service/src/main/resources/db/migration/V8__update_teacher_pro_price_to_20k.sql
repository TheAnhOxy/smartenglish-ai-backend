-- =====================================================================
-- MIGRATION V8: Update Teacher Pro monthly price to 20,000 VND for live testing
-- =====================================================================

UPDATE payment.subscription_plans 
SET price_monthly = 20000.00,
    updated_at = NOW()
WHERE id = 'T-PLAN-PRO';
