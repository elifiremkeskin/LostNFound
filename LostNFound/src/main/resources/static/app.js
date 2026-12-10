const API_BASE = "http://localhost:8080/api";
const token = localStorage.getItem("jwt_token");
const currentUser = JSON.parse(localStorage.getItem("user_info") || "null");

// Oturum yoksa login sayfasına yönlendir
if (!token || !currentUser) {
    window.location.href = "login.html";
}

// Ortak Fetch Yardımcısı (JWT Header otomatik eklenir)
async function apiFetch(endpoint, options = {}) {
    const headers = {
        "Content-Type": "application/json",
        "Authorization": `Bearer ${token}`,
        ...(options.headers || {})
    };

    const response = await fetch(`${API_BASE}${endpoint}`, { ...options, headers });

    if (response.status === 401 || response.status === 403) {
        if (response.status === 401) {
            logout();
        }
        throw new Error(tl("Bu işlem için yetkiniz bulunmuyor."));
    }

    if (response.status === 204) return null;

    const data = await response.json();
    if (!response.ok) {
        throw new Error(translateServerMessage(data.message || data.error) || tl("İşlem sırasında bir hata oluştu."));
    }
    return data;
}

function logout() {
    localStorage.removeItem("jwt_token");
    localStorage.removeItem("user_info");
    window.location.href = "login.html";
}

function showToast(message, isError = false) {
    const toast = document.getElementById("toastAlert");
    toast.textContent = message;
    toast.className = `mx-8 mt-4 p-3.5 rounded-lg text-sm font-medium border ${
        isError
            ? "bg-red-50 text-red-700 border-red-300"
            : "bg-emerald-50 text-emerald-800 border-emerald-300"
    }`;
    toast.classList.remove("hidden");
    setTimeout(() => toast.classList.add("hidden"), 4000);
}

function refreshTodayChip() {
    document.getElementById("todayChip").textContent =
        new Date().toLocaleDateString(getLocale(), { weekday: "long", day: "numeric", month: "long", year: "numeric" });
}

// Veri (kategori/depo) içeren açılır listelerin ilk ("Tümü / Seçilmedi") seçeneğini dile göre günceller.
// Listeler yeniden kurulmadığı için kullanıcının seçimleri / yarım kalan formlar bozulmaz.
function relabelPlaceholderOptions() {
    const placeholders = {
        filterCategory: "Tüm Kategoriler", matchLostCategory: "Tüm Kategoriler", matchFoundCategory: "Tüm Kategoriler",
        filterWarehouse: "Tüm Depolar", ticketWarehouse: "Depo Seçilmedi", newUserWarehouse: "Bağlı Depo Seçin"
    };
    Object.entries(placeholders).forEach(([id, key]) => {
        const first = document.getElementById(id)?.options[0];
        if (first && first.value === "") first.textContent = tl(key);
    });
}

// Dil değiştirildiğinde (i18n.js tarafından çağrılır) dinamik içerikleri yeniden çizer
function onLanguageChanged() {
    refreshTodayChip();
    relabelPlaceholderOptions();
    closeTicketModal();
    closeUserModal();
    closeWarehouseModal();
    if (!document.getElementById("notifPanel").classList.contains("hidden")) loadNotifications();
    if (currentSection) switchSection(currentSection);
}
window.onLanguageChanged = onLanguageChanged;

// Sayfa İlk Açıldığında Rol Bazlı Arayüzü Hazırla
document.addEventListener("DOMContentLoaded", async () => {
    document.getElementById("userFullName").textContent = currentUser.fullName;
    document.getElementById("userUsername").textContent = `@${currentUser.username}`;
    document.getElementById("userRoleBadge").textContent = currentUser.role;
    document.getElementById("userAvatar").textContent = (currentUser.fullName || "?").trim().charAt(0).toUpperCase();
    refreshTodayChip();
    relabelPlaceholderOptions();

    // Rol Bazlı Menü ve Alan Renderlama
    if (currentUser.role === "ADMIN" || currentUser.role === "SUPER_ADMIN") {
        document.getElementById("adminMenuGroup").classList.remove("hidden");
        document.getElementById("dashboardNavWrap").classList.remove("hidden");
        document.getElementById("externalContactWrapper").classList.remove("hidden");
    }

    if (currentUser.role === "ADMIN") {
        // Depo admini sadece USER oluşturabilir
        document.getElementById("adminRoleOption").remove();
    }

    if (currentUser.role === "SUPER_ADMIN") {
        document.getElementById("superAdminMenuGroup").classList.remove("hidden");
    }

    await loadInitialDropdowns();
    // Bildirim sayacı: açılışta ve her 30 saniyede bir yenilenir
    refreshNotificationCount();
    setInterval(refreshNotificationCount, 30000);

    // ADMIN ve SUPER_ADMIN genel bakış ekranıyla açılır, diğerleri kayıt listesiyle
    switchSection(currentUser.role === "USER" ? "tickets-list" : "dashboard");
});

// Sol Menüden Sayfalar Arası Geçiş
const PAGE_META = {
    "dashboard": ["Genel Bakış", "Kayıp eşya sisteminin güncel özeti"],
    "tickets-list": ["Tüm Kayıtlar & Arama", "Sistemdeki tüm kayıp ve bulunan eşya kayıtları"],
    "ticket-create": ["Yeni İlan Oluştur", "Kayıp veya bulunan bir eşya için yeni kayıt açın"],
    "my-tickets": ["Benim İlanlarım", "Sizin açtığınız kayıtlar"],
    "match-tickets": ["Eşya Eşleştirme", "Kayıp ve bulunan kayıtları birbirine bağlayın"],
    "users-manage": ["Kullanıcı Yönetimi", "Sistem kullanıcılarını görüntüleyin ve yönetin"],
    "warehouses-manage": ["Depo / Şube Yönetimi", "Emanet depolarını ve yöneticilerini yönetin"],
    "categories-manage": ["Kategori Yönetimi", "Eşya kategorilerini yönetin"],
    "profile": ["Profilim", "Hesap bilgilerinizi görüntüleyin ve güncelleyin"]
};

let currentSection = null;

function switchSection(sectionKey) {
    currentSection = sectionKey;
    document.querySelectorAll(".app-section").forEach(sec => sec.classList.add("hidden"));
    document.getElementById(`section-${sectionKey}`).classList.remove("hidden");

    document.querySelectorAll(".nav-item").forEach(btn => btn.classList.remove("active"));
    const activeBtn = document.querySelector(`.nav-item[data-target="${sectionKey}"]`);
    if (activeBtn) {
        activeBtn.classList.add("active");
    }
    const meta = PAGE_META[sectionKey];
    if (meta) {
        document.getElementById("pageTitle").textContent = tl(meta[0]);
        document.getElementById("pageSubtitle").textContent = tl(meta[1]);
    }
    window.scrollTo({ top: 0 });

    // Seçilen sayfanın verilerini yükle
    if (sectionKey === "dashboard") loadDashboard();
    if (sectionKey === "tickets-list") loadTickets();
    if (sectionKey === "my-tickets") loadMyTickets();
    if (sectionKey === "match-tickets") { resetMatchSelection(); loadMatchLists(); }
    if (sectionKey === "users-manage") loadUsers();
    if (sectionKey === "warehouses-manage") loadWarehousesTable();
    if (sectionKey === "categories-manage") loadCategoriesTable();
    if (sectionKey === "profile") loadProfile();
}

