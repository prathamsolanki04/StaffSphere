/* ==========================================================================
   StaffSphere - Frontend application logic (vanilla JavaScript + Bootstrap 5)
   Communicates with the Spring Boot REST API at /api/employees.
   ========================================================================== */

"use strict";

const API_BASE = "/api/employees";

const VIEW_TITLES = {
    dashboard: "Dashboard",
    employees: "Employees",
    add: "Add Employee",
    edit: "Edit Employee",
    details: "Employee Details"
};

const AVATAR_GRADIENTS = [
    "linear-gradient(135deg, #3b82f6, #1d4ed8)",
    "linear-gradient(135deg, #0d9488, #0f766e)",
    "linear-gradient(135deg, #8b5cf6, #6d28d9)",
    "linear-gradient(135deg, #f59e0b, #d97706)",
    "linear-gradient(135deg, #ec4899, #be185d)",
    "linear-gradient(135deg, #06b6d4, #0e7490)"
];

const BADGE_PALETTES = [
    { background: "#eff6ff", color: "#1d4ed8" },
    { background: "#f0fdfa", color: "#0f766e" },
    { background: "#f5f3ff", color: "#6d28d9" },
    { background: "#fffbeb", color: "#b45309" },
    { background: "#fdf2f8", color: "#be185d" },
    { background: "#ecfdf5", color: "#047857" }
];

const state = {
    currentView: "dashboard",
    editReturnView: "employees",
    deleteReturnView: "employees",
    selectedEmployeeId: null,
    pendingDeleteId: null,
    searchTimer: null
};

const $ = (id) => document.getElementById(id);

/* ---------------------- API helper ---------------------- */

async function apiRequest(url, options = {}) {
    const config = {
        ...options,
        headers: { ...(options.headers || {}) }
    };

    if (config.body && typeof config.body !== "string") {
        config.headers["Content-Type"] = "application/json";
        config.body = JSON.stringify(config.body);
    }

    const response = await fetch(url, config);

    if (response.status === 204) {
        return null;
    }

    const contentType = response.headers.get("content-type") || "";
    const data = contentType.includes("application/json")
        ? await response.json().catch(() => null)
        : await response.text().catch(() => "");

    if (!response.ok) {
        const error = new Error((data && data.message) || "Request failed (HTTP " + response.status + ")");
        error.status = response.status;
        error.validationErrors = (data && data.validationErrors) || {};
        throw error;
    }

    return data;
}

function buildEmployeeQuery(keyword, department) {
    if (keyword && department) {
        return API_BASE + "?keyword=" + encodeURIComponent(keyword)
                + "&department=" + encodeURIComponent(department);
    }
    if (keyword) {
        return API_BASE + "/search?keyword=" + encodeURIComponent(keyword);
    }
    if (department) {
        return API_BASE + "/department/" + encodeURIComponent(department);
    }
    return API_BASE;
}

/* ---------------------- Formatting helpers ---------------------- */

function escapeHtml(value) {
    return String(value == null ? "" : value)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatCount(value) {
    return new Intl.NumberFormat("en-US").format(Number(value) || 0);
}

function formatSalary(value) {
    return new Intl.NumberFormat("en-US", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    }).format(Number(value) || 0);
}

function formatDate(isoDate) {
    if (!isoDate) {
        return "—";
    }
    const parts = String(isoDate).split("-");
    if (parts.length !== 3) {
        return escapeHtml(isoDate);
    }
    const date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    return date.toLocaleDateString("en-US", { day: "2-digit", month: "short", year: "numeric" });
}

function getInitials(firstName, lastName) {
    const first = (firstName || "").trim().charAt(0).toUpperCase();
    const last = (lastName || "").trim().charAt(0).toUpperCase();
    return (first + last) || "?";
}

function hashString(value) {
    let hash = 0;
    for (let i = 0; i < String(value).length; i++) {
        hash = (hash * 31 + String(value).charCodeAt(i)) % 100000;
    }
    return Math.abs(hash);
}

function avatarStyle(seed) {
    return AVATAR_GRADIENTS[hashString(seed) % AVATAR_GRADIENTS.length];
}

