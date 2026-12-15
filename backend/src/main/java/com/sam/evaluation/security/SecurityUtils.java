package com.sam.evaluation.security;

import com.sam.evaluation.common.BusinessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helper for reading the current user inside services and controllers.
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /**
     * Returns the user of the current request.
     *
     * @throws BusinessException 401 if the request is not authenticated
     */
    public static LoginUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginUser user)) {
            throw BusinessException.unauthorized("Not logged in");
        }
        return user;
    }
}