// --- Bildirimler ---
const NOTIF_STYLES = {
    MATCH_LOST: ["bg-pink-100 text-pink-700", "Eşleşme"],
    MATCH_FOUND: ["bg-sky-100 text-sky-800", "Eşleşme"],
    HANDOVER_LOST: ["bg-emerald-100 text-emerald-800", "Teslim"],
    HANDOVER_FOUND: ["bg-emerald-100 text-emerald-800", "Teslim"]
};

function setNotificationBadge(count) {
    const badge = document.getElementById("notifBadge");
    badge.textContent = count > 99 ? "99+" : count;
    badge.classList.toggle("hidden", !count);
}

async function refreshNotificationCount() {
    try {
        const res = await apiFetch("/notifications/unread-count");
        setNotificationBadge(res.count);
    } catch (err) {
        // sayaç sessizce yenilenir; hata kullanıcıya gösterilmez
    }
}

function formatNotifTime(value) {
    return value ? new Date(value).toLocaleString(getLocale(), { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" }) : "";
}

async function loadNotifications() {
    const list = document.getElementById("notifList");
    try {
        const items = await apiFetch("/notifications");
        list.innerHTML = items.map(n => {
            const [cls, label] = NOTIF_STYLES[n.type] || ["bg-slate-100 text-slate-700", "Bildirim"];
            return `
                <button type="button" onclick="markNotificationRead(${n.id})"
                        class="w-full text-left px-4 py-3.5 hover:bg-slate-50 transition flex gap-3 ${n.read ? "" : "bg-sky-50/60"}">
                    <span class="mt-1.5 w-2 h-2 rounded-full shrink-0 ${n.read ? "bg-transparent" : "bg-pink-500"}"></span>
                    <span class="min-w-0 flex-1">
                        <span class="flex items-center justify-between gap-2">
                            <span class="px-2 py-0.5 text-[10px] font-semibold rounded-full ${cls}">${escapeHtml(tl(label))}</span>
                            <span class="text-[11px] text-slate-400 shrink-0">${escapeHtml(formatNotifTime(n.createdAt))}</span>
                        </span>
                        <span class="block text-sm font-semibold text-slate-800 mt-1">${escapeHtml(n.title)}</span>
                        <span class="block text-xs text-slate-600 mt-0.5">${escapeHtml(n.message)}</span>
                    </span>
                </button>`;
        }).join("") || `<div class="py-10 text-center text-sm text-slate-400">${tl("Henüz bildiriminiz yok.")}</div>`;
    } catch (err) {
        list.innerHTML = `<div class="py-8 text-center text-sm text-red-600">${escapeHtml(err.message)}</div>`;
    }
}

function toggleNotifications() {
    const panel = document.getElementById("notifPanel");
    const opening = panel.classList.contains("hidden");
    panel.classList.toggle("hidden");
    if (opening) loadNotifications();
}

async function markNotificationRead(id) {
    try {
        await apiFetch(`/notifications/${id}/read`, { method: "PATCH" });
        await loadNotifications();
        refreshNotificationCount();
    } catch (err) {
        showToast(err.message, true);
    }
}

async function markAllNotificationsRead() {
    try {
        await apiFetch("/notifications/read-all", { method: "PATCH" });
        await loadNotifications();
        setNotificationBadge(0);
    } catch (err) {
        showToast(err.message, true);
    }
}

// Panelin dışına tıklayınca veya Escape ile kapat
document.addEventListener("click", (e) => {
    const wrap = document.getElementById("notifWrap");
    if (wrap && !wrap.contains(e.target)) document.getElementById("notifPanel").classList.add("hidden");
});
document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") document.getElementById("notifPanel").classList.add("hidden");
});

// --- Profilim ---
function openProfile() {
    switchSection("profile");
}

async function loadProfile() {
    document.getElementById("profileUsername").textContent = currentUser.username;
    document.getElementById("profileRole").textContent = currentUser.role;
    document.getElementById("profileFullName").value = currentUser.fullName;
    ["profileCurrentPassword", "profileNewPassword", "profileNewPassword2"]
        .forEach(id => { document.getElementById(id).value = ""; });

    const whRow = document.getElementById("profileWarehouseRow");
    whRow.classList.add("hidden");
    document.getElementById("profileWarehouseAddressRow").classList.add("hidden");
    if (currentUser.role === "ADMIN" && currentUser.warehouseId) {
        try {
            const list = await apiFetch("/warehouses");
            const w = list.find(x => x.id === currentUser.warehouseId);
            if (w) {
                document.getElementById("profileWarehouse").textContent = `${w.name} (${w.location})`;
                whRow.classList.remove("hidden");
                document.getElementById("profileWarehouseAddress").textContent = w.address || "";
                document.getElementById("profileWarehouseAddressRow").classList.toggle("hidden", !w.address);
            }
        } catch (err) {
            console.error(err);
        }
    }
}

document.getElementById("profileForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const newPassword = document.getElementById("profileNewPassword").value;
    const newPassword2 = document.getElementById("profileNewPassword2").value;
    const currentPassword = document.getElementById("profileCurrentPassword").value;

    if (newPassword !== newPassword2) {
        showToast(tl("Yeni şifreler birbiriyle eşleşmiyor."), true);
        return;
    }
    if (newPassword && !currentPassword) {
        showToast(tl("Şifre değiştirmek için mevcut şifrenizi girmelisiniz."), true);
        return;
    }

    try {
        const updated = await apiFetch("/users/me", {
            method: "PUT",
            body: JSON.stringify({
                fullName: document.getElementById("profileFullName").value.trim(),
                currentPassword: currentPassword || null,
                newPassword: newPassword || null
            })
        });
        // Oturum bilgisini ve kenar çubuğunu güncelle (token kullanıcı adına bağlı olduğundan geçerli kalır)
        currentUser.fullName = updated.fullName;
        localStorage.setItem("user_info", JSON.stringify(currentUser));
        document.getElementById("userFullName").textContent = currentUser.fullName;
        ["profileCurrentPassword", "profileNewPassword", "profileNewPassword2"]
            .forEach(id => { document.getElementById(id).value = ""; });
        showToast(tl("Profil bilgileriniz güncellendi."));
    } catch (err) {
        showToast(err.message, true);
    }
});

// Kategori ve Depo Seçim Kutularını Doldur
async function loadInitialDropdowns() {
    try {
        const categories = await apiFetch("/categories");
        const filterCat = document.getElementById("filterCategory");
        const ticketCat = document.getElementById("ticketCategory");

        filterCat.innerHTML = `<option value="">${tl("Tüm Kategoriler")}</option>`;
        ticketCat.innerHTML = "";

        categories.forEach(c => {
            filterCat.innerHTML += `<option value="${c.id}">${c.name}</option>`;
            ticketCat.innerHTML += `<option value="${c.id}">${c.name}</option>`;
        });

        // Eşleştirme sayfasındaki kategori filtreleri
        ["matchLostCategory", "matchFoundCategory"].forEach(id => {
            document.getElementById(id).innerHTML = `<option value="">${tl("Tüm Kategoriler")}</option>` +
                categories.map(c => `<option value="${c.id}">${c.name}</option>`).join("");
        });

        const warehouses = await apiFetch("/warehouses");
        const ticketWh = document.getElementById("ticketWarehouse");
        const userWh = document.getElementById("newUserWarehouse");

        // Kayıt filtresindeki depo listesi (yalnızca erişilebilir depolar gelir)
        const filterWh = document.getElementById("filterWarehouse");
        const selectedFilterWh = filterWh.value;
        filterWh.innerHTML = `<option value="">${tl("Tüm Depolar")}</option>` +
            warehouses.map(w => `<option value="${w.id}">${escapeHtml(w.name)}</option>`).join("");
        filterWh.value = selectedFilterWh;

        ticketWh.innerHTML = `<option value="">${tl("Depo Seçilmedi")}</option>`;
        userWh.innerHTML = `<option value="">${tl("Bağlı Depo Seçin")}</option>`;

        warehouses.forEach(w => {
            ticketWh.innerHTML += `<option value="${w.id}">${w.name} (${w.location})</option>`;
            userWh.innerHTML += `<option value="${w.id}">${w.name}</option>`;
        });

        applyDefaultWarehouse();
    } catch (err) {
        console.error(err);
    }
}

