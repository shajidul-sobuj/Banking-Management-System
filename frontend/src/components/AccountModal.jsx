import React, { useEffect, useState } from 'react';

export default function AccountModal({ open, editingAccount, currentUser, onClose, onSubmit }) {
  const isEditing = Boolean(editingAccount);
  const isAdmin = currentUser?.role === 'ADMIN';

  const [form, setForm] = useState({
    holderName: '',
    email: '',
    phone: '',
    accountType: 'SAVINGS',
    initialDeposit: '1000',
    status: 'ACTIVE',
  });
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (editingAccount) {
      setForm({
        holderName: editingAccount.holderName,
        email: editingAccount.email,
        phone: editingAccount.phone,
        accountType: editingAccount.accountType,
        initialDeposit: String(editingAccount.balance),
        status: editingAccount.status,
      });
    } else {
      setForm({
        holderName: isAdmin ? '' : currentUser?.fullName || '',
        email: isAdmin ? '' : currentUser?.email || '',
        phone: isAdmin ? '' : currentUser?.phone || '',
        accountType: 'SAVINGS',
        initialDeposit: '1000',
        status: 'ACTIVE',
      });
    }
  }, [editingAccount, open, isAdmin, currentUser]);

  if (!open) return null;

  const handleChange = (e) => {
    const { name, value } = e.target;
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      if (isEditing) {
        await onSubmit({
          holderName: form.holderName,
          email: form.email,
          phone: form.phone,
          status: form.status,
        });
      } else {
        await onSubmit({
          holderName: form.holderName,
          email: form.email,
          phone: form.phone,
          accountType: form.accountType,
          initialDeposit: Number(form.initialDeposit),
        });
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true">
      <div className="modal">
        <div className="modal-header">
          <h3>
            {isEditing
              ? `Update Account (${editingAccount.accountNumber})`
              : 'Open New Bank Account'}
          </h3>
          <button type="button" className="alert-close" onClick={onClose} aria-label="Close">
            &times;
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="card-body">
            <div className="form-grid">
              <div className="form-group full">
                <label htmlFor="holderName">Account Holder Name</label>
                <input
                  id="holderName"
                  name="holderName"
                  className="input"
                  required
                  placeholder="e.g., Mahmudul Hasan"
                  value={form.holderName}
                  onChange={handleChange}
                />
              </div>

              <div className="form-group">
                <label htmlFor="email">Email Address</label>
                <input
                  id="email"
                  name="email"
                  type="email"
                  className="input"
                  required
                  disabled={!isAdmin}
                  placeholder="name@example.com"
                  value={form.email}
                  onChange={handleChange}
                />
              </div>

              <div className="form-group">
                <label htmlFor="phone">Phone Number</label>
                <input
                  id="phone"
                  name="phone"
                  className="input"
                  required
                  placeholder="+8801712345678"
                  value={form.phone}
                  onChange={handleChange}
                />
              </div>

              {!isEditing ? (
                <>
                  <div className="form-group">
                    <label htmlFor="accountType">Account Type</label>
                    <select
                      id="accountType"
                      name="accountType"
                      className="select"
                      value={form.accountType}
                      onChange={handleChange}
                    >
                      <option value="SAVINGS">Savings Account (4.5% Interest)</option>
                      <option value="CURRENT">Current Account (10,000 Overdraft)</option>
                    </select>
                  </div>

                  <div className="form-group">
                    <label htmlFor="initialDeposit">Initial Deposit (BDT)</label>
                    <input
                      id="initialDeposit"
                      name="initialDeposit"
                      type="number"
                      step="0.01"
                      min="0"
                      className="input"
                      required
                      value={form.initialDeposit}
                      onChange={handleChange}
                    />
                    <span className="form-hint">
                      {form.accountType === 'SAVINGS'
                        ? 'Min opening balance for Savings: BDT 500.00'
                        : 'Current account allows opening from BDT 0.00'}
                    </span>
                  </div>
                </>
              ) : isAdmin ? (
                <div className="form-group full">
                  <label htmlFor="status">Account Status</label>
                  <select
                    id="status"
                    name="status"
                    className="select"
                    value={form.status}
                    onChange={handleChange}
                  >
                    <option value="ACTIVE">ACTIVE (Transactions allowed)</option>
                    <option value="FROZEN">FROZEN (Transactions blocked)</option>
                    <option value="CLOSED">CLOSED (Account deactivated)</option>
                  </select>
                  <span className="form-hint">
                    Frozen or closed accounts cannot perform deposits, withdrawals, or transfers.
                  </span>
                </div>
              ) : null}
            </div>
          </div>

          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting
                ? 'Saving...'
                : isEditing
                ? 'Save Changes'
                : 'Create Account'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
