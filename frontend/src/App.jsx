import React, { useCallback, useEffect, useState } from 'react';
import { bankApi } from './api/bankApi';
import Navbar from './components/Navbar';
import DashboardStats from './components/DashboardStats';
import AccountList from './components/AccountList';
import AccountModal from './components/AccountModal';
import TransactionPanel from './components/TransactionPanel';
import TransactionHistory from './components/TransactionHistory';
import AuditLogViewer from './components/AuditLogViewer';

export default function App() {
  const [activeTab, setActiveTab] = useState('accounts');
  const [summary, setSummary] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [auditData, setAuditData] = useState({ file: 'storage/logs/bank-audit.log', entries: [] });
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingAccount, setEditingAccount] = useState(null);
  const [preselectedAccount, setPreselectedAccount] = useState('');

  const [alert, setAlert] = useState(null);

  const showAlert = (type, title, message) => {
    setAlert({ type, title, message });
  };

  const handleApiError = (err) => {
    showAlert('error', err.errorTitle || 'Operation Failed', err.message);
  };

  const refreshAll = useCallback(async () => {
    try {
      const [sumData, accData, txData, logData] = await Promise.all([
        bankApi.getSummary(),
        bankApi.getAccounts(),
        bankApi.getAllTransactions(),
        bankApi.getAuditLogs(60),
      ]);
      setSummary(sumData);
      setAccounts(accData);
      setTransactions(txData);
      setAuditData(logData);
    } catch (err) {
      showAlert(
        'error',
        'Backend Connection Error',
        'Could not reach the Spring Boot API. Make sure the backend server is running (on Render free tier, wait ~30 seconds for cold start and refresh).'
      );
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshAll();
  }, [refreshAll]);

  const handleOpenCreate = () => {
    setEditingAccount(null);
    setModalOpen(true);
  };

  const handleOpenEdit = (account) => {
    setEditingAccount(account);
    setModalOpen(true);
  };

  const handleModalSubmit = async (payload) => {
    try {
      if (editingAccount) {
        await bankApi.updateAccount(editingAccount.id, payload);
        showAlert(
          'success',
          'Account Updated',
          `Account ${editingAccount.accountNumber} was updated successfully.`
        );
      } else {
        const created = await bankApi.createAccount(payload);
        showAlert(
          'success',
          'Account Created',
          `New ${created.accountType} account ${created.accountNumber} opened for ${created.holderName}.`
        );
      }
      setModalOpen(false);
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleDeleteAccount = async (account) => {
    const confirmed = window.confirm(
      `Delete account ${account.accountNumber} (${account.holderName}) and its transaction history?`
    );
    if (!confirmed) return;

    try {
      await bankApi.deleteAccount(account.id);
      showAlert('success', 'Account Deleted', `Account ${account.accountNumber} was removed.`);
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleApplyInterest = async (account) => {
    try {
      const updated = await bankApi.applyInterest(account.id);
      showAlert(
        'success',
        'Interest Credited',
        `Annual interest credited to ${updated.accountNumber}. New balance: BDT ${Number(
          updated.balance
        ).toFixed(2)}.`
      );
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleDownloadStatement = async (account, format) => {
    try {
      await bankApi.downloadStatement(account.id, account.accountNumber, format);
      showAlert(
        'success',
        'Statement Exported',
        `Downloaded ${format.toUpperCase()} statement for ${account.accountNumber} (also archived on server).`
      );
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleDeposit = async (payload) => {
    try {
      const tx = await bankApi.deposit(payload);
      showAlert(
        'success',
        'Deposit Successful',
        `Deposited BDT ${Number(tx.amount).toFixed(2)} into ${tx.accountNumber} (Ref: ${tx.referenceCode}).`
      );
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleWithdraw = async (payload) => {
    try {
      const tx = await bankApi.withdraw(payload);
      showAlert(
        'success',
        'Withdrawal Successful',
        `Withdrew BDT ${Number(tx.amount).toFixed(2)} from ${tx.accountNumber} (Ref: ${tx.referenceCode}).`
      );
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleTransfer = async (payload) => {
    try {
      const txs = await bankApi.transfer(payload);
      showAlert(
        'success',
        'Transfer Completed',
        `Transferred BDT ${Number(payload.amount).toFixed(2)} from ${payload.fromAccountNumber} to ${
          payload.toAccountNumber
        } (Ref: ${txs[0]?.referenceCode}).`
      );
      await refreshAll();
    } catch (err) {
      handleApiError(err);
    }
  };

  const handleQuickTransact = (accountNumber) => {
    setPreselectedAccount(accountNumber);
    setActiveTab('transactions');
  };

  return (
    <div>
      <Navbar activeTab={activeTab} onTabChange={setActiveTab} />

      <main className="container">
        {alert && (
          <div className={`alert ${alert.type === 'success' ? 'alert-success' : 'alert-error'}`}>
            <div>
              <strong>{alert.title}: </strong>
              {alert.message}
            </div>
            <button
              type="button"
              className="alert-close"
              onClick={() => setAlert(null)}
              aria-label="Dismiss alert"
            >
              &times;
            </button>
          </div>
        )}

        <DashboardStats summary={summary} />

        {activeTab === 'accounts' && (
          <AccountList
            accounts={accounts}
            loading={loading}
            onCreateClick={handleOpenCreate}
            onEditClick={handleOpenEdit}
            onDeleteClick={handleDeleteAccount}
            onApplyInterest={handleApplyInterest}
            onDownloadStatement={handleDownloadStatement}
            onQuickTransact={handleQuickTransact}
          />
        )}

        {activeTab === 'transactions' && (
          <TransactionPanel
            accounts={accounts}
            preselectedAccount={preselectedAccount}
            onDeposit={handleDeposit}
            onWithdraw={handleWithdraw}
            onTransfer={handleTransfer}
          />
        )}

        {activeTab === 'history' && (
          <TransactionHistory
            transactions={transactions}
            accounts={accounts}
            onDownloadStatement={handleDownloadStatement}
          />
        )}

        {activeTab === 'logs' && (
          <AuditLogViewer auditData={auditData} onRefresh={refreshAll} />
        )}
      </main>

      <AccountModal
        open={modalOpen}
        editingAccount={editingAccount}
        onClose={() => setModalOpen(false)}
        onSubmit={handleModalSubmit}
      />
    </div>
  );
}
