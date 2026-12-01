package com.elifirem.controller;

import com.elifirem.dto.request.CreateWarehouseRequest;
import com.elifirem.dto.request.UpdateWarehouseRequest;
import com.elifirem.dto.response.WarehouseResponse;
import com.elifirem.entity.User;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface IWarehouseController {
    ResponseEntity<WarehouseResponse> createWarehouse(CreateWarehouseRequest request, User currentUser);
    ResponseEntity<List<WarehouseResponse>> getAccessibleWarehouses(User currentUser);
    ResponseEntity<WarehouseResponse> getWarehouseById(Long id, User currentUser);
    ResponseEntity<WarehouseResponse> updateWarehouse(Long id, UpdateWarehouseRequest request, User currentUser);
    ResponseEntity<Void> deleteWarehouse(Long id, User currentUser);
}
