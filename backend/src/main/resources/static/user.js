const els = {
    form: document.querySelector("#applicationForm"),
    toast: document.querySelector("#toast")
};

els.form.addEventListener("submit", submitApplication);

async function submitApplication(event) {
    event.preventDefault();
    const form = new FormData(els.form);
    const payload = {
        applicantName: text(form, "applicantName"),
        phone: text(form, "phone"),
        nationalId: text(form, "nationalId"),
        monthlyIncome: number(form, "monthlyIncome"),
        monthlyExpenses: number(form, "monthlyExpenses"),
        requestedAmount: number(form, "requestedAmount"),
        purpose: text(form, "purpose"),
        livelihoodType: text(form, "livelihoodType"),
        residenceStabilityMonths: integer(form, "residenceStabilityMonths"),
        hasBankAccount: form.has("hasBankAccount"),
        referenceName: text(form, "referenceName"),
        referencePhone: text(form, "referencePhone"),
        guarantorName: text(form, "guarantorName"),
        guarantorPhone: text(form, "guarantorPhone"),
        consentToDataUse: form.has("consentToDataUse")
    };

    try {
        const created = await request("/api/applications", "POST", payload);
        els.form.reset();
        showToast(`Application #${created.id} submitted. The office will review it soon.`);
    } catch (error) {
        showToast(error.message);
    }
}

async function request(path, method, body) {
    const response = await fetch(path, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body)
    });
    const contentType = response.headers.get("content-type") || "";
    const result = contentType.includes("application/json") ? await response.json() : await response.text();
    if (!response.ok) {
        throw new Error(result.message || result || `Request failed with ${response.status}`);
    }
    return result;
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

function showToast(message) {
    els.toast.textContent = message;
    els.toast.classList.remove("hidden");
    window.clearTimeout(showToast.timer);
    showToast.timer = window.setTimeout(() => {
        els.toast.classList.add("hidden");
    }, 4000);
}
