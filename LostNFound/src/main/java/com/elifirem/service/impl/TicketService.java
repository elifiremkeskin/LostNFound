package com.elifirem.service.impl;

import com.elifirem.service.INotificationService;
import com.elifirem.service.ITicketService;
import com.elifirem.dto.request.CreateTicketRequest;
import com.elifirem.dto.request.UpdateTicketRequest;
import com.elifirem.dto.request.UpdateTicketStatusRequest;
import com.elifirem.dto.response.TicketImageData;
import com.elifirem.dto.response.TicketResponse;
import com.elifirem.entity.Category;
import com.elifirem.entity.Ticket;
import com.elifirem.entity.User;
import com.elifirem.entity.Warehouse;
import com.elifirem.entity.enums.ERole;
import com.elifirem.entity.enums.ETicketStatus;
import com.elifirem.entity.enums.ETicketType;
import com.elifirem.exception.BusinessException;
import com.elifirem.repository.CategoryRepository;
import com.elifirem.repository.TicketRepository;
import com.elifirem.repository.WarehouseRepository;
import com.elifirem.repository.specification.TicketSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService implements ITicketService {

    private static final int MAX_LIST_LIMIT = 500;

    private final TicketRepository ticketRepository;
    private final CategoryRepository categoryRepository;
    private final WarehouseRepository warehouseRepository;
    private final INotificationService notificationService;

    // Yüklenen görsellerin saklandığı klasör (application.properties: app.upload-dir)
    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request, User currentUser) {
        Category category = categoryRepository.findByIdAndIsDeletedFalse(request.categoryId())
                .orElseThrow(() -> new BusinessException("Kategori bulunamadı."));

        if (request.externalContactInfo() != null && !request.externalContactInfo().isBlank()) {
            if (currentUser.getRole() == ERole.USER) {
                throw new BusinessException("Standart kullanıcılar dış talep iletişim bilgisi giremez.");
            }
        }

        Warehouse warehouse = resolveWarehouse(request.warehouseId(), currentUser);

        Ticket ticket = Ticket.builder()
                .title(request.title())
                .description(request.description())
                .type(request.type())
                .status(ETicketStatus.OPEN)
                .eventDate(request.eventDate())
                .location(request.location())
                .category(category)
                .warehouse(warehouse)
                .createdBy(currentUser)
                .externalContactInfo(request.externalContactInfo())
                .build();

        return TicketResponse.fromEntity(ticketRepository.save(ticket));
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(Long id, UpdateTicketRequest request, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));

        // Yalnızca ilanı açan kişi düzenleyebilir
        if (!ticket.getCreatedBy().getId().equals(currentUser.getId())) {
            throw new BusinessException("Yalnızca kendi ilanlarınızı düzenleyebilirsiniz.");
        }

        // Eşleşmiş veya tamamlanmış bir ilan değiştirilirse karşı taraftaki bilgi ve bildirimler tutarsız kalır
        if (ticket.getStatus() != ETicketStatus.OPEN) {
            throw new BusinessException("Yalnızca açık (OPEN) durumdaki ilanlar düzenlenebilir.");
        }

        Category category = categoryRepository.findByIdAndIsDeletedFalse(request.categoryId())
                .orElseThrow(() -> new BusinessException("Kategori bulunamadı."));

        if (request.externalContactInfo() != null && !request.externalContactInfo().isBlank()
                && currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Standart kullanıcılar dış talep iletişim bilgisi giremez.");
        }

        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setEventDate(request.eventDate());
        ticket.setLocation(request.location());
        ticket.setCategory(category);
        ticket.setExternalContactInfo(request.externalContactInfo());

        return TicketResponse.fromEntity(ticketRepository.save(ticket));
    }

    @Override
    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long id) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));
        return TicketResponse.fromEntity(ticket);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> filterTickets(
            Long categoryId,
            Long warehouseId,
            ETicketType type,
            ETicketStatus status,
            LocalDate startDate,
            LocalDate endDate,
            String location,
            String keyword,
            Integer limit
    ) {
        Specification<Ticket> spec = TicketSpecification.filterTickets(
                categoryId, warehouseId, type, status, startDate, endDate, location, keyword
        );

        // limit verilmezse eski davranış korunur (tüm kayıtlar). Verilirse en yeni kayıtlardan limit kadarı döner.
        if (limit != null) {
            if (limit < 1) {
                throw new BusinessException("limit en az 1 olmalıdır.");
            }
            Pageable newestFirst = PageRequest.of(0, Math.min(limit, MAX_LIST_LIMIT),
                    Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
            return ticketRepository.findAll(spec, newestFirst).getContent().stream()
                    .map(TicketResponse::fromEntity)
                    .toList();
        }

        return ticketRepository.findAll(spec).stream()
                .map(TicketResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketResponse> getMyTickets(User currentUser) {
        return ticketRepository.findByCreatedByIdAndIsDeletedFalseOrderByCreatedAtDesc(currentUser.getId()).stream()
                .map(TicketResponse::fromEntity)
                .toList();
    }

    @Override
    @Transactional
    public TicketResponse matchTickets(Long lostTicketId, Long foundTicketId, User currentUser) {
        if (currentUser.getRole() == ERole.USER) {
            throw new BusinessException("Eşleştirme işlemini yalnızca yöneticiler yapabilir.");
        }

        Ticket lostTicket = ticketRepository.findByIdAndIsDeletedFalse(lostTicketId)
                .orElseThrow(() -> new BusinessException("Kayıp eşya kaydı bulunamadı."));
        Ticket foundTicket = ticketRepository.findByIdAndIsDeletedFalse(foundTicketId)
                .orElseThrow(() -> new BusinessException("Bulunan eşya kaydı bulunamadı."));

        if (lostTicket.getType() != ETicketType.LOST || foundTicket.getType() != ETicketType.FOUND) {
            throw new BusinessException("Eşleştirme için bir LOST ve bir FOUND kaydı seçilmelidir.");
        }

        if (lostTicket.getStatus() != ETicketStatus.OPEN || foundTicket.getStatus() != ETicketStatus.OPEN) {
            throw new BusinessException("Yalnızca OPEN durumundaki kayıtlar eşleştirilebilir.");
        }

        if (currentUser.getRole() == ERole.ADMIN && !canAdminMatch(currentUser, lostTicket, foundTicket)) {
            throw new BusinessException("Eşleştirmek için kayıplardan en az birinin sizin deponuza ait olması gerekir.");
        }

        // Eşleştirmeyi yapan ADMIN'in deposu saklanır (SUPER_ADMIN eşleştirdiyse null).
        // İki kayıtta da depo belirtilmemişse teslim yetkisi bu deponun yöneticisine aittir.
        Warehouse matcherWarehouse = currentUser.getRole() == ERole.ADMIN ? currentUser.getWarehouse() : null;

        lostTicket.setMatchedTicket(foundTicket);
        lostTicket.setMatchedByWarehouse(matcherWarehouse);
        lostTicket.setStatus(ETicketStatus.MATCHED);

        foundTicket.setMatchedTicket(lostTicket);
        foundTicket.setMatchedByWarehouse(matcherWarehouse);
        foundTicket.setStatus(ETicketStatus.MATCHED);

        ticketRepository.save(foundTicket);
        Ticket savedLost = ticketRepository.save(lostTicket);

        // Her iki ilanın sahibine uygulama içi bildirim gönder
        notificationService.notifyMatched(savedLost, foundTicket, currentUser);

        return TicketResponse.fromEntity(savedLost);
    }

    @Override
    @Transactional
    public TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(ticketId)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + ticketId));

        ticket.changeStatus(request.status(), currentUser);

        if (request.status() == ETicketStatus.RESOLVED && ticket.getMatchedTicket() != null) {
            Ticket paired = ticket.getMatchedTicket();
            if (paired.getStatus() != ETicketStatus.RESOLVED && paired.getStatus() != ETicketStatus.CLOSED) {
                paired.setStatus(ETicketStatus.RESOLVED);
                ticketRepository.save(paired);
            }

            // Teslim edildi: eşleşmiş iki ilanın sahibine bildirim gönder
            Ticket lost = ticket.getType() == ETicketType.LOST ? ticket : paired;
            Ticket found = ticket.getType() == ETicketType.FOUND ? ticket : paired;
            notificationService.notifyHandedOver(lost, found);
        }

        // İptal edilen kayıt eşleşmişse: karşı taraftaki kayıt tekrar OPEN olur ve yeniden eşleştirilebilir
        if (request.status() == ETicketStatus.CLOSED) {
            releaseMatchedPartner(ticket);
        }

        return TicketResponse.fromEntity(ticketRepository.save(ticket));
    }

    // İptal edilen kaydın eşleşmesini çözer; karşı kayıt MATCHED ise tekrar OPEN yapılır.
    private void releaseMatchedPartner(Ticket cancelled) {
        Ticket partner = cancelled.getMatchedTicket();
        if (partner == null || partner.getStatus() != ETicketStatus.MATCHED) {
            return;
        }
        partner.setStatus(ETicketStatus.OPEN);
        partner.setMatchedTicket(null);
        partner.setMatchedByWarehouse(null);
        ticketRepository.save(partner);

        cancelled.setMatchedTicket(null);
        cancelled.setMatchedByWarehouse(null);
    }

    @Override
    @Transactional
    public void deleteTicket(Long id, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));

        // Yetki kontrolü: ilanı açan kişi, ilanın deposunun yöneticisi (ADMIN) veya SUPER_ADMIN silebilir.
        // Depo yöneticisi başka bir depoya ait (veya deposu olmayan) ilanları silemez.
        boolean isOwner = ticket.getCreatedBy().getId().equals(currentUser.getId());
        boolean isSuperAdmin = currentUser.isSuperAdmin();
        boolean isWarehouseAdmin = ticket.getWarehouse() != null
                && currentUser.isAdminOfWarehouse(ticket.getWarehouse().getId());

        if (!isOwner && !isWarehouseAdmin && !isSuperAdmin) {
            if (currentUser.getRole() == ERole.ADMIN) {
                throw new BusinessException("Yalnızca kendi deponuza ait ilanları silebilirsiniz.");
            }
            throw new BusinessException("Bu ilanı silme yetkiniz yok.");
        }

        ticket.setDeleted(true);
        ticketRepository.save(ticket);
    }

    @Override
    @Transactional
    public TicketResponse uploadTicketImage(Long id, MultipartFile file, User currentUser) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));

        // Görseli ilanı açan kişi veya SUPER_ADMIN yükleyebilir
        boolean isOwner = ticket.getCreatedBy().getId().equals(currentUser.getId());
        if (!isOwner && !currentUser.isSuperAdmin()) {
            throw new BusinessException("Bu ilana görsel yükleme yetkiniz yok.");
        }

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Lütfen bir görsel seçin.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BusinessException("Görsel en fazla 5 MB olabilir.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BusinessException("Görsel okunamadı, lütfen tekrar deneyin.");
        }

        // Dosya adına/uzantısına değil, dosyanın gerçek içeriğine (başlık baytlarına) güveniriz
        String[] type = detectImageType(bytes); // {contentType, uzantı}
        if (type == null) {
            throw new BusinessException("Yalnızca JPEG, PNG, GIF veya WEBP görseller yüklenebilir.");
        }

        // Kullanıcının dosya adı kullanılmaz; rastgele ad üretilir (path traversal riskini ortadan kaldırır)
        String fileName = UUID.randomUUID() + type[1];
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Files.write(dir.resolve(fileName), bytes);
        } catch (IOException e) {
            throw new BusinessException("Görsel kaydedilemedi, lütfen tekrar deneyin.");
        }

        String oldFile = ticket.getImagePath();
        ticket.setImagePath(fileName);
        ticket.setImageContentType(type[0]);
        TicketResponse response = TicketResponse.fromEntity(ticketRepository.save(ticket));

        // Önceki görsel varsa diskten temizle
        if (oldFile != null) {
            try {
                Files.deleteIfExists(Paths.get(uploadDir).toAbsolutePath().normalize().resolve(oldFile));
            } catch (IOException ignored) {
                // eski dosya silinemese de yükleme başarılıdır
            }
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public TicketImageData getTicketImage(Long id) {
        Ticket ticket = ticketRepository.findByIdAndIsDeletedFalse(id)
                .orElseThrow(() -> new BusinessException("Ticket bulunamadı: " + id));
        if (ticket.getImagePath() == null) {
            throw new BusinessException("Bu ilanın görseli yok.");
        }

        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path file = dir.resolve(ticket.getImagePath()).normalize();
        if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
            throw new BusinessException("Görsel dosyası bulunamadı.");
        }
        return new TicketImageData(new FileSystemResource(file), ticket.getImageContentType());
    }

    // Başlık baytlarına göre görsel türünü belirler; desteklenmiyorsa null döner
    private String[] detectImageType(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return new String[]{"image/jpeg", ".jpg"};
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return new String[]{"image/png", ".png"};
        }
        if (b.length >= 6 && b[0] == 'G' && b[1] == 'I' && b[2] == 'F' && b[3] == '8'
                && (b[4] == '7' || b[4] == '9') && b[5] == 'a') {
            return new String[]{"image/gif", ".gif"};
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return new String[]{"image/webp", ".webp"};
        }
        return null;
    }

    // ADMIN eşleştirme yetkisi: kayıp veya bulunan kaydın deposunun yöneticisi olmalı.
    // İki kayıt da depo içermiyorsa ihlal edilecek bir depo yetkisi yoktur; herhangi bir ADMIN eşleştirebilir.
    private boolean canAdminMatch(User admin, Ticket lostTicket, Ticket foundTicket) {
        Warehouse lostWh = lostTicket.getWarehouse();
        Warehouse foundWh = foundTicket.getWarehouse();

        if (lostWh == null && foundWh == null) {
            return true;
        }
        return (lostWh != null && admin.isAdminOfWarehouse(lostWh.getId()))
                || (foundWh != null && admin.isAdminOfWarehouse(foundWh.getId()));
    }

    private Warehouse resolveWarehouse(Long requestedWarehouseId, User currentUser) {
        if (currentUser.getRole() == ERole.ADMIN) {
            if (currentUser.getWarehouse() == null || currentUser.getWarehouse().isDeleted()) {
                throw new BusinessException("Hesabınıza tanımlı aktif bir depo bulunamadı.");
            }
            if (requestedWarehouseId != null && !currentUser.isAdminOfWarehouse(requestedWarehouseId)) {
                throw new BusinessException("Başka bir depo adına kayıt açamazsınız.");
            }
            return currentUser.getWarehouse();
        }

        if (requestedWarehouseId != null) {
            return warehouseRepository.findByIdAndIsDeletedFalse(requestedWarehouseId)
                    .orElseThrow(() -> new BusinessException("Seçilen depo bulunamadı."));
        }

        return null;
    }
}
