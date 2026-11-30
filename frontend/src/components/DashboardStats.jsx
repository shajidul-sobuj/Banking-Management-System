import React from 'react';

function formatMoney(value) {
  const num = Number(value ?? 0);
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export default function DashboardStats({ summary, isAdmin }) {
  if (!summary) return null;

  return (
    <section className="stats-grid" aria-label="Banking overview">
      <div className="stat-card stat-card-hero">
        <div className="stat-top">
          <div className="stat-label">
            {isAdmin ? 'Total Bank Deposits' : 'Total Available Balance'}
          </div>
          <div className="stat-icon stat-icon-hero" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <rect x="2" y="5" width="20" height="14" rx="2" />
              <line x1="2" y1="10" x2="22" y2="10" />
            </svg>
          </div>
        </div>
        <div className="stat-value mono">BDT {formatMoney(summary.totalDepositsBalance)}</div>
        <div className="stat-sub">
          {isAdmin ? 'Combined balance across all accounts' : 'Across your Dattapara Bank accounts'}
        </div>
      </div>

      <div className="stat-card">
        <div className="stat-top">
          <div className="stat-label">{isAdmin ? 'Total Accounts' : 'My Accounts'}</div>
          <div className="stat-icon stat-icon-emerald" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2" />
              <circle cx="9" cy="7" r="4" />
              <path d="M22 21v-2a4 4 0 0 0-3-3.87" />
              <path d="M16 3.13a4 4 0 0 1 0 7.75" />
            </svg>
          </div>
        </div>
        <div className="stat-value">{summary.totalAccounts}</div>
        <div className="stat-sub">{summary.activeAccounts} active status</div>
      </div>

      <div className="stat-card">
        <div className="stat-top">
          <div className="stat-label">Account Types</div>
          <div className="stat-icon stat-icon-blue" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <path d="M3 3v18h18" />
              <path d="M18 17V9" />
              <path d="M13 17V5" />
              <path d="M8 17v-3" />
            </svg>
          </div>
        </div>
        <div className="stat-value">
          {summary.savingsAccounts}{' '}
          <span style={{ fontSize: 13.5, fontWeight: 600, color: '#2563eb' }}>Sav</span>
          <span style={{ margin: '0 6px', color: '#cbd5e1', fontWeight: 400 }}>/</span>
          {summary.currentAccounts}{' '}
          <span style={{ fontSize: 13.5, fontWeight: 600, color: '#7c3aed' }}>Cur</span>
        </div>
        <div className="stat-sub">Savings &amp; Current accounts</div>
      </div>

      <div className="stat-card">
        <div className="stat-top">
          <div className="stat-label">Transactions</div>
          <div className="stat-icon stat-icon-purple" aria-hidden="true">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2">
              <polyline points="17 1 21 5 17 9" />
              <path d="M3 11V9a4 4 0 0 1 4-4h14" />
              <polyline points="7 23 3 19 7 15" />
              <path d="M21 13v2a4 4 0 0 1-4 4H3" />
            </svg>
          </div>
        </div>
        <div className="stat-value">{summary.totalTransactions}</div>
        <div className="stat-sub">Total recorded activity</div>
      </div>
    </section>
  );
}
