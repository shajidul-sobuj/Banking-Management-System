const rawBase = (import.meta.env.VITE_API_URL || '').trim().replace(/\/+$/, '');
const API_BASE = rawBase
  ? rawBase.endsWith('/api')
    ? rawBase
    : `${rawBase}/api`
  : '/api';

const TOKEN_KEY = 'dattapara_bank_token';

export function getStoredToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function setStoredToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearStoredToken() {
  localStorage.removeItem(TOKEN_KEY);
}

async function request(endpoint, options = {}) {
  const token = getStoredToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(options.headers || {}),
  };

  const response = await fetch(`${API_BASE}${endpoint}`, {
    ...options,
    headers,
  });

  if (!response.ok) {
    let errorData = null;
    try {
      errorData = await response.json();
    } catch {
      // Fallback if response is not JSON
    }
    const message =
      errorData?.message || `Request failed with status ${response.status}`;
    const err = new Error(message);
    err.status = response.status;
    err.errorTitle = errorData?.error || 'Request Error';
    err.validationErrors = errorData?.validationErrors || null;
    throw err;
  }

  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    return response.json();
  }
  return response.text();
}

export const bankApi = {
  // Auth
  login: (payload) =>
    request('/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  register: (payload) =>
    request('/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  me: () => request('/auth/me'),

  getUsers: () => request('/auth/users'),

  // Accounts
  getSummary: () => request('/accounts/summary'),

  getAccounts: () => request('/accounts'),

  getRecipients: () => request('/accounts/recipients'),

  createAccount: (payload) =>
    request('/accounts', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  updateAccount: (id, payload) =>
    request(`/accounts/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }),

  deleteAccount: (id) =>
    request(`/accounts/${id}`, {
      method: 'DELETE',
    }),

  applyInterest: (id) =>
    request(`/accounts/${id}/apply-interest`, {
      method: 'POST',
    }),

  // Transactions
  getAllTransactions: () => request('/transactions'),

  getAccountTransactions: (id) => request(`/accounts/${id}/transactions`),

  deposit: (payload) =>
    request('/transactions/deposit', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  withdraw: (payload) =>
    request('/transactions/withdraw', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  transfer: (payload) =>
    request('/transactions/transfer', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),

  // Admin Logs & Statements
  getAuditLogs: (limit = 60) => request(`/accounts/audit-logs?limit=${limit}`),

  downloadStatement: async (accountId, accountNumber, format = 'txt') => {
    const token = getStoredToken();
    const response = await fetch(
      `${API_BASE}/accounts/${accountId}/statement?format=${format}`,
      {
        headers: token ? { Authorization: `Bearer ${token}` } : {},
      }
    );
    if (!response.ok) {
      throw new Error('Failed to export account statement.');
    }
    const blob = await response.blob();
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `statement_${accountNumber}.${format}`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};
