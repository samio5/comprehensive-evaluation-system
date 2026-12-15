package com.sam.evaluation.dto;

/**
 * Result of a successful login: the JWT to send in later requests, and the user's details.
 */
public record LoginResponse(String token, UserInfo user) {
}
