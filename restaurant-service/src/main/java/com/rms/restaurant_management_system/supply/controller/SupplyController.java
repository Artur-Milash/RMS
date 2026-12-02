package com.rms.restaurant_management_system.supply.controller;

import com.rms.restaurant_management_system.supply.dto.SupplyCreateRequest;
import com.rms.restaurant_management_system.supply.dto.SupplyResponse;
import com.rms.restaurant_management_system.supply.model.Supply;
import com.rms.restaurant_management_system.supply.service.SupplyService;
import com.rms.restaurant_management_system.auth.service.CurrentUserService;
import com.rms.restaurant_management_system.supply.mapper.SupplyMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/supplies")
@RequiredArgsConstructor
public class SupplyController {

    private final SupplyService supplyService;
    private final SupplyMapper supplyMapper;
    private final CurrentUserService currentUserService;

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public List<SupplyResponse> getAll() {
        return supplyMapper.toResponseList(supplyService.getAll());
    }

    @GetMapping("/product/{productId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public List<SupplyResponse> getByProduct(@PathVariable Long productId) {
        return supplyMapper.toResponseList(supplyService.getByProduct(productId));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public List<SupplyResponse> getByUser(@PathVariable Long userId) {
        return supplyMapper.toResponseList(supplyService.getByUser(userId));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'CHEF')")
    public ResponseEntity<SupplyResponse> create(
            @Valid @RequestBody SupplyCreateRequest request) {
        Long userId = currentUserService.currentUserId();
        Supply supply = supplyService.addSupply(request.productId(), userId, request.addedQuantity());
        return ResponseEntity.status(HttpStatus.CREATED).body(supplyMapper.toResponse(supply));
    }
}