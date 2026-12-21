import { useState } from 'react';
import { Link } from 'react-router-dom';
import api, { errorMessage } from '../api.js';
import { useAuth } from '../AuthContext.jsx';

export default function Profile() {
  const { user, updateUser } = useAuth();
  const [form, setForm] = useState({ name: user.name, githubUsername: user.githubUsername || '' });
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const save = async (e) => {
    e.preventDefault();
    setError(''); setMessage(''); setBusy(true);
    try {
      const { data } = await api.put('/auth/me', {
        name: form.name,
        githubUsername: form.githubUsername.trim().replace(/^@/, ''),
      });
      updateUser(data);
      setForm({ name: data.name, githubUsername: data.githubUsername || '' });
      setMessage('Profile saved. GitHub activity already synced has been matched to your new username.');
    } catch (err) { setError(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <section className="auth raised">
      <Link to="/" className="back muted">‹ All teams</Link>
      <h1>Your profile</h1>
      <form onSubmit={save} className="stack">
        <label>Full name
          <input className="input inset" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required />
        </label>
        <label>Email
          <input className="input inset" value={user.email} disabled />
        </label>
        {user.role === 'STUDENT' && (
          <label>GitHub username <span className="muted">(for example: octocat, no @ or URL)</span>
            <input className="input inset" value={form.githubUsername} onChange={(e) => setForm({ ...form, githubUsername: e.target.value })} />
          </label>
        )}
        {message && <p className="ok" role="status">{message}</p>}
        {error && <p className="error" role="alert">{error}</p>}
        <button className="btn btn-primary" disabled={busy}>{busy ? 'Saving…' : 'Save profile'}</button>
      </form>
    </section>
  );
}
