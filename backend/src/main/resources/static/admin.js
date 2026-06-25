const TOKEN_KEY = "sahayaAdminToken";

let selectedApplication = null;
let pendingDecisionStatus = "APPROVED";

const els = {
    loginPanel: document.querySelector("#loginPanel"),
    workspacePanel: document.querySelector("#workspacePanel"),
    loginForm: document.querySelector("#loginForm"),
    logoutButton: document.querySelector("#logoutButton"),
    statusFilter: document.querySelector("#statusFilter"),
    refreshButton: document.querySelector("#refreshButton"),
    statsGrid: document.querySelector("#statsGrid"),
    applicationList: document.querySelector("#applicationList"),
    decisionEmpty: document.querySelector("#decisionEmpty"),
    decisionForm: document.querySelector("#decisionForm"),
    riskMeter: document.querySelector("#riskMeter"),
    loanList: document.querySelector("#loanList"),
    repaymentForm: document.querySelector("#repaymentForm"),
    toast: document.querySelector("#toast")
};

document.addEventListener("DOMContentLoaded", init);

function init() {
    els.loginForm.addEventListener("submit", submitLogin);
    els.logoutButton.addEventListener("click", logout);
    els.statusFilter.addEventListener("change", loadApplications);
    els.refreshButton.addEventListener("click", refreshAll);
    els.decisionForm.addEventListener("submit", submitDecision);
    els.repaymentForm.addEventListener("submit", submitRepayment);
    els.decisionForm.querySelectorAll("button[data-status]").forEach((button) => {
        button.addEventListener("click", () => {
            pendingDecisionStatus = button.dataset.status;
        });
    });

    if (token()) {
        showWorkspace();
        refreshAll();
    }
}

async function submitLogin(event) {
    event.preventDefault();
    const form = new FormData(els.loginForm);
    try {
        const session = await publicRequest("/api/auth/admin/login", "POST", {
            username: text(form, "username"),
            password: text(form, "password")
        });
        localStorage.setItem(TOKEN_KEY, session.token);
        showToast(`Welcome, ${session.displayName}.`);
        showWorkspace();
        await refreshAll();
    } catch (error) {
        showToast(error.message);
    }
}

async function logout() {
    try {
        await adminRequest("/api/auth/admin/logout", "POST", {});
    } catch (error) {
        // Expired sessions are cleared locally below.
    }
    localStorage.removeItem(TOKEN_KEY);
    selectedApplication = null;
    els.workspacePanel.classList.add("hidden");
    els.loginPanel.classList.remove("hidden");
    els.logoutButton.classList.add("hidden");
}

function showWorkspace() {
    els.loginPanel.classList.add("hidden");
    els.workspacePanel.classList.remove("hidden");
    els.logoutButton.classList.remove("hidden");
}

async function refreshAll() {
    await Promise.all([loadDashboard(), loadApplications(), loadLoans()]);
}

async function loadDashboard() {
    try {
        const stats = await adminRequest("/api/admin/dashboard");
        els.statsGrid.innerHTML = `
            ${stat("Pending", stats.pendingApplications)}
            ${stat("Active loans", stats.activeLoans)}
            ${stat("Collected", money(stats.totalCollected))}
        `;
    } catch (error) {
        handleAdminError(error);
    }
}

async function loadApplications() {
    const filter = els.statusFilter.value;
    const query = filter ? `?status=${filter}` : "";
    try {
        const applications = await adminRequest(`/api/admin/applications${query}`);
        if (!applications.length) {
            els.applicationList.innerHTML = `<div class="empty-state">No applications found.</div>`;
            return;
        }
        els.applicationList.innerHTML = applications.map(renderApplication).join("");
        els.applicationList.querySelectorAll("button[data-review-id]").forEach((button) => {
            button.addEventListener("click", () => selectApplication(applications, button.dataset.reviewId));
        });
    } catch (error) {
        handleAdminError(error);
    }
}

async function loadLoans() {
    try {
        const loans = await adminRequest("/api/admin/loans");
        const activeLoans = loans.filter((loan) => loan.status === "ACTIVE");
        const select = els.repaymentForm.elements.loanId;
        select.innerHTML = activeLoans.map((loan) => (
            `<option value="${loan.id}">#${loan.id} ${escapeHtml(loan.borrowerName)} - ${money(loan.outstandingAmount)}</option>`
        )).join("");
        if (!loans.length) {
            els.loanList.innerHTML = `<div class="empty-state">No loans yet.</div>`;
            return;
        }
        els.loanList.innerHTML = loans.map(renderLoan).join("");
    } catch (error) {
        handleAdminError(error);
    }
}

function selectApplication(applications, id) {
    selectedApplication = applications.find((application) => String(application.id) === String(id));
    if (!selectedApplication || selectedApplication.status !== "PENDING") {
        els.decisionForm.classList.add("hidden");
        els.decisionEmpty.classList.remove("hidden");
        els.decisionEmpty.textContent = "Only pending applications can be reviewed.";
        return;
    }

    els.decisionEmpty.classList.add("hidden");
    els.decisionForm.classList.remove("hidden");
    els.decisionForm.elements.applicationId.value = selectedApplication.id;
    els.decisionForm.elements.approvedAmount.value = selectedApplication.maxEligibleAmount || selectedApplication.requestedAmount;
    els.decisionForm.elements.officerNote.value = `Score ${selectedApplication.informalScore}, ${selectedApplication.riskBand} risk`;
    els.riskMeter.innerHTML = riskMeter(selectedApplication);
}

