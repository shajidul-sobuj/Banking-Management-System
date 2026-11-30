import React from 'react';

const TABS = [
  { id: 'accounts', label: 'Accounts (CRUD)' },
  { id: 'transactions', label: 'Deposit / Withdraw / Transfer' },
  { id: 'history', label: 'Transaction History' },
  { id: 'logs', label: 'Audit Logs (File I/O)' },
];

export default function Navbar({ activeTab, onTabChange }) {
  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand">
          <div className="brand-icon">NB</div>
          <div>
            <h1>NexusBank</h1>
            <span>Java OOP Banking Management System</span>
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
