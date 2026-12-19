package com.foliopro.api.crypto;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Gives an account the starter crypto list the first time it opens the Crypto page with no groups and no coins: a copy
 * of the fixed starting list kept under user 0 (migration V27), which no account can reach, so changes the admin makes to
 * their own list never reach other accounts. The copy belongs to the account, which can then add, remove, reorder
 * and favorite on its own. {@code crypto_user_seeded} remembers who had their turn, so deleting everything does not bring
 * the list back. Call inside a transaction.
 */
@Component
public class CryptoStarterCatalog {
    private static final Logger log = LoggerFactory.getLogger(CryptoStarterCatalog.class);
    /** The fixed starting list's owner; the API only accepts user ids of 1 or more, so no request can read or change it. */
    static final long TEMPLATE_USER_ID = 0;

    private final JdbcTemplate jdbc;

    public CryptoStarterCatalog(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void ensureStarted(long userId) {
        if (userId == TEMPLATE_USER_ID || userId == 1) {
            return;
        }
        // Claiming the turn first means two page loads at once cannot both copy the list.
        int claimed = jdbc.update(
                "INSERT INTO crypto_user_seeded (user_id) SELECT ? WHERE NOT EXISTS "
                        + "(SELECT 1 FROM crypto_user_seeded WHERE user_id = ?)", userId, userId);
        if (claimed == 0 || hasCrypto(userId)) {
            return;
        }
        jdbc.update("INSERT INTO crypto_categories (user_id, name, description, sort_order) "
                + "SELECT ?, name, description, sort_order FROM crypto_categories WHERE user_id = ?",
                userId, TEMPLATE_USER_ID);
        jdbc.update("INSERT INTO crypto_coins (user_id, symbol, name, notes) "
                + "SELECT ?, symbol, name, notes FROM crypto_coins WHERE user_id = ?", userId, TEMPLATE_USER_ID);
        jdbc.update("INSERT INTO crypto_category_members (category_id, coin_id, sort_order) "
                + "SELECT nc.id, nk.id, m.sort_order FROM crypto_category_members m "
                + "JOIN crypto_categories oc ON oc.id = m.category_id AND oc.user_id = ? "
                + "JOIN crypto_coins ok ON ok.id = m.coin_id "
                + "JOIN crypto_categories nc ON nc.user_id = ? AND nc.name = oc.name "
                + "JOIN crypto_coins nk ON nk.user_id = ? AND nk.symbol = ok.symbol",
                TEMPLATE_USER_ID, userId, userId);
        log.info("Gave account {} the starter crypto list", userId);
    }

    private boolean hasCrypto(long userId) {
        Integer rows = jdbc.queryForObject("SELECT (SELECT COUNT(*) FROM crypto_categories WHERE user_id = ?) "
                + "+ (SELECT COUNT(*) FROM crypto_coins WHERE user_id = ?)", Integer.class, userId, userId);
        return rows != null && rows > 0;
    }
}
