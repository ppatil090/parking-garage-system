package com.parkinggarage.security;

/** Each role can also do everything the roles before it can. See SecurityConfig for the rules. */
public enum Role {
    ATTENDANT,
    MANAGER,
    ADMIN
}
