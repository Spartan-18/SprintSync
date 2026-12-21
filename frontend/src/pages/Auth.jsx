import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../AuthContext.jsx';
import { errorMessage } from '../api.js';

export default function Auth() {
  const { login, register } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'STUDENT', githubUsername: '' });
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const set = (key) => (e) => setForm({ ...form, [key]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setBusy(true);
    try {
      if (mode === 'login') await login(form.email, form.password);
      else await register(form);
      navigate('/');
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="auth raised">
      <h1>{mode === 'login' ? 'Welcome back' : 'Create your account'}</h1>
      <p className="muted">
        {mode === 'login'
          ? 'Sign in to plan sprints and see who contributed what.'
          : 'Students track sprints with their team. Faculty review progress.'}
      </p>

      <div className="segmented inset" role="tablist">
        <button type="button" role="tab" aria-selected={mode === 'login'} className={mode === 'login' ? 'active raised-sm' : ''} onClick={() => setMode('login')}>Sign in</button>
        <button type="button" role="tab" aria-selected={mode === 'register'} className={mode === 'register' ? 'active raised-sm' : ''} onClick={() => setMode('register')}>Register</button>
      </div>

      <form onSubmit={submit} className="stack">
        {mode === 'register' && (
          <>
            <label>Full name
              <input className="input inset" value={form.name} onChange={set('name')} required />
            </label>
            <label>I am a
              <select className="input inset" value={form.role} onChange={set('role')}>
                <option value="STUDENT">Student</option>
                <option value="FACULTY">Faculty / mentor</option>
              </select>
            </label>
            {form.role === 'STUDENT' && (
              <label>GitHub username <span className="muted">(optional, links your commits)</span>
                <input className="input inset" value={form.githubUsername} onChange={set('githubUsername')} />
              </label>
            )}
          </>
        )}
        <label>Email
          <input className="input inset" type="email" value={form.email} onChange={set('email')} required autoComplete="email" />
        </label>
        <label>Password
          <input className="input inset" type="password" value={form.password} onChange={set('password')} required minLength={mode === 'register' ? 8 : undefined} autoComplete={mode === 'login' ? 'current-password' : 'new-password'} />
        </label>
        {error && <p className="error" role="alert">{error}</p>}
        <button className="btn btn-primary" disabled={busy}>
          {busy ? 'Please wait…' : mode === 'login' ? 'Sign in' : 'Create account'}
        </button>
      </form>
    </section>
  );
}
