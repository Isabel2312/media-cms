package ru.mipt.mediacms.security;

import org.springframework.security.core.Authentication;

public record CurrentUser(String username, boolean admin) {

    public static CurrentUser from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + Role.ADMIN.name()).equals(a.getAuthority()));
        return new CurrentUser(authentication.getName(), admin);
    }

    public boolean canModify(String owner) {
        return admin || username.equals(owner);
    }
}
