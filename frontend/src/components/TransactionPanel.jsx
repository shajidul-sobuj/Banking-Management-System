import React, { useEffect, useState } from 'react';

function formatMoney(value) {
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));
}

export default function TransactionPanel({
  accounts,
  isAdmin,
  preselectedAccount,
  onDeposit,
  onWithdraw,
  onTransfer,
}) {
  const [mode, setMode] = useState('deposit');
  const [accountNumber, setAccountNumber] = useState('');
  const [toAccountNumber, setToAccountNumber] = useState('');
  const [amount, setAmount] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (preselectedAccount) {
      setAccountNumber(preselectedAccount);
    } else if (accounts.length > 0 && !accountNumber) {
      setAccountNumber(accounts[0].accountNumber);
    }
    if (isAdmin && accounts.length > 1 && !toAccountNumber) {
      const other = accounts.find(
        (a) => a.accountNumber !== (preselectedAccount || accounts[0]?.accountNumber)
      );
      if (other) setToAccountNumber(other.accountNumber);
    }
  }, [accounts, isAdmin, preselectedAccount]);

  const selectedAccountObj = accounts.find((a) => a.accountNumber === accountNumber);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const numericAmount = Number(amount);
      if (mode === 'deposit') {
        await onDeposit({ accountNumber, amount: numericAmount, description });
      } else if (mode === 'withdraw') {
        await onWithdraw({ accountNumber, amount: numericAmount, description });
      } else {
        await onTransfer({
          fromAccountNumber: accountNumber,
          toAccountNumber: toAccountNumber.trim().toUpperCase(),
          amount: numericAmount,
          description,
        });
      }
      setAmount('');
      setDescription('');
      if (!isAdmin && mode === 'transfer') {
        setToAccountNumber('');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="tx-layout">
      <section className="card">
        <div className="card-header">
          <div>
            <h2 className="card-title">Perform Banking Transaction</h2>
            <p className="card-subtitle">
              Real-time Deposit, Withdrawal, and Inter-Account Fund Transfer
            </p>
          </div>
        </div>

        <div className="card-body">
          <div className="segmented" role="tablist">
            <button
              type="button"
              className={mode === 'deposit' ? 'active' : ''}
              onClick={() => setMode('deposit')}
            >
              Deposit
            </button>
            <button
              type="button"
              className={mode === 'withdraw' ? 'active' : ''}
              onClick={() => setMode('withdraw')}
            >
              Withdraw
            </button>
            <button
              type="button"
              className={mode === 'transfer' ? 'active' : ''}
              onClick={() => setMode('transfer')}
            >
              Transfer
            </button>
          </div>

          <form onSubmit={handleSubmit} className="form-grid">
            <div className="form-group full">
              <label htmlFor="srcAcc">
                {mode === 'transfer' ? 'From Account' : 'Select Account'}
              </label>
              <select
                id="srcAcc"
                className="select"
                required
                value={accountNumber}
                onChange={(e) => setAccountNumber(e.target.value)}
              >
                <option value="">-- Select Account --</option>
                {accounts.map((acc) => (
                  <option key={acc.id} value={acc.accountNumber}>
                    {acc.accountNumber} — {acc.holderName} ({acc.accountType} | BDT{' '}
                    {formatMoney(acc.balance)}) [{acc.status}]
                  </option>
                ))}
              </select>
            </div>

            {mode === 'transfer' && (
              <div className="form-group full">
                <label htmlFor="destAcc">Recipient Account Number (To)</label>
                {isAdmin ? (
                  <select
                    id="destAcc"
                    className="select"
                    required
                    value={toAccountNumber}
                    onChange={(e) => setToAccountNumber(e.target.value)}
                  >
                    <option value="">-- Select Recipient Account --</option>
                    {accounts
                      .filter((acc) => acc.accountNumber !== accountNumber)
                      .map((acc) => (
                        <option key={acc.id} value={acc.accountNumber}>
                          {acc.accountNumber} — {acc.holderName} ({acc.accountType})
                        </option>
                      ))}
                  </select>
                ) : (
                  <>
                    <input
                      id="destAcc"
                      type="text"
                      className="input mono"
                      required
                      placeholder="Enter recipient account number (e.g., SAV-123456 or CUR-654321)"
                      value={toAccountNumber}
                      onChange={(e) => setToAccountNumber(e.target.value)}
                    />
                    <span className="form-hint">
                      Recipient account number must be a valid Dattapara Bank account.
                    </span>
                  </>
                )}
              </div>
            )}

            <div className="form-group">
              <label htmlFor="txAmount">Amount (BDT)</label>
              <input
                id="txAmount"
                type="number"
                step="0.01"
                min="0.01"
                required
                className="input"
                placeholder="e.g., 2500.00"
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
              />
              {mode === 'transfer' && selectedAccountObj && (
                <span className="form-hint">
                  Must be less than or equal to your balance (BDT{' '}
                  {formatMoney(selectedAccountObj.balance)}).
                </span>
              )}
            </div>

            <div className="form-group">
              <label htmlFor="txDesc">Description / Reference Note</label>
              <input
                id="txDesc"
                type="text"
                className="input"
                placeholder="Optional note (e.g., Tuition fee)"
                value={description}
                onChange={(e) => setDescription(e.target.value)}
              />
            </div>

            <div className="form-group full">
              <button
                type="submit"
                className={`btn ${mode === 'deposit' ? 'btn-success' : 'btn-primary'}`}
                disabled={submitting || accounts.length === 0}
              >
                {submitting
                  ? 'Processing...'
                  : mode === 'deposit'
                  ? 'Confirm Deposit'
                  : mode === 'withdraw'
                  ? 'Confirm Withdrawal'
                  : 'Execute Transfer'}
              </button>
            </div>
          </form>
        </div>
      </section>

      <aside className="card">
        <div className="card-header">
          <div>
            <h3 className="card-title">Selected Account Rules</h3>
            <p className="card-subtitle">Account limits &amp; transaction policies</p>
          </div>
        </div>
        <div className="card-body" style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {selectedAccountObj ? (
            <div className="info-box">
              <h4>
                {selectedAccountObj.holderName} ({selectedAccountObj.accountNumber})
              </h4>
              <ul>
                <li>
                  <strong>Account Type:</strong>{' '}
                  {selectedAccountObj.accountType === 'SAVINGS'
                    ? 'Savings Account'
                    : 'Current Account'}
                </li>
                <li>
                  <strong>Current Balance:</strong> BDT {formatMoney(selectedAccountObj.balance)}
                </li>
                <li>
                  <strong>Max Withdrawable:</strong> BDT{' '}
                  {formatMoney(selectedAccountObj.availableWithdrawalLimit)}
                </li>
                <li>
                  <strong>Policy:</strong> {selectedAccountObj.policyDescription}
                </li>
                <li>
                  <strong>Status:</strong> {selectedAccountObj.status}
                </li>
              </ul>
            </div>
          ) : (
            <div className="info-box">Select an account to view its balance and withdrawal limits.</div>
          )}

          <div className="info-box">
            <h4>Account Policy Guidelines</h4>
            <ul>
              <li>
                <strong>Transfers</strong> require a valid recipient account number and cannot
                exceed your current available balance.
              </li>
              <li>
                <strong>Savings Accounts</strong> must maintain a minimum balance of{' '}
                <strong>BDT 500.00</strong> and earn <strong>4.50%</strong> annual interest.
              </li>
              <li>
                <strong>Current Accounts</strong> include an overdraft facility up to{' '}
                <strong>BDT 10,000.00</strong> for withdrawals.
              </li>
              <li>
                Transactions are automatically declined on <strong>FROZEN</strong> or{' '}
                <strong>CLOSED</strong> accounts.
              </li>
            </ul>
          </div>
        </div>
      </aside>
    </div>
  );
}