function badgeColors(department) {
    return BADGE_PALETTES[hashString(department || "") % BADGE_PALETTES.length];
}

function badgeStyle(department) {
    const palette = badgeColors(department);
    return "background:" + palette.background + ";color:" + palette.color;
}

function fullName(employee) {
    return (employee.firstName || "") + " " + (employee.lastName || "");
}

/* ---------------------- Navigation ---------------------- */

function showView(viewName) {
    if (!VIEW_TITLES[viewName]) {
        return;
    }

    state.currentView = viewName;
    document.querySelectorAll(".app-view").forEach((section) => {
        section.classList.toggle("d-none", section.id !== "view-" + viewName);
    });

    const activeNavView = (viewName === "edit" || viewName === "details") ? "employees" : viewName;
    document.querySelectorAll(".sidebar-nav .nav-link-item").forEach((button) => {
        button.classList.toggle("active", button.dataset.view === activeNavView);
    });

    $("pageTitle").textContent = VIEW_TITLES[viewName];
    $("topbarSection").textContent = VIEW_TITLES[viewName];
    closeMobileSidebar();
    window.scrollTo({ top: 0, behavior: "smooth" });

    if (viewName === "dashboard") {
        loadDashboard();
    } else if (viewName === "employees") {
        loadDepartments().catch(() => {});
        loadEmployees();
    } else if (viewName === "add") {
        clearFormErrors($("addEmployeeForm"));
        loadDepartments().catch(() => {});
    }
}

function openMobileSidebar() {
    document.body.classList.add("sidebar-open");
}

function closeMobileSidebar() {
    document.body.classList.remove("sidebar-open");
}

/* ---------------------- Dashboard ---------------------- */

async function loadDashboard() {
    $("dashboardLoading").classList.remove("d-none");
    try {
        const [stats, employees] = await Promise.all([
            apiRequest(API_BASE + "/statistics"),
            apiRequest(API_BASE)
        ]);

        $("statTotalEmployees").textContent = formatCount(stats.totalEmployees);
        $("statDepartments").textContent = formatCount(stats.departmentCount);
        $("statAverageSalary").textContent = formatSalary(stats.averageSalary);
        $("statTotalPayroll").textContent = formatSalary(stats.totalPayroll);

        renderDepartmentBreakdown(stats.departmentBreakdown || []);
        renderRecentEmployees(employees || []);

        const newHires = Number(stats.newHiresLast30Days) || 0;
        $("newHiresBadge").textContent = newHires + (newHires === 1 ? " new hire" : " new hires") + " in the last 30 days";
        $("newHiresBadge").classList.remove("d-none");
    } catch (error) {
        showToast("Could not load dashboard data: " + error.message, "error");
    } finally {
        $("dashboardLoading").classList.add("d-none");
    }
}

function renderDepartmentBreakdown(breakdown) {
    const tbody = $("departmentBreakdownBody");
    const empty = $("departmentBreakdownEmpty");

    if (breakdown.length === 0) {
        tbody.innerHTML = "";
        empty.classList.remove("d-none");
        return;
    }

    empty.classList.add("d-none");
    tbody.innerHTML = breakdown.map((item) => `
        <tr>
            <td><span class="department-badge" style="${badgeStyle(item.department)}">${escapeHtml(item.department)}</span></td>
            <td class="text-end">${formatCount(item.employeeCount)}</td>
            <td class="text-end salary-cell">${formatSalary(item.averageSalary)}</td>
        </tr>
    `).join("");
}

function renderRecentEmployees(employees) {
    const list = $("recentEmployeesList");
    const empty = $("recentEmployeesEmpty");

    if (employees.length === 0) {
        list.innerHTML = "";
        empty.classList.remove("d-none");
        return;
    }

    empty.classList.add("d-none");
    list.innerHTML = employees.slice(0, 5).map((employee) => `
        <div class="recent-item" data-id="${employee.id}" role="button" tabindex="0"
             aria-label="View details for ${escapeHtml(fullName(employee))}">
            <div class="avatar" style="background:${avatarStyle(fullName(employee))}">${escapeHtml(getInitials(employee.firstName, employee.lastName))}</div>
            <div class="recent-item-info">
                <span class="recent-item-name">${escapeHtml(fullName(employee))}</span>
                <span class="recent-item-meta">${escapeHtml(employee.department)} &middot; ${escapeHtml(employee.designation)}</span>
            </div>
            <span class="recent-item-date">${formatDate(employee.joiningDate)}</span>
        </div>
    `).join("");
}

