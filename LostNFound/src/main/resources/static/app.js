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
        throw new Error("Bu işlem için yetkiniz bulunmuyor.");
    }

    if (response.status === 204) return null;

    const data = await response.json();
    if (!response.ok) {
        throw new Error(data.message || "İşlem sırasında bir hata oluştu.");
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

// Sayfa İlk Açıldığında Rol Bazlı Arayüzü Hazırla
document.addEventListener("DOMContentLoaded", async () => {
    document.getElementById("userFullName").textContent = currentUser.fullName;
    document.getElementById("userUsername").textContent = `@${currentUser.username}`;
    document.getElementById("userRoleBadge").textContent = currentUser.role;

    // Rol Bazlı Menü ve Alan Renderlama
    if (currentUser.role === "ADMIN" || currentUser.role === "SUPER_ADMIN") {
        document.getElementById("adminMenuGroup").classList.remove("hidden");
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
    await loadTickets();
});

// Sol Menüden Sayfalar Arası Geçiş
function switchSection(sectionKey) {
    document.querySelectorAll(".app-section").forEach(sec => sec.classList.add("hidden"));
    document.getElementById(`section-${sectionKey}`).classList.remove("hidden");

    document.querySelectorAll(".nav-item").forEach(btn => btn.classList.remove("active"));
    const activeBtn = document.querySelector(`.nav-item[data-target="${sectionKey}"]`);
    if (activeBtn) {
        activeBtn.classList.add("active");
        document.getElementById("pageTitle").textContent = activeBtn.innerText.trim();
    }

    // Seçilen sayfanın verilerini yükle
    if (sectionKey === "tickets-list") loadTickets();
    if (sectionKey === "my-tickets") loadMyTickets();
    if (sectionKey === "users-manage") loadUsers();
    if (sectionKey === "warehouses-manage") loadWarehousesTable();
    if (sectionKey === "categories-manage") loadCategoriesTable();
}

// Kategori ve Depo Seçim Kutularını Doldur
async function loadInitialDropdowns() {
    try {
        const categories = await apiFetch("/categories");
        const filterCat = document.getElementById("filterCategory");
        const ticketCat = document.getElementById("ticketCategory");

        filterCat.innerHTML = `<option value="">Tüm Kategoriler</option>`;
        ticketCat.innerHTML = "";

        categories.forEach(c => {
            filterCat.innerHTML += `<option value="${c.id}">${c.name}</option>`;
            ticketCat.innerHTML += `<option value="${c.id}">${c.name}</option>`;
        });

        const warehouses = await apiFetch("/warehouses");
        const ticketWh = document.getElementById("ticketWarehouse");
        const userWh = document.getElementById("newUserWarehouse");

        ticketWh.innerHTML = `<option value="">Depo Seçilmedi</option>`;
        userWh.innerHTML = `<option value="">Bağlı Depo Seçin</option>`;

        warehouses.forEach(w => {
            ticketWh.innerHTML += `<option value="${w.id}">${w.name} (${w.location})</option>`;
            userWh.innerHTML += `<option value="${w.id}">${w.name}</option>`;
        });

        // Depo yöneticisi (ADMIN) ise kendi deposunu otomatik seç ve kilitle
        if (currentUser.role === "ADMIN" && currentUser.warehouseId) {
            ticketWh.value = currentUser.warehouseId;
            ticketWh.disabled = true;
        }
    } catch (err) {
        console.error(err);
    }
}

// 1. TÜM KAYITLARI LİSTELE
async function loadTickets() {
    const keyword = document.getElementById("filterKeyword").value;
    const type = document.getElementById("filterType").value;
    const status = document.getElementById("filterStatus").value;
    const categoryId = document.getElementById("filterCategory").value;

    const params = new URLSearchParams();
    if (keyword) params.append("keyword", keyword);
    if (type) params.append("type", type);
    if (status) params.append("status", status);
    if (categoryId) params.append("categoryId", categoryId);

    try {
        const tickets = await apiFetch(`/tickets?${params.toString()}`);
        const tbody = document.getElementById("ticketsTableBody");
        tbody.innerHTML = tickets.map(t => {
            const typeBadge = t.type === "LOST"
                ? `<span class="px-2 py-1 text-xs font-semibold rounded bg-amber-100 text-amber-800">KAYIP</span>`
                : `<span class="px-2 py-1 text-xs font-semibold rounded bg-sky-100 text-sky-800">BULUNAN</span>`;

            const statusColors = {
                OPEN: "bg-slate-100 text-slate-700",
                MATCHED: "bg-indigo-100 text-indigo-800",
                RESOLVED: "bg-emerald-100 text-emerald-800",
                CLOSED: "bg-red-100 text-red-800"
            };

            const canDelete = currentUser.role !== "USER" || t.createdByUsername === currentUser.username;
            const canResolve = currentUser.role !== "USER" && t.status === "MATCHED";

            return `
                <tr class="hover:bg-slate-50">
                    <td class="py-3 px-4 font-mono text-xs text-slate-500">#${t.id}</td>
                    <td class="py-3 px-4">${typeBadge}</td>
                    <td class="py-3 px-4">
                        <div class="font-semibold text-slate-800">${t.title}</div>
                        <div class="text-xs text-slate-500">${t.description}</div>
                    </td>
                    <td class="py-3 px-4 text-slate-600">${t.categoryName || "-"}</td>
                    <td class="py-3 px-4 text-xs text-slate-600">
                        <div>${t.location}</div>
                        <div class="text-blue-800 font-medium">${t.warehouseName || ""}</div>
                    </td>
                    <td class="py-3 px-4 text-xs text-slate-500">${t.eventDate}</td>
                    <td class="py-3 px-4">
                        <span class="px-2 py-1 text-xs font-semibold rounded ${statusColors[t.status] || ""}">${t.status}</span>
                    </td>
                    <td class="py-3 px-4 text-right space-x-2">
                        ${canResolve ? `<button onclick="resolveTicket(${t.id})" class="text-xs bg-emerald-600 text-white px-2.5 py-1 rounded hover:bg-emerald-700">Teslim Et</button>` : ""}
                        ${canDelete ? `<button onclick="deleteTicket(${t.id})" class="text-xs text-red-600 hover:underline">Sil</button>` : ""}
                    </td>
                </tr>
            `;
        }).join("") || `<tr><td colspan="8" class="py-6 text-center text-slate-400">Kayıt bulunamadı.</td></tr>`;
    } catch (err) {
        showToast(err.message, true);
    }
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

    try {
        await apiFetch("/tickets", { method: "POST", body: JSON.stringify(body) });
        e.target.reset();
        showToast("İlan başarıyla oluşturuldu.");
        switchSection("tickets-list");
    } catch (err) {
        showToast(err.message, true);
    }
});

// 3. BENİM İLANLARIM
async function loadMyTickets() {
    try {
        const tickets = await apiFetch("/tickets/my");
        document.getElementById("myTicketsTableBody").innerHTML = tickets.map(t => `
            <tr class="hover:bg-slate-50">
                <td class="py-3 px-4 font-mono text-xs">#${t.id}</td>
                <td class="py-3 px-4 font-semibold">${t.type}</td>
                <td class="py-3 px-4">${t.title}</td>
                <td class="py-3 px-4">${t.categoryName || "-"}</td>
                <td class="py-3 px-4"><span class="px-2 py-1 text-xs rounded bg-slate-100">${t.status}</span></td>
                <td class="py-3 px-4 text-right">
                    <button onclick="deleteTicket(${t.id})" class="text-xs text-red-600 hover:underline">Sil</button>
                </td>
            </tr>
        `).join("") || `<tr><td colspan="6" class="py-6 text-center text-slate-400">Henüz ilanınız bulunmuyor.</td></tr>`;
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
        showToast("Eşya teslim edildi olarak işaretlendi.");
        loadTickets();
    } catch (err) {
        showToast(err.message, true);
    }
}

async function deleteTicket(id) {
    if (!confirm("Bu ilanı silmek istediğinize emin misiniz?")) return;
    try {
        await apiFetch(`/tickets/${id}`, { method: "DELETE" });
        showToast("Kayıt sistemden kaldırıldı (Soft Delete).");
        loadTickets();
        loadMyTickets();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 4. EŞYA EŞLEŞTİRME
document.getElementById("matchTicketsForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const lostId = document.getElementById("lostTicketId").value;
    const foundId = document.getElementById("foundTicketId").value;

    try {
        await apiFetch(`/tickets/match?lostTicketId=${lostId}&foundTicketId=${foundId}`, { method: "POST" });
        e.target.reset();
        showToast("Kayıp ve bulunan eşya kayıtları başarıyla eşleştirildi.");
    } catch (err) {
        showToast(err.message, true);
    }
});

// 5. KULLANICI YÖNETİMİ
async function loadUsers() {
    try {
        const users = await apiFetch("/users");
        document.getElementById("usersTableBody").innerHTML = users.map(u => `
            <tr class="hover:bg-slate-50">
                <td class="py-3 px-4 font-mono text-xs">#${u.id}</td>
                <td class="py-3 px-4 font-semibold">${u.username}</td>
                <td class="py-3 px-4">${u.fullName}</td>
                <td class="py-3 px-4"><span class="px-2 py-0.5 text-xs rounded bg-blue-100 text-blue-900 font-semibold">${u.role}</span></td>
                <td class="py-3 px-4 text-xs text-slate-500">${u.warehouseName || "-"}</td>
                <td class="py-3 px-4 text-right">
                    <button onclick="deleteUser(${u.id})" class="text-xs text-red-600 hover:underline">Sil</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, true);
    }
}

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
        showToast("Kullanıcı başarıyla oluşturuldu.");
        loadUsers();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteUser(id) {
    if (!confirm("Kullanıcıyı silmek istediğinize emin misiniz?")) return;
    try {
        await apiFetch(`/users/${id}`, { method: "DELETE" });
        showToast("Kullanıcı pasife alındı.");
        loadUsers();
    } catch (err) {
        showToast(err.message, true);
    }
}

// 6. DEPO YÖNETİMİ
async function loadWarehousesTable() {
    try {
        const list = await apiFetch("/warehouses");
        document.getElementById("warehousesTableBody").innerHTML = list.map(w => `
            <tr class="hover:bg-slate-50">
                <td class="py-3 px-4 font-mono text-xs">#${w.id}</td>
                <td class="py-3 px-4 font-semibold">${w.name}</td>
                <td class="py-3 px-4 text-slate-600">${w.location}</td>
                <td class="py-3 px-4 text-right">
                    <button onclick="deleteWarehouse(${w.id})" class="text-xs text-red-600 hover:underline">Sil</button>
                </td>
            </tr>
        `).join("");
    } catch (err) {
        showToast(err.message, true);
    }
}

document.getElementById("createWarehouseForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    try {
        await apiFetch("/warehouses", {
            method: "POST",
            body: JSON.stringify({
                name: document.getElementById("warehouseName").value,
                location: document.getElementById("warehouseLocation").value
            })
        });
        e.target.reset();
        showToast("Yeni depo eklendi.");
        loadWarehousesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteWarehouse(id) {
    if (!confirm("Depoyu silmek istediğinize emin misiniz?")) return;
    try {
        await apiFetch(`/warehouses/${id}`, { method: "DELETE" });
        showToast("Depo silindi (Soft Delete).");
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
                    <button onclick="deleteCategory(${c.id})" class="text-xs text-red-600 hover:underline">Sil</button>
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
        showToast("Yeni kategori eklendi.");
        loadCategoriesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
});

async function deleteCategory(id) {
    if (!confirm("Kategoriyi silmek istediğinize emin misiniz?")) return;
    try {
        await apiFetch(`/categories/${id}`, { method: "DELETE" });
        showToast("Kategori silindi (Soft Delete).");
        loadCategoriesTable();
        loadInitialDropdowns();
    } catch (err) {
        showToast(err.message, true);
    }
}