package com.example.users.service;

import com.example.users.domain.User;
import com.example.users.dto.UserRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.exception.EmailAlreadyExistsException;
import com.example.users.exception.ResourceNotFoundException;
import com.example.users.mapper.UserMapper;
import com.example.users.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, new UserMapper(), passwordEncoder);
    }

    @Test
    void create_shouldSaveUserWithNormalizedEmailAndHashedPassword() {
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.create(new UserRequest("  Ana Pérez ", "  ANA@Example.com ", "secret123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getName()).isEqualTo("Ana Pérez");
        assertThat(saved.getEmail()).isEqualTo("ana@example.com");
        assertThat(saved.getPasswordHash()).isEqualTo("hashed-password");
        assertThat(response.name()).isEqualTo("Ana Pérez");
        assertThat(response.email()).isEqualTo("ana@example.com");
    }

    @Test
    void create_shouldThrowConflictWhenEmailAlreadyExists() {
        when(userRepository.existsByEmail("ana@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(new UserRequest("Ana", "ana@example.com", "secret123")))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("ana@example.com");

        verify(userRepository, never()).save(any());
    }

    @Test
    void findAll_shouldReturnAllUsersOrderedById() {
        User first = existingUser(1L, "Ana", "ana@example.com");
        User second = existingUser(2L, "Luis", "luis@example.com");
        when(userRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))).thenReturn(List.of(first, second));

        List<UserResponse> result = userService.findAll();

        assertThat(result).extracting(UserResponse::id).containsExactly(1L, 2L);
        assertThat(result).extracting(UserResponse::email).containsExactly("ana@example.com", "luis@example.com");
    }

    @Test
    void findById_shouldReturnUserWhenExists() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser(1L, "Ana", "ana@example.com")));

        UserResponse response = userService.findById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana");
    }

    @Test
    void findById_shouldThrowNotFoundWhenMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_shouldUpdateFieldsAndKeepPasswordWhenNotProvided() {
        User user = existingUser(1L, "Ana", "ana@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("ana.nueva@example.com", 1L)).thenReturn(false);
        when(userRepository.save(user)).thenReturn(user);

        UserResponse response = userService.update(1L,
                new UserUpdateRequest("Ana Nueva", "ANA.NUEVA@example.com", null));

        assertThat(response.name()).isEqualTo("Ana Nueva");
        assertThat(response.email()).isEqualTo("ana.nueva@example.com");
        assertThat(user.getPasswordHash()).isEqualTo("hash-original");
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void update_shouldEncodeNewPasswordWhenProvided() {
        User user = existingUser(1L, "Ana", "ana@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("nuevaClave1")).thenReturn("hash-nuevo");
        when(userRepository.save(user)).thenReturn(user);

        userService.update(1L, new UserUpdateRequest("Ana", "ana@example.com", "nuevaClave1"));

        assertThat(user.getPasswordHash()).isEqualTo("hash-nuevo");
    }

    @Test
    void update_shouldThrowConflictWhenNewEmailBelongsToAnotherUser() {
        User user = existingUser(1L, "Ana", "ana@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmailAndIdNot("luis@example.com", 1L)).thenReturn(true);

        assertThatThrownBy(() -> userService.update(1L,
                new UserUpdateRequest("Ana", "luis@example.com", null)))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void update_shouldThrowNotFoundWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.update(99L,
                new UserUpdateRequest("Ana", "ana@example.com", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void delete_shouldRemoveExistingUser() {
        User user = existingUser(1L, "Ana", "ana@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.delete(1L);

        verify(userRepository).delete(user);
    }

    @Test
    void delete_shouldThrowNotFoundWhenUserMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(userRepository, never()).delete(any());
    }

    private User existingUser(Long id, String name, String email) {
        User user = new User(name, email, "hash-original");
        ReflectionTestUtils.setField(user, "id", id);
        Instant now = Instant.parse("2026-01-01T10:00:00Z");
        ReflectionTestUtils.setField(user, "createdAt", now);
        ReflectionTestUtils.setField(user, "updatedAt", now);
        return user;
    }
}