/* ---------------------- Departments & Directory ---------------------- */

async function loadDepartments() {
    const departments = await apiRequest(API_BASE + "/departments");
    state.departments = departments || [];

    const filter = $("departmentFilter");
    const currentValue = filter.value;
    filter.innerHTML = '<option value="">All Departments</option>' +
        state.departments.map((department) =>
            `<option value="${escapeHtml(department)}">${escapeHtml(department)}</option>`
        ).join("");
    filter.value = state.departments.includes(currentValue) ? currentValue : "";

    const optionsHtml = state.departments.map((department) =>
        `<option value="${escapeHtml(department)}"></option>`
    ).join("");
    $("departmentSuggestions").innerHTML = optionsHtml;
    $("editDepartmentSuggestions").innerHTML = optionsHtml;
}

async function loadEmployees() {
    const keyword = $("searchInput").value.trim();
    const department = $("departmentFilter").value;
    const url = buildEmployeeQuery(keyword, department);

    $("directoryError").classList.add("d-none");
    $("resultsCount").textContent = "Loading...";
    $("employeesLoading").classList.remove("d-none");
    $("employeesTableWrapper").classList.add("d-none");
    $("employeesEmptyState").classList.add("d-none");

    try {
        const employees = await apiRequest(url);
        renderEmployees(employees || [], keyword, department);
    } catch (error) {
        $("employeesLoading").classList.add("d-none");
        const errorBox = $("directoryError");
        errorBox.textContent = "Could not load employees: " + error.message;
        errorBox.classList.remove("d-none");
    }
}

function renderEmployees(employees, keyword, department) {
    $("employeesLoading").classList.add("d-none");

    const countText = employees.length + (employees.length === 1 ? " employee" : " employees");
    $("resultsCount").textContent = "Showing " + countText;

    if (employees.length === 0) {
        $("employeesTableWrapper").classList.add("d-none");
        $("employeesEmptyState").classList.remove("d-none");
        $("employeesEmptyMessage").textContent = (keyword || department)
            ? "No employees match your current search or department filter."
            : "There are no employees yet. Add your first employee to get started.";
        return;
    }

    $("employeesEmptyState").classList.add("d-none");
    $("employeesTableWrapper").classList.remove("d-none");

    $("employeesTableBody").innerHTML = employees.map((employee) => `
        <tr>
            <td>
                <div class="employee-cell">
                    <div class="avatar" style="background:${avatarStyle(fullName(employee))}">${escapeHtml(getInitials(employee.firstName, employee.lastName))}</div>
                    <div>
                        <span class="employee-name">${escapeHtml(fullName(employee))}</span>
                        <span class="employee-id">ID #${escapeHtml(employee.id)}</span>
                    </div>
                </div>
            </td>
            <td class="cell-muted">${escapeHtml(employee.email)}</td>
            <td><span class="department-badge" style="${badgeStyle(employee.department)}">${escapeHtml(employee.department)}</span></td>
            <td class="cell-muted">${escapeHtml(employee.designation)}</td>
            <td class="text-end salary-cell">${formatSalary(employee.salary)}</td>
            <td class="cell-muted">${formatDate(employee.joiningDate)}</td>
            <td class="text-end">
                <div class="action-group">
                    <button type="button" class="action-btn" data-action="view" data-id="${employee.id}"
                            title="View details" aria-label="View details of ${escapeHtml(fullName(employee))}">
                        <svg viewBox="0 0 24 24"><path d="M1 12s4-8 11-8 11 8 11 8-4 8-11 8-11-8-11-8z"></path><circle cx="12" cy="12" r="3"></circle></svg>
                    </button>
                    <button type="button" class="action-btn" data-action="edit" data-id="${employee.id}"
                            title="Edit employee" aria-label="Edit ${escapeHtml(fullName(employee))}">
                        <svg viewBox="0 0 24 24"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"></path><path d="M18.5 2.5a2.12 2.12 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"></path></svg>
                    </button>
                    <button type="button" class="action-btn action-delete" data-action="delete" data-id="${employee.id}"
                            title="Delete employee" aria-label="Delete ${escapeHtml(fullName(employee))}">
                        <svg viewBox="0 0 24 24"><polyline points="3 6 5 6 21 6"></polyline><path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"></path><path d="M10 11v6"></path><path d="M14 11v6"></path><path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"></path></svg>
                    </button>
                </div>
            </td>
        </tr>
    `).join("");
}

