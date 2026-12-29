package com.parkinggarage.security;

/**
 * Each role can also do everything the roles before it can. See SecurityConfig for the rules. A manager
 * can at present do no more than an attendant (D-012).
 */
public enum Role {
    ATTENDANT,
    MANAGER,
    ADMIN
}
