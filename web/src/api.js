const API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/$/, "");

// Sent only when a protected API returns 401, not for an incorrect login password.
export const SESSION_EXPIRED_EVENT = "stitchflow:session-expired";

export class ApiError extends Error {
  constructor(message, status = 0, fieldErrors = {}) {
    super(message);
    this.name = "ApiError";
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

function friendlyError(status, data, loginRequest = false) {
  if (loginRequest && status === 401) return "Incorrect email or password.";
  if (status === 401) return "Your session has expired. Please sign in again.";
  if (status === 403) return data.message || "You do not have permission to perform this action.";
  if (status === 404) return data.message || "The requested record was not found.";
  if (status === 409) return data.message || data.detail || "This action conflicts with an existing record or a previous decision.";
  if (status === 413) return data.message || "Your uploaded photos exceed the allowed size.";
  if (status >= 500) return "The server could not complete your request. Please try again later.";
  const firstFieldError = Object.values(data.fieldErrors || {})[0];
  return data.message || firstFieldError || data.detail || "The request could not be completed. Please check your input.";
}

async function readResponse(response, { protectedRequest = false, loginRequest = false } = {}) {
  const text = await response.text();
  let data = {};
  if (text) {
    try {
      const parsed = JSON.parse(text);
      if (parsed && typeof parsed === "object") data = parsed;
    } catch {
      // Ignore non-JSON bodies: they may contain HTML/server details not safe for users.
    }
  }

  if (!response.ok) {
    if (response.status === 401 && protectedRequest && typeof window !== "undefined") {
      window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT));
    }
    throw new ApiError(
      friendlyError(response.status, data, loginRequest),
      response.status,
      data.fieldErrors || {},
    );
  }
  return data;
}

async function apiFetch(path, options = {}, flags = {}) {
  let response;
  try {
    response = await fetch(`${API_URL}${path}`, {
      credentials: "include",
      ...options,
    });
  } catch (error) {
    const message = error?.name === "AbortError"
      ? "The request timed out. Please try again."
      : "Cannot connect to the StitchFlow server. Check your connection and try again.";
    throw new ApiError(message);
  }
  return readResponse(response, flags);
}

async function getCsrf() {
  const csrf = await apiFetch("/api/auth/csrf");
  if (!csrf?.headerName || !csrf?.token) {
    throw new ApiError("Could not establish a secure session. Please reload the page.");
  }
  return csrf;
}

async function writeJson(path, method, values, { protectedRequest = true } = {}) {
  const csrf = await getCsrf();
  return apiFetch(path, {
    method,
    headers: {
      "Content-Type": "application/json",
      [csrf.headerName]: csrf.token,
    },
    body: JSON.stringify(values),
  }, { protectedRequest });
}

export function registerCustomer(values) {
  return writeJson("/api/auth/register", "POST", values, { protectedRequest: false });
}

export async function loginUser(email, password) {
  const csrf = await getCsrf();
  const form = new URLSearchParams();
  form.set("email", email);
  form.set("password", password);
  return apiFetch("/api/auth/login", {
    method: "POST",
    headers: {
      "Content-Type": "application/x-www-form-urlencoded",
      [csrf.headerName]: csrf.token,
    },
    body: form.toString(),
  }, { loginRequest: true });
}

// The startup authentication check is not considered session expiry.
export function getCurrentUser() {
  return apiFetch("/api/auth/me");
}

export async function logoutUser() {
  const csrf = await getCsrf();
  return apiFetch("/api/auth/logout", {
    method: "POST",
    headers: { [csrf.headerName]: csrf.token },
  }, { protectedRequest: true });
}

export function getRoleDashboard(role) {
  const paths = {
    CUSTOMER: "/api/customer/dashboard",
    TAILOR: "/api/tailor/dashboard",
    ADMIN: "/api/admin/dashboard",
  };
  if (!paths[role]) throw new ApiError("Unknown account role.");
  return apiFetch(paths[role], {}, { protectedRequest: true });
}

export function createTailorAccount(values) {
  return writeJson("/api/admin/staff", "POST", values);
}

export function getProfile() {
  return apiFetch("/api/profile", {}, { protectedRequest: true });
}

export function updateProfile(values) {
  return writeJson("/api/profile", "PUT", values);
}

export function changePassword(values) {
  return writeJson("/api/profile/change-password", "POST", values);
}

export function forgotPassword(values) {
  return writeJson("/api/auth/forgot-password", "POST", values, { protectedRequest: false });
}

export function resetPassword(values) {
  return writeJson("/api/auth/reset-password", "POST", values, { protectedRequest: false });
}

export async function submitAlterationRequest(values, images) {
  const csrf = await getCsrf();
  const form = new FormData();
  form.append("clothingType", values.clothingType);
  form.append("instructions", values.instructions);
  images.forEach((file) => form.append("images", file));
  return apiFetch("/api/customer/requests", {
    method: "POST",
    headers: { [csrf.headerName]: csrf.token },
    body: form,
  }, { protectedRequest: true });
}

export function listAlterationRequests(role) {
  const prefix = role === "CUSTOMER" ? "customer"
    : role === "TAILOR" ? "tailor"
    : role === "ADMIN" ? "admin" : null;
  if (!prefix) throw new ApiError("Invalid account role.");
  return apiFetch(`/api/${prefix}/requests`, {}, { protectedRequest: true });
}

export function createAlterationQuote(role, requestId, values) {
  const prefix = role === "ADMIN" ? "admin" : role === "TAILOR" ? "tailor" : null;
  if (!prefix) throw new ApiError("Only authorized staff can issue quotations.");
  return writeJson(`/api/${prefix}/requests/${requestId}/quote`, "POST", values);
}

export function decideAlterationQuote(requestId, decision) {
  return writeJson(`/api/customer/requests/${requestId}/quote-decision`, "POST", { decision });
}