/* ---------------------- Form helpers ---------------------- */

function clearFormErrors(form) {
    form.querySelectorAll(".is-invalid").forEach((element) => element.classList.remove("is-invalid"));
    form.querySelectorAll("[data-error-for]").forEach((element) => { element.textContent = ""; });
    const alert = form.querySelector(".alert-danger");
    if (alert) {
        alert.textContent = "";
        alert.classList.add("d-none");
    }
}

function showFormErrors(form, error) {
    clearFormErrors(form);
    const alert = form.querySelector(".alert-danger");

    if (error.validationErrors && Object.keys(error.validationErrors).length > 0) {
        Object.entries(error.validationErrors).forEach(([field, message]) => {
            const input = form.querySelector('[name="' + field + '"]');
            const feedback = form.querySelector('[data-error-for="' + field + '"]');
            if (input) {
                input.classList.add("is-invalid");
            }
            if (feedback) {
                feedback.textContent = message;
            }
        });
        if (alert) {
            alert.textContent = error.message || "Please correct the highlighted fields.";
            alert.classList.remove("d-none");
        }
        return;
    }

    if (error.status === 409) {
        const emailInput = form.querySelector('[name="email"]');
        const emailFeedback = form.querySelector('[data-error-for="email"]');
        if (emailInput) {
            emailInput.classList.add("is-invalid");
        }
        if (emailFeedback) {
            emailFeedback.textContent = error.message;
        }
    }

    if (alert) {
        alert.textContent = error.message;
        alert.classList.remove("d-none");
    }
}

function collectFormPayload(form) {
    const data = new FormData(form);
    const get = (name) => String(data.get(name) || "").trim();
    const salaryValue = get("salary");

    return {
        firstName: get("firstName"),
        lastName: get("lastName"),
        email: get("email"),
        phone: get("phone"),
        department: get("department"),
        designation: get("designation"),
        salary: salaryValue === "" ? null : Number(salaryValue),
        joiningDate: get("joiningDate")
    };
}

async function submitAddForm(event) {
    event.preventDefault();
    const form = $("addEmployeeForm");
    clearFormErrors(form);

    if (!form.reportValidity()) {
        return;
    }

    const submitButton = $("addSubmitBtn");
    submitButton.disabled = true;
    try {
        const created = await apiRequest(API_BASE, {
            method: "POST",
            body: collectFormPayload(form)
        });
        form.reset();
        showToast("Employee '" + fullName(created) + "' created successfully.", "success");
        showView("employees");
    } catch (error) {
        showFormErrors(form, error);
    } finally {
        submitButton.disabled = false;
    }
}

/* ---------------------- Edit Employee ---------------------- */

async function openEditForm(id, returnView) {
    state.editReturnView = returnView || "employees";
    try {
        const employee = await apiRequest(API_BASE + "/" + id);
        const form = $("editEmployeeForm");
        clearFormErrors(form);

        form.elements["id"].value = employee.id;
        form.elements["firstName"].value = employee.firstName;
        form.elements["lastName"].value = employee.lastName;
        form.elements["email"].value = employee.email;
        form.elements["phone"].value = employee.phone;
        form.elements["department"].value = employee.department;
        form.elements["designation"].value = employee.designation;
        form.elements["salary"].value = employee.salary;
        form.elements["joiningDate"].value = employee.joiningDate;

        $("editSubtitle").textContent = "Editing " + fullName(employee) + " (ID #" + employee.id + ")";
        loadDepartments().catch(() => {});
        showView("edit");
    } catch (error) {
        showToast("Could not load employee for editing: " + error.message, "error");
    }
}

