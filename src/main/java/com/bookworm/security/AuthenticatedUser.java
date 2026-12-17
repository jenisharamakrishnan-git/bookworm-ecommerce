package com.bookworm.security;

import java.util.UUID;

/** Principal placed in the SecurityContext after a JWT has been verified. */
public record AuthenticatedUser(UUID id, String email) {
}
