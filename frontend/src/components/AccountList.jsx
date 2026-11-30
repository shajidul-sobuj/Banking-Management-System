import React, { useMemo, useState } from 'react';

function formatMoney(value) {
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));
}

export default function AccountList({
  accounts,
  loading,
  isAdmin,
  onCreateClick,
  onEditClick,
  onDeleteClick,
  onApplyInterest,
  onDownloadStatement,
  onQuickTransact,
}) {
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('ALL');

  const filtered = useMemo(() => {
    return accounts.filter((acc) => {
      const matchesType = typeFilter === 'ALL' || acc.accountType === typeFilter;
      const q = search.trim().toLowerCase();
      const matchesSearch =
        !q ||
        acc.accountNumber.toLowerCase().includes(q) ||
        acc.holderName.toLowerCase().includes(q) ||
        acc.email.toLowerCase().includes(q);
      return matchesType && matchesSearch;
    });
  }, [accounts, search, typeFilter]);

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">
            {isAdmin ? 'Bank Accounts Directory' : 'My Bank Accounts'}
          </h2>
          <p className="card-subtitle">
            {isAdmin
              ? 'Manage all Savings & Current accounts — Create, Update, Freeze, Credit Interest, Export & Delete'
              : 'View your balances, open additional accounts, make transactions, and download statements'}
          </p>
        </div>

        <div className="toolbar">
          {isAdmin && (
            <input
              type="text"
              className="input"
              placeholder="Search name, email, or acc #..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          )}
          <select
            className="select"
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
            aria-label="Filter by account type"
          >
            <option value="ALL">All Types</option>
            <option value="SAVINGS">Savings</option>
            <option value="CURRENT">Current</option>
          </select>
          <button type="button" className="btn btn-primary" onClick={onCreateClick}>
            + {isAdmin ? 'New Account' : 'Open Account'}
          </button>
        </div>
      </div>

      <div className="table-wrap">
        {loading ? (
          <div className="empty-state">Loading accounts...</div>
        ) : filtered.length === 0 ? (
          <div className="empty-state">
            No bank accounts found. Click <strong>+ {isAdmin ? 'New Account' : 'Open Account'}</strong> to get started.
          </div>
        ) : (
          <table>
            <thead>
              <tr>
                <th>Account #</th>
                <th>Account Holder</th>
                <th>Type &amp; Policy</th>
                <th>Balance (BDT)</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((acc) => (
                <tr key={acc.id}>
                  <td className="mono" style={{ fontWeight: 600 }}>
                    {acc.accountNumber}
                  </td>
                  <td>
                    <div style={{ fontWeight: 600 }}>{acc.holderName}</div>
                    <div style={{ fontSize: 12, color: '#64748b' }}>
                      {acc.email} &bull; {acc.phone}
                    </div>
                  </td>
                  <td>
                    <span
                      className={`badge ${
                        acc.accountType === 'SAVINGS' ? 'badge-savings' : 'badge-current'
                      }`}
                    >
                      {acc.accountType}
                    </span>
                    <div style={{ fontSize: 12, color: '#64748b', marginTop: 4 }}>
                      {acc.policyDescription}
                    </div>
                  </td>
                  <td>
                    <div
                      className={`mono ${
                        Number(acc.balance) < 0 ? 'amount-neg' : ''
                      }`}
                      style={{ fontWeight: 700 }}
                    >
                      {formatMoney(acc.balance)}
                    </div>
                    <div style={{ fontSize: 11.5, color: '#64748b' }}>
                      Max withdraw: {formatMoney(acc.availableWithdrawalLimit)}
                    </div>
                  </td>
                  <td>
                    <span
                      className={`badge ${
                        acc.status === 'ACTIVE'
                          ? 'badge-active'
                          : acc.status === 'FROZEN'
                          ? 'badge-frozen'
                          : 'badge-closed'
                      }`}
                    >
                      {acc.status}
                    </span>
                  </td>
                  <td>
                    <div className="actions-cell">
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => onQuickTransact(acc.accountNumber)}
                      >
                        Transact
                      </button>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => onEditClick(acc)}
                      >
                        Edit
                      </button>
                      {isAdmin && acc.accountType === 'SAVINGS' && (
                        <button
                          type="button"
                          className="btn btn-secondary btn-sm"
                          title={`Credit estimated annual interest: BDT ${formatMoney(
                            acc.estimatedAnnualInterest
                          )}`}
                          onClick={() => onApplyInterest(acc)}
                        >
                          + Interest
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => onDownloadStatement(acc, 'txt')}
                        title="Export statement as TXT file"
                      >
                        TXT
                      </button>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => onDownloadStatement(acc, 'csv')}
                        title="Export statement as CSV file"
                      >
                        CSV
                      </button>
                      {isAdmin && (
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-sm"
                          onClick={() => onDeleteClick(acc)}
                        >
                          Delete
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