// Depo yöneticisi (ADMIN) ise kendi deposunu otomatik seç ve kilitle
function applyDefaultWarehouse() {
    if (currentUser.role === "ADMIN" && currentUser.warehouseId) {
        const ticketWh = document.getElementById("ticketWarehouse");
        ticketWh.value = currentUser.warehouseId;
        ticketWh.disabled = true;
    }
}

// 1. TÜM KAYITLARI LİSTELE
let ticketsCache = {};
let modalTicketId = null;

const STATUS_LABELS = { OPEN: "Açık", MATCHED: "Eşleşti", RESOLVED: "Teslim Edildi", CLOSED: "İptal / Kapatıldı" };
const STATUS_CLASSES = {
    OPEN: "bg-slate-100 text-slate-700",
    MATCHED: "bg-blue-100 text-blue-900",
    RESOLVED: "bg-emerald-100 text-emerald-800",
    CLOSED: "bg-red-100 text-red-700"
};

function typeBadge(type) {
    return type === "LOST"
        ? `<span class="px-2.5 py-1 text-xs font-semibold rounded-full bg-pink-100 text-pink-700">${tl("KAYIP")}</span>`
        : `<span class="px-2.5 py-1 text-xs font-semibold rounded-full bg-sky-100 text-sky-800">${tl("BULUNAN")}</span>`;
}

function statusBadge(status) {
    return `<span class="px-2.5 py-1 text-xs font-semibold rounded-full ${STATUS_CLASSES[status] || "bg-slate-100 text-slate-700"}">${STATUS_LABELS[status] ? tl(STATUS_LABELS[status]) : escapeHtml(status)}</span>`;
}

// Bir kayıt işleminden sonra görünür ekranı yeniler
function refreshAfterTicketChange() {
    const dash = document.getElementById("section-dashboard");
    const mine = document.getElementById("section-my-tickets");
    if (dash && !dash.classList.contains("hidden")) loadDashboard();
    else if (mine && !mine.classList.contains("hidden")) loadMyTickets();
    else loadTickets();
}

const TICKETS_PAGE_SIZE = 10;
let ticketListLimit = TICKETS_PAGE_SIZE;

// "Daha Fazla Yükle": limiti 10 artırıp aynı filtrelerle yeniden getirir
function loadMoreTickets() {
    return loadTickets(ticketListLimit + TICKETS_PAGE_SIZE);
}

async function loadTickets(limit = TICKETS_PAGE_SIZE) {
    // Filtre/arama/yenileme çağrıları ilk 10 kayda döner; yalnızca loadMoreTickets limiti büyütür
    ticketListLimit = (typeof limit === "number" && limit >= TICKETS_PAGE_SIZE) ? limit : TICKETS_PAGE_SIZE;
    const keyword = document.getElementById("filterKeyword").value;
    const type = document.getElementById("filterType").value;
    const status = document.getElementById("filterStatus").value;
    const categoryId = document.getElementById("filterCategory").value;
    const warehouseId = document.getElementById("filterWarehouse").value;
    const startDate = document.getElementById("filterStartDate").value;
    const endDate = document.getElementById("filterEndDate").value;

    if (startDate && endDate && startDate > endDate) {
        showToast(tl("Başlangıç tarihi, bitiş tarihinden sonra olamaz."), true);
        return;
    }

    const params = new URLSearchParams();
    if (keyword) params.append("keyword", keyword);
    if (type) params.append("type", type);
    if (status) params.append("status", status);
    if (categoryId) params.append("categoryId", categoryId);
    if (warehouseId) params.append("warehouseId", warehouseId);
    if (startDate) params.append("startDate", startDate);
    if (endDate) params.append("endDate", endDate);
    // Bir fazla isteyerek "daha fazla kayıt var mı" bilgisi ayrıca sorgu gerektirmeden anlaşılır
    params.append("limit", ticketListLimit + 1);

    try {
        const fetched = await apiFetch(`/tickets?${params.toString()}`);
        const hasMore = fetched.length > ticketListLimit;
        const tickets = hasMore ? fetched.slice(0, ticketListLimit) : fetched;
        ticketsCache = {};
        tickets.forEach(t => { ticketsCache[t.id] = t; });
        const tbody = document.getElementById("ticketsTableBody");
        document.getElementById("ticketCount").textContent = tl("{0} kayıt", `${tickets.length}${hasMore ? "+" : ""}`);
        document.getElementById("loadMoreWrap").classList.toggle("hidden", !hasMore);
        tbody.innerHTML = tickets.map(t => `
            <tr class="hover:bg-sky-50/60 cursor-pointer" onclick="openTicketModal(${t.id})">
                <td class="py-4 px-5 font-mono text-xs text-slate-400">#${t.id}</td>
                <td class="py-4 px-4">${typeBadge(t.type)}</td>
                <td class="py-4 px-4 max-w-xs">
                    <div class="font-semibold text-slate-800 truncate">${escapeHtml(t.title)}</div>
                    <div class="text-xs text-slate-500 truncate">${escapeHtml(t.description)}</div>
                </td>
                <td class="py-4 px-4 text-slate-600">${escapeHtml(t.categoryName || "-")}</td>
                <td class="py-4 px-4 text-xs text-slate-600">
                    <div>${escapeHtml(t.location)}</div>
                    <div class="text-blue-800 font-medium">${escapeHtml(t.warehouseName || "")}</div>
                </td>
                <td class="py-4 px-4 text-xs text-slate-500 whitespace-nowrap">${escapeHtml(t.eventDate)}</td>
                <td class="py-4 px-4">${statusBadge(t.status)}</td>
                <td class="py-4 px-5 text-right">
                    <span class="inline-block text-xs font-semibold text-blue-900 bg-sky-100 hover:bg-sky-200 px-3 py-1.5 rounded-lg">${tl("Detay ›")}</span>
                </td>
            </tr>
        `).join("") || `<tr><td colspan="8" class="py-14 text-center">
                <div class="text-slate-400 text-sm">${tl("Filtrelere uygun kayıt bulunamadı.")}</div>
                <div class="text-xs text-slate-400 mt-1">${tl("Filtreleri değiştirmeyi veya temizlemeyi deneyin.")}</div>
            </td></tr>`;
    } catch (err) {
        showToast(err.message, true);
    }
}

