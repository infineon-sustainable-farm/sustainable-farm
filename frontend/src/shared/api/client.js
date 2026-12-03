import axios from "axios";
import i18n from "../i18n/i18n";

const API_BASE_URL = import.meta.env.VITE_API_URL || "";

/** Dispatched on window when the API answers 401 (ADR 0005). */
export const UNAUTHORIZED_EVENT = "sf:unauthorized";

const instance = axios.create({
    baseURL: API_BASE_URL,
    timeout: 10000,
    headers: {
        "Content-Type": "application/json",
    },
});

instance.interceptors.response.use(
    (response) => {
        if (response.status === 204) return { ...response, data: null };
        return response;
    },
    (error) => {
        const status = error.response?.status;
        const body = error.response?.data;
        const apiError = new Error(
            typeof body === "string" ? body : body?.message || error.message
        );
        // Refused by role: one translated message, whatever the screen, instead of the raw reason.
        if (status === 403) apiError.message = i18n.t("common:auth.forbidden");
        apiError.status = status;
        apiError.data = body;
        // The session ended (or never started): app/auth sends the user to the sign-in page.
        if (status === 401 && typeof window !== "undefined") {
            window.dispatchEvent(new CustomEvent(UNAUTHORIZED_EVENT, { detail: { url: error.config?.url } }));
        }
        throw apiError;
    }
);

export const apiClient = {
    get: (endpoint, config) =>
        instance.get(endpoint, config).then((r) => r.data),
    post: (endpoint, data, config) =>
        instance.post(endpoint, data, config).then((r) => r.data),
    put: (endpoint, data, config) =>
        instance.put(endpoint, data, config).then((r) => r.data),
    patch: (endpoint, data, config) =>
        instance.patch(endpoint, data, config).then((r) => r.data),
    delete: (endpoint, config) =>
        instance.delete(endpoint, config).then((r) => r.data),
};
