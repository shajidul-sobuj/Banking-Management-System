import React, { useState } from 'react';

export default function AuthPage({ onLogin, onRegister, alert, onClearAlert }) {
  const [mode, setMode] = useState('login');
  const [submitting, setSubmitting] = useState(false);

  const [loginForm, setLoginForm] = useState({
    email: '',
    password: '',
  });

  const [regForm, setRegForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    password: '',
    accountType: 'SAVINGS',
    initialDeposit: '1000',
  });

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await onLogin(loginForm);
    } finally {
      setSubmitting(false);
    }
  };

  const handleRegisterSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      await onRegister({
        ...regForm,
        initialDeposit: Number(regForm.initialDeposit),
      });
    } finally {
      setSubmitting(false);
    }
  };

  const fillDemo = (email, password) => {
    setMode('login');
    setLoginForm({ email, password });
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-header">
          <div className="auth-logo">DB</div>
          <h1>Dattapara Bank</h1>
          <p>Online Banking &amp; Account Management Portal</p>
        </div>

        <div className="auth-body">
          {alert && (
            <div className={`alert ${alert.type === 'success' ? 'alert-success' : 'alert-error'}`}>
              <div>
                <strong>{alert.title}: </strong>
                {alert.message}
              </div>
              <button
                type="button"
                className="alert-close"
                onClick={onClearAlert}
                aria-label="Dismiss"
              >
                &times;
              </button>
            </div>
          )}

          <div className="segmented" style={{ gridTemplateColumns: 'repeat(2, 1fr)' }}>
            <button
              type="button"
              className={mode === 'login' ? 'active' : ''}
              onClick={() => setMode('login')}
            >
              Sign In
            </button>
            <button
              type="button"
              className={mode === 'register' ? 'active' : ''}
              onClick={() => setMode('register')}
            >
              Register Customer
            </button>
          </div>

          {mode === 'login' ? (
            <>
              <form onSubmit={handleLoginSubmit} className="form-grid">
                <div className="form-group full">
                  <label htmlFor="loginEmail">Email Address</label>
                  <input
                    id="loginEmail"
                    type="email"
                    className="input"
                    required
                    placeholder="you@example.com"
                    value={loginForm.email}
                    onChange={(e) => setLoginForm((p) => ({ ...p, email: e.target.value }))}
                  />
                </div>

                <div className="form-group full">
                  <label htmlFor="loginPassword">Password</label>
                  <input
                    id="loginPassword"
                    type="password"
                    className="input"
                    required
                    placeholder="Enter your password"
                    value={loginForm.password}
                    onChange={(e) => setLoginForm((p) => ({ ...p, password: e.target.value }))}
                  />
                </div>

                <div className="form-group full">
                  <button type="submit" className="btn btn-primary" disabled={submitting}>
                    {submitting ? 'Signing In...' : 'Sign In to Dattapara Bank'}
                  </button>
                </div>
              </form>

              <div className="demo-box">
                <div className="demo-title">Quick Demo Access</div>
                <div className="demo-grid">
                  <button
                    type="button"
                    className="demo-btn"
                    onClick={() => fillDemo('admin@dattaparabank.com', 'admin123')}
                  >
                    <strong>Admin Login</strong>
                    <span className="mono">admin@dattaparabank.com</span>
                    <span className="mono">Pass: admin123</span>
                  </button>
                  <button
                    type="button"
                    className="demo-btn"
                    onClick={() => fillDemo('tanvir.ahmed@example.com', 'user123')}
                  >
                    <strong>Customer Login</strong>
                    <span className="mono">tanvir.ahmed@example.com</span>
                    <span className="mono">Pass: user123</span>
                  </button>
                </div>
              </div>
            </>
          ) : (
            <form onSubmit={handleRegisterSubmit} className="form-grid">
              <div className="form-group full">
                <label htmlFor="regName">Full Name</label>
                <input
                  id="regName"
                  className="input"
                  required
                  placeholder="e.g., Shajidul Islam"
                  value={regForm.fullName}
                  onChange={(e) => setRegForm((p) => ({ ...p, fullName: e.target.value }))}
                />
              </div>

              <div className="form-group">
                <label htmlFor="regEmail">Email Address</label>
                <input
                  id="regEmail"
                  type="email"
                  className="input"
                  required
                  placeholder="name@example.com"
                  value={regForm.email}
                  onChange={(e) => setRegForm((p) => ({ ...p, email: e.target.value }))}
                />
              </div>

              <div className="form-group">
                <label htmlFor="regPhone">Phone Number</label>
                <input
                  id="regPhone"
                  className="input"
                  required
                  placeholder="+8801712345678"
                  value={regForm.phone}
                  onChange={(e) => setRegForm((p) => ({ ...p, phone: e.target.value }))}
                />
              </div>

              <div className="form-group full">
                <label htmlFor="regPassword">Password</label>
                <input
                  id="regPassword"
                  type="password"
                  minLength={6}
                  className="input"
                  required
                  placeholder="Minimum 6 characters"
                  value={regForm.password}
                  onChange={(e) => setRegForm((p) => ({ ...p, password: e.target.value }))}
                />
              </div>

              <div className="form-group">
                <label htmlFor="regType">First Account Type</label>
                <select
                  id="regType"
                  className="select"
                  value={regForm.accountType}
                  onChange={(e) => setRegForm((p) => ({ ...p, accountType: e.target.value }))}
                >
                  <option value="SAVINGS">Savings (4.5% Interest)</option>
                  <option value="CURRENT">Current (10,000 Overdraft)</option>
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="regDeposit">Opening Deposit (BDT)</label>
                <input
                  id="regDeposit"
                  type="number"
                  step="0.01"
                  min="0"
                  className="input"
                  required
                  value={regForm.initialDeposit}
                  onChange={(e) => setRegForm((p) => ({ ...p, initialDeposit: e.target.value }))}
                />
                <span className="form-hint">
                  {regForm.accountType === 'SAVINGS'
                    ? 'Min BDT 500.00 for Savings'
                    : 'Min BDT 0.00 for Current'}
                </span>
              </div>

              <div className="form-group full">
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Creating Account...' : 'Create Customer Account'}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
