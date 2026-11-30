import React from 'react';

function getInitials(name) {
  if (!name) return 'U';
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0].toUpperCase())
    .join('');
}

export default function Navbar({ activeTab, onTabChange, user, onLogout }) {
  const isAdmin = user?.role === 'ADMIN';

  const tabs = isAdmin
    ? [
        { id: 'accounts', label: 'Accounts' },
        { id: 'transactions', label: 'Transactions' },
        { id: 'history', label: 'History' },
        { id: 'logs', label: 'Audit Logs' },
      ]
    : [
        { id: 'accounts', label: 'My Accounts' },
        { id: 'transactions', label: 'Transactions' },
        { id: 'history', label: 'History' },
      ];

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <div className="brand">
          <div className="brand-icon">DB</div>
          <div>
            <h1>Dattapara Bank</h1>
            <span>Online Banking Portal</span>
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
          <div className="user-chip">
            <div className="user-avatar">{getInitials(user?.fullName)}</div>
            <div className="user-meta">
              <span className="user-name">{user?.fullName}</span>
              <span className={`role-pill ${isAdmin ? 'role-admin' : 'role-user'}`}>
                {isAdmin ? 'ADMIN' : 'CUSTOMER'}
              </span>
            </div>
          </div>
          <button type="button" className="btn-logout" onClick={onLogout}>
            Logout
          </button>
        </div>
      </div>
    </header>
  );
}
