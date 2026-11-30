import React, { useCallback, useEffect, useState } from 'react';
import {
  bankApi,
  clearStoredToken,
  getStoredToken,
  setStoredToken,
} from './api/bankApi';
import AuthPage from './components/AuthPage';
import Navbar from './components/Navbar';
import DashboardStats from './components/DashboardStats';
import AccountList from './components/AccountList';
import AccountModal from './components/AccountModal';
import TransactionPanel from './components/TransactionPanel';
import TransactionHistory from './components/TransactionHistory';
import AuditLogViewer from './components/AuditLogViewer';

export default function App() {
  const [user, setUser] = useState(null);
  const [authChecking, setAuthChecking] = useState(true);

  const [activeTab, setActiveTab] = useState('accounts');
  const [summary, setSummary] = useState(null);
  const [accounts, setAccounts] = useState([]);
  const [transactions, setTransactions] = useState([]);
  const [auditData, setAuditData] = useState({ file: 'storage/logs/bank-audit.log', entries: [] });
  const [loading, setLoading] = useState(false);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingAccount, setEditingAccount] = useState(null);
  const [preselectedAccount, setPreselectedAccount] = useState('');

  const [alert, setAlert] = useState(null);

  const showAlert = (type, title, message) => {
    setAlert({ type, title, message });
  };

  useEffect(() => {
    if (alert?.type === 'success') {
      const timer = setTimeout(() => setAlert(null), 5500);
      return () => clearTimeout(timer);
    }
  }, [alert]);

  const handleLogout = useCallback(() => {
    clearStoredToken();
    setUser(null);
    setSummary(null);
    setAccounts([]);
    setTransactions([]);
    setAuditData({ file: 'storage/logs/bank-audit.log', entries: [] });
    setActiveTab('accounts');
    setAlert(null);
  }, []);

  const handleApiError = useCallback(
    (err) => {
      if (err.status === 401) {
        handleLogout();
        showAlert('error', 'Session Expired', err.message || 'Please sign in again.');
        return;
      }
      showAlert('error', err.errorTitle || 'Operation Failed', err.message);
    },
    [handleLogout]
  );

  const refreshAll = useCallback(
    async (activeUser) => {
      const targetUser = activeUser || user;
      if (!targetUser) return;

      setLoading(true);
      try {
        const isAdmin = targetUser.role === 'ADMIN';
        const requests = [
          bankApi.getSummary(),
          bankApi.getAccounts(),
          bankApi.getAllTransactions(),
        ];
        if (isAdmin) {
          requests.push(bankApi.getAuditLogs(60));
        }

        const results = await Promise.all(requests);
        setSummary(results[0]);
        setAccounts(results[1]);
        setTransactions(results[2]);
        if (isAdmin && results[3]) {
          setAuditData(results[3]);
        }
      } catch (err) {
        if (err.status === 401) {
          handleApiError(err);
        } else {
          showAlert(
            'error',
            'Backend Connection Error',
            'Could not reach the Dattapara Bank server. If hosted on Render free tier, wait ~30 seconds for wake-up and refresh.'
          );
        }
      } finally {
        setLoading(false);
      }
    },
    [user, handleApiError]
  );

  // Restore existing session on initial page load
  useEffect(() => {
    const token = getStoredToken();
    if (!token) {
      setAuthChecking(false);
      return;
    }

    bankApi
      .me()
      .then((meUser) => {
        setUser(meUser);
        refreshAll(meUser);
      })
      .catch(() => {
        clearStoredToken();
      })
      .finally(() => {
        setAuthChecking(false);
      });
  }, []);

  const handleLogin = async (credentials) => {
    try {
      const res = await bankApi.login(credentials);
      setStoredToken(res.token);
      setUser(res.user);
      setActiveTab('accounts');
      setAlert(null);
      await refreshAll(res.user);
    } catch (err) {
      showAlert('error', err.errorTitle || 'Sign In Failed', err.message);
    }
  };

  const handleRegister = async (payload) => {
    try {
      const res = await bankApi.register(payload);
      setStoredToken(res.token);
      setUser(res.user);
      setActiveTab('accounts');
      showAlert(
        'success',
        'Welcome to Dattapara Bank',
        `Account created for ${res.user.fullName}. You are now signed in.`
      );
      await refreshAll(res.user);
    } catch (err) {
      showAlert('error', err.errorTitle || 'Registration Failed', err.message);
    }
  };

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
        `Downloaded ${format.toUpperCase()} statement for ${account.accountNumber}.`
      );
      if (user?.role === 'ADMIN') {
        await refreshAll();
      }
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

  if (authChecking) {
    return (
      <div className="auth-page">
        <div className="empty-state" style={{ color: '#ffffff' }}>
          Loading Dattapara Bank...
        </div>
      </div>
    );
  }

  if (!user) {
    return (
      <AuthPage
        onLogin={handleLogin}
        onRegister={handleRegister}
        alert={alert}
        onClearAlert={() => setAlert(null)}
      />
    );
  }

  const isAdmin = user.role === 'ADMIN';

  return (
    <div>
      <Navbar
        activeTab={activeTab}
        onTabChange={setActiveTab}
        user={user}
        onLogout={handleLogout}
      />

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

        <DashboardStats summary={summary} isAdmin={isAdmin} />

        {activeTab === 'accounts' && (
          <AccountList
            accounts={accounts}
            loading={loading}
            isAdmin={isAdmin}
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
            isAdmin={isAdmin}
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

        {isAdmin && activeTab === 'logs' && (
          <AuditLogViewer auditData={auditData} onRefresh={() => refreshAll()} />
        )}
      </main>

      <AccountModal
        open={modalOpen}
        editingAccount={editingAccount}
        currentUser={user}
        onClose={() => setModalOpen(false)}
        onSubmit={handleModalSubmit}
      />
    </div>
  );
}
