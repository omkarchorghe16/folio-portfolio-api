-- Every row of every user table now names its owner: the account id of folio-accounts-api (the admin is account 1, so the
-- data that existed before sign in belongs to the admin). A watchlist insert that forgets the owner must fail, not land in
-- the admin's data, so the default of 1 added by V4 and V6 goes.
ALTER TABLE watchlists_usa ALTER COLUMN user_id DROP DEFAULT;
ALTER TABLE watchlists_india ALTER COLUMN user_id DROP DEFAULT;
