-- Mutual funds are valued from the person's purchases and sales too, so their typed amount can be chosen as well.
ALTER TABLE portfolio_manual_values DROP CONSTRAINT ck_portfolio_manual_values_asset_type;
ALTER TABLE portfolio_manual_values
  ADD CONSTRAINT ck_portfolio_manual_values_asset_type CHECK (asset_type IN ('STOCKS', 'ETFS', 'MUTUAL_FUNDS'));