// --- Kayıt Detay Penceresi ---
// Yetki kararları backend'dedir: butonlar gösterilir, backend reddederse hata mesajı pencerede gösterilir.
function openTicketModal(id) {
    const t = ticketsCache[id];
    if (!t) return;
    modalTicketId = id;

    const statusLabels = { OPEN: tl("Açık"), MATCHED: tl("Eşleşti"), RESOLVED: tl("Teslim Edildi"), CLOSED: tl("Kapatıldı") };
    const setText = (elId, value) => { document.getElementById(elId).textContent = value || "-"; };
    const fmtDateTime = v => v ? v.replace("T", " ").substring(0, 16) : "-";

    document.getElementById("ticketModalError").classList.add("hidden");
    document.getElementById("ticketViewPanel").classList.remove("hidden");
    document.getElementById("ticketEditForm").classList.add("hidden");
    setText("ticketModalTitle", t.title);
    setText("ticketViewId", "#" + t.id);
    setText("ticketViewType", t.type === "LOST" ? tl("Kayıp (LOST)") : tl("Bulunan (FOUND)"));
    setText("ticketViewStatus", `${statusLabels[t.status] || t.status} (${t.status})`);
    setText("ticketViewDescription", t.description);
    setText("ticketViewCategory", t.categoryName);
    setText("ticketViewLocation", t.location);
    setText("ticketViewDate", t.eventDate);
    setText("ticketViewWarehouse", t.warehouseName);
    // Depo adresi yalnızca depo atanmışsa ve adres girilmişse gösterilir
    setText("ticketViewWarehouseAddress", t.warehouseAddress);
    document.getElementById("ticketViewWarehouseAddressRow").classList.toggle("hidden", !t.warehouseAddress);
    setText("ticketViewCreatedBy", t.createdByFullName);
    setText("ticketViewContact", t.externalContactInfo);
    setText("ticketViewMatched", t.matchedTicketId ? "#" + t.matchedTicketId : null);
    setText("ticketViewCreatedAt", fmtDateTime(t.createdAt));

    // Görsel varsa gösterilir (updatedAt, görsel değiştiğinde tarayıcı önbelleğini atlamak için eklenir)
    const imgWrap = document.getElementById("ticketViewImageWrap");
    const img = document.getElementById("ticketViewImage");
    if (t.hasImage) {
        img.src = `${API_BASE}/tickets/${t.id}/image?v=${encodeURIComponent(t.updatedAt || "")}`;
        imgWrap.classList.remove("hidden");
    } else {
        img.removeAttribute("src");
        imgWrap.classList.add("hidden");
    }

    // Teslim Et: yalnızca MATCHED durumunda ve yalnızca teslimden sorumlu depo yöneticisine / SUPER_ADMIN'e gösterilir (USER'a gösterilmez).
    // Asıl yetki kontrolü backend'dedir.
    document.getElementById("ticketResolveBtn").classList.toggle("hidden", !canResolveTicket(t));

    // İptal Et: kayıt silinmez, durumu CLOSED olur (asıl yetki kontrolü backend'de yapılır)
    document.getElementById("ticketCancelBtn").classList.toggle("hidden", !canCancelTicket(t));

    // Düzenle yalnızca kendi ilanı ve OPEN durumunda gösterilir (asıl kontrol backend'de yapılır)
    document.getElementById("ticketEditBtn").classList.toggle("hidden", !canEditTicket(t));

    // Silme yetkisi olmayan kullanıcı için buton devre dışı bırakılır (asıl kontrol backend'de yapılır)
    const deleteBtn = document.getElementById("ticketDeleteBtn");
    const allowed = canDeleteTicket(t);
    deleteBtn.disabled = !allowed;
    deleteBtn.title = allowed ? "" : tl("Bu ilanı silme yetkiniz yok");
    document.getElementById("ticketModal").classList.remove("hidden");
}

function closeTicketModal() {
    document.getElementById("ticketModal").classList.add("hidden");
    modalTicketId = null;
}

function showTicketModalError(message) {
    const box = document.getElementById("ticketModalError");
    box.textContent = message;
    box.classList.remove("hidden");
}

// Arayüz ipucu: backend'deki silme kuralını yansıtır (ilan sahibi, ilanın deposunun ADMIN'i veya SUPER_ADMIN).
// Güvenlik kararı yine backend'dedir; bu kontrol yalnızca yetkisiz butonu pasif göstermek içindir.
function canDeleteTicket(t) {
    if (currentUser.role === "SUPER_ADMIN") return true;
    if (t.createdById === currentUser.userId) return true;
    return currentUser.role === "ADMIN" && t.warehouseId != null && t.warehouseId === currentUser.warehouseId;
}

// Arayüz ipucu: backend'deki teslim kuralını yansıtır. Teslimden sorumlu depo (handoverWarehouseId) backend'den gelir:
// FOUND kaydının deposu, yoksa LOST kaydının deposu, yoksa eşleştirmeyi yapan yöneticinin deposu.
function canResolveTicket(t) {
    if (t.status !== "MATCHED") return false;
    if (currentUser.role === "SUPER_ADMIN") return true;
    return currentUser.role === "ADMIN" && t.handoverWarehouseId != null && t.handoverWarehouseId === currentUser.warehouseId;
}

// Arayüz ipucu: backend'deki iptal kuralını yansıtır. SUPER_ADMIN, ilan sahibi veya ADMIN
// (yalnızca kendi deposuna bağlı ya da hiçbir depoya bağlı olmayan ilanlar için) OPEN/MATCHED kaydı iptal edebilir.
function canCancelTicket(t) {
    if (t.status !== "OPEN" && t.status !== "MATCHED") return false;
    if (currentUser.role === "SUPER_ADMIN") return true;
    if (t.createdById === currentUser.userId) return true;
    return currentUser.role === "ADMIN" && (t.warehouseId == null || t.warehouseId === currentUser.warehouseId);
}

// --- İlan düzenleme (mevcut detay penceresinin düzenleme modu) ---
function canEditTicket(t) {
    return t.createdById === currentUser.userId && t.status === "OPEN";
}

function startTicketEdit() {
    const t = ticketsCache[modalTicketId];
    if (!t || !canEditTicket(t)) return;

    // Kategori listesi, ilan oluşturma formundaki mevcut listeden kopyalanır
    const catSelect = document.getElementById("ticketEditCategory");
    catSelect.innerHTML = document.getElementById("ticketCategory").innerHTML;
    catSelect.value = String(t.categoryId);

    document.getElementById("ticketEditTitle").value = t.title;
    document.getElementById("ticketEditDescription").value = t.description;
    document.getElementById("ticketEditDate").value = t.eventDate;
    document.getElementById("ticketEditLocation").value = t.location;
    document.getElementById("ticketEditContact").value = t.externalContactInfo || "";
    document.getElementById("ticketEditContactWrap").classList.toggle("hidden", currentUser.role === "USER");
    document.getElementById("ticketEditImage").value = "";

    document.getElementById("ticketModalError").classList.add("hidden");
    document.getElementById("ticketViewPanel").classList.add("hidden");
    document.getElementById("ticketEditForm").classList.remove("hidden");
}

function cancelTicketEdit() {
    openTicketModal(modalTicketId);
}

