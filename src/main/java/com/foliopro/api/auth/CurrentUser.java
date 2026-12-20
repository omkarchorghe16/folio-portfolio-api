package com.foliopro.api.auth;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

import java.util.Optional;

/**
 * Who is making the call being answered. {@link UserScopeFilter} puts the person of a valid token on the request; a call
 * without a token (still allowed while {@code app.auth.allow-anonymous} is true) has no signed-in person.
 */
@Component
public class CurrentUser {
    static final String REQUEST_ATTRIBUTE = CurrentUser.class.getName();

    /** The person of a valid token on this request, for code that runs before Spring sets up the request context (filters). */
    public static Optional<AuthenticatedUser> of(jakarta.servlet.http.HttpServletRequest request) {
        return Optional.ofNullable((AuthenticatedUser) request.getAttribute(REQUEST_ATTRIBUTE));
    }

    public Optional<AuthenticatedUser> signedIn() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        Object user = attributes == null ? null : attributes.getAttribute(REQUEST_ATTRIBUTE, RequestAttributes.SCOPE_REQUEST);
        return Optional.ofNullable((AuthenticatedUser) user);
    }

    /**
     * The owner of something a request creates: the user ID it names, or {@code fallback} when it names none. A signed-in
     * person always creates for themselves, so a different ID is refused (an admin may create for anyone).
     */
    public long resolveUserId(Long requested, long fallback) {
        Optional<AuthenticatedUser> user = signedIn();
        if (user.isEmpty()) {
            return requested != null ? requested : fallback;
        }
        if (requested != null && requested != user.get().accountId() && !user.get().isAdmin()) {
            throw new ForbiddenException("This belongs to another user");
        }
        return requested != null ? requested : user.get().accountId();
    }

    /**
     * Refuses a signed-in person who is not an admin (403). A call without a token is let through while
     * {@code app.auth.allow-anonymous} is true, like every other call of that kind.
     */
    public void requireAdmin() {
        if (signedIn().map(user -> !user.isAdmin()).orElse(false)) {
            throw new ForbiddenException("Only an admin can change this");
        }
    }

    /** True when the signed-in person owns the data or is an admin, and for a call without a token. */
    public boolean mayAccess(Long ownerId) {
        return signedIn().map(user -> user.isAdmin() || (ownerId != null && ownerId == user.accountId())).orElse(true);
    }
}
