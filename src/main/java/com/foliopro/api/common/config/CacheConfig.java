package com.foliopro.api.common.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import java.time.Duration;

/**
 * In-memory caches (Caffeine) for reads that every user asks for and that change rarely. A cache holds plain records,
 * never JPA entities, and never anything that differs per user. Each entry also expires after its time to live, so a
 * change made by another instance, or straight in the database, shows up within that time even when no eviction reached
 * this instance. Hit and miss counts are reported as {@code cache.gets} (Prometheus {@code cache_gets_total}, tag
 * {@code cache}) because statistics are recorded.
 */
@Configuration
// Outside the transaction proxy (the default order is the same as the transaction advice's, which is a tie): a
// @CacheEvict then runs after the commit, so no request can load the old rows between the eviction and the commit.
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
public class CacheConfig {
    /** The ETF types, ETFs and which ETF sits in which type, per market ({@code EtfSharedCatalog}). */
    public static final String ETF_CATALOG = "etfCatalog";
    static final Duration ETF_CATALOG_TTL = Duration.ofMinutes(10);

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager();
        manager.registerCustomCache(ETF_CATALOG, Caffeine.newBuilder()
                .expireAfterWrite(ETF_CATALOG_TTL)
                .maximumSize(10)
                .recordStats()
                .build());
        manager.setAllowNullValues(false);
        return manager;
    }
}
