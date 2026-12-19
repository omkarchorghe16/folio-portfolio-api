package com.foliopro.api.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Adds {@code userId=<the signed-in person>} to a request that has no userId, so the many endpoints that default it to 1
 * answer for the person in the token and never for the first user.
 */
class DefaultUserRequest extends HttpServletRequestWrapper {
    static final String PARAMETER = "userId";

    private final String userId;

    DefaultUserRequest(HttpServletRequest request, long userId) {
        super(request);
        this.userId = Long.toString(userId);
    }

    private boolean isAdded(String name) {
        return PARAMETER.equals(name) && super.getParameter(PARAMETER) == null;
    }

    @Override
    public String getParameter(String name) {
        return isAdded(name) ? userId : super.getParameter(name);
    }

    @Override
    public String[] getParameterValues(String name) {
        return isAdded(name) ? new String[] {userId} : super.getParameterValues(name);
    }

    @Override
    public Map<String, String[]> getParameterMap() {
        Map<String, String[]> all = new LinkedHashMap<>(super.getParameterMap());
        all.putIfAbsent(PARAMETER, new String[] {userId});
        return Collections.unmodifiableMap(all);
    }

    @Override
    public Enumeration<String> getParameterNames() {
        return Collections.enumeration(getParameterMap().keySet());
    }
}
