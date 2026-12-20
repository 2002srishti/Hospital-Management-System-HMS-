package com.chikitsaspace.userservice.security;

import com.chikitsaspace.userservice.config.RolePermissionConfig;
import java.util.Collection;
import java.util.Map;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final RolePermissionConfig permissions;

    public JwtAuthenticationConverter(RolePermissionConfig permissions) { this.permissions = permissions; }

    @Override
    @SuppressWarnings("unchecked")
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        Object rolesValue = realmAccess == null ? null : realmAccess.get("roles");
        Collection<GrantedAuthority> authorities = new java.util.ArrayList<>();
        if (rolesValue instanceof Collection<?> roles) {
            roles.stream().map(Object::toString).forEach(role -> {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                permissions.getPermissionsForRole(role).stream().map(SimpleGrantedAuthority::new).forEach(authorities::add);
            });
        }
        return new JwtAuthenticationToken(jwt, authorities);
    }
}
