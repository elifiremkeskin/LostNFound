package com.elifirem.repository;

import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByIdAndIsDeletedFalse(Long id);
    Optional<User> findByUsernameAndIsDeletedFalse(String username);
    boolean existsByUsernameAndIsDeletedFalse(String username);
    List<User> findAllByIsDeletedFalse();
    List<User> findByRoleAndIsDeletedFalse(ERole role);
    List<User> findByWarehouseIdAndIsDeletedFalse(Long warehouseId);
}
