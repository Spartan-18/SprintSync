import { useState } from 'react';
import api, { errorMessage } from '../api.js';
import Avatar from './Avatar.jsx';

export default function TeamSettings({ team, canEdit, reloadTeam }) {
  const [repo, setRepo] = useState(team.githubRepo || '');
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [syncing, setSyncing] = useState(false);

  const saveRepo = async (e) => {
    e.preventDefault();
    setError(''); setMessage('');
    try {
      await api.put(`/teams/${team.id}/github`, { githubRepo: repo.trim() });
      await reloadTeam();
      setMessage('Repository saved.');
    } catch (err) { setError(errorMessage(err)); }
  };

  const sync = async () => {
    setError(''); setMessage(''); setSyncing(true);
    try {
      const { data } = await api.post(`/teams/${team.id}/github/sync`);
      setMessage(`Synced ${data.newCommits} new commit(s) and ${data.newPullRequests} new pull request(s).`);
    } catch (err) { setError(errorMessage(err)); } finally { setSyncing(false); }
  };

  return (
    <section className="grid two">
      <div className="card raised">
        <h2>Members</h2>
        <ul className="members">
          {team.members.map((m) => (
            <li key={m.id}>
              <Avatar name={m.name} />
              <div>
                <strong>{m.name}</strong>
                <div className="muted small">{m.githubUsername ? `@${m.githubUsername}` : 'No GitHub username'}</div>
              </div>
            </li>
          ))}
        </ul>
        <p className="muted small">Commits are matched to members by GitHub username, so ask everyone to add theirs when registering.</p>
      </div>

      <div className="card raised stack">
        <h2>GitHub repository</h2>
        <form className="stack" onSubmit={saveRepo}>
          <label>Repository <span className="muted">(owner/name)</span>
            <input className="input inset" value={repo} onChange={(e) => setRepo(e.target.value)} placeholder="your-org/your-repo" disabled={!canEdit} />
          </label>
          {canEdit && <button className="btn">Save repository</button>}
        </form>
        {canEdit && team.githubRepo && (
          <button className="btn btn-primary" onClick={sync} disabled={syncing}>{syncing ? 'Syncing…' : 'Sync commits now'}</button>
        )}
        <p className="muted small">The server also syncs linked repositories automatically every hour.</p>
        {message && <p className="ok" role="status">{message}</p>}
        {error && <p className="error" role="alert">{error}</p>}
      </div>
    </section>
  );
}
