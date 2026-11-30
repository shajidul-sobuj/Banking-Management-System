import React from 'react';

const TABS = [
  { id: 'accounts', label: 'Accounts' },
  { id: 'transactions', label: 'Deposit / Withdraw / Transfer' },
  { id: 'history', label: 'Transaction History' },
  { id: 'logs', label: 'Audit Logs' },
];

export default function Navbar({ activeTab, onTabChange }) {
  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand">
          <div className="brand-icon">DB</div>
          <div>
            <h1>Dattapara Bank</h1>
            <span>Banking Management System</span>
          </div>
        </div>

        <nav className="nav-tabs" aria-label="Main navigation">
          {TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              className={`nav-tab ${activeTab === tab.id ? 'active' : ''}`}
              onClick={() => onTabChange(tab.id)}
            >
              {tab.label}
            </button>
          ))}
        </nav>
      </div>
    </header>
  );
}
