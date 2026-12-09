package com.pecacm.backend.util;

import com.pecacm.backend.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static String currentEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
    }

    public static boolean isEbOrAbove() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream().anyMatch(authority ->
                authority.getAuthority().equals("ROLE_" + Role.ExecutiveBody)
                        || authority.getAuthority().equals("ROLE_" + Role.Core)
                        || authority.getAuthority().equals("ROLE_" + Role.Admin));
    }
}
