package com.elifirem.service;
import com.elifirem.dto.request.CreateWarehouseRequest;
import com.elifirem.dto.request.UpdateWarehouseRequest;
import com.elifirem.dto.response.WarehouseResponse;
import com.elifirem.entity.User;

import java.util.List;

public interface IWarehouseService {
    WarehouseResponse createWarehouse(CreateWarehouseRequest request);
    List<WarehouseResponse> getAccessibleWarehouses(User currentUser);
    WarehouseResponse getWarehouseById(Long id, User currentUser);
    WarehouseResponse updateWarehouse(Long id, UpdateWarehouseRequest request);
    void deleteWarehouse(Long id);
}
