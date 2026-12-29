const API_ORIGIN = import.meta.env.VITE_API_ORIGIN || 'http://localhost:8080';
export const API_BASE = `${API_ORIGIN}/api`;

const TOKEN_KEY = 'findit_token';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  else localStorage.removeItem(TOKEN_KEY);
}

export function resolveImageUrl(imageUrl) {
  if (!imageUrl) return null;
  if (imageUrl.startsWith('http://') || imageUrl.startsWith('https://')) return imageUrl;
  return `${API_ORIGIN}${imageUrl}`;
}

export function getRoleHome(role) {
  switch (role) {
    case 'ADMIN':
      return '/admin';
    case 'MODERATOR':
      return '/moderator';
    case 'STAFF':
      return '/staff';
    default:
      return '/student';
  }
}

export async function apiFetch(path, options = {}) {
  const token = getToken();
  const isFormData = options.body instanceof FormData;

  const headers = {
    ...(isFormData ? {} : { 'Content-Type': 'application/json' }),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  };

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (response.status === 204) {
    return null;
  }

  let payload = null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    try {
      payload = await response.json();
    } catch {
      payload = null;
    }
  } else {
    try {
      const text = await response.text();
      payload = text ? { message: text } : null;
    } catch {
      payload = null;
    }
  }

  if (!response.ok) {
    const err = new Error(payload?.message || `Request failed (${response.status})`);
    err.status = response.status;
    err.fieldErrors = payload?.fieldErrors || null;
    throw err;
  }

  return payload;
}

function buildQuery(params = {}) {
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') qs.set(k, v);
  });
  const query = qs.toString();
  return query ? `?${query}` : '';
}

