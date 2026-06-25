(function () {
    const TOKEN_KEY = "sahayaAdminToken";
    const apiBaseUrl = document.querySelector('meta[name="api-base-url"]')?.content?.trim() || "";

    async function request(path, options = {}) {
        const {
            method = "GET",
            body = null,
            authenticated = false
        } = options;

        const headers = { Accept: "application/json" };
        if (body !== null) {
            headers["Content-Type"] = "application/json";
        }
        if (authenticated) {
            headers.Authorization = `Bearer ${token()}`;
        }

        const response = await fetch(`${apiBaseUrl}${path}`, {
            method,
            headers,
            body: body === null ? undefined : JSON.stringify(body)
        });

        const result = await parseResponse(response);
        if (!response.ok) {
            const error = new Error(result?.message || result || `Request failed with ${response.status}`);
            error.status = response.status;
            throw error;
        }
        return result;
    }

    async function parseResponse(response) {
        if (response.status === 204) {
            return null;
        }
        const contentType = response.headers.get("content-type") || "";
        if (contentType.includes("application/json")) {
            return response.json();
        }
        return response.text();
    }

    function token() {
        return localStorage.getItem(TOKEN_KEY);
    }

    function setToken(value) {
        localStorage.setItem(TOKEN_KEY, value);
    }

    function clearToken() {
        localStorage.removeItem(TOKEN_KEY);
    }

    window.SahayaApi = {
        token,
        setToken,
        clearToken,
        public: {
            submitApplication: (payload) => request("/api/applications", {
                method: "POST",
                body: payload
            }),
            login: (payload) => request("/api/auth/admin/login", {
                method: "POST",
                body: payload
            })
        },
        admin: {
            logout: () => request("/api/auth/admin/logout", {
                method: "POST",
                authenticated: true
            }),
            dashboard: () => request("/api/admin/dashboard", {
                authenticated: true
            }),
            applications: (status = "") => {
                const query = status ? `?status=${encodeURIComponent(status)}` : "";
                return request(`/api/admin/applications${query}`, {
                    authenticated: true
                });
            },
            application: (id) => request(`/api/admin/applications/${encodeURIComponent(id)}`, {
                authenticated: true
            }),
            decide: (id, payload) => request(`/api/admin/applications/${encodeURIComponent(id)}/decision`, {
                method: "PATCH",
                body: payload,
                authenticated: true
            }),
            loans: () => request("/api/admin/loans", {
                authenticated: true
            }),
            recordRepayment: (id, payload) => request(`/api/admin/loans/${encodeURIComponent(id)}/repayments`, {
                method: "POST",
                body: payload,
                authenticated: true
            })
        }
    };
}());
