package com.foliopro.api.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for checking access tokens made by folio-accounts-api.
 *
 * @param jwksUrl        where the public keys of the token signer are served (its /api/v1/auth/jwks)
 * @param issuer         the issuer a token must carry
 * @param allowAnonymous true during the move to sign in: a call without a token is still answered (as the user ID in the
 *                       request, 1 when omitted), for clients that cannot sign in yet. A call with a token is always
 *                       checked, whatever this says. Set false to require a token on every /api call.
 * @param refreshSeconds the least time between two reloads of the keys when a token names a key that is not known
 */
@ConfigurationProperties("app.auth")
public record AuthProperties(String jwksUrl, String issuer, boolean allowAnonymous, int refreshSeconds) {
}
