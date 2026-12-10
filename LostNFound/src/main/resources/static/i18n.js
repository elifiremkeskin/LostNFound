/*
 * Basit çok dilli (TR / EN) destek.
 *
 * Mantık:
 *  - Sayfalardaki kaynak metinler Türkçe kalır. Sözlükte (DICT) Türkçe metnin İngilizce karşılığı bulunur.
 *  - Dil "en" iken sabit HTML metinleri (etiket, buton, placeholder, title ...) otomatik İngilizceye çevrilir.
 *  - app.js içinde dinamik üretilen metinler tl("Türkçe metin") ile çevrilir.
 *    (Not: fonksiyon adı bilerek "tl"; app.js içinde ilan nesneleri için "t" değişkeni kullanıldığından "t" adı gölgelenirdi.)
 *  - Veritabanından gelen veya kullanıcının girdiği veriler (ilan başlığı, kategori adı, depo adı, bildirim metni...)
 *    ASLA çevrilmez. Bu yüzden veri basılan alanlar SKIP_SELECTOR ile çeviriden hariç tutulur.
 *  - Backend'den gelen hata mesajları (Türkçe) translateServerMessage() ile İngilizceye çevrilir.
 *  - Seçilen dil localStorage'da ("lang") saklanır.
 *
 * Yeni bir metin eklerseniz: Türkçe halini kodda/HTML'de yazın, DICT'e İngilizcesini ekleyin.
 */