async function submitDecision(event) {
    event.preventDefault();
    const form = new FormData(els.decisionForm);
    const applicationId = form.get("applicationId");
    if (!applicationId) {
        showToast("Select an application first.");
        return;
    }

    const payload = {
        status: pendingDecisionStatus,
        officerNote: text(form, "officerNote")
    };
    if (pendingDecisionStatus === "APPROVED") {
        payload.approvedAmount = number(form, "approvedAmount");
        payload.interestRatePercent = number(form, "interestRatePercent");
        payload.termMonths = integer(form, "termMonths");
    }

    try {
        await adminRequest(`/api/admin/applications/${applicationId}/decision`, "PATCH", payload);
        selectedApplication = null;
        els.decisionForm.classList.add("hidden");
        els.decisionEmpty.classList.remove("hidden");
        els.decisionEmpty.textContent = "Select a pending application.";
        showToast(`Application ${pendingDecisionStatus.toLowerCase()}.`);
        await refreshAll();
    } catch (error) {
        handleAdminError(error);
    }
}

async function submitRepayment(event) {
    event.preventDefault();
    const form = new FormData(els.repaymentForm);
    const loanId = form.get("loanId");
    if (!loanId) {
        showToast("No active loan selected.");
        return;
    }

    try {
        await adminRequest(`/api/admin/loans/${loanId}/repayments`, "POST", {
            amount: number(form, "amount"),
            note: text(form, "note")
        });
        els.repaymentForm.reset();
        showToast("Payment recorded.");
        await refreshAll();
    } catch (error) {
        handleAdminError(error);
    }
}

function renderApplication(application) {
    const status = application.status.toLowerCase();
    const risk = application.riskBand.toLowerCase();
    const action = application.status === "PENDING"
        ? `<button data-review-id="${application.id}" type="button">Review</button>`
        : "";
    return `
        <article class="record ${status}">
            <div class="record-header">
                <div>
                    <div class="record-title">#${application.id} ${escapeHtml(application.applicantName)}</div>
                    <div class="record-meta">${escapeHtml(application.phone)} - ${escapeHtml(application.livelihoodType || "Livelihood not listed")}</div>
                </div>
                <span class="pill ${risk}">${application.riskBand} ${application.informalScore}</span>
            </div>
            <div class="meter small"><span class="${risk}" style="width:${application.informalScore}%"></span></div>
            <div class="record-meta">Requested ${money(application.requestedAmount)} - Eligible ${money(application.maxEligibleAmount)}</div>
            <div class="record-meta">${escapeHtml(application.purpose)}</div>
            <div class="record-actions">
                <span class="pill">${application.status}</span>
                ${action}
            </div>
        </article>
    `;
}

function renderLoan(loan) {
    const status = loan.status.toLowerCase();
    return `
        <article class="record ${status}">
            <div class="record-header">
                <div>
                    <div class="record-title">Loan #${loan.id} ${escapeHtml(loan.borrowerName)}</div>
                    <div class="record-meta">Application #${loan.applicationId} - ${loan.termMonths} months at ${loan.interestRatePercent}%</div>
                </div>
                <span class="pill">${loan.status}</span>
            </div>
            <div class="record-meta">Principal ${money(loan.principalAmount)} - Outstanding ${money(loan.outstandingAmount)}</div>
        </article>
    `;
}

function riskMeter(application) {
    const risk = application.riskBand.toLowerCase();
    return `
        <div class="risk-card ${risk}">
            <div>
                <span class="eyebrow">Risk meter</span>
                <strong>${application.riskBand} risk</strong>
                <p>Informal score: ${application.informalScore}/100</p>
            </div>
            <div class="meter"><span class="${risk}" style="width:${application.informalScore}%"></span></div>
        </div>
    `;
}

async function publicRequest(path, method = "GET", body = null) {
    return request(path, method, body, false);
}

async function adminRequest(path, method = "GET", body = null) {
    return request(path, method, body, true);
}

async function request(path, method, body, authenticated) {
    const headers = { "Content-Type": "application/json" };
    if (authenticated) {
        headers.Authorization = `Bearer ${token()}`;
    }
    const options = { method, headers };
    if (body !== null) {
        options.body = JSON.stringify(body);
    }
    const response = await fetch(path, options);
    const contentType = response.headers.get("content-type") || "";
    const result = contentType.includes("application/json") ? await response.json() : await response.text();
    if (!response.ok) {
        const error = new Error(result.message || result || `Request failed with ${response.status}`);
        error.status = response.status;
        throw error;
    }
    return result;
}

function handleAdminError(error) {
    if (error.status === 401) {
        showToast("Please login again.");
        logout();
        return;
    }
    showToast(error.message);
}

function token() {
    return localStorage.getItem(TOKEN_KEY);
}

function stat(label, value) {
    return `<div class="stat"><span>${label}</span><strong>${value}</strong></div>`;
}

function text(form, name) {
    const value = form.get(name);
    return value === null ? "" : String(value).trim();
}

function number(form, name) {
    const value = Number(form.get(name));
    return Number.isFinite(value) ? value : 0;
}

function integer(form, name) {
    return Math.trunc(number(form, name));
}

function money(value) {
    const numeric = Number(value || 0);
    return numeric.toLocaleString(undefined, {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    });
}

function escapeHtml(value) {
    return String(value || "")
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}

function showToast(message) {
    els.toast.textContent = message;
    els.toast.classList.remove("hidden");
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(() => {
        els.toast.classList.add("hidden");
    }, 3600);
}