document.getElementById("ticketEditForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!modalTicketId) return;

    const imageFile = document.getElementById("ticketEditImage").files[0] || null;
    if (imageFile && (!ALLOWED_IMAGE_TYPES.includes(imageFile.type) || imageFile.size > MAX_IMAGE_BYTES)) {
        showTicketModalError(tl("Görsel JPEG, PNG, GIF veya WEBP olmalı ve en fazla 5 MB olabilir."));
        return;
    }

    const contact = document.getElementById("ticketEditContact").value.trim();
    const body = {
        title: document.getElementById("ticketEditTitle").value.trim(),
        description: document.getElementById("ticketEditDescription").value.trim(),
        eventDate: document.getElementById("ticketEditDate").value,
        location: document.getElementById("ticketEditLocation").value.trim(),
        categoryId: Number(document.getElementById("ticketEditCategory").value),
        externalContactInfo: contact || null
    };

    try {
        await apiFetch(`/tickets/${modalTicketId}`, { method: "PUT", body: JSON.stringify(body) });

        // Yeni görsel seçildiyse, mevcut yükleme uç noktası kullanılır
        let imageError = null;
        if (imageFile) {
            try {
                await uploadTicketImage(modalTicketId, imageFile);
            } catch (err) {
                imageError = err.message;
            }
        }

        closeTicketModal();
        if (imageError) showToast(tl("İlan güncellendi ancak görsel yüklenemedi: {0}", imageError), true);
        else showToast(tl("İlan güncellendi."));
        refreshAfterTicketChange();
    } catch (err) {
        showTicketModalError(err.message);
    }
});

async function modalDeleteTicket() {
    if (!modalTicketId || !canDeleteTicket(ticketsCache[modalTicketId] || {}) || !confirm(tl("Bu ilanı silmek istediğinize emin misiniz?"))) return;
    try {
        await apiFetch(`/tickets/${modalTicketId}`, { method: "DELETE" });
        closeTicketModal();
        showToast(tl("Kayıt sistemden kaldırıldı (Soft Delete)."));
        refreshAfterTicketChange();
    } catch (err) {
        showTicketModalError(err.message);
    }
}

async function modalCancelTicket() {
    const t = ticketsCache[modalTicketId];
    if (!t || !canCancelTicket(t)) return;

    let message = tl("Bu ilanı iptal etmek istediğinize emin misiniz? İlan silinmez, durumu Kapatıldı (CLOSED) olur ve görüntülenmeye devam eder.");
    if (t.status === "MATCHED") {
        message += " " + tl("Eşleşmiş bir ilan olduğu için karşı taraftaki ilan tekrar OPEN durumuna döner.");
    }
    if (!confirm(message)) return;

    try {
        await apiFetch(`/tickets/${modalTicketId}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status: "CLOSED" })
        });
        closeTicketModal();
        showToast(tl("İlan iptal edildi."));
        refreshAfterTicketChange();
    } catch (err) {
        showTicketModalError(err.message);
    }
}

async function modalResolveTicket() {
    if (!modalTicketId || !canResolveTicket(ticketsCache[modalTicketId] || {})) return;
    try {
        await apiFetch(`/tickets/${modalTicketId}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status: "RESOLVED" })
        });
        closeTicketModal();
        showToast(tl("Eşya teslim edildi olarak işaretlendi."));
        refreshAfterTicketChange();
    } catch (err) {
        showTicketModalError(err.message);
    }
}

document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") { closeTicketModal(); closeUserModal(); closeWarehouseModal(); }
});

// --- Genel Bakış (Dashboard) ---
// Sayılar mevcut GET /tickets sonucundan hesaplanır; backend'e yeni bir kural eklenmemiştir.
async function loadDashboard() {
    document.getElementById("dashGreeting").textContent = tl("Merhaba, {0}", (currentUser.fullName || "").split(" ")[0]);
    try {
        const tickets = await apiFetch("/tickets");
        ticketsCache = {};
        tickets.forEach(t => { ticketsCache[t.id] = t; });

        const total = tickets.length;
        const count = fn => tickets.filter(fn).length;
        const pct = n => total ? Math.round((n / total) * 100) : 0;

        const stats = {
            dashLost: count(t => t.type === "LOST"),
            dashFound: count(t => t.type === "FOUND"),
            dashResolved: count(t => t.status === "RESOLVED"),
            dashClosed: count(t => t.status === "CLOSED")
        };
        const captions = {
            dashLost: "Kayıp bildirimi", dashFound: "Bulunan eşya kaydı",
            dashResolved: "Sahibine teslim edildi", dashClosed: "İptal edilen / kapatılan"
        };
        Object.entries(stats).forEach(([id, n]) => {
            document.getElementById(`${id}Count`).textContent = n;
            document.getElementById(`${id}Bar`).style.width = `${pct(n)}%`;
            document.getElementById(`${id}Caption`).textContent = tl("{0} · %{1}", tl(captions[id]), pct(n));
        });

        // Durum dağılımı
        const statusDefs = [
            ["OPEN", "bg-slate-400"], ["MATCHED", "bg-blue-500"],
            ["RESOLVED", "bg-emerald-500"], ["CLOSED", "bg-red-400"]
        ];
        document.getElementById("dashStatusBar").innerHTML = statusDefs.map(([st, color]) => {
            const n = count(t => t.status === st);
            return n ? `<div class="${color} h-full" style="width:${pct(n)}%" title="${tl(STATUS_LABELS[st])}: ${n}"></div>` : "";
        }).join("");
        document.getElementById("dashStatusLegend").innerHTML = statusDefs.map(([st, color]) => `
            <div class="flex items-center justify-between">
                <span class="flex items-center gap-2 text-slate-600"><span class="w-2.5 h-2.5 rounded-full ${color}"></span>${tl(STATUS_LABELS[st])}</span>
                <span class="font-semibold text-slate-800">${count(t => t.status === st)}</span>
            </div>`).join("");

        // Son 7 gün
        const days = [];
        for (let i = 6; i >= 0; i--) {
            const d = new Date();
            d.setDate(d.getDate() - i);
            days.push({
                key: d.toLocaleDateString("sv-SE"),
                label: d.toLocaleDateString(getLocale(), { weekday: "short" })
            });
        }
        const perDay = days.map(d => tickets.filter(t => (t.createdAt || "").slice(0, 10) === d.key).length);
        const max = Math.max(1, ...perDay);
        document.getElementById("dashWeek").innerHTML = days.map((d, i) => `
            <div class="flex-1 flex flex-col items-center justify-end gap-1.5 h-full">
                <span class="text-[11px] font-semibold text-slate-600">${perDay[i]}</span>
                <div class="w-full rounded-t-md ${i === days.length - 1 ? "bg-pink-400" : "bg-sky-300"}" style="height:${4 + Math.round((perDay[i] / max) * 72)}px"></div>
                <span class="text-[10px] text-slate-400">${escapeHtml(d.label)}</span>
            </div>`).join("");

        // Son kayıtlar
        const recent = [...tickets].sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt))).slice(0, 6);
        document.getElementById("dashRecent").innerHTML = recent.map(t => `
            <button type="button" onclick="openTicketModal(${t.id})" class="w-full text-left px-5 py-3.5 flex items-center gap-4 hover:bg-slate-50 transition">
                ${typeBadge(t.type)}
                <div class="min-w-0 flex-1">
                    <div class="font-semibold text-sm text-slate-800 truncate">${escapeHtml(t.title)}</div>
                    <div class="text-xs text-slate-500 truncate">${escapeHtml(t.categoryName || "-")} · ${escapeHtml(t.location)} · ${escapeHtml(t.eventDate)}</div>
                </div>
                ${statusBadge(t.status)}
            </button>`).join("") || `<div class="py-12 text-center text-sm text-slate-400">${tl("Henüz kayıt bulunmuyor.")}</div>`;
    } catch (err) {
        showToast(err.message, true);
    }
}

