package com.kronos.security;

import com.kronos.persistence.entity.PermissionEntity;
import com.kronos.persistence.entity.RoleEntity;
import com.kronos.persistence.entity.UserEntity;
import com.kronos.persistence.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository users;

    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void rolesAndPermissionsBecomeAuthorities() {
        PermissionEntity permission = new PermissionEntity();
        permission.setName("timetable:generate");
        RoleEntity role = new RoleEntity();
        role.setName("HOD");
        role.getPermissions().add(permission);
        UserEntity user = new UserEntity();
        user.setEmail("a@b.com");
        user.setPassword("hash");
        user.getRoles().add(role);
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("a@b.com");

        assertThat(details.getUsername()).isEqualTo("a@b.com");
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_HOD", "timetable:generate");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void disabledUserIsLoadedAsDisabled() {
        UserEntity user = new UserEntity();
        user.setEmail("a@b.com");
        user.setPassword("hash");
        user.setEnabled(false);
        when(users.findByEmail("a@b.com")).thenReturn(Optional.of(user));

        assertThat(service.loadUserByUsername("a@b.com").isEnabled()).isFalse();
    }

    @Test
    void unknownEmailThrows() {
        when(users.findByEmail("x@y.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("x@y.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
