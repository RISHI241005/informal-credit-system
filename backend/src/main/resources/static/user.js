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
        const created = await SahayaApi.public.submitApplication(payload);
        els.form.reset();
        showToast(`Application #${created.id} submitted. The office will review it soon.`);
    } catch (error) {
        showToast(error.message);
    }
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