function clearFilters() {
    ["filterKeyword", "filterType", "filterStatus", "filterCategory", "filterWarehouse", "filterStartDate", "filterEndDate"]
        .forEach(id => document.getElementById(id).value = "");
    loadTickets();
}

// 2. YENİ İLAN OLUŞTUR
document.getElementById("createTicketForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const body = {
        type: document.getElementById("ticketType").value,
        categoryId: Number(document.getElementById("ticketCategory").value),
        title: document.getElementById("ticketTitle").value,
        description: document.getElementById("ticketDescription").value,
        eventDate: document.getElementById("ticketDate").value,
        location: document.getElementById("ticketLocation").value,
        warehouseId: document.getElementById("ticketWarehouse").value ? Number(document.getElementById("ticketWarehouse").value) : null,
        externalContactInfo: document.getElementById("ticketExternalContact").value || null
    };

    const imageFile = document.getElementById("ticketImageInput").files[0] || null;

    try {
        const created = await apiFetch("/tickets", { method: "POST", body: JSON.stringify(body) });

        // Görsel seçildiyse ilan oluşturulduktan sonra ayrı bir istekle yüklenir
        let imageError = null;
        if (imageFile) {
            try {
                await uploadTicketImage(created.id, imageFile);
            } catch (err) {
                imageError = err.message;
            }
        }

        e.target.reset();
        clearImagePreview();
        applyDefaultWarehouse(); // reset() depo seçimini sıfırladığı için ADMIN'in deposunu tekrar seç
        if (imageError) {
            showToast(tl("İlan oluşturuldu ancak görsel yüklenemedi: {0}", imageError), true);
        } else {
            showToast(tl("İlan başarıyla oluşturuldu."));
        }
        switchSection("tickets-list");
    } catch (err) {
        showToast(err.message, true);
    }
});

// --- Görsel yükleme ---
const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const ALLOWED_IMAGE_TYPES = ["image/jpeg", "image/png", "image/gif", "image/webp"];

function clearImagePreview() {
    const preview = document.getElementById("ticketImagePreview");
    if (preview.src.startsWith("blob:")) URL.revokeObjectURL(preview.src);
    preview.removeAttribute("src");
    preview.classList.add("hidden");
}

document.getElementById("ticketImageInput").addEventListener("change", (e) => {
    const file = e.target.files[0];
    clearImagePreview();
    if (!file) return;

    // Hızlı geri bildirim için istemci tarafı kontrol; asıl doğrulama backend'dedir
    if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
        showToast(tl("Yalnızca JPEG, PNG, GIF veya WEBP görseller yüklenebilir."), true);
        e.target.value = "";
        return;
    }
    if (file.size > MAX_IMAGE_BYTES) {
        showToast(tl("Görsel en fazla 5 MB olabilir."), true);
        e.target.value = "";
        return;
    }
    const preview = document.getElementById("ticketImagePreview");
    preview.src = URL.createObjectURL(file);
    preview.classList.remove("hidden");
});

// apiFetch JSON gönderdiği için çok parçalı (multipart) yükleme ayrı yapılır; Content-Type tarayıcıya bırakılır
async function uploadTicketImage(ticketId, file) {
    const formData = new FormData();
    formData.append("file", file);

    const response = await fetch(`${API_BASE}/tickets/${ticketId}/image`, {
        method: "POST",
        headers: { "Authorization": `Bearer ${token}` },
        body: formData
    });

    if (response.status === 401) { logout(); return; }
    if (response.status === 403) throw new Error(tl("Bu işlem için yetkiniz bulunmuyor."));
    if (!response.ok) {
        let message = tl("Görsel yüklenemedi.");
        try { message = translateServerMessage((await response.json()).error) || message; } catch (ignored) { /* gövde JSON değil */ }
        throw new Error(message);
    }
}

// 3. BENİM İLANLARIM
async function loadMyTickets() {
    try {
        const tickets = await apiFetch("/tickets/my");
        ticketsCache = {};
        tickets.forEach(t => { ticketsCache[t.id] = t; });
        document.getElementById("myTicketsTableBody").innerHTML = tickets.map(t => `
            <tr class="hover:bg-sky-50/60 cursor-pointer" onclick="openTicketModal(${t.id})">
                <td class="py-3 px-4 font-mono text-xs">#${t.id}</td>
                <td class="py-3 px-4">${typeBadge(t.type)}</td>
                <td class="py-3 px-4">${escapeHtml(t.title)}</td>
                <td class="py-3 px-4">${t.categoryName || "-"}</td>
                <td class="py-3 px-4">${statusBadge(t.status)}</td>
                <td class="py-3 px-4 text-right space-x-3" onclick="event.stopPropagation()">
                    <button onclick="openTicketModal(${t.id})" class="text-xs text-blue-800 hover:underline">${tl("Detay")}</button>
                    <button onclick="deleteTicket(${t.id})" class="text-xs text-red-600 hover:underline">${tl("Sil")}</button>
                </td>
            </tr>
        `).join("") || `<tr><td colspan="6" class="py-6 text-center text-slate-400">${tl("Henüz ilanınız bulunmuyor.")}</td></tr>`;
    } catch (err) {
        showToast(err.message, true);
    }
}

async function resolveTicket(id) {
    try {
        await apiFetch(`/tickets/${id}/status`, {
            method: "PATCH",
            body: JSON.stringify({ status: "RESOLVED" })
        });
        showToast(tl("Eşya teslim edildi olarak işaretlendi."));
        loadTickets();
    } catch (err) {
        showToast(err.message, true);
    }
}