(function () {
    "use strict";

    // ------------------------------------------------------------------
    // 1) SÖZLÜK: Türkçe -> İngilizce
    // ------------------------------------------------------------------
    const DICT = {
        // ---------- Ortak ----------
        "KE": "LF",
        "Kapat": "Close",
        "Vazgeç": "Cancel",
        "Kaydet": "Save",
        "Düzenle": "Edit",
        "Sil": "Delete",
        "Ara": "Search",
        "Ekle": "Add",
        "Temizle": "Clear",
        "Detay": "Details",
        "Detay ›": "Details ›",
        "Kayıt": "Record",
        "ID": "ID",
        "Rol": "Role",
        "Tür": "Type",
        "Tarih": "Date",
        "Durum": "Status",
        "Depo": "Warehouse",
        "Konum": "Location",
        "Adres": "Address",
        "Kategori": "Category",
        "İşlem": "Actions",
        "Açıklama": "Description",
        "Başlık": "Title",
        "Yükleniyor...": "Loading...",
        "Atanmamış": "Unassigned",

        // ---------- Giriş sayfası ----------
        "Kayıp Eşya Yönetim Sistemi — Kurumsal Giriş": "Lost Property Management System — Corporate Login",
        "Belediye Kayıp Eşya ve Emanet Sistemi": "Municipal Lost Property & Deposit System",
        "Vatandaş ve Depo Yönetim Portalı": "Citizen & Warehouse Management Portal",
        "Resmi Hizmet Portalı": "Official Service Portal",
        "Sisteme Giriş Yapın": "Sign In",
        "Kurumsal kullanıcı adı ve şifreniz ile devam edin.": "Continue with your corporate username and password.",
        "Kullanıcı Adı": "Username",
        "Örn: superadmin, depo1, ahmet": "e.g. superadmin, depo1, ahmet",
        "Şifre": "Password",
        "Şifreyi göster": "Show password",
        "Şifreyi gizle": "Hide password",
        "Giriş Yap": "Log In",
        "Doğrulanıyor...": "Verifying...",
        "Test Hesapları (Şifre: 123456):": "Test Accounts (Password: 123456):",
        "(Genel Sistem Yöneticisi)": "(General System Administrator)",
        "(Merkez Depo Sorumlusu)": "(Central Warehouse Manager)",
        "(Vatandaş / Standart Kullanıcı)": "(Citizen / Standard User)",
        "© 2026 Belediye Bilgi İşlem Dairesi Başkanlığı — Kayıp Eşya Yönetim Sistemi":
            "© 2026 Municipal IT Department — Lost Property Management System",

        // ---------- Ana sayfa: sayfa başlığı / yan menü ----------
        "Kayıp Eşya Yönetim Paneli": "Lost Property Management Panel",
        "BELEDİYE EMANET": "MUNICIPAL DEPOSIT",
        "Kayıp Eşya Sistemi": "Lost Property System",
        "Profilim": "My Profile",
        "Profilimi düzenle ›": "Edit my profile ›",
        "Genel Bakış": "Overview",
        "Genel İşlemler": "General",
        "Tüm Kayıtlar & Arama": "All Records & Search",
        "Yeni İlan Oluştur": "Create New Listing",
        "Benim İlanlarım": "My Listings",
        "Depo & Yönetim": "Warehouse & Management",
        "Eşya Eşleştirme": "Item Matching",
        "Kullanıcı Yönetimi": "User Management",
        "Sistem Tanımları": "System Settings",
        "Depo / Şube Yönetimi": "Warehouse / Branch Management",
        "Kategori Yönetimi": "Category Management",
        "Güvenli Çıkış": "Log Out",

        // ---------- Üst bar / bildirimler ----------
        "Sistemdeki tüm kayıp ve bulunan eşya kayıtları": "All lost and found item records in the system",
        "Kayıp eşya sisteminin güncel özeti": "Current summary of the lost property system",
        "Kayıp veya bulunan bir eşya için yeni kayıt açın": "Open a new record for a lost or found item",
        "Sizin açtığınız kayıtlar": "Records you have created",
        "Kayıp ve bulunan kayıtları birbirine bağlayın": "Link lost and found records to each other",
        "Sistem kullanıcılarını görüntüleyin ve yönetin": "View and manage system users",
        "Emanet depolarını ve yöneticilerini yönetin": "Manage deposit warehouses and their managers",
        "Eşya kategorilerini yönetin": "Manage item categories",
        "Hesap bilgilerinizi görüntüleyin ve güncelleyin": "View and update your account information",
        "Bildirimler": "Notifications",
        "Tümünü okundu yap": "Mark all as read",
        "Belediye Emanet": "Municipal Deposit",
        "Eşleşme": "Match",
        "Teslim": "Handover",
        "Bildirim": "Notification",
        "Henüz bildiriminiz yok.": "You have no notifications yet.",

        // ---------- Genel bakış ----------
        "Hoş geldiniz": "Welcome",
        "Merhaba, {0}": "Hello, {0}",
        "Kayıp ve bulunan eşya kayıtlarının güncel durumu aşağıda özetlenmiştir.":
            "The current status of lost and found item records is summarized below.",
        "+ Yeni İlan Oluştur": "+ Create New Listing",
        "Eşya Eşleştir": "Match Items",
        "Tüm Kayıtlar": "All Records",
        "Kayıp Eşya": "Lost Items",
        "Bulunan Eşya": "Found Items",
        "Teslim Edilen": "Delivered",
        "İptal Edilen": "Cancelled",
        "Kayıp bildirimi": "Lost reports",
        "Bulunan eşya kaydı": "Found item records",
        "Sahibine teslim edildi": "Delivered to owner",
        "İptal edilen / kapatılan": "Cancelled / closed",
        "{0} · %{1}": "{0} · {1}%",
        "Son Eklenen Kayıtlar": "Recently Added Records",
        "Tümünü gör ›": "View all ›",
        "Durum Dağılımı": "Status Distribution",
        "Son 7 Gün": "Last 7 Days",
        "Günlük açılan kayıt sayısı": "Records created per day",
        "Henüz kayıt bulunmuyor.": "There are no records yet.",

        // ---------- Kayıtlar / filtre ----------
        "Arama": "Search",
        "Kelime ara (cüzdan, telefon...)": "Search keyword (wallet, phone...)",
        "Tüm Türler (Kayıp / Bulunan)": "All Types (Lost / Found)",
        "Kayıp Eşya (LOST)": "Lost Item (LOST)",
        "Bulunan Eşya (FOUND)": "Found Item (FOUND)",
        "Tüm Durumlar": "All Statuses",
        "Açık (OPEN)": "Open (OPEN)",
        "Eşleşti (MATCHED)": "Matched (MATCHED)",
        "Teslim Edildi (RESOLVED)": "Delivered (RESOLVED)",
        "Tüm Kategoriler": "All Categories",
        "Başlangıç Tarihi": "Start Date",
        "Bitiş Tarihi": "End Date",
        "Tüm Depolar": "All Warehouses",
        "Filtrele / Ara": "Filter / Search",
        "Kayıtlar": "Records",
        "{0} kayıt": "{0} records",
        "Başlık & Açıklama": "Title & Description",
        "Konum / Depo": "Location / Warehouse",
        "Daha Fazla Yükle": "Load More",
        "Filtrelere uygun kayıt bulunamadı.": "No records match the filters.",
        "Filtreleri değiştirmeyi veya temizlemeyi deneyin.": "Try changing or clearing the filters.",
        "Başlangıç tarihi, bitiş tarihinden sonra olamaz.": "The start date cannot be after the end date.",
        "KAYIP": "LOST",
        "BULUNAN": "FOUND",

        // Durumlar
        "Açık": "Open",
        "Eşleşti": "Matched",
        "Teslim Edildi": "Delivered",
        "İptal / Kapatıldı": "Cancelled / Closed",
        "Kapatıldı": "Closed",
        "İptal Edildi (CLOSED)": "Cancelled (CLOSED)",
        "İptal Et": "Cancel Listing",
        "Bu ilanı iptal etmek istediğinize emin misiniz? İlan silinmez, durumu Kapatıldı (CLOSED) olur ve görüntülenmeye devam eder.":
            "Are you sure you want to cancel this listing? It will not be deleted; its status will become Closed (CLOSED) and it will remain visible.",
        "Eşleşmiş bir ilan olduğu için karşı taraftaki ilan tekrar OPEN durumuna döner.":
            "Because this listing is matched, the other listing returns to OPEN status.",
        "İlan iptal edildi.": "Listing cancelled.",

        // ---------- Yeni ilan ----------
        "Kayıp veya Bulunan Eşya Bildirimi": "Lost or Found Item Report",
        "Bildirim Türü *": "Report Type *",
        "Eşyamı Kaybettim (LOST)": "I Lost My Item (LOST)",
        "Sahipsiz Eşya Buldum (FOUND)": "I Found an Unclaimed Item (FOUND)",
        "Kategori *": "Category *",
        "Eşya Başlığı *": "Item Title *",
        "Örn: Lacivert Sırt Çantası": "e.g. Navy Blue Backpack",
        "Detaylı Açıklama *": "Detailed Description *",
        "Marka, renk, ayırt edici özellikler...": "Brand, color, distinguishing features...",
        "Olay Tarihi *": "Date of Incident *",
        "Bulunduğu / Kaybolduğu Yer *": "Where It Was Found / Lost *",
        "Örn: Belediye Kültür Merkezi Önü": "e.g. In front of the Municipal Cultural Center",
        "Teslim / İlgili Depo (Opsiyonel)": "Delivery / Related Warehouse (Optional)",
        "Depo Seçilmedi": "No Warehouse Selected",
        "Eşya Görseli (Opsiyonel)": "Item Image (Optional)",
        "JPEG, PNG, GIF veya WEBP · en fazla 5 MB": "JPEG, PNG, GIF or WEBP · max 5 MB",
        "Görsel önizleme": "Image preview",
        "Vatandaş / Dış Başvuru İletişim Bilgisi (Yönetici Alanı)": "Citizen / External Request Contact Info (Admin Field)",
        "Ad Soyad - Telefon (Örn: Ayşe Demir - 0555...)": "Full Name - Phone (e.g. Ayşe Demir - 0555...)",
        "Kaydı Sisteme Ekle": "Add Record to System",
        "İlan başarıyla oluşturuldu.": "Listing created successfully.",
        "İlan oluşturuldu ancak görsel yüklenemedi: {0}": "Listing created, but the image could not be uploaded: {0}",
        "Yalnızca JPEG, PNG, GIF veya WEBP görseller yüklenebilir.": "Only JPEG, PNG, GIF or WEBP images can be uploaded.",
        "Görsel en fazla 5 MB olabilir.": "The image can be at most 5 MB.",
        "Görsel JPEG, PNG, GIF veya WEBP olmalı ve en fazla 5 MB olabilir.": "The image must be JPEG, PNG, GIF or WEBP and at most 5 MB.",
        "Görsel yüklenemedi.": "The image could not be uploaded.",

        // ---------- Benim ilanlarım ----------
        "Henüz ilanınız bulunmuyor.": "You have no listings yet.",
        "Bu ilanı silmek istediğinize emin misiniz?": "Are you sure you want to delete this listing?",
        "Kayıt sistemden kaldırıldı (Soft Delete).": "The record was removed from the system (soft delete).",
        "Eşya teslim edildi olarak işaretlendi.": "The item was marked as delivered.",

        // ---------- Eşleştirme ----------
        "Kayıp ve Bulunan Eşya Eşleştirme": "Lost & Found Item Matching",
        "Her listeden bir kayıt seçin. Yalnızca <b>OPEN</b> durumundaki bir <b>LOST</b> kaydı ile bir <b>FOUND</b> kaydı eşleştirilebilir.":
            "Select one record from each list. Only a <b>LOST</b> record and a <b>FOUND</b> record that are both <b>OPEN</b> can be matched.",
        "Kayıp Eşya Kayıtları (LOST)": "Lost Item Records (LOST)",
        "Bulunan Eşya Kayıtları (FOUND)": "Found Item Records (FOUND)",
        "Kelime ara...": "Search keyword...",
        "Başlangıç tarihi": "Start date",
        "Bitiş tarihi": "End date",
        "Eşleştirmek için her listeden bir kayıt seçin.": "Select one record from each list to match them.",
        "Kayıtları Eşleştir": "Match Records",
        "Kayıt bulunamadı.": "No records found.",
        "Kayıp": "Lost",
        "Bulunan": "Found",
        "seçilmedi": "not selected",
        "Kayıp ve bulunan eşya kayıtları başarıyla eşleştirildi.": "The lost and found item records were matched successfully.",

        // ---------- Kullanıcılar ----------
        "Yeni Kullanıcı Tanımla": "Add New User",
        "Ad Soyad": "Full Name",
        "Vatandaş / Standart (USER)": "Citizen / Standard (USER)",
        "Depo Yöneticisi (ADMIN)": "Warehouse Manager (ADMIN)",
        "Bağlı Depo Seçin (ADMIN için zorunlu)": "Select Linked Warehouse (required for ADMIN)",
        "Bağlı Depo Seçin": "Select Linked Warehouse",
        "Kullanıcıyı Kaydet": "Save User",
        "Kullanıcı başarıyla oluşturuldu.": "User created successfully.",
        "Kullanıcı bilgileri güncellendi.": "User information updated.",
        "Kullanıcıyı silmek istediğinize emin misiniz?": "Are you sure you want to delete this user?",
        "Kullanıcı pasife alındı.": "User deactivated.",
        "Kullanıcı Adı *": "Username *",
        "Ad Soyad *": "Full Name *",
        "Yeni Şifre (değiştirmek istemiyorsanız boş bırakın)": "New Password (leave blank to keep the current one)",
        "Bağlı Depo (ADMIN) *": "Linked Warehouse (ADMIN) *",
        "Bu sizin hesabınız. Kendi bilgilerinizi bu pencereden düzenleyemezsiniz.":
            "This is your account. You cannot edit your own information from this window.",

        // ---------- Depolar ----------
        "Yeni Emanet Deposu Ekle": "Add New Deposit Warehouse",
        "Depo Adı (Örn: Otogar Emanet)": "Warehouse Name (e.g. Bus Station Deposit)",
        "Konum (Örn: Rektörlük Binası Zemin Kat)": "Location (e.g. Administration Building Ground Floor)",
        "Açık Adres (Opsiyonel: sokak, mahalle, ilçe)": "Full Address (Optional: street, neighborhood, district)",
        "Depo Ekle": "Add Warehouse",
        "Depo Adı": "Warehouse Name",
        "Yönetici (ADMIN)": "Manager (ADMIN)",
        "Depoyu Düzenle": "Edit Warehouse",
        "Depo Adı *": "Warehouse Name *",
        "Konum *": "Location *",
        "Açık Adres": "Full Address",
        "Sokak, mahalle, ilçe...": "Street, neighborhood, district...",
        "Depo Yöneticisi (ADMIN)": "Warehouse Manager (ADMIN)",
        "(Mevcut yönetici korunsun)": "(Keep current manager)",
        "(Atanmamış)": "(Unassigned)",
        "şu an: {0}": "currently: {0}",
        "Depo bilgileri güncellendi.": "Warehouse information updated.",
        "Yeni depo eklendi.": "New warehouse added.",
        "Depoyu silmek istediğinize emin misiniz?": "Are you sure you want to delete this warehouse?",
        "Depo silindi (Soft Delete).": "Warehouse deleted (soft delete).",

        // ---------- Profil ----------
        "Profil Bilgilerim": "My Profile Information",
        "Depo Adresi": "Warehouse Address",
        "Kullanıcı adı, rol ve depo bilgisi yalnızca SUPER_ADMIN tarafından değiştirilebilir.":
            "Username, role and warehouse information can only be changed by SUPER_ADMIN.",
        "Bilgilerimi Düzenle": "Edit My Information",
        "Şifrenizi değiştirmek istemiyorsanız aşağıdaki alanları boş bırakın.": "Leave the fields below blank if you do not want to change your password.",
        "Mevcut Şifre": "Current Password",
        "Yeni Şifre": "New Password",
        "Yeni Şifre (Tekrar)": "New Password (Repeat)",
        "Yeni şifreler birbiriyle eşleşmiyor.": "The new passwords do not match.",
        "Şifre değiştirmek için mevcut şifrenizi girmelisiniz.": "You must enter your current password to change your password.",
        "Profil bilgileriniz güncellendi.": "Your profile has been updated.",

        // ---------- Kategoriler ----------
        "Yeni Eşya Kategorisi Ekle": "Add New Item Category",
        "Kategori Adı (Örn: Gözlük & Saat)": "Category Name (e.g. Glasses & Watches)",
        "Kategori Adı": "Category Name",
        "Yeni kategori eklendi.": "New category added.",
        "Kategoriyi silmek istediğinize emin misiniz?": "Are you sure you want to delete this category?",
        "Kategori silindi (Soft Delete).": "Category deleted (soft delete).",

        // ---------- Kayıt detay penceresi ----------
        "Eşya görseli": "Item image",
        "Kayıt No": "Record No",
        "Olay Tarihi": "Date of Incident",
        "Kaydı Açan": "Created By",
        "İletişim Bilgisi": "Contact Info",
        "Eşleşen Kayıt": "Matched Record",
        "Oluşturulma": "Created",
        "Teslim Et": "Mark as Delivered",
        "Yer *": "Place *",
        "İletişim Bilgisi (Yönetici Alanı)": "Contact Info (Admin Field)",
        "Görseli Değiştir (Opsiyonel)": "Change Image (Optional)",
        "Boş bırakırsanız mevcut görsel korunur · en fazla 5 MB": "If left empty, the current image is kept · max 5 MB",
        "Kayıp (LOST)": "Lost (LOST)",
        "Bulunan (FOUND)": "Found (FOUND)",
        "Bu ilanı silme yetkiniz yok": "You are not authorized to delete this listing",
        "İlan güncellendi.": "Listing updated.",
        "İlan güncellendi ancak görsel yüklenemedi: {0}": "Listing updated, but the image could not be uploaded: {0}",

        // ---------- Genel hata mesajları ----------
        "Bu işlem için yetkiniz bulunmuyor.": "You are not authorized to perform this action.",
        "İşlem sırasında bir hata oluştu.": "An error occurred during the operation.",
        "Kullanıcı adı veya şifre hatalı.": "Incorrect username or password."
    };

    // ------------------------------------------------------------------
    // 2) BACKEND'DEN GELEN HATA MESAJLARI (Türkçe -> İngilizce)
    //    Backend değişmeden kalır; mesaj İngilizce modda burada çevrilir.
    //    Eşleşme bulunamazsa özgün mesaj olduğu gibi gösterilir.
    // ------------------------------------------------------------------
    const SERVER_PATTERNS = [
        // Kimlik doğrulama
        [/^Kullanıcı adı veya şifre hatalı\.$/, "Incorrect username or password."],

        // Kategori
        [/^Bu kategori zaten mevcut: (.+)$/, "This category already exists: $1"],
        [/^Kategori bulunamadı: (.+)$/, "Category not found: $1"],
        [/^Kategori bulunamadı\.$/, "Category not found."],
        [/^Kategori ekleme yetkisi yalnızca SUPER_ADMIN rolüne aittir\.$/, "Only SUPER_ADMIN can add categories."],
        [/^Kategori silme yetkisi yalnızca SUPER_ADMIN rolüne aittir\.$/, "Only SUPER_ADMIN can delete categories."],

        // Depo
        [/^Bu isimde bir depo zaten mevcut: (.+)$/, "A warehouse with this name already exists: $1"],
        [/^Depo bulunamadı: (.+)$/, "Warehouse not found: $1"],
        [/^Yönetici bulunamadı: (.+)$/, "Manager not found: $1"],
        [/^Depoya yalnızca ADMIN rolündeki bir kullanıcı atanabilir\.$/, "Only a user with the ADMIN role can be assigned to a warehouse."],
        [/^Bu depoya zaten başka bir yönetici \(ADMIN\) atanmış: (.+)\. Önce onu başka bir depoya taşıyın\.$/,
            "Another manager (ADMIN) is already assigned to this warehouse: $1. Move them to another warehouse first."],
        [/^Sadece kendi deponuzu görüntüleyebilirsiniz\.$/, "You can only view your own warehouse."],
        [/^Yeni depo ekleme yetkisi yalnızca SUPER_ADMIN rolüne aittir\.$/, "Only SUPER_ADMIN can add new warehouses."],
        [/^Depo bilgilerini güncelleme yetkisi yalnızca SUPER_ADMIN rolüne aittir\.$/, "Only SUPER_ADMIN can update warehouse information."],
        [/^Depo silme yetkisi yalnızca SUPER_ADMIN rolüne aittir\.$/, "Only SUPER_ADMIN can delete warehouses."],
        [/^Hesabınıza tanımlı aktif bir depo bulunamadı\.$/, "No active warehouse is assigned to your account."],
        [/^Başka bir depo adına kayıt açamazsınız\.$/, "You cannot create a record on behalf of another warehouse."],
        [/^Seçilen depo bulunamadı\.$/, "The selected warehouse was not found."],
        [/^Seçilen depo bulunamadı: (.+)$/, "The selected warehouse was not found: $1"],
        [/^Seçilen depoya zaten bir yönetici \(ADMIN\) atanmış: (.+)$/, "A manager (ADMIN) is already assigned to the selected warehouse: $1"],
        [/^Seçilen depoya zaten başka bir yönetici \(ADMIN\) atanmış: (.+)$/, "Another manager (ADMIN) is already assigned to the selected warehouse: $1"],

        // İlan / kayıt
        [/^Ticket bulunamadı: (.+)$/, "Listing not found: $1"],
        [/^Standart kullanıcılar dış talep iletişim bilgisi giremez\.$/, "Standard users cannot enter external request contact information."],
        [/^Yalnızca kendi ilanlarınızı düzenleyebilirsiniz\.$/, "You can only edit your own listings."],
        [/^Yalnızca açık \(OPEN\) durumdaki ilanlar düzenlenebilir\.$/, "Only listings with OPEN status can be edited."],
        [/^limit en az 1 olmalıdır\.$/, "limit must be at least 1."],
        [/^Eşleştirme işlemini yalnızca yöneticiler yapabilir\.$/, "Only managers can perform matching."],
        [/^Kayıp eşya kaydı bulunamadı\.$/, "Lost item record not found."],
        [/^Bulunan eşya kaydı bulunamadı\.$/, "Found item record not found."],
        [/^Eşleştirme için bir LOST ve bir FOUND kaydı seçilmelidir\.$/, "You must select one LOST and one FOUND record to match."],
        [/^Yalnızca OPEN durumundaki kayıtlar eşleştirilebilir\.$/, "Only records with OPEN status can be matched."],
        [/^Eşleştirmek için kayıplardan en az birinin sizin deponuza ait olması gerekir\.$/,
            "To match, at least one of the records must belong to your warehouse."],
        [/^Yalnızca kendi deponuza ait ilanları silebilirsiniz\.$/, "You can only delete listings that belong to your own warehouse."],
        [/^Bu ilanı silme yetkiniz yok\.$/, "You are not authorized to delete this listing."],
        [/^Bu ilana görsel yükleme yetkiniz yok\.$/, "You are not authorized to upload an image to this listing."],
        [/^Lütfen bir görsel seçin\.$/, "Please select an image."],
        [/^Görsel en fazla 5 MB olabilir\.$/, "The image can be at most 5 MB."],
        [/^Görsel okunamadı, lütfen tekrar deneyin\.$/, "The image could not be read, please try again."],
        [/^Yalnızca JPEG, PNG, GIF veya WEBP görseller yüklenebilir\.$/, "Only JPEG, PNG, GIF or WEBP images can be uploaded."],
        [/^Görsel kaydedilemedi, lütfen tekrar deneyin\.$/, "The image could not be saved, please try again."],
        [/^Bu ilanın görseli yok\.$/, "This listing has no image."],
        [/^Görsel dosyası bulunamadı\.$/, "Image file not found."],
        [/^Tamamlanmış veya kapatılmış bir kaydın durumu değiştirilemez\.$/, "The status of a completed or closed record cannot be changed."],
        [/^Bu kaydın durumunu güncelleme yetkiniz yok\.$/, "You are not authorized to update the status of this record."],
        [/^Eşyayı teslim edildi olarak yalnızca ilgili depo yöneticisi veya SUPER_ADMIN işaretleyebilir\.$/,
            "Only the responsible warehouse manager or SUPER_ADMIN can mark the item as delivered."],
        [/^Yalnızca kendi deponuza ait veya deposu belirtilmemiş ilanları iptal edebilirsiniz\.$/,
            "You can only cancel listings that belong to your own warehouse or have no warehouse specified."],
        [/^Bu ilanı iptal etme yetkiniz yok\.$/, "You are not authorized to cancel this listing."],

        // Kullanıcı
        [/^Kullanıcı ekleme yetkiniz yok\.$/, "You are not authorized to add users."],
        [/^Bu kullanıcı adı zaten kullanılıyor: (.+)$/, "This username is already in use: $1"],
        [/^Depo yöneticileri yalnızca USER rolünde kullanıcı ekleyebilir\.$/, "Warehouse managers can only add users with the USER role."],
        [/^ADMIN rolündeki kullanıcı için depo seçimi zorunludur\.$/, "A warehouse must be selected for a user with the ADMIN role."],
        [/^Kullanıcı bulunamadı\.$/, "User not found."],
        [/^Kullanıcı bulunamadı: (.+)$/, "User not found: $1"],
        [/^Mevcut şifre hatalı\.$/, "The current password is incorrect."],
        [/^Kullanıcı bilgilerini yalnızca SUPER_ADMIN güncelleyebilir\.$/, "Only SUPER_ADMIN can update user information."],
        [/^Kullanıcı silme yetkiniz yok\.$/, "You are not authorized to delete users."],
        [/^Kendi hesabınızı silemezsiniz\.$/, "You cannot delete your own account."],
        [/^Yalnızca standart \(USER\) kullanıcıları silebilirsiniz\.$/, "You can only delete standard (USER) users."],
        [/^Kullanıcı listesini görüntüleme yetkiniz yok\.$/, "You are not authorized to view the user list."],

        // Bildirim
        [/^Bildirim bulunamadı: (.+)$/, "Notification not found: $1"],

        // Genel
        [/^Gecersiz veri girisi\.$/, "Invalid input."],

        // Doğrulama (@NotBlank, @Size ...) mesajları
        [/^Başlık zorunludur$/, "Title is required"],
        [/^Başlık en fazla (\d+) karakter olabilir$/, "Title can be at most $1 characters"],
        [/^Eşya betimlemesi\/özellikleri zorunludur$/, "Item description/features are required"],
        [/^Ticket tipi \(LOST veya FOUND\) seçilmelidir$/, "Record type (LOST or FOUND) must be selected"],
        [/^Olay tarihi zorunludur$/, "Date of incident is required"],
        [/^Kayıp\/bulunma tarihi gelecekte bir tarih olamaz$/, "The lost/found date cannot be in the future"],
        [/^Lokasyon bilgisi zorunludur$/, "Location is required"],
        [/^Kategori seçilmelidir$/, "A category must be selected"],
        [/^Kullanıcı adı zorunludur$/, "Username is required"],
        [/^Kullanıcı adı boş bırakılamaz$/, "Username cannot be blank"],
        [/^Kullanıcı adı en fazla (\d+) karakter olabilir$/, "Username can be at most $1 characters"],
        [/^Ad soyad zorunludur$/, "Full name is required"],
        [/^Ad soyad en fazla (\d+) karakter olabilir$/, "Full name can be at most $1 characters"],
        [/^Şifre zorunludur$/, "Password is required"],
        [/^Şifre boş bırakılamaz$/, "Password cannot be blank"],
        [/^Şifre en az (\d+) karakter olmalıdır$/, "Password must be at least $1 characters"],
        [/^Yeni şifre en az (\d+) karakter olmalıdır$/, "New password must be at least $1 characters"],
        [/^Kullanıcı rolü seçilmelidir$/, "A user role must be selected"],
        [/^Depo adı boş bırakılamaz$/, "Warehouse name cannot be blank"],
        [/^Depo adı en fazla (\d+) karakter olabilir$/, "Warehouse name can be at most $1 characters"],
        [/^Depo lokasyonu boş bırakılamaz$/, "Warehouse location cannot be blank"],
        [/^Lokasyon en fazla (\d+) karakter olabilir$/, "Location can be at most $1 characters"],
        [/^Adres en fazla (\d+) karakter olabilir$/, "Address can be at most $1 characters"],
        [/^Yeni durum bilgisi boş bırakılamaz$/, "New status cannot be blank"],
        [/^Kategori adı boş bırakılamaz$/, "Category name cannot be blank"],
        [/^Kategori adı en fazla (\d+) karakter olabilir$/, "Category name can be at most $1 characters"]
    ];

    function translateServerMessage(msg) {
        if (!msg || typeof msg !== "string" || lang !== "en") return msg;
        const trimmed = msg.trim();
        for (const [re, repl] of SERVER_PATTERNS) {
            if (re.test(trimmed)) return trimmed.replace(re, repl);
        }
        // "alanAdı: mesaj" biçimindeki doğrulama hataları
        const idx = trimmed.indexOf(": ");
        if (idx > 0) {
            const rest = trimmed.slice(idx + 2);
            for (const [re, repl] of SERVER_PATTERNS) {
                if (re.test(rest)) return trimmed.slice(0, idx + 2) + rest.replace(re, repl);
            }
        }
        return msg;
    }

    // ------------------------------------------------------------------
    // 3) Dil durumu ve t()
    // ------------------------------------------------------------------
    let lang = "tr";
    try {
        lang = localStorage.getItem("lang") === "en" ? "en" : "tr";
    } catch (ignored) { /* localStorage kullanılamıyor */ }

    function t(key, ...args) {
        let text = (lang === "en" && Object.prototype.hasOwnProperty.call(DICT, key)) ? DICT[key] : key;
        if (args.length) text = text.replace(/\{(\d+)\}/g, (m, i) => (args[i] !== undefined ? args[i] : m));
        return text;
    }

    function getLanguage() { return lang; }
    function getLocale() { return lang === "en" ? "en-US" : "tr-TR"; }

    // ------------------------------------------------------------------
    // 4) Sabit HTML'in çevrilmesi
    // ------------------------------------------------------------------
    // Veri (veritabanı / kullanıcı girdisi) basılan veya JS'in kendi çevirdiği alanlar çevrilmez.
    const SKIP_SELECTOR = [
        "script", "style", "dd",
        "#ticketsTableBody", "#myTicketsTableBody", "#usersTableBody", "#warehousesTableBody", "#categoriesTableBody",
        "#notifList", "#dashRecent", "#dashStatusLegend", "#dashWeek", "#matchLostList", "#matchFoundList", "#matchSummary",
        "#ticketModalTitle", "#userModalTitle", "#userFullName", "#userUsername", "#userRoleBadge", "#userAvatar",
        "#dashGreeting", "#pageTitle", "#pageSubtitle", "#toastAlert", "#todayChip", "#ticketCount",
        "#ticketModalError", "#userModalError", "#warehouseModalError", "#loginError",
        "#dashLostCaption", "#dashFoundCaption", "#dashResolvedCaption", "#dashClosedCaption",
        "#filterCategory", "#filterWarehouse", "#ticketCategory", "#ticketWarehouse",
        "#matchLostCategory", "#matchFoundCategory", "#newUserWarehouse",
        "#ticketEditCategory", "#userEditWarehouse", "#warehouseEditAdmin",
        "[data-i18n-skip]"
    ].join(",");

    const ATTRS = ["placeholder", "title", "aria-label", "alt"];
    const textState = new WeakMap(); // Text node -> { orig, shown }
    const attrState = new WeakMap(); // Element -> { attr: { orig, shown } }
    const htmlState = new WeakMap(); // Element -> { orig, shown }

    function normalize(s) { return s.replace(/\s+/g, " ").trim(); }

    function translateTextNode(node) {
        const st = textState.get(node);
        const current = node.nodeValue;
        const base = (st && current === st.shown) ? st.orig : current;
        const key = base.trim();
        if (!key || !Object.prototype.hasOwnProperty.call(DICT, key)) return;
        const shown = lang === "en" ? base.replace(key, DICT[key]) : base;
        textState.set(node, { orig: base, shown });
        if (node.nodeValue !== shown) node.nodeValue = shown;
    }

    function translateAttrs(el) {
        let states = attrState.get(el);
        for (const attr of ATTRS) {
            if (!el.hasAttribute(attr)) continue;
            const current = el.getAttribute(attr);
            const st = states && states[attr];
            const base = (st && current === st.shown) ? st.orig : current;
            const key = base.trim();
            if (!key || !Object.prototype.hasOwnProperty.call(DICT, key)) continue;
            const shown = lang === "en" ? DICT[key] : base;
            if (!states) { states = {}; attrState.set(el, states); }
            states[attr] = { orig: base, shown };
            if (current !== shown) el.setAttribute(attr, shown);
        }
    }

    function translateHtmlEl(el) {
        const st = htmlState.get(el);
        const current = el.innerHTML;
        const base = (st && current === st.shown) ? st.orig : current;
        const key = normalize(base);
        if (!Object.prototype.hasOwnProperty.call(DICT, key)) return;
        const shown = lang === "en" ? DICT[key] : base;
        htmlState.set(el, { orig: base, shown });
        if (el.innerHTML !== shown) el.innerHTML = shown;
    }

    function translateDom(root) {
        root = root || document.body;

        // 1) data-i18n-html: içinde <b> gibi etiketler olan metinler (innerHTML anahtardır)
        root.querySelectorAll("[data-i18n-html]").forEach(translateHtmlEl);

        // 2) Metin düğümleri
        const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT, {
            acceptNode(node) {
                const parent = node.parentElement;
                if (!parent) return NodeFilter.FILTER_REJECT;
                if (parent.closest(SKIP_SELECTOR) || parent.closest("[data-i18n-html]")) return NodeFilter.FILTER_REJECT;
                return NodeFilter.FILTER_ACCEPT;
            }
        });
        const nodes = [];
        while (walker.nextNode()) nodes.push(walker.currentNode);
        nodes.forEach(translateTextNode);

        // 3) Öznitelikler (placeholder, title, aria-label, alt)
        const sel = ATTRS.map(a => `[${a}]`).join(",");
        root.querySelectorAll(sel).forEach(el => {
            if (!el.closest(SKIP_SELECTOR)) translateAttrs(el);
        });
    }

    function translateTitle() {
        const st = textState.get(document.head);
        const current = document.title;
        const base = (st && current === st.shown) ? st.orig : current;
        if (!Object.prototype.hasOwnProperty.call(DICT, base)) return;
        const shown = lang === "en" ? DICT[base] : base;
        textState.set(document.head, { orig: base, shown });
        document.title = shown;
    }

    // ------------------------------------------------------------------
    // 5) Dil değiştirme
    // ------------------------------------------------------------------
    function updateSwitchButtons() {
        document.querySelectorAll("[data-lang-btn]").forEach(btn => {
            const active = btn.getAttribute("data-lang-btn") === lang;
            btn.classList.toggle("active", active);
            btn.setAttribute("aria-pressed", String(active));
        });
    }

    function applyLanguage() {
        document.documentElement.lang = lang;
        translateTitle();
        translateDom(document.body);
        updateSwitchButtons();
    }

    function setLanguage(newLang) {
        newLang = newLang === "en" ? "en" : "tr";
        if (newLang === lang) return;
        lang = newLang;
        try { localStorage.setItem("lang", lang); } catch (ignored) { /* yok say */ }
        applyLanguage();
        // Sayfa (app.js / login.html) dinamik içeriğini yeniden çizebilsin
        if (typeof window.onLanguageChanged === "function") window.onLanguageChanged(lang);
    }

    // Dışa aç
    window.tl = t;
    window.getLanguage = getLanguage;
    window.getLocale = getLocale;
    window.setLanguage = setLanguage;
    window.translateServerMessage = translateServerMessage;

    // İlk yüklemede (app.js'in DOMContentLoaded işleyicisinden önce çalışır)
    document.addEventListener("DOMContentLoaded", applyLanguage);
})();
