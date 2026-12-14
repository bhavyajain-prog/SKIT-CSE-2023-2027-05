package com.kronos.service;

import com.kronos.persistence.entity.PermissionEntity;
import com.kronos.persistence.entity.RoleEntity;
import com.kronos.persistence.entity.UserEntity;
import com.kronos.persistence.repository.PermissionRepository;
import com.kronos.persistence.repository.RoleRepository;
import com.kronos.persistence.repository.UserRepository;
import com.kronos.service.exception.BadRequestException;
import com.kronos.service.exception.ConflictException;
import com.kronos.service.exception.ResourceNotFoundException;
import com.kronos.web.dto.AdminDtos.CreateUserRequest;
import com.kronos.web.dto.AdminDtos.RoleView;
import com.kronos.web.dto.AdminDtos.UserView;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private RoleRepository roles;
    @Mock
    private PermissionRepository permissions;
    @Mock
    private UserRepository users;
    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private AdminService service;

    private static RoleEntity role(String name, int level) {
        RoleEntity role = new RoleEntity();
        role.setName(name);
        role.setLevel(level);
        return role;
    }

    private static UserEntity user(long id, String email, RoleEntity... roles) {
        UserEntity user = new UserEntity();
        user.setId(id);
        user.setEmail(email);
        user.getRoles().addAll(List.of(roles));
        return user;
    }

    private static PermissionEntity permission(String name) {
        PermissionEntity permission = new PermissionEntity();
        permission.setName(name);
        return permission;
    }

    @Test
    void listRolesPutsTheHighestLevelFirst() {
        when(roles.findAll()).thenReturn(List.of(role("FACULTY", 10), role("SUPER_ADMIN", 100), role("HOD", 50)));

        assertThat(service.listRoles()).extracting(RoleView::name).containsExactly("SUPER_ADMIN", "HOD", "FACULTY");
    }

    @Test
    void assignRolesReplacesTheTargetsRoles() {
        RoleEntity hod = role("HOD", 50);
        RoleEntity faculty = role("FACULTY", 10);
        UserEntity caller = user(1, "admin@x.com", role("SUPER_ADMIN", 100));
        UserEntity target = user(2, "t@x.com", faculty);
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(caller));
        when(users.findById(2L)).thenReturn(Optional.of(target));
        when(roles.findByName("HOD")).thenReturn(Optional.of(hod));
        when(users.save(target)).thenReturn(target);

        UserView view = service.assignRoles(2L, Set.of("HOD"), "admin@x.com");

        assertThat(view.roles()).containsExactly("HOD");
    }

    @Test
    void callerCannotChangeTheirOwnRoles() {
        UserEntity caller = user(1, "admin@x.com", role("SUPER_ADMIN", 100));
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(caller));
        when(users.findById(1L)).thenReturn(Optional.of(caller));

        assertThatThrownBy(() -> service.assignRoles(1L, Set.of("HOD"), "admin@x.com"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotModifyAUserWithAHigherRole() {
        when(users.findByEmail("hod@x.com")).thenReturn(Optional.of(user(1, "hod@x.com", role("HOD", 50))));
        when(users.findById(2L)).thenReturn(Optional.of(user(2, "boss@x.com", role("SUPER_ADMIN", 100))));

        assertThatThrownBy(() -> service.assignRoles(2L, Set.of("FACULTY"), "hod@x.com"))
                .isInstanceOf(AccessDeniedException.class);
        verify(users, never()).save(any());
    }

    @Test
    void cannotGrantARoleAboveTheCallersOwn() {
        when(users.findByEmail("hod@x.com")).thenReturn(Optional.of(user(1, "hod@x.com", role("HOD", 50))));
        when(users.findById(2L)).thenReturn(Optional.of(user(2, "t@x.com", role("FACULTY", 10))));
        when(roles.findByName("SUPER_ADMIN")).thenReturn(Optional.of(role("SUPER_ADMIN", 100)));

        assertThatThrownBy(() -> service.assignRoles(2L, Set.of("SUPER_ADMIN"), "hod@x.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void assignRolesToUnknownUserIs404() {
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(user(1, "admin@x.com", role("SUPER_ADMIN", 100))));
        when(users.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignRoles(9L, Set.of("HOD"), "admin@x.com"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void unknownRoleNameIs400() {
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(user(1, "admin@x.com", role("SUPER_ADMIN", 100))));
        when(users.findById(2L)).thenReturn(Optional.of(user(2, "t@x.com")));
        when(roles.findByName("NOPE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignRoles(2L, Set.of("NOPE"), "admin@x.com"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createUserHashesThePasswordAndTrimsTheEmail() {
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(user(1, "admin@x.com", role("SUPER_ADMIN", 100))));
        when(roles.findByName("FACULTY")).thenReturn(Optional.of(role("FACULTY", 10)));
        when(users.existsByEmailIgnoreCase("new@x.com")).thenReturn(false);
        when(encoder.encode("a-long-password")).thenReturn("HASH");
        when(users.save(any(UserEntity.class))).then(returnsFirstArg());

        UserView view = service.createUser(
                new CreateUserRequest(" new@x.com ", "a-long-password", "New User", Set.of("FACULTY")), "admin@x.com");

        assertThat(view.email()).isEqualTo("new@x.com");
        assertThat(view.roles()).containsExactly("FACULTY");
        verify(users).save(org.mockito.ArgumentMatchers.argThat(saved -> "HASH".equals(saved.getPassword())));
    }

    @Test
    void createUserWithTakenEmailIs409() {
        when(users.findByEmail("admin@x.com")).thenReturn(Optional.of(user(1, "admin@x.com", role("SUPER_ADMIN", 100))));
        when(roles.findByName("FACULTY")).thenReturn(Optional.of(role("FACULTY", 10)));
        when(users.existsByEmailIgnoreCase("new@x.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(
                new CreateUserRequest("new@x.com", "a-long-password", null, Set.of("FACULTY")), "admin@x.com"))
                .isInstanceOf(ConflictException.class);
        verify(users, never()).save(any());
    }

    @Test
    void createUserCannotGrantAHigherRole() {
        when(users.findByEmail("hod@x.com")).thenReturn(Optional.of(user(1, "hod@x.com", role("HOD", 50))));
        when(roles.findByName("SUPER_ADMIN")).thenReturn(Optional.of(role("SUPER_ADMIN", 100)));

        assertThatThrownBy(() -> service.createUser(
                new CreateUserRequest("new@x.com", "a-long-password", null, Set.of("SUPER_ADMIN")), "hod@x.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void createUserWithUnknownCallerIsDenied() {
        when(users.findByEmail("ghost@x.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createUser(
                new CreateUserRequest("new@x.com", "a-long-password", null, Set.of("FACULTY")), "ghost@x.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void setPermissionsReplacesTheRolesPermissions() {
        RoleEntity hod = role("HOD", 50);
        hod.getPermissions().add(permission("old"));
        when(roles.findByName("HOD")).thenReturn(Optional.of(hod));
        when(permissions.findByName("timetable:generate")).thenReturn(Optional.of(permission("timetable:generate")));
        when(roles.save(hod)).thenReturn(hod);

        RoleView view = service.setPermissions("HOD", Set.of("timetable:generate"));

        assertThat(view.permissions()).containsExactly("timetable:generate");
    }

    @Test
    void superAdminPermissionsAreFixed() {
        when(roles.findByName("SUPER_ADMIN")).thenReturn(Optional.of(role("SUPER_ADMIN", 100)));

        assertThatThrownBy(() -> service.setPermissions("SUPER_ADMIN", Set.of("x")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void setPermissionsRejectsUnknownRoleAndUnknownPermission() {
        when(roles.findByName("NOPE")).thenReturn(Optional.empty());
        when(roles.findByName("HOD")).thenReturn(Optional.of(role("HOD", 50)));
        when(permissions.findByName("bogus")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setPermissions("NOPE", Set.of("x"))).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.setPermissions("HOD", Set.of("bogus"))).isInstanceOf(BadRequestException.class);
    }
}