async function deleteTicket(id) {
    if (!confirm(tl("Bu ilanı silmek istediğinize emin misiniz?"))) return;
    try {
        await apiFetch(`/tickets/${id}`, { method: "DELETE" });
        showToast(tl("Kayıt sistemden kaldırıldı (Soft Delete)."));
        loadTickets();
        loadMyTickets();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 4. EŞYA EŞLEŞTİRME
const matchState = { lost: null, found: null };   // seçili kayıtlar
const matchCache = { lost: {}, found: {} };        // listelenen kayıtlar (id -> kayıt)

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, ch => (
        { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[ch]
    ));
}

function matchPrefix(kind) {
    return kind === "lost" ? "matchLost" : "matchFound";
}

function loadMatchLists() {
    loadMatchList("lost");
    loadMatchList("found");
}

async function loadMatchList(kind) {
    const p = matchPrefix(kind);
    const keyword = document.getElementById(`${p}Keyword`).value;
    const categoryId = document.getElementById(`${p}Category`).value;
    const startDate = document.getElementById(`${p}StartDate`).value;
    const endDate = document.getElementById(`${p}EndDate`).value;

    if (startDate && endDate && startDate > endDate) {
        showToast(tl("Başlangıç tarihi, bitiş tarihinden sonra olamaz."), true);
        return;
    }

    // Sadece OPEN durumundaki ilgili türdeki kayıtlar listelenir
    const params = new URLSearchParams({ type: kind === "lost" ? "LOST" : "FOUND", status: "OPEN" });
    if (keyword) params.append("keyword", keyword);
    if (categoryId) params.append("categoryId", categoryId);
    if (startDate) params.append("startDate", startDate);
    if (endDate) params.append("endDate", endDate);

    try {
        const tickets = await apiFetch(`/tickets?${params.toString()}`);
        matchCache[kind] = {};
        tickets.forEach(t => { matchCache[kind][t.id] = t; });

        document.getElementById(`${p}List`).innerHTML = tickets.map(t => `
            <button type="button" data-id="${t.id}" onclick="selectMatchTicket('${kind}', ${t.id})"
                    class="match-item w-full text-left px-4 py-3 border-b border-slate-100 border-l-4 border-l-transparent hover:bg-slate-50 transition">
                <div class="flex items-center justify-between">
                    <span class="font-semibold text-sm text-slate-800">${escapeHtml(t.title)}</span>
                    <span class="font-mono text-xs text-slate-400">#${t.id}</span>
                </div>
                <div class="text-xs text-slate-500 mt-0.5">${escapeHtml(t.description)}</div>
                <div class="text-xs text-slate-500 mt-1">
                    ${escapeHtml(t.categoryName || "-")} · ${escapeHtml(t.location)} · ${escapeHtml(t.eventDate)}
                    ${t.warehouseName ? ` · <span class="text-blue-800 font-medium">${escapeHtml(t.warehouseName)}</span>` : ""}
                </div>
            </button>
        `).join("") || `<div class="p-6 text-center text-xs text-slate-400">${tl("Kayıt bulunamadı.")}</div>`;

        refreshMatchHighlight(kind);
    } catch (err) {
        showToast(err.message, true);
    }
}

function clearMatchFilters(kind) {
    const p = matchPrefix(kind);
    ["Keyword", "Category", "StartDate", "EndDate"].forEach(s => { document.getElementById(`${p}${s}`).value = ""; });
    loadMatchList(kind);
}

function selectMatchTicket(kind, id) {
    matchState[kind] = matchCache[kind][id] || null;
    refreshMatchHighlight(kind);
    updateMatchSummary();
}

function refreshMatchHighlight(kind) {
    const selectedId = matchState[kind] ? String(matchState[kind].id) : null;
    document.querySelectorAll(`#${matchPrefix(kind)}List .match-item`).forEach(el => {
        const isSelected = el.dataset.id === selectedId;
        el.classList.toggle("bg-blue-50", isSelected);
        el.classList.toggle("border-l-blue-700", isSelected);
        el.classList.toggle("border-l-transparent", !isSelected);
    });
}

function updateMatchSummary() {
    const lost = matchState.lost;
    const found = matchState.found;
    const label = t => t ? `<b>#${t.id} ${escapeHtml(t.title)}</b>` : `<span class="text-slate-400">${tl("seçilmedi")}</span>`;
    document.getElementById("matchSummary").innerHTML =
        `${tl("Kayıp")}: ${label(lost)} &nbsp;↔&nbsp; ${tl("Bulunan")}: ${label(found)}`;
    document.getElementById("matchSubmitBtn").disabled = !(lost && found);
}

function resetMatchSelection() {
    matchState.lost = null;
    matchState.found = null;
    updateMatchSummary();
}

async function submitMatch() {
    if (!matchState.lost || !matchState.found) return;

    try {
        await apiFetch(`/tickets/match?lostTicketId=${matchState.lost.id}&foundTicketId=${matchState.found.id}`, { method: "POST" });
        showToast(tl("Kayıp ve bulunan eşya kayıtları başarıyla eşleştirildi."));
        resetMatchSelection();
        loadMatchLists();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 5. KULLANICI YÖNETİMİ
let usersCache = {};
let modalUserId = null;

async function loadUsers() {
    try {
        const users = await apiFetch("/users");
        usersCache = {};
        users.forEach(u => { usersCache[u.id] = u; });

        // Satıra tıklayarak detay/düzenleme yalnızca SUPER_ADMIN için açılır
        const rowClickable = currentUser.role === "SUPER_ADMIN";
        document.getElementById("usersTableBody").innerHTML = users.map(u => `
            <tr class="hover:bg-slate-50 ${rowClickable ? "cursor-pointer" : ""}" ${rowClickable ? `onclick="openUserModal(${u.id})"` : ""}>
                <td class="py-3 px-4 font-mono text-xs">#${u.id}</td>
                <td class="py-3 px-4 font-semibold">${u.username}</td>
                <td class="py-3 px-4">${u.fullName}</td>
                <td class="py-3 px-4"><span class="px-2 py-0.5 text-xs rounded bg-blue-100 text-blue-900 font-semibold">${u.role}</span></td>
                <td class="py-3 px-4 text-xs text-slate-500">${u.warehouseName || "-"}</td>
                <td class="py-3 px-4 text-right">
                    <button onclick="event.stopPropagation(); deleteUser(${u.id})" class="text-xs text-red-600 hover:underline">${tl("Sil")}</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, true);
    }
}

// --- Kullanıcı Detay / Düzenleme Penceresi (SUPER_ADMIN) ---
function openUserModal(id) {
    const u = usersCache[id];
    if (!u) return;
    modalUserId = id;

    document.getElementById("userModalError").classList.add("hidden");
    document.getElementById("userModalTitle").textContent = u.fullName;
    document.getElementById("userViewUsername").textContent = u.username;
    document.getElementById("userViewFullName").textContent = u.fullName;
    document.getElementById("userViewRole").textContent = u.role;
    document.getElementById("userViewWarehouse").textContent = u.warehouseName || "-";
    document.getElementById("userViewCreatedAt").textContent = u.createdAt ? u.createdAt.replace("T", " ").substring(0, 16) : "-";

    // Kendi hesabını bu pencereden düzenleme (oturum bilgisi bozulmasın); profil sayfası ayrı bir görev
    const isSelf = u.id === currentUser.userId;
    document.getElementById("userEditBtn").classList.toggle("hidden", isSelf);
    document.getElementById("userSelfNote").classList.toggle("hidden", !isSelf);

    document.getElementById("userViewPanel").classList.remove("hidden");
    document.getElementById("userEditForm").classList.add("hidden");
    document.getElementById("userModal").classList.remove("hidden");
}

function closeUserModal() {
    document.getElementById("userModal").classList.add("hidden");
    modalUserId = null;
}

async function startUserEdit() {
    const u = usersCache[modalUserId];
    if (!u) return;

    document.getElementById("userEditUsername").value = u.username;
    document.getElementById("userEditFullName").value = u.fullName;
    document.getElementById("userEditPassword").value = "";
    document.getElementById("userModalError").classList.add("hidden");

    const whWrapper = document.getElementById("userEditWarehouseWrapper");
    const isAdminUser = u.role === "ADMIN";
    whWrapper.classList.toggle("hidden", !isAdminUser);

    if (isAdminUser) {
        try {
            const warehouses = await apiFetch("/warehouses");
            const sel = document.getElementById("userEditWarehouse");
            sel.innerHTML = warehouses.map(w =>
                `<option value="${w.id}">${escapeHtml(w.name)} (${escapeHtml(w.location)})</option>`).join("");
            if (u.warehouseId) sel.value = u.warehouseId;
        } catch (err) {
            showUserModalError(err.message);
            return;
        }
    }

    document.getElementById("userViewPanel").classList.add("hidden");
    document.getElementById("userEditForm").classList.remove("hidden");
}

function cancelUserEdit() {
    openUserModal(modalUserId);
}

function showUserModalError(message) {
    const box = document.getElementById("userModalError");
    box.textContent = message;
    box.classList.remove("hidden");
}

document.getElementById("userEditForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const u = usersCache[modalUserId];
    if (!u) return;

    const password = document.getElementById("userEditPassword").value;
    const body = {
        username: document.getElementById("userEditUsername").value.trim(),
        fullName: document.getElementById("userEditFullName").value.trim(),
        password: password ? password : null,
        warehouseId: u.role === "ADMIN" ? Number(document.getElementById("userEditWarehouse").value) : null
    };

    try {
        await apiFetch(`/users/${modalUserId}`, { method: "PUT", body: JSON.stringify(body) });
        closeUserModal();
        showToast(tl("Kullanıcı bilgileri güncellendi."));
        loadUsers();
    } catch (err) {
        showUserModalError(err.message);
    }
});

document.getElementById("createUserForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const body = {
        username: document.getElementById("newUsername").value,
        password: document.getElementById("newPassword").value,
        fullName: document.getElementById("newFullName").value,
        role: document.getElementById("newUserRole").value,
        warehouseId: document.getElementById("newUserWarehouse").value ? Number(document.getElementById("newUserWarehouse").value) : null
    };

    try {
        await apiFetch("/users", { method: "POST", body: JSON.stringify(body) });
        e.target.reset();
        showToast(tl("Kullanıcı başarıyla oluşturuldu."));
        loadUsers();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteUser(id) {
    if (!confirm(tl("Kullanıcıyı silmek istediğinize emin misiniz?"))) return;
    try {
        await apiFetch(`/users/${id}`, { method: "DELETE" });
        showToast(tl("Kullanıcı pasife alındı."));
        loadUsers();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 6. DEPO YÖNETİMİ
let warehousesCache = {};
let modalWarehouseId = null;

async function loadWarehousesTable() {
    try {
        const list = await apiFetch("/warehouses");
        warehousesCache = {};
        list.forEach(w => { warehousesCache[w.id] = w; });
        document.getElementById("warehousesTableBody").innerHTML = list.map(w => `
            <tr class="hover:bg-slate-50 cursor-pointer" onclick="openWarehouseModal(${w.id})">
                <td class="py-3 px-4 font-mono text-xs">#${w.id}</td>
                <td class="py-3 px-4 font-semibold">${escapeHtml(w.name)}</td>
                <td class="py-3 px-4 text-slate-600">${escapeHtml(w.location)}</td>
                <td class="py-3 px-4 text-slate-600 max-w-xs truncate" title="${escapeHtml(w.address || "")}">${w.address ? escapeHtml(w.address) : `<span class="text-slate-400">-</span>`}</td>
                <td class="py-3 px-4 text-slate-600">${w.adminFullName ? escapeHtml(w.adminFullName) : `<span class="text-slate-400">${tl("Atanmamış")}</span>`}</td>
                <td class="py-3 px-4 text-right space-x-3" onclick="event.stopPropagation()">
                    <button onclick="openWarehouseModal(${w.id})" class="text-xs text-blue-800 hover:underline">${tl("Düzenle")}</button>
                    <button onclick="deleteWarehouse(${w.id})" class="text-xs text-red-600 hover:underline">${tl("Sil")}</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, true);
    }
}

function showWarehouseModalError(message) {
    const box = document.getElementById("warehouseModalError");
    box.textContent = message;
    box.classList.remove("hidden");
}

async function openWarehouseModal(id) {
    const w = warehousesCache[id];
    if (!w) return;
    modalWarehouseId = id;

    document.getElementById("warehouseModalError").classList.add("hidden");
    document.getElementById("warehouseEditName").value = w.name;
    document.getElementById("warehouseEditLocation").value = w.location;
    document.getElementById("warehouseEditAddress").value = w.address || "";

    const sel = document.getElementById("warehouseEditAdmin");
    sel.innerHTML = `<option value="">${w.adminId ? tl("(Mevcut yönetici korunsun)") : tl("(Atanmamış)")}</option>`;
    try {
        const users = await apiFetch("/users");
        users.filter(u => u.role === "ADMIN").forEach(u => {
            const where = u.warehouseName ? ` — ${tl("şu an: {0}", u.warehouseName)}` : "";
            sel.innerHTML += `<option value="${u.id}">${escapeHtml(u.fullName)} (${escapeHtml(u.username)})${escapeHtml(where)}</option>`;
        });
        if (w.adminId) sel.value = String(w.adminId);
    } catch (err) {
        showWarehouseModalError(err.message);
    }
    document.getElementById("warehouseModal").classList.remove("hidden");
}

function closeWarehouseModal() {
    document.getElementById("warehouseModal").classList.add("hidden");
    modalWarehouseId = null;
}

document.getElementById("warehouseEditForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    if (!modalWarehouseId) return;
    const adminValue = document.getElementById("warehouseEditAdmin").value;
    const body = {
        name: document.getElementById("warehouseEditName").value.trim(),
        location: document.getElementById("warehouseEditLocation").value.trim(),
        address: document.getElementById("warehouseEditAddress").value.trim() || null,
        adminId: adminValue ? Number(adminValue) : null
    };
    try {
        await apiFetch(`/warehouses/${modalWarehouseId}`, { method: "PUT", body: JSON.stringify(body) });
        closeWarehouseModal();
        showToast(tl("Depo bilgileri güncellendi."));
        loadWarehousesTable();
        loadInitialDropdowns();
    } catch (err) {
        showWarehouseModalError(err.message);
    }
});

document.getElementById("createWarehouseForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        await apiFetch("/warehouses", {
            method: "POST",
            body: JSON.stringify({
                name: document.getElementById("warehouseName").value,
                location: document.getElementById("warehouseLocation").value,
                address: document.getElementById("warehouseAddress").value.trim() || null
            })
        });
        e.target.reset();
        showToast(tl("Yeni depo eklendi."));
        loadWarehousesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteWarehouse(id) {
    if (!confirm(tl("Depoyu silmek istediğinize emin misiniz?"))) return;
    try {
        await apiFetch(`/warehouses/${id}`, { method: "DELETE" });
        showToast(tl("Depo silindi (Soft Delete)."));
        loadWarehousesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 7. KATEGORİ YÖNETİMİ
async function loadCategoriesTable() {
    try {
        const list = await apiFetch("/categories");
        document.getElementById("categoriesTableBody").innerHTML = list.map(c => `
            <tr class="hover:bg-slate-50">
                <td class="py-3 px-4 font-mono text-xs">#${c.id}</td>
                <td class="py-3 px-4 font-semibold">${c.name}</td>
                <td class="py-3 px-4 text-right">
                    <button onclick="deleteCategory(${c.id})" class="text-xs text-red-600 hover:underline">${tl("Sil")}</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, true);
    }
}

document.getElementById("createCategoryForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        await apiFetch("/categories", {
            method: "POST",
            body: JSON.stringify({ name: document.getElementById("categoryName").value })
        });
        e.target.reset();
        showToast(tl("Yeni kategori eklendi."));
        loadCategoriesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteCategory(id) {
    if (!confirm(tl("Kategoriyi silmek istediğinize emin misiniz?"))) return;
    try {
        await apiFetch(`/categories/${id}`, { method: "DELETE" });
        showToast(tl("Kategori silindi (Soft Delete)."));
        loadCategoriesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
}