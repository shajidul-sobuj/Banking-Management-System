import React, { useMemo, useState } from 'react';

function formatMoney(value) {
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(Number(value ?? 0));
}

function formatDate(iso) {
  if (!iso) return '-';
  return new Date(iso).toLocaleString();
}

export default function TransactionHistory({ transactions, accounts, onDownloadStatement }) {
  const [accountFilter, setAccountFilter] = useState('ALL');
  const [typeFilter, setTypeFilter] = useState('ALL');

  const filtered = useMemo(() => {
    return transactions.filter((tx) => {
      const matchAcc = accountFilter === 'ALL' || tx.accountNumber === accountFilter;
      const matchType = typeFilter === 'ALL' || tx.type === typeFilter;
      return matchAcc && matchType;
    });
  }, [transactions, accountFilter, typeFilter]);

  const selectedAccount = accounts.find((a) => a.accountNumber === accountFilter);

  return (
    <section className="card">
      <div className="card-header">
        <div>
          <h2 className="card-title">Transaction Ledger</h2>
          <p className="card-subtitle">
            Complete history of deposits, withdrawals, transfers, and interest credits
          </p>
        </div>

        <div className="toolbar">
          <select
            className="select"
            value={accountFilter}
            onChange={(e) => setAccountFilter(e.target.value)}
            aria-label="Filter by account"
          >
            <option value="ALL">All Accounts</option>
            {accounts.map((acc) => (
              <option key={acc.id} value={acc.accountNumber}>
                {acc.accountNumber} — {acc.holderName}
              </option>
            ))}
          </select>

          <select
            className="select"
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
            aria-label="Filter by transaction type"
          >
            <option value="ALL">All Types</option>
            <option value="DEPOSIT">DEPOSIT</option>
            <option value="WITHDRAWAL">WITHDRAWAL</option>
            <option value="TRANSFER_IN">TRANSFER_IN</option>
            <option value="TRANSFER_OUT">TRANSFER_OUT</option>
            <option value="INTEREST">INTEREST</option>
          </select>

          {selectedAccount && (
            <>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => onDownloadStatement(selectedAccount, 'txt')}
              >
                Export TXT
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-sm"
                onClick={() => onDownloadStatement(selectedAccount, 'csv')}
              >
                Export CSV
              </button>
            </>
          )}
        </div>
      </div>

      <div className="table-wrap">
        {filtered.length === 0 ? (
          <div className="empty-state">No transactions recorded matching the selected filters.</div>
        ) : (
          <table>
            <thead>
              <tr>
                <th>Reference</th>
                <th>Timestamp</th>
                <th>Account</th>
                <th>Type</th>
                <th>Amount (BDT)</th>
                <th>Balance After</th>
                <th>Description</th>
              </tr>
            </thead>
            <tbody>
              {filtered.map((tx) => {
                const isCredit =
                  tx.type === 'DEPOSIT' || tx.type === 'TRANSFER_IN' || tx.type === 'INTEREST';
                return (
                  <tr key={tx.id}>
                    <td className="mono" style={{ fontSize: 12.5 }}>
                      {tx.referenceCode}
                    </td>
                    <td style={{ fontSize: 12.5, color: '#475569', whiteSpace: 'nowrap' }}>
                      {formatDate(tx.timestamp)}
                    </td>
                    <td>
                      <div className="mono" style={{ fontWeight: 600 }}>
                        {tx.accountNumber}
                      </div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>{tx.holderName}</div>
                    </td>
                    <td>
                      <span className={`badge ${isCredit ? 'badge-credit' : 'badge-debit'}`}>
                        {tx.type}
                      </span>
                    </td>
                    <td className={`mono ${isCredit ? 'amount-pos' : 'amount-neg'}`}>
                      {isCredit ? '+' : '-'}
                      {formatMoney(tx.amount)}
                    </td>
                    <td className="mono">{formatMoney(tx.balanceAfter)}</td>
                    <td style={{ fontSize: 13 }}>
                      {tx.description || '-'}
                      {tx.counterpartyAccount && (
                        <div style={{ fontSize: 11.5, color: '#64748b' }}>
                          Counterparty: <span className="mono">{tx.counterpartyAccount}</span>
                        </div>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </section>
  );
}
