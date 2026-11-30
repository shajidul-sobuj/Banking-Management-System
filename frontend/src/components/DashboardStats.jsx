import React from 'react';

function formatMoney(value) {
  const num = Number(value ?? 0);
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export default function DashboardStats({ summary }) {
  if (!summary) return null;

  return (
    <section className="stats-grid" aria-label="Banking overview">
      <div className="stat-card">
        <div className="stat-label">Total Deposits Balance</div>
        <div className="stat-value mono">BDT {formatMoney(summary.totalDepositsBalance)}</div>
        <div className="stat-sub">Across all customer accounts</div>
      </div>

      <div className="stat-card">
        <div className="stat-label">Total Accounts</div>
        <div className="stat-value">{summary.totalAccounts}</div>
        <div className="stat-sub">{summary.activeAccounts} active accounts</div>
      </div>

      <div className="stat-card">
        <div className="stat-label">Account Breakdown (OOP)</div>
        <div className="stat-value">
          {summary.savingsAccounts} <span style={{ fontSize: 14, fontWeight: 500, color: '#64748b' }}>Sav</span>{' '}
          / {summary.currentAccounts} <span style={{ fontSize: 14, fontWeight: 500, color: '#64748b' }}>Cur</span>
        </div>
        <div className="stat-sub">SavingsAccount &amp; CurrentAccount subclasses</div>
      </div>

      <div className="stat-card">
        <div className="stat-label">Recorded Transactions</div>
        <div className="stat-value">{summary.totalTransactions}</div>
        <div className="stat-sub">Persisted in H2 relational database</div>
      </div>
    </section>
  );
}
