package com.elifirem.service.impl;

import com.elifirem.service.IUserService;
import com.elifirem.dto.request.CreateUserRequest;
import com.elifirem.dto.request.UpdateProfileRequest;
import com.elifirem.dto.request.UpdateUserRequest;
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

                // Bir depoda en fazla bir aktif ADMIN olabilir
                if (userRepository.existsByWarehouseIdAndRoleAndIsDeletedFalse(assignedWarehouse.getId(), ERole.ADMIN)) {
                    throw new BusinessException("Seçilen depoya zaten bir yönetici (ADMIN) atanmış: " + assignedWarehouse.getName());
                }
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
    @Transactional
    public UserResponse updateOwnProfile(UpdateProfileRequest request, User currentUser) {
        User user = userRepository.findByIdAndIsDeletedFalse(currentUser.getId())
                .orElseThrow(() -> new BusinessException("Kullanıcı bulunamadı."));

        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.currentPassword() == null
                    || !passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
                throw new BusinessException("Mevcut şifre hatalı.");
            }
            user.setPassword(passwordEncoder.encode(request.newPassword()));
        }

        user.setFullName(request.fullName().trim());
        return UserResponse.fromEntity(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateUser(Long id, UpdateUserRequest request, User currentUser) {
        if (currentUser.getRole() != ERole.SUPER_ADMIN) {
            throw new BusinessException("Kullanıcı bilgilerini yalnızca SUPER_ADMIN güncelleyebilir.");
        }

        User target = userRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Kullanıcı bulunamadı: " + id));

        if (!target.getUsername().equals(request.username())
                && userRepository.existsByUsernameAndIsDeletedFalse(request.username())) {
            throw new BusinessException("Bu kullanıcı adı zaten kullanılıyor: " + request.username());
        }

        // Depo ataması yalnızca ADMIN rolündeki kullanıcılar için geçerlidir
        if (target.getRole() == ERole.ADMIN) {
            if (request.warehouseId() == null) {
                throw new BusinessException("ADMIN rolündeki kullanıcı için depo seçimi zorunludur.");
            }
            Warehouse warehouse = warehouseRepository.findByIdAndIsDeletedFalse(request.warehouseId())
                    .orElseThrow(() -> new BusinessException("Seçilen depo bulunamadı: " + request.warehouseId()));

            // Depo değişmiyorsa kontrol gerekmez (yalnızca ad/şifre düzenleniyor olabilir)
            boolean warehouseChanged = target.getWarehouse() == null
                    || !target.getWarehouse().getId().equals(warehouse.getId());
            if (warehouseChanged && userRepository.existsByWarehouseIdAndRoleAndIsDeletedFalseAndIdNot(
                    warehouse.getId(), ERole.ADMIN, target.getId())) {
                throw new BusinessException("Seçilen depoya zaten başka bir yönetici (ADMIN) atanmış: " + warehouse.getName());
            }
            target.setWarehouse(warehouse);
        }

        target.setUsername(request.username());
        target.setFullName(request.fullName());

        if (request.password() != null && !request.password().isBlank()) {
            target.setPassword(passwordEncoder.encode(request.password()));
        }

        return UserResponse.fromEntity(userRepository.save(target));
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

        // Silinen kullanıcının adı serbest bırakılır: DB'deki unique kısıt silinmiş kayıtları da kapsadığı için
        // aynı kullanıcı adıyla yeni hesap açılabilmesi adına eski kaydın adı benzersiz bir ekle değiştirilir.
        targetUser.setUsername(releasedUsername(targetUser));
        targetUser.setDeleted(true);
        userRepository.save(targetUser);
    }

    // Örn: "ahmet" -> "ahmet~del7" (kolon uzunluğu 50 karakterle sınırlı olduğundan gerekirse ad kısaltılır)
    private String releasedUsername(User user) {
        String suffix = "~del" + user.getId();
        String base = user.getUsername();
        int maxBaseLength = 50 - suffix.length();
        if (base.length() > maxBaseLength) {
            base = base.substring(0, maxBaseLength);
        }
        return base + suffix;
    }
}
