package com.elifirem.controller.impl;

import com.elifirem.controller.IWarehouseController;
import com.elifirem.dto.request.CreateWarehouseRequest;
import com.elifirem.dto.request.UpdateWarehouseRequest;
import com.elifirem.dto.response.WarehouseResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.service.IWarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouses")
@RequiredArgsConstructor
public class WarehouseController implements IWarehouseController {

    private final IWarehouseService warehouseService;

    @PostMapping
    @Override
    public ResponseEntity<WarehouseResponse> createWarehouse(
            @Valid @RequestBody CreateWarehouseRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Yeni depo ekleme yetkisi yalnızca SUPER_ADMIN rolüne aittir.");
        }
        return new ResponseEntity<>(warehouseService.createWarehouse(request), HttpStatus.CREATED);
    }

    @GetMapping
    @Override
    public ResponseEntity<List<WarehouseResponse>> getAccessibleWarehouses(
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(warehouseService.getAccessibleWarehouses(currentUser));
    }

    @GetMapping("/{id}")
    @Override
    public ResponseEntity<WarehouseResponse> getWarehouseById(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        return ResponseEntity.ok(warehouseService.getWarehouseById(id, currentUser));
    }

    @PutMapping("/{id}")
    @Override
    public ResponseEntity<WarehouseResponse> updateWarehouse(
            @PathVariable Long id,
            @Valid @RequestBody UpdateWarehouseRequest request,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Depo bilgilerini güncelleme yetkisi yalnızca SUPER_ADMIN rolüne aittir.");
        }
        return ResponseEntity.ok(warehouseService.updateWarehouse(id, request));
    }

    @DeleteMapping("/{id}")
    @Override
    public ResponseEntity<Void> deleteWarehouse(
            @PathVariable Long id,
            @AuthenticationPrincipal User currentUser
    ) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Depo silme yetkisi yalnızca SUPER_ADMIN rolüne aittir.");
        }
        warehouseService.deleteWarehouse(id);
        return ResponseEntity.noContent().build();
    }
}
