package com.foliopro.api.auth;

/** The person a valid access token names: their account id (the user ID of all data here) and whether they are an admin. */
public record AuthenticatedUser(long accountId, boolean isAdmin) {
}
