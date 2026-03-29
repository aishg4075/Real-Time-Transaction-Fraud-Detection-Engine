-- Fix column types for Spring Data JDBC compatibility
-- feature_summary: JSONB -> TEXT (stored as JSON string, parsed in Java)
ALTER TABLE fraud_alerts ALTER COLUMN feature_summary TYPE TEXT;
-- rule_flags: TEXT[] -> TEXT (stored as JSON array string, parsed in Java)
ALTER TABLE fraud_alerts ALTER COLUMN rule_flags TYPE TEXT USING array_to_string(rule_flags, ',');
