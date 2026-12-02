package com.elifirem.service.impl;

import com.elifirem.service.IWarehouseService;
import com.elifirem.dto.request.CreateWarehouseRequest;
import com.elifirem.dto.request.UpdateWarehouseRequest;
import com.elifirem.dto.response.WarehouseResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.UserRepository;
import com.elifirem.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WarehouseService implements IWarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final UserRepository userRepository;

    // Boş/yalnızca boşluk içeren adres null olarak saklanır
    private String normalizeAddress(String address) {
        return (address == null || address.isBlank()) ? null : address.trim();
    }

    // depo id -> o depoya atanmış ADMIN (bir depoda en fazla bir ADMIN olması beklenir)
    private Map<Long, User> adminsByWarehouseId() {
        Map<Long, User> map = new HashMap<>();
        for (User u : userRepository.findByRoleAndIsDeletedFalse(ERole.ADMIN)) {
            if (u.getWarehouse() != null) {
                map.putIfAbsent(u.getWarehouse().getId(), u);
            }
        }
        return map;
    }

    @Override
    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest request) {
        if (warehouseRepository.existsByNameIgnoreCaseAndIsDeletedFalse(request.name())) {
            throw new BusinessException("Bu isimde bir depo zaten mevcut: " + request.name());
        }

        Warehouse warehouse = Warehouse.builder()
                .name(request.name())
                .location(request.location())
                .address(normalizeAddress(request.address()))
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
            return List.of(WarehouseResponse.fromEntity(currentUser.getWarehouse(), currentUser));
        }

        Map<Long, User> admins = adminsByWarehouseId();
        return warehouseRepository.findAllByIsDeletedFalse().stream()
                .map(w -> WarehouseResponse.fromEntity(w, admins.get(w.getId())))
                .toList();
    }

    @Override
    @Transactional
    public WarehouseResponse updateWarehouse(Long id, UpdateWarehouseRequest request) {
        Warehouse warehouse = warehouseRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Depo bulunamadı: " + id));

        if (warehouseRepository.existsByNameIgnoreCaseAndIsDeletedFalseAndIdNot(request.name(), id)) {
            throw new BusinessException("Bu isimde bir depo zaten mevcut: " + request.name());
        }

        User newAdmin = null;
        if (request.adminId() != null) {
            newAdmin = userRepository.findByIdAndIsDeletedFalse(request.adminId())
                    .orElseThrow(() -> new BusinessException("Yönetici bulunamadı: " + request.adminId()));

            if (newAdmin.getRole() != ERole.ADMIN) {
                throw new BusinessException("Depoya yalnızca ADMIN rolündeki bir kullanıcı atanabilir.");
            }

            // Depoda zaten başka bir ADMIN varsa atama yapılamaz
            for (User existing : userRepository.findByWarehouseIdAndIsDeletedFalse(id)) {
                if (existing.getRole() == ERole.ADMIN && !existing.getId().equals(newAdmin.getId())) {
                    throw new BusinessException("Bu depoya zaten başka bir yönetici (ADMIN) atanmış: "
                            + existing.getFullName() + ". Önce onu başka bir depoya taşıyın.");
                }
            }
        }

        warehouse.setName(request.name());
        warehouse.setLocation(request.location());
        warehouse.setAddress(normalizeAddress(request.address()));
        warehouseRepository.save(warehouse);

        if (newAdmin != null) {
            newAdmin.setWarehouse(warehouse);
            userRepository.save(newAdmin);
        }

        User currentAdmin = newAdmin;
        if (currentAdmin == null) {
            currentAdmin = adminsByWarehouseId().get(id);
        }
        return WarehouseResponse.fromEntity(warehouse, currentAdmin);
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
