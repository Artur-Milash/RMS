package com.rms.restaurant_management_system.user.service;

import com.rms.restaurant_management_system.auth.dto.RegisterRequest;
import com.rms.restaurant_management_system.common.exception.DuplicateLoginException;
import com.rms.restaurant_management_system.common.exception.ResourceNotFoundException;
import com.rms.restaurant_management_system.user.dto.UserCreateRequest;
import com.rms.restaurant_management_system.user.dto.UserResponse;
import com.rms.restaurant_management_system.user.mapper.UserMapper;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.model.UserRole;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    private static User user(Long id, String login, UserRole role) {
        return User.builder().id(id).fullName("Name " + id).login(login)
                .passwordHash("old-hash").role(role).active(true).build();
    }

    private static UserResponse response(Long id, String login, UserRole role) {
        return new UserResponse(id, "Name " + id, login, role, true);
    }

    @Test
    void getAll_usersExist_returnsMappedResponses() {
        User first = user(1L, "first", UserRole.WAITER);
        User second = user(2L, "second", UserRole.CHEF);
        UserResponse firstResponse = response(1L, "first", UserRole.WAITER);
        UserResponse secondResponse = response(2L, "second", UserRole.CHEF);
        when(userRepository.findAll()).thenReturn(List.of(first, second));
        when(userMapper.toResponse(first)).thenReturn(firstResponse);
        when(userMapper.toResponse(second)).thenReturn(secondResponse);

        List<UserResponse> result = userService.getAll();

        assertEquals(List.of(firstResponse, secondResponse), result);
    }

    @Test
    void getAll_noUsers_returnsEmptyList() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<UserResponse> result = userService.getAll();

        assertTrue(result.isEmpty());
    }

    @Test
    void getById_userExists_returnsMappedResponse() {
        User user = user(1L, "first", UserRole.WAITER);
        UserResponse expected = response(1L, "first", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);

        UserResponse result = userService.getById(1L);

        assertSame(expected, result);
    }

    @Test
    void getById_userMissing_throwsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> userService.getById(1L));

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void create_uniqueLogin_savesActiveUserWithEncodedPassword() {
        UserCreateRequest request = new UserCreateRequest("Ann Lee", "ann", "secret1", UserRole.CHEF);
        UserResponse expected = response(5L, "ann", UserRole.CHEF);
        when(userRepository.existsByLogin("ann")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(expected);

        UserResponse result = userService.create(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("Ann Lee", captor.getValue().getFullName());
        assertEquals("ann", captor.getValue().getLogin());
        assertEquals("encoded", captor.getValue().getPasswordHash());
        assertEquals(UserRole.CHEF, captor.getValue().getRole());
        assertTrue(captor.getValue().isActive());
        assertSame(expected, result);
    }

    @Test
    void create_duplicateLogin_throwsDuplicateLoginExceptionAndDoesNotSave() {
        UserCreateRequest request = new UserCreateRequest("Ann Lee", "ann", "secret1", UserRole.CHEF);
        when(userRepository.existsByLogin("ann")).thenReturn(true);

        DuplicateLoginException exception =
                assertThrows(DuplicateLoginException.class, () -> userService.create(request));

        assertEquals("Login already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void register_uniqueLogin_savesActiveWaiterWithEncodedPassword() {
        RegisterRequest request = new RegisterRequest("Bob Ray", "bob", "secret2");
        UserResponse expected = response(6L, "bob", UserRole.WAITER);
        when(userRepository.existsByLogin("bob")).thenReturn(false);
        when(passwordEncoder.encode("secret2")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userMapper.toResponse(any(User.class))).thenReturn(expected);

        UserResponse result = userService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertEquals("Bob Ray", captor.getValue().getFullName());
        assertEquals("bob", captor.getValue().getLogin());
        assertEquals("encoded", captor.getValue().getPasswordHash());
        assertEquals(UserRole.WAITER, captor.getValue().getRole());
        assertTrue(captor.getValue().isActive());
        assertSame(expected, result);
    }

    @Test
    void register_duplicateLogin_throwsDuplicateLoginExceptionAndDoesNotSave() {
        when(userRepository.existsByLogin("bob")).thenReturn(true);

        DuplicateLoginException exception = assertThrows(DuplicateLoginException.class,
                () -> userService.register(new RegisterRequest("Bob Ray", "bob", "secret2")));

        assertEquals("Login already exists", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void update_changedLoginAndNewPassword_updatesAllFieldsAndEncodesPassword() {
        User existing = user(1L, "old", UserRole.WAITER);
        UserResponse expected = response(1L, "new", UserRole.MANAGER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByLogin("new")).thenReturn(false);
        when(passwordEncoder.encode("newsecret")).thenReturn("new-hash");
        when(userRepository.save(existing)).thenReturn(existing);
        when(userMapper.toResponse(existing)).thenReturn(expected);

        UserResponse result = userService.update(1L,
                new UserCreateRequest("New Name", "new", "newsecret", UserRole.MANAGER));

        assertEquals("New Name", existing.getFullName());
        assertEquals("new", existing.getLogin());
        assertEquals(UserRole.MANAGER, existing.getRole());
        assertEquals("new-hash", existing.getPasswordHash());
        assertSame(expected, result);
        verify(userRepository).save(existing);
    }

    @Test
    void update_sameLogin_doesNotCheckLoginUniqueness() {
        User existing = user(1L, "same", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        userService.update(1L, new UserCreateRequest("New Name", "same", null, UserRole.CHEF));

        verify(userRepository, never()).existsByLogin(any());
        verify(userRepository).save(existing);
        assertEquals(UserRole.CHEF, existing.getRole());
    }

    @Test
    void update_nullPassword_keepsExistingPasswordHash() {
        User existing = user(1L, "same", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        userService.update(1L, new UserCreateRequest("New Name", "same", null, UserRole.WAITER));

        assertEquals("old-hash", existing.getPasswordHash());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository).save(existing);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void update_blankPassword_keepsExistingPasswordHash(String password) {
        User existing = user(1L, "same", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.save(existing)).thenReturn(existing);

        userService.update(1L, new UserCreateRequest("New Name", "same", password, UserRole.WAITER));

        assertEquals("old-hash", existing.getPasswordHash());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository).save(existing);
    }

    @Test
    void update_loginTakenByAnotherUser_throwsDuplicateLoginExceptionAndDoesNotSave() {
        User existing = user(1L, "old", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByLogin("taken")).thenReturn(true);

        DuplicateLoginException exception = assertThrows(DuplicateLoginException.class,
                () -> userService.update(1L, new UserCreateRequest("New Name", "taken", "secret1", UserRole.WAITER)));

        assertEquals("Login already exists", exception.getMessage());
        assertEquals("old", existing.getLogin());
        verify(userRepository, never()).save(any());
    }

    @Test
    void update_userMissing_throwsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(ResourceNotFoundException.class,
                () -> userService.update(1L, new UserCreateRequest("New Name", "new", "secret1", UserRole.WAITER)));

        assertEquals("User not found", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void findByLogin_userExists_returnsUser() {
        User user = user(1L, "ann", UserRole.WAITER);
        when(userRepository.findByLogin("ann")).thenReturn(Optional.of(user));

        User result = userService.findByLogin("ann");

        assertSame(user, result);
    }

    @Test
    void findByLogin_userMissing_throwsResourceNotFoundException() {
        when(userRepository.findByLogin("ghost")).thenReturn(Optional.empty());

        ResourceNotFoundException exception =
                assertThrows(ResourceNotFoundException.class, () -> userService.findByLogin("ghost"));

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void deactivateUser_activeUser_setsActiveFalse() {
        User user = user(1L, "ann", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deactivateUser(1L);

        assertFalse(user.isActive());
    }

    @Test
    void deactivateUser_userMissing_throwsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.deactivateUser(1L));
    }

    @Test
    void changeRole_userExists_setsNewRole() {
        User user = user(1L, "ann", UserRole.WAITER);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.changeRole(1L, UserRole.MANAGER);

        assertEquals(UserRole.MANAGER, user.getRole());
    }

    @Test
    void changeRole_userMissing_throwsResourceNotFoundException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.changeRole(1L, UserRole.MANAGER));
    }
}
