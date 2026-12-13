package com.foodshare.auth;

import com.foodshare.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

public class CustomUserDetails implements UserDetails {
    private final Long userId;
    private final Long collegeId;
    private final String email;
    private final String fullName;
    private final String passwordHash;
    private final boolean active;
    private final Set<String> roleNames;
    private final Collection<? extends GrantedAuthority> authorities;

    public CustomUserDetails(User user) {
        this.userId = user.getId();
        this.collegeId = user.getCollegeId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.passwordHash = user.getPasswordHash();
        this.active = user.isActive();
        this.roleNames = user.getRoles().stream().map(r -> r.getName()).collect(Collectors.toSet());
        this.authorities = this.roleNames.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }

    public Long getUserId() { return userId; }
    public Long getCollegeId() { return collegeId; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public Set<String> getRoleNames() { return roleNames; }

    public boolean hasRole(String roleName) {
        return roleNames.contains(roleName);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }
    @Override
    public String getPassword() { return passwordHash; }
    @Override
    public String getUsername() { return email; }
    @Override
    public boolean isAccountNonExpired() { return true; }
    @Override
    public boolean isAccountNonLocked() { return active; }
    @Override
    public boolean isCredentialsNonExpired() { return true; }
    @Override
    public boolean isEnabled() { return active; }
}
