package com.elifirem.repository;

import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRole(ERole role);

    List<User> findByWarehouseId(Long warehouseId);
}
