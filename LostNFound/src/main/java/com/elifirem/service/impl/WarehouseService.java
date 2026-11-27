package com.elifirem.service.impl;

import com.elifirem.service.IWarehouseService;
import com.elifirem.dto.request.CreateWarehouseRequest;
import com.elifirem.dto.response.WarehouseResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WarehouseService implements IWarehouseService {

    private final WarehouseRepository warehouseRepository;

    @Override
    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        if (warehouseRepository.existsByNameIgnoreCaseAndIsDeletedFalse(request.name())) {
            throw new BusinessException("Bu isimde bir depo zaten mevcut: " + request.name());
        }

        Warehouse warehouse = Warehouse.builder()
                .name(request.name())
                .location(request.location())
                .build();

        return WarehouseResponse.fromEntity(warehouseRepository.save(warehouse));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WarehouseResponse> getAccessibleWarehouses(User currentUser) {
        if (currentUser.getRole() == ERole.ADMIN) {
            if (currentUser.getWarehouse() == null || currentUser.getWarehouse().isDeleted()) {
                return List.of();
            }
            return List.of(WarehouseResponse.fromEntity(currentUser.getWarehouse()));
        }

        return warehouseRepository.findAllByIsDeletedFalse().stream()
                .map(WarehouseResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouseById(Long id, User currentUser) {
        if (currentUser.getRole() == ERole.ADMIN && !currentUser.isAdminOfWarehouse(id)) {
            throw new BusinessException("Sadece kendi deponuzu görüntüleyebilirsiniz.");
        }

        Warehouse warehouse = warehouseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Depo bulunamadı: " + id));

        return WarehouseResponse.fromEntity(warehouse);
    }

    @Override
    @Transactional
    public void deleteWarehouse(Long id) {
        Warehouse warehouse = warehouseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Depo bulunamadı: " + id));

        warehouse.setDeleted(true);
        warehouseRepository.save(warehouse);
    }
}
