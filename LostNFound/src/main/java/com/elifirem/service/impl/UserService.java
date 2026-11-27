package com.elifirem.service.impl;

import com.elifirem.service.IUserService;
import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.response.UserResponse;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.UserRepository;
import com.elifirem.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService implements IUserService {

    private final UserRepository userRepository;
    private final WarehouseRepository warehouseRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse createUser(CreateUserRequest request, User currentUser) {
        if (currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Kullanıcı ekleme yetkiniz yok.");
        }

        if (userRepository.existsByUsernameAndIsDeletedFalse(request.username())) {
            throw new BusinessException("Bu kullanıcı adı zaten kullanılıyor: " + request.username());
        }

        ERole targetRole = request.role();
        Warehouse assignedWarehouse = null;

        if (currentUser.getRole() == ERole.ADMIN) {
            if (targetRole != ERole.USER) {
                throw new BusinessException("Depo yöneticileri yalnızca USER rolünde kullanıcı ekleyebilir.");
            }
        } else if (currentUser.getRole() == ERole.SUPER_ADMIN) {
            if (targetRole == ERole.ADMIN) {
                if (request.warehouseId() == null) {
                    throw new BusinessException("ADMIN rolündeki kullanıcı için depo seçimi zorunludur.");
                }
                assignedWarehouse = warehouseRepository.findByIdAndIsDeletedFalse(request.warehouseId())
                        .orElseThrow(() -> new BusinessException("Seçilen depo bulunamadı: " + request.warehouseId()));
            }
        }

        User newUser = User.builder()
                .username(request.username())
                .password(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(targetRole)
                .warehouse(assignedWarehouse)
                .build();

        return UserResponse.fromEntity(userRepository.save(newUser));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAllByIsDeletedFalse().stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserEntityByUsername(String username) {
        return userRepository.findByUsernameAndIsDeletedFalse(username)
                .orElseThrow(() -> new BusinessException("Kullanıcı bulunamadı: " + username));
    }

    @Override
    @Transactional
    public void deleteUser(Long id, User currentUser) {
        if (currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Kullanıcı silme yetkiniz yok.");
        }

        if (currentUser.getId().equals(id)) {
            throw new BusinessException("Kendi hesabınızı silemezsiniz.");
        }

        User targetUser = userRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Kullanıcı bulunamadı: " + id));

        // ADMIN sadece USER rolündeki kullanıcıları silebilir
        if (currentUser.getRole() == ERole.ADMIN && targetUser.getRole() != ERole.USER) {
            throw new BusinessException("Yalnızca standart (USER) kullanıcıları silebilirsiniz.");
        }

        targetUser.setDeleted(true);
        userRepository.save(targetUser);
    }
}
