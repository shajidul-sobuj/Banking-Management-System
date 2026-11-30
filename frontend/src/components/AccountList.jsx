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
  const [copiedAcc, setCopiedAcc] = useState('');

  const handleCopy = (accNumber) => {
    navigator.clipboard?.writeText(accNumber);
    setCopiedAcc(accNumber);
    setTimeout(() => setCopiedAcc(''), 1800);
  };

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
              ? 'Manage all customer accounts, freeze/activate status, credit interest, and export statements'
              : 'Your personal Dattapara Bank account cards, balances, and instant statements'}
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

      {loading ? (
        <div className="empty-state">Loading accounts...</div>
      ) : filtered.length === 0 ? (
        <div className="empty-state">
          No bank accounts found. Click{' '}
          <strong>+ {isAdmin ? 'New Account' : 'Open Account'}</strong> to get started.
        </div>
      ) : !isAdmin ? (
        /* Customer Card Layout */
        <div className="account-cards-grid">
          {filtered.map((acc) => (
            <article key={acc.id} className="bank-card">
              <div
                className={`bank-card-top ${
                  acc.accountType === 'SAVINGS' ? 'bank-card-savings' : 'bank-card-current'
                }`}
              >
                <div className="bank-card-row">
                  <span className="badge badge-glass">{acc.accountType} ACCOUNT</span>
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
                </div>

                <div className="bank-card-num-wrap">
                  <span className="bank-card-num mono">{acc.accountNumber}</span>
                  <button
                    type="button"
                    className="copy-btn"
                    onClick={() => handleCopy(acc.accountNumber)}
                  >
                    {copiedAcc === acc.accountNumber ? 'Copied!' : 'Copy'}
                  </button>
                </div>

                <div className="bank-card-balance-label">Current Balance</div>
                <div className="bank-card-balance mono">BDT {formatMoney(acc.balance)}</div>
              </div>

              <div className="bank-card-body">
                <div className="bank-card-meta">
                  <div className="meta-item">
                    <span>Account Holder</span>
                    <strong>{acc.holderName}</strong>
                  </div>
                  <div className="meta-item">
                    <span>Max Withdrawable</span>
                    <strong className="mono">BDT {formatMoney(acc.availableWithdrawalLimit)}</strong>
                  </div>
                  <div className="meta-item">
                    <span>Email</span>
                    <strong>{acc.email}</strong>
                  </div>
                  <div className="meta-item">
                    <span>Phone</span>
                    <strong>{acc.phone}</strong>
                  </div>
                </div>

                <div className="bank-card-policy">{acc.policyDescription}</div>
              </div>

              <div className="bank-card-actions">
                <button
                  type="button"
                  className="btn btn-primary btn-sm"
                  onClick={() => onQuickTransact(acc.accountNumber)}
                >
                  Deposit / Transfer
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => onEditClick(acc)}
                >
                  Edit Info
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => onDownloadStatement(acc, 'txt')}
                >
                  TXT
                </button>
                <button
                  type="button"
                  className="btn btn-secondary btn-sm"
                  onClick={() => onDownloadStatement(acc, 'csv')}
                >
                  CSV
                </button>
              </div>
            </article>
          ))}
        </div>
      ) : (
        /* Admin Directory Table */
        <div className="table-wrap">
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
                  <td className="mono" style={{ fontWeight: 600, whiteSpace: 'nowrap' }}>
                    {acc.accountNumber}
                    <button
                      type="button"
                      className="copy-btn-subtle"
                      onClick={() => handleCopy(acc.accountNumber)}
                      title="Copy account number"
                    >
                      {copiedAcc === acc.accountNumber ? '✓' : 'Copy'}
                    </button>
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
                      className={`mono ${Number(acc.balance) < 0 ? 'amount-neg' : ''}`}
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
                        className="btn btn-primary btn-sm"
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
                      {acc.accountType === 'SAVINGS' && (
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
                      >
                        TXT
                      </button>
                      <button
                        type="button"
                        className="btn btn-secondary btn-sm"
                        onClick={() => onDownloadStatement(acc, 'csv')}
                      >
                        CSV
                      </button>
                      <button
                        type="button"
                        className="btn btn-danger-outline btn-sm"
                        onClick={() => onDeleteClick(acc)}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
