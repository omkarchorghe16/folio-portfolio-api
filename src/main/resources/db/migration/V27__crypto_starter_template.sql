-- The starting crypto list is its own fixed copy under user_id 0, which no account can use (the API takes user ids of 1 or
-- more). New accounts are given a copy of it, so what the admin later changes in their own list never reaches them.
-- It starts as the owner's list as it stands when this runs, without favorites.
INSERT INTO crypto_categories (user_id, name, description, sort_order)
SELECT 0, name, description, sort_order FROM crypto_categories WHERE user_id = 1;

INSERT INTO crypto_coins (user_id, symbol, name, notes)
SELECT 0, symbol, name, notes FROM crypto_coins WHERE user_id = 1;

INSERT INTO crypto_category_members (category_id, coin_id, sort_order)
SELECT nc.id, nk.id, m.sort_order
FROM crypto_category_members m
JOIN crypto_categories oc ON oc.id = m.category_id AND oc.user_id = 1
JOIN crypto_coins ok ON ok.id = m.coin_id
JOIN crypto_categories nc ON nc.user_id = 0 AND nc.name = oc.name
JOIN crypto_coins nk ON nk.user_id = 0 AND nk.symbol = ok.symbol;

-- The owner already has their list; they must not be given a copy of it.
INSERT INTO crypto_user_seeded (user_id) SELECT 1 WHERE NOT EXISTS (SELECT 1 FROM crypto_user_seeded WHERE user_id = 1);
