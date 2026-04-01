package com.zorvyn.finance.domain;

/**
 * High-level access tiers used across the API.
 * The frontend and backend both rely on these roles to shape available actions.
 */
public enum Role {
    VIEWER,
    ANALYST,
    ADMIN
}
