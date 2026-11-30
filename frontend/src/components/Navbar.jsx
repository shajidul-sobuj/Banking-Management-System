import React from 'react';

export default function Navbar({ activeTab, onTabChange, user, onLogout }) {
  const isAdmin = user?.role === 'ADMIN';

  const tabs = isAdmin
    ? [
        { id: 'accounts', label: 'Accounts' },
        { id: 'transactions', label: 'Deposit / Withdraw / Transfer' },
        { id: 'history', label: 'Transaction History' },
        { id: 'logs', label: 'Audit Logs' },
      ]
    : [
        { id: 'accounts', label: 'My Accounts' },
        { id: 'transactions', label: 'Deposit / Withdraw / Transfer' },
        { id: 'history', label: 'My Transactions' },
      ];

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
          {tabs.map((tab) => (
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

        <div className="user-menu">
          <div className="user-info">
            <span className="user-name">{user?.fullName}</span>
            <span className={`role-pill ${isAdmin ? 'role-admin' : 'role-user'}`}>
              {isAdmin ? 'ADMIN' : 'CUSTOMER'}
            </span>
          </div>
          <button type="button" className="btn-logout" onClick={onLogout}>
            Logout
          </button>
        </div>
      </div>
    </header>
  );
}