async function submitEditForm(event) {
    event.preventDefault();
    const form = $("editEmployeeForm");
    clearFormErrors(form);

    if (!form.reportValidity()) {
        return;
    }

    const id = form.elements["id"].value;
    const submitButton = $("editSubmitBtn");
    submitButton.disabled = true;
    try {
        const updated = await apiRequest(API_BASE + "/" + id, {
            method: "PUT",
            body: collectFormPayload(form)
        });
        showToast("Employee '" + fullName(updated) + "' updated successfully.", "success");
        if (state.editReturnView === "details") {
            openDetails(updated.id);
        } else {
            showView("employees");
        }
    } catch (error) {
        showFormErrors(form, error);
    } finally {
        submitButton.disabled = false;
    }
}

function returnFromEdit() {
    const id = $("editEmployeeForm").elements["id"].value;
    if (state.editReturnView === "details" && id) {
        openDetails(id);
    } else {
        showView("employees");
    }
}

/* ---------------------- Employee Details ---------------------- */

async function openDetails(id) {
    const errorBox = $("detailsError");
    errorBox.classList.add("d-none");
    showView("details");

    try {
        const employee = await apiRequest(API_BASE + "/" + id);
        state.selectedEmployeeId = employee.id;

        $("detailsAvatar").textContent = getInitials(employee.firstName, employee.lastName);
        $("detailsAvatar").style.background = avatarStyle(fullName(employee));
        $("detailsFullName").textContent = fullName(employee);
        $("detailsDesignation").textContent = employee.designation;
        $("detailsEmployeeId").textContent = "ID #" + employee.id;

        $("detailsFirstName").textContent = employee.firstName;
        $("detailsLastName").textContent = employee.lastName;
        $("detailsEmail").textContent = employee.email;
        $("detailsPhone").textContent = employee.phone;
        $("detailsDepartment").textContent = employee.department;
        $("detailsDesignationValue").textContent = employee.designation;
        $("detailsSalary").textContent = formatSalary(employee.salary);
        $("detailsJoiningDate").textContent = formatDate(employee.joiningDate);
    } catch (error) {
        errorBox.textContent = "Could not load employee details: " + error.message;
        errorBox.classList.remove("d-none");
    }
}

/* ---------------------- Delete Confirmation ---------------------- */

function openDeleteModal(id, name, returnView) {
    state.pendingDeleteId = id;
    state.deleteReturnView = returnView || state.currentView;
    $("deleteEmployeeName").textContent = name;

    if (window.bootstrap && window.bootstrap.Modal) {
        window.bootstrap.Modal.getOrCreateInstance($("deleteModal")).show();
    } else if (!window.confirm("Delete " + name + "? This action cannot be undone.")) {
        state.pendingDeleteId = null;
    }
}

async function confirmDelete() {
    const id = state.pendingDeleteId;
    if (!id) {
        return;
    }

    const button = $("confirmDeleteBtn");
    button.disabled = true;
    try {
        await apiRequest(API_BASE + "/" + id, { method: "DELETE" });
        closeDeleteModal();
        showToast("Employee deleted successfully.", "success");
        state.pendingDeleteId = null;

        if (state.deleteReturnView === "details") {
            showView("employees");
        } else if (state.currentView === "dashboard") {
            loadDashboard();
        } else {
            loadDepartments().catch(() => {});
            loadEmployees();
        }
    } catch (error) {
        closeDeleteModal();
        showToast("Could not delete employee: " + error.message, "error");
    } finally {
        button.disabled = false;
    }
}

function closeDeleteModal() {
    if (window.bootstrap && window.bootstrap.Modal) {
        const modal = window.bootstrap.Modal.getInstance($("deleteModal"));
        if (modal) {
            modal.hide();
        }
    }
}

/* ---------------------- Notifications ---------------------- */

