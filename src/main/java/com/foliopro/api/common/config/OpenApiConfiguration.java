package com.foliopro.api.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(name = OpenApiConfiguration.ACCESS_TOKEN, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "The access token of a sign in. Run POST /api/v1/auth/login (or "
                + "/api/v1/auth/admin/login) in the Swagger of folio-accounts-api, copy accessToken from "
                + "the answer and paste it here, without the word Bearer. It is valid for a few minutes.")
@OpenAPIDefinition(security = @SecurityRequirement(name = OpenApiConfiguration.ACCESS_TOKEN),
        info = @Info(
                title = "Folio Pro API",
                version = "v1",
                description = """
                        What each person of Folio Pro saves: portfolio entries, stock holdings and sales, mutual fund purchases \
                        and sales, goals, watchlists, favorites, own orders, notes, the crypto list, and the shared ETF catalog. \
                        Every call needs "Authorization: Bearer" with an access token of folio-accounts-api (401 without one). \
                        A person reads and changes only their own data (403 for another user's); an admin may use any user ID.
                        """
        )
)
public class OpenApiConfiguration {
    /** Gives Swagger its Authorize button. Every call is marked as needing it, except one with an empty @SecurityRequirements. */
    public static final String ACCESS_TOKEN = "accessToken";
}