export const api = {
  // Auth
  login: (data) => apiFetch('/auth/login', { method: 'POST', body: JSON.stringify(data) }),
  register: (data) => apiFetch('/auth/register', { method: 'POST', body: JSON.stringify(data) }),
  me: () => apiFetch('/auth/me'),

  // Users
  getProfile: () => apiFetch('/users/me'),
  updateProfile: (data) => apiFetch('/users/me', { method: 'PUT', body: JSON.stringify(data) }),

  // Notifications
  getNotifications: () => apiFetch('/notifications'),
  getUnreadNotificationsCount: () => apiFetch('/notifications/unread-count'),
  markNotificationRead: (id) => apiFetch(`/notifications/${id}/read`, { method: 'PATCH' }),
  markAllNotificationsRead: () => apiFetch('/notifications/read-all', { method: 'POST' }),

  // Student Dashboard
  getDashboardStats: () => apiFetch('/dashboard/stats'),

  // Items
  getItems: (params = {}) => apiFetch(`/items${buildQuery(params)}`),
  getCategories: () => apiFetch('/items/categories'),
  getMyItems: () => apiFetch('/items/my'),
  getItem: (id) => apiFetch(`/items/${id}`),
  createItem: (data) => apiFetch('/items', { method: 'POST', body: JSON.stringify(data) }),
  updateItem: (id, data) => apiFetch(`/items/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
  deleteItem: (id) => apiFetch(`/items/${id}`, { method: 'DELETE' }),
  uploadItemImage: (id, file) => {
    const fd = new FormData();
    fd.append('file', file);
    return apiFetch(`/items/${id}/image`, { method: 'POST', body: fd });
  },
  flagItem: (id, reason) => apiFetch(`/items/${id}/flag`, { method: 'POST', body: JSON.stringify({ reason }) }),

  // Claims
  submitClaim: (itemId, proof) =>
    apiFetch(`/items/${itemId}/claims`, { method: 'POST', body: JSON.stringify({ proof }) }),
  getMyClaims: () => apiFetch('/claims/my'),
  getIncomingClaims: () => apiFetch('/claims/incoming'),
  getItemClaims: (itemId) => apiFetch(`/items/${itemId}/claims`),
  reviewClaim: (claimId, status, reviewNote) =>
    apiFetch(`/claims/${claimId}/review`, {
      method: 'PATCH',
      body: JSON.stringify({ status, reviewNote }),
    }),
  disputeClaim: (claimId, reason) =>
    apiFetch(`/claims/${claimId}/dispute`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    }),

  // Staff / Helpdesk
  getStaffStats: () => apiFetch('/staff/stats'),
  getStaffItems: (filter = 'all') => apiFetch(`/staff/items${buildQuery({ filter })}`),
  staffVerifyItem: (id, staffNotes) =>
    apiFetch(`/staff/items/${id}/verify`, { method: 'PATCH', body: JSON.stringify({ staffNotes }) }),
  staffUpdateItemStatus: (id, status, staffNotes) =>
    apiFetch(`/staff/items/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status, staffNotes }) }),
  staffHandoverItem: (id, data) =>
    apiFetch(`/staff/items/${id}/handover`, { method: 'PATCH', body: JSON.stringify(data) }),
  getStaffClaims: () => apiFetch('/staff/claims'),
  staffReviewClaim: (id, status, reviewNote) =>
    apiFetch(`/staff/claims/${id}/review`, { method: 'PATCH', body: JSON.stringify({ status, reviewNote }) }),
  staffHandoverClaim: (id, data) =>
    apiFetch(`/staff/claims/${id}/handover`, { method: 'POST', body: JSON.stringify(data) }),
  getStaffHandovers: () => apiFetch('/staff/handovers'),
  getStaffActivity: () => apiFetch('/staff/activity'),

  // Moderator
  getModeratorStats: () => apiFetch('/moderator/stats'),
  getModeratorItems: (filter = 'flagged') => apiFetch(`/moderator/items${buildQuery({ filter })}`),
  moderatorReviewItem: (id, decision, reason) =>
    apiFetch(`/moderator/items/${id}/review`, { method: 'PATCH', body: JSON.stringify({ decision, reason }) }),
  getModeratorDuplicates: () => apiFetch('/moderator/duplicates'),
  getDisputedClaims: () => apiFetch('/moderator/claims/disputed'),
  resolveDisputedClaim: (id, status, moderationNote) =>
    apiFetch(`/moderator/claims/${id}/resolve`, { method: 'PATCH', body: JSON.stringify({ status, moderationNote }) }),
  getModeratorUsers: () => apiFetch('/moderator/users'),
  getModeratorActivity: () => apiFetch('/moderator/activity'),

  // Admin
  getAdminStats: () => apiFetch('/admin/stats'),
  getAdminUsers: () => apiFetch('/admin/users'),
  createAdminUser: (data) => apiFetch('/admin/users', { method: 'POST', body: JSON.stringify(data) }),
  updateAdminUser: (id, data) => apiFetch(`/admin/users/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
  updateUserRole: (id, role) =>
    apiFetch(`/admin/users/${id}/role`, { method: 'PATCH', body: JSON.stringify({ role }) }),
  updateUserStatus: (id, enabled) =>
    apiFetch(`/admin/users/${id}/status`, { method: 'PATCH', body: JSON.stringify({ enabled }) }),
  getAdminItems: (params = {}) => apiFetch(`/admin/items${buildQuery(params)}`),
  unflagItem: (id) => apiFetch(`/admin/items/${id}/unflag`, { method: 'POST' }),
  adminDeleteItem: (id) => apiFetch(`/admin/items/${id}`, { method: 'DELETE' }),
  getAdminClaims: () => apiFetch('/admin/claims'),
  getAdminActivity: () => apiFetch('/admin/activity'),
  getAdminCategories: () => apiFetch('/admin/categories'),
  createCategory: (data) => apiFetch('/admin/categories', { method: 'POST', body: JSON.stringify(data) }),
  updateCategory: (id, data) => apiFetch(`/admin/categories/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
  toggleCategoryStatus: (id, active) =>
    apiFetch(`/admin/categories/${id}/status`, { method: 'PATCH', body: JSON.stringify({ active }) }),
};
