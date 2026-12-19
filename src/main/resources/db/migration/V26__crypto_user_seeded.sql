-- Every account gets the starter crypto list (the groups and coins V22 wrote for user 1) the first time it opens the
-- Crypto page with nothing in it; CryptoStarterCatalog copies it. This table remembers who already had their turn, so
-- a person who deletes everything is not given the list again. Accounts that already hold crypto rows count as done.
CREATE TABLE crypto_user_seeded (
  user_id BIGINT PRIMARY KEY,
  seeded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO crypto_user_seeded (user_id)
SELECT user_id FROM crypto_categories
UNION
SELECT user_id FROM crypto_coins;
