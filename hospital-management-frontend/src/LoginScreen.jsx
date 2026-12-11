import React, { useState } from 'react';
import { HeartPulse, KeyRound, Lock, LogIn, ShieldCheck, User } from 'lucide-react';
import { useAuth } from './AuthContext';
import { extractErrorMessage } from './opUtils';

const QUICK_ROLES = [
  { label: 'Admin', username: 'admin', pass: 'Admin@123', desc: 'Full Access' },
  { label: 'OP Desk', username: 'opdesk', pass: 'OpDesk@123', desc: 'OP Reg + OP Billing' },
  { label: 'IP Desk', username: 'ipdesk', pass: 'IpDesk@123', desc: 'IP Adm + IP Billing' },
  { label: 'Billing', username: 'billing', pass: 'Billing@123', desc: 'OP/IP Billing & Reports' },
  { label: 'Lab Tech', username: 'labtech', pass: 'LabTech@123', desc: 'Sample + Result Entry' },
  { label: 'Pathologist', username: 'pathologist', pass: 'Patho@123', desc: 'Verify + Lab Masters' },
  { label: 'Doctor', username: 'doctor', pass: 'Doctor@123', desc: 'View Clinical + Reports' },
  { label: 'Store Mgr', username: 'storemgr', pass: 'StoreMgr@123', desc: 'Central Store + PO/GRN' }
];

export default function LoginScreen() {
  const { login, idleReasonNotice, clearIdleReasonNotice } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async e => {
    e.preventDefault();
    if (!username.trim() || !password) {
      setError('Enter both username and password.');
      return;
    }
    setBusy(true);
    setError('');
    clearIdleReasonNotice();
    try {
      await login({ username: username.trim(), password });
    } catch (err) {
      setError(extractErrorMessage(err, 'Login failed. Verify your credentials.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      style={{
        minHeight: '100vh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 20,
        background: 'linear-gradient(135deg, #0f172a 0%, #134e4a 60%, #0f766e 100%)'
      }}
    >
      <div
        className="card"
        style={{
          width: '100%',
          maxWidth: 460,
          padding: 28,
          boxShadow: '0 24px 60px rgba(0, 0, 0, 0.35)'
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 20 }}>
          <div className="logo" style={{ width: 44, height: 44, display: 'grid', placeItems: 'center' }}>
            <HeartPulse size={24} />
          </div>
          <div>
            <h1 style={{ fontSize: 20, margin: 0, color: '#0f172a' }}>Health Management Information System (HMIS)</h1>
          </div>
        </div>

        {idleReasonNotice && (
          <div className="notice" style={{ marginBottom: 14 }}>
            {idleReasonNotice}
          </div>
        )}

        {error && (
          <div className="notice" style={{ marginBottom: 14 }}>
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="field" style={{ marginBottom: 14 }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <User size={14} /> Username
            </label>
            <input
              type="text"
              autoFocus
              value={username}
              onChange={e => setUsername(e.target.value)}
              placeholder="Enter staff username"
            />
          </div>

          <div className="field" style={{ marginBottom: 18 }}>
            <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              <Lock size={14} /> Password
            </label>
            <input
              type="password"
              value={password}
              onChange={e => setPassword(e.target.value)}
              placeholder="Enter password"
            />
          </div>

          <button
            type="submit"
            className="btn primary"
            disabled={busy}
            style={{ width: '100%', justifyContent: 'center', padding: '11px 16px' }}
          >
            <LogIn size={16} /> {busy ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div
          style={{
            marginTop: 22,
            paddingTop: 16,
            borderTop: '1px solid #e2e8f0'
          }}
        >
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 6,
              fontSize: 12,
              fontWeight: 600,
              color: '#475569',
              marginBottom: 10
            }}
          >
            <ShieldCheck size={14} /> Quick Demo Accounts (click to fill)
          </div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', gap: 8 }}>
            {QUICK_ROLES.map(item => (
              <button
                key={item.username}
                type="button"
                className="btn light btn-sm"
                style={{ justifyContent: 'flex-start', textAlign: 'left', padding: '6px 10px' }}
                onClick={() => {
                  setUsername(item.username);
                  setPassword(item.pass);
                  setError('');
                }}
              >
                <KeyRound size={12} />
                <span>
                  <b>{item.label}</b> <small style={{ color: '#64748b' }}>({item.username})</small>
                </span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
