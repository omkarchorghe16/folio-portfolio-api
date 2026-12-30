-- A row of mutual_fund_purchases is now one investment in a fund: a lump sum, a SIP (a fixed amount every month), or, when the
-- person did not say, neither. What a SIP bought is not stored: folio-market-feed-svc works out every instalment from past NAVs.
--   purchase_date: day of the lump sum, or of the first SIP instalment; optional.
--   sip_amount:    rupees per month. sip_end_date: last day of a stopped SIP; null while it runs.
--   amount, units: for a SIP the totals so far as the person knows them, up to totals_date; later instalments come on top.
ALTER TABLE mutual_fund_purchases ADD COLUMN investment_type VARCHAR(10);
ALTER TABLE mutual_fund_purchases ADD COLUMN sip_amount NUMERIC(20,2);
ALTER TABLE mutual_fund_purchases ADD COLUMN sip_end_date DATE;
ALTER TABLE mutual_fund_purchases ADD COLUMN totals_date DATE;
ALTER TABLE mutual_fund_purchases ALTER COLUMN purchase_date DROP NOT NULL;
ALTER TABLE mutual_fund_purchases ALTER COLUMN amount DROP NOT NULL;
ALTER TABLE mutual_fund_purchases ADD CONSTRAINT ck_mutual_fund_purchases_type
  CHECK (investment_type IS NULL OR investment_type IN ('LUMP_SUM', 'SIP'));
ALTER TABLE mutual_fund_purchases ADD CONSTRAINT ck_mutual_fund_purchases_sip_amount
  CHECK (sip_amount IS NULL OR sip_amount > 0);
