package com.foliopro.api.common.ratelimit;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Calls per minute to the CSV imports (see ratelimit in application.yml); 0 turns a limit off.
 *
 * @param enabled                    the master switch
 * @param importPerUserPerMinute     per account of a valid access token
 * @param importPerAddressPerMinute  per client address, which also covers a call without a token
 */
@ConfigurationProperties(prefix = "ratelimit")
public record RateLimitProperties(@DefaultValue("true") boolean enabled,
                                  @DefaultValue("10") int importPerUserPerMinute,
                                  @DefaultValue("30") int importPerAddressPerMinute) {
}
