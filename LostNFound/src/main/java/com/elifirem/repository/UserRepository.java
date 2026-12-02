package com.elifirem.repository;

import com.elifirem.entity.User;
import com.elifirem.entity.enums.ERole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByIdAndIsDeletedFalse(Long id);
    Optional<User> findByUsernameAndIsDeletedFalse(String username);
    boolean existsByUsernameAndIsDeletedFalse(String username);
    List<User> findAllByIsDeletedFalse();
    List<User> findByRoleAndIsDeletedFalse(ERole role);
    List<User> findByWarehouseIdAndIsDeletedFalse(Long warehouseId);
    boolean existsByWarehouseIdAndRoleAndIsDeletedFalseAndIdNot(Long warehouseId, ERole role, Long id);
    boolean existsByWarehouseIdAndRoleAndIsDeletedFalse(Long warehouseId, ERole role);

    @Query("SELECT u FROM User u LEFT JOIN FETCH u.warehouse WHERE u.username = :username AND u.isDeleted = false")
    Optional<User> findByUsernameWithWarehouse(@Param("username") String username);
}
