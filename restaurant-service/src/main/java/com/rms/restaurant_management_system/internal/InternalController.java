package com.rms.restaurant_management_system.internal;

import com.rms.restaurant_management_system.auth.service.CurrentUserService;
import com.rms.restaurant_management_system.menu_item.repo.MenuItemRepository;
import com.rms.restaurant_management_system.restaurant_table.model.RestaurantTable;
import com.rms.restaurant_management_system.restaurant_table.repo.TableRepository;
import com.rms.restaurant_management_system.user.model.User;
import com.rms.restaurant_management_system.user.repo.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@RestController
@RequestMapping("/internal")
public class InternalController {
    private final TableRepository tableRepository;
    private final UserRepository userRepository;
    private final MenuItemRepository menuItemRepository;
    private final CurrentUserService currentUserService;

    public InternalController(
            TableRepository tableRepository,
            UserRepository userRepository,
            MenuItemRepository menuItemRepository,
            CurrentUserService currentUserService
    ) {
        this.tableRepository = tableRepository;
        this.userRepository = userRepository;
        this.menuItemRepository = menuItemRepository;
        this.currentUserService = currentUserService;
    }

    @GetMapping("/tables/{id}")
    public TableView getTable(@PathVariable Long id) {
        RestaurantTable table = tableRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new TableView(table.getId(), table.getNumber(), table.getSeatsCount(), table.getStatus().name());
    }

    @GetMapping("/users/{id}")
    public UserView getUser(@PathVariable Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return new UserView(user.getId(), user.getRole().name(), user.isActive());
    }

    @GetMapping("/users/current")
    public UserView getCurrentUser() {
        return getUser(currentUserService.currentUserId());
    }

    @GetMapping("/menu-items/{id}/price")
    public PriceView getMenuItemPrice(@PathVariable Long id) {
        return menuItemRepository.findById(id)
                .filter(item -> item.isActive())
                .map(item -> new PriceView(item.getId(), item.getPrice()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public record TableView(Long id, Integer number, Integer seatsCount, String status) {
    }

    public record UserView(Long id, String role, boolean active) {
    }

    public record PriceView(Long id, BigDecimal price) {
    }
}