function showToast(message, type) {
    if (!window.bootstrap || !window.bootstrap.Toast) {
        window.alert(message);
        return;
    }

    const container = $("toastContainer");
    const toast = document.createElement("div");
    toast.className = "toast toast-" + type;
    toast.setAttribute("role", "status");
    toast.setAttribute("aria-live", "polite");
    toast.setAttribute("aria-atomic", "true");
    toast.innerHTML =
        '<div class="d-flex align-items-center gap-2 p-3">' +
        '<span aria-hidden="true">' + (type === "success" ? "✓" : "!") + '</span>' +
        '<div>' + escapeHtml(message) + '</div>' +
        '<button type="button" class="btn-close btn-close-white ms-auto" data-bs-dismiss="toast" aria-label="Close"></button>' +
        '</div>';

    container.appendChild(toast);
    const bootstrapToast = new window.bootstrap.Toast(toast, { delay: 4500 });
    toast.addEventListener("hidden.bs.toast", () => toast.remove());
    bootstrapToast.show();
}

/* ---------------------- Event Wiring ---------------------- */

function bindEvents() {
    document.querySelectorAll("[data-view]").forEach((element) => {
        element.addEventListener("click", () => showView(element.dataset.view));
    });

    $("sidebarToggleBtn").addEventListener("click", openMobileSidebar);
    $("sidebarCloseBtn").addEventListener("click", closeMobileSidebar);
    $("sidebarBackdrop").addEventListener("click", closeMobileSidebar);

    $("searchInput").addEventListener("input", () => {
        clearTimeout(state.searchTimer);
        state.searchTimer = setTimeout(loadEmployees, 300);
    });
    $("departmentFilter").addEventListener("change", loadEmployees);
    $("clearFiltersBtn").addEventListener("click", () => {
        $("searchInput").value = "";
        $("departmentFilter").value = "";
        loadEmployees();
    });

    $("employeesTableBody").addEventListener("click", (event) => {
        const button = event.target.closest("[data-action]");
        if (!button) {
            return;
        }
        const id = button.dataset.id;
        const action = button.dataset.action;
        const row = button.closest("tr");
        const name = row ? row.querySelector(".employee-name").textContent : "this employee";

        if (action === "view") {
            openDetails(id);
        } else if (action === "edit") {
            openEditForm(id, "employees");
        } else if (action === "delete") {
            openDeleteModal(id, name, "employees");
        }
    });

    $("recentEmployeesList").addEventListener("click", (event) => {
        const item = event.target.closest("[data-id]");
        if (item) {
            openDetails(item.dataset.id);
        }
    });
    $("recentEmployeesList").addEventListener("keydown", (event) => {
        if (event.key !== "Enter" && event.key !== " ") {
            return;
        }
        const item = event.target.closest("[data-id]");
        if (item) {
            event.preventDefault();
            openDetails(item.dataset.id);
        }
    });

    $("addEmployeeForm").addEventListener("submit", submitAddForm);
    $("addEmployeeForm").addEventListener("input", (event) => {
        event.target.classList.remove("is-invalid");
        const feedback = $("addEmployeeForm").querySelector('[data-error-for="' + event.target.name + '"]');
        if (feedback) {
            feedback.textContent = "";
        }
    });

    $("editEmployeeForm").addEventListener("submit", submitEditForm);
    $("editEmployeeForm").addEventListener("input", (event) => {
        event.target.classList.remove("is-invalid");
        const feedback = $("editEmployeeForm").querySelector('[data-error-for="' + event.target.name + '"]');
        if (feedback) {
            feedback.textContent = "";
        }
    });
    $("editBackBtn").addEventListener("click", returnFromEdit);
    $("editCancelBtn").addEventListener("click", returnFromEdit);

    $("detailsEditBtn").addEventListener("click", () => {
        if (state.selectedEmployeeId) {
            openEditForm(state.selectedEmployeeId, "details");
        }
    });
    $("detailsDeleteBtn").addEventListener("click", () => {
        if (state.selectedEmployeeId) {
            openDeleteModal(
                state.selectedEmployeeId,
                $("detailsFullName").textContent,
                "details"
            );
        }
    });

    $("confirmDeleteBtn").addEventListener("click", confirmDelete);
}

document.addEventListener("DOMContentLoaded", () => {
    bindEvents();
    showView("dashboard");
});
