UPDATE payment.subscription_plans SET daily_ai_chat = 15
WHERE id = 'T-PLAN-STARTER' AND COALESCE(daily_ai_chat, 0) = 0;

UPDATE payment.subscription_plans SET daily_ai_chat = 150
WHERE id = 'T-PLAN-PRO' AND COALESCE(daily_ai_chat, 0) = 0;

UPDATE payment.subscription_plans SET daily_ai_chat = 200
WHERE id = 'T-PLAN-CENTER' AND COALESCE(daily_ai_chat, 0) = 0;
