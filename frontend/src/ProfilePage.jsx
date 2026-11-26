import { useEffect, useState } from 'react';
import { CircleHelp, KeyRound, Save, User } from 'lucide-react';
import { api } from './api.js';

export default function ProfilePage({ user, onUserUpdated, onReplayWalkthrough }) {
  const [displayName, setDisplayName] = useState(user.displayName || '');
  const [branches, setBranches] = useState([]);
  const [profileBusy, setProfileBusy] = useState(false);
  const [profileMsg, setProfileMsg] = useState({ type: '', text: '' });

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [passwordBusy, setPasswordBusy] = useState(false);
  const [passwordMsg, setPasswordMsg] = useState({ type: '', text: '' });

  useEffect(() => {
    let alive = true;
    api('/branches').then(data => {
      if (alive) setBranches(Array.isArray(data) ? data : data?.items || []);
    }).catch(() => {});
    return () => { alive = false; };
  }, []);

  async function saveProfile(event) {
    event.preventDefault();
    setProfileBusy(true);
    setProfileMsg({ type: '', text: '' });
    try {
      const updated = await api('/auth/me', {
        method: 'PATCH',
        body: JSON.stringify({ displayName })
      });
      sessionStorage.setItem('apex.user', JSON.stringify(updated));
      onUserUpdated(updated);
      setProfileMsg({ type: 'success', text: 'Profile updated.' });
    } catch (err) {
      setProfileMsg({ type: 'error', text: err.message });
    } finally {
      setProfileBusy(false);
    }
  }

  async function savePassword(event) {
    event.preventDefault();
    setPasswordMsg({ type: '', text: '' });
    if (newPassword !== confirmPassword) {
      setPasswordMsg({ type: 'error', text: 'New password and confirmation do not match.' });
      return;
    }
    setPasswordBusy(true);
    try {
      await api('/auth/change-password', {
        method: 'POST',
        body: JSON.stringify({ currentPassword, newPassword })
      });
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
      setPasswordMsg({ type: 'success', text: 'Password changed successfully. Use your new password next time you sign in.' });
    } catch (err) {
      setPasswordMsg({ type: 'error', text: err.message });
    } finally {
      setPasswordBusy(false);
    }
  }

  return (
    <>
      <header className="page-head">
        <div>
          <div className="eyebrow">ACCOUNT SETTINGS</div>
          <h1>My profile &amp; password</h1>
          <p className="muted">Update your display name, change your password, and review your role and branch access.</p>
        </div>
        <div className="head-actions">
          <button type="button" className="button secondary" onClick={onReplayWalkthrough}>
            <CircleHelp size={16} /> Replay walkthrough
          </button>
        </div>
      </header>

      <div className="dashboard-grid">
        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Profile details</h2>
              <p>Signed in as {user.email}</p>
            </div>
            <User size={18} />
          </div>
          <form className="stack-form" onSubmit={saveProfile}>
            <label>
              Display name
              <input
                required
                maxLength="120"
                value={displayName}
                onChange={e => setDisplayName(e.target.value)}
                placeholder="Your full name"
              />
            </label>
            <label>
              Email address
              <input type="email" value={user.email || ''} disabled />
            </label>
            <div className="detail-grid">
              <span>Role</span>
              <b>{(user.roles || []).map(r => r.replaceAll('_', ' ')).join(', ') || 'User'}</b>
              <span>Accessible branches</span>
              <b>{branches.length ? branches.map(b => `${b.name} (${b.code})`).join(', ') : 'None assigned'}</b>
            </div>
            {profileMsg.text && (
              <div className={profileMsg.type === 'error' ? 'error-banner' : 'success-banner'} role="status">
                {profileMsg.text}
              </div>
            )}
            <button className="button primary" disabled={profileBusy}>
              <Save size={16} /> {profileBusy ? 'Saving…' : 'Save profile'}
            </button>
          </form>
        </section>

        <section className="panel">
          <div className="panel-head">
            <div>
              <h2>Change password</h2>
              <p>Use at least 12 characters for your new password.</p>
            </div>
            <KeyRound size={18} />
          </div>
          <form className="stack-form" onSubmit={savePassword}>
            <label>
              Current password
              <input
                type="password"
                required
                autoComplete="current-password"
                value={currentPassword}
                onChange={e => setCurrentPassword(e.target.value)}
              />
            </label>
            <label>
              New password
              <input
                type="password"
                required
                minLength="12"
                maxLength="72"
                autoComplete="new-password"
                value={newPassword}
                onChange={e => setNewPassword(e.target.value)}
              />
            </label>
            <label>
              Confirm new password
              <input
                type="password"
                required
                minLength="12"
                maxLength="72"
                autoComplete="new-password"
                value={confirmPassword}
                onChange={e => setConfirmPassword(e.target.value)}
              />
            </label>
            {passwordMsg.text && (
              <div className={passwordMsg.type === 'error' ? 'error-banner' : 'success-banner'} role="status">
                {passwordMsg.text}
              </div>
            )}
            <button className="button primary" disabled={passwordBusy}>
              <KeyRound size={16} /> {passwordBusy ? 'Updating…' : 'Update password'}
            </button>
          </form>
        </section>
      </div>
    </>
  );
}
