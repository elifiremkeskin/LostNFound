package com.elifirem.config;

import com.elifirem.entity.Category;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.repository.CategoryRepository;
import com.elifirem.repository.UserRepository;
import com.elifirem.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final WarehouseRepository warehouseRepository;
    private final CategoryRepository categoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Örnek Depolar
        Warehouse merkezDepo = warehouseRepository.save(Warehouse.builder()
                .name("Merkez Kampüs Emanet")
                .location("Rektörlük Binası Zemin Kat")
                .build());

        Warehouse kutuphaneDepo = warehouseRepository.save(Warehouse.builder()
                .name("Kütüphane Danışma")
                .location("Merkez Kütüphane Girişi")
                .build());

        // 2. Örnek Kategoriler
        categoryRepository.saveAll(List.of(
                Category.builder().name("Elektronik").build(),
                Category.builder().name("Cüzdan & Kart").build(),
                Category.builder().name("Anahtar").build(),
                Category.builder().name("Giyim & Çanta").build(),
                Category.builder().name("Kitap & Kırtasiye").build()
        ));

        // 3. Test Kullanıcıları (Hepsinin şifresi: 123456)
        User superAdmin = User.builder()
                .username("superadmin")
                .password(passwordEncoder.encode("123456"))
                .fullName("Sistem Yöneticisi")
                .role(ERole.SUPER_ADMIN)
                .warehouse(null)
                .build();

        User depoAdmin = User.builder()
                .username("depo1")
                .password(passwordEncoder.encode("123456"))
                .fullName("Merkez Depo Sorumlusu")
                .role(ERole.ADMIN)
                .warehouse(merkezDepo)
                .build();

        User normalUser = User.builder()
                .username("ahmet")
                .password(passwordEncoder.encode("123456"))
                .fullName("Ahmet Yılmaz")
                .role(ERole.USER)
                .warehouse(null)
                .build();

        userRepository.saveAll(List.of(superAdmin, depoAdmin, normalUser));
    }
}
