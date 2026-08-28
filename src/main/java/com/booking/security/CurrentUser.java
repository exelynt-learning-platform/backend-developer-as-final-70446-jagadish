package com.booking.security;

import com.booking.entity.User;
import com.booking.exception.AccessDeniedException;
import com.booking.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    private final UserRepository userRepository;

    public CurrentUser(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AccessDeniedException("User not authenticated");
        }
        return userRepository.findById(principal.getId())
                .orElseThrow(() -> new AccessDeniedException("User not found"));
    }

    public boolean isAdmin() {
        return get().getRole() == com.booking.enums.Role.ADMIN;
    }
}
