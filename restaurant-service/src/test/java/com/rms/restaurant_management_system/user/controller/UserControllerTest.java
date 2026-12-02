package com.rms.restaurant_management_system.user.controller;

import com.rms.restaurant_management_system.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    @Test
    void getAll_delegatesToService() {
        userController.getAll();

        verify(userService).getAll();
    }

    @Test
    void getById_delegatesIdToService() {
        userController.getById(9L);

        verify(userService).getById(9L);
    }

    @Test
    void create_returnsCreatedAndDelegatesRequest() {
        var response = userController.create(null);

        assertEquals(201, response.getStatusCode().value());
        verify(userService).create(null);
    }

    @Test
    void update_delegatesIdAndRequest() {
        userController.update(9L, null);

        verify(userService).update(9L, null);
    }

    @Test
    void delete_returnsNoContentAndDeactivatesUser() {
        var response = userController.delete(9L);

        assertEquals(204, response.getStatusCode().value());
        verify(userService).deactivateUser(9L);
    }
}
