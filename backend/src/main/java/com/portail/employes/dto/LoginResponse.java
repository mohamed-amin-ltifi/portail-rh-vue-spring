package com.portail.employes.dto;

import java.time.Instant;

public record LoginResponse(String token, Instant expiresAt, UserInfo user) {
}
