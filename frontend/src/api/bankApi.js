const rawBase = (import.meta.env.VITE_API_URL || '').trim().replace(/\/+$/, '');
const API_BASE = rawBase
  ? rawBase.endsWith('/api')
    ? rawBase
    : `${rawBase}/api`
  : '/api';

async function request(endpoint, options = {}) {
  const response = await fetch(`${API_BASE}${endpoint}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
    ...options,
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
  getSummary: () => request('/accounts/summary'),

  getAccounts: () => request('/accounts'),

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

  getAuditLogs: (limit = 60) => request(`/accounts/audit-logs?limit=${limit}`),

  downloadStatement: async (accountId, accountNumber, format = 'txt') => {
    const response = await fetch(
      `${API_BASE}/accounts/${accountId}/statement?format=${format}`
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
