package com.campusconnect.auth.security;

import java.util.Collection;
import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public class JwtRoleAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Object roleClaim = jwt.getClaims().get("role");
        if (!(roleClaim instanceof String role)) {
            throw new BadCredentialsException("JWT role claim is missing or invalid.");
        }

        String authority = switch (role) {
            case "ADMIN" -> "ROLE_ADMIN";
            case "FACULTY" -> "ROLE_FACULTY";
            case "STUDENT" -> "ROLE_STUDENT";
            default -> throw new BadCredentialsException("JWT role claim is missing or invalid.");
        };
        return List.of(new SimpleGrantedAuthority(authority));
    }
}
