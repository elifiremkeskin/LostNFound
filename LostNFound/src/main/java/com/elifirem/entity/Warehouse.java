package com.elifirem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@Entity
@Table(name = "warehouses")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Warehouse extends BaseEntity {

    @Column(nullable = false, length = 100)
    private String name;

    // Depo içindeki/binadaki yer (örn: "Rektörlük Binası Zemin Kat")
    @Column(nullable = false, length = 255)
    private String location;

    // Açık adres (sokak, mahalle, ilçe...). Mevcut depolar için boş olabilir, bu yüzden nullable'dır.
    @Column(length = 500)
    private String address;
}
