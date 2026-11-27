package com.elifirem.entity;
import com.elifirem.entity.enums.ERole;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ERole role;

    // Sadece ADMIN rolündeki kullanıcılar bir depoya atanır.
    // USER ve SUPER_ADMIN için bu alan null olur.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id")
    private Warehouse warehouse;

    // OOP Yardımcı Metotlar
    public boolean isAdminOfWarehouse(Long targetWarehouseId) {
        return this.role == ERole.ADMIN
                && this.warehouse != null
                && this.warehouse.getId().equals(targetWarehouseId);
    }

    public boolean isSuperAdmin() {
        return this.role == ERole.SUPER_ADMIN;
    }
}
