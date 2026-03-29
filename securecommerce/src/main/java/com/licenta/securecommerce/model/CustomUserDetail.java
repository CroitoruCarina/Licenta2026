package com.licenta.securecommerce.model;

import com.licenta.securecommerce.model.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.Collection;
import java.util.stream.Collectors;

public class CustomUserDetail extends User implements UserDetails {
    public CustomUserDetail(User user) {
        super(user);
    }
    @Override
    public Collection<? extends SimpleGrantedAuthority> getAuthorities() {
        return super.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(role.getName()))
                .collect(Collectors.toList());
    }
    @Override
    public String getUsername() { return super.getEmail(); }
    @Override
    public String getPassword() { return super.getPassword(); }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() { return true; }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return true; }
}
