import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api, { errorMessage } from '../api.js';
import { useAuth } from '../AuthContext.jsx';
import Avatar from '../components/Avatar.jsx';

export default function Dashboard() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const isFaculty = user.role === 'FACULTY';
  const [teams, setTeams] = useState(null);
  const [create, setCreate] = useState({ name: '', description: '', githubRepo: '' });
  const [code, setCode] = useState('');
  const [error, setError] = useState('');
  const [facultyOverview, setFacultyOverview] = useState([]);

  useEffect(() => {
    api.get('/teams').then((r) => setTeams(r.data)).catch((e) => setError(errorMessage(e)));
    if (isFaculty) api.get('/faculty/overview').then((r) => setFacultyOverview(r.data)).catch((e) => setError(errorMessage(e)));
  }, [isFaculty]);

  const createTeam = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const { data } = await api.post('/teams', create);
      navigate(`/teams/${data.id}`);
    } catch (err) { setError(errorMessage(err)); }
  };

  const joinTeam = async (e) => {
    e.preventDefault();
    setError('');
    try {
      const { data } = await api.post('/teams/join', { joinCode: code });
      navigate(`/teams/${data.id}`);
    } catch (err) { setError(errorMessage(err)); }
  };

  return (
    <>
      <h1>{isFaculty ? 'All teams' : 'Your teams'}</h1>
      {error && <p className="error" role="alert">{error}</p>}

      {teams && teams.length === 0 && (
        <p className="empty raised">
          {isFaculty ? 'No teams have been created yet.' : 'You are not in a team yet. Create one or join with a code below.'}
        </p>
      )}

      <div className="grid">
        {teams?.map((t) => (
          <Link key={t.id} to={`/teams/${t.id}`} className="card raised team-card">
            <h3>{t.name}</h3>
            <p className="muted clamp">{t.description || 'No description yet.'}</p>
            <div className="avatars">
              {t.members.slice(0, 5).map((m) => <Avatar key={m.id} name={m.name} small />)}
              <span className="muted">{t.members.length} member{t.members.length === 1 ? '' : 's'}</span>
            </div>
          </Link>
        ))}
      </div>

      {isFaculty && <section className="card raised faculty-overview"><h2>Faculty overview</h2><p className="muted">Teams with the most review flags are easiest to spot here.</p><div className="table-wrap"><table><thead><tr><th>Team</th><th>Completion</th><th>Latest sprint velocity</th><th>Previous sprint</th><th>Velocity trend</th><th>Flags</th></tr></thead><tbody>{facultyOverview.map((item) => <tr key={item.teamId}><td><Link className="profile-link" to={`/teams/${item.teamId}`}>{item.teamName}</Link></td><td>{item.completionRate}%</td><td>{item.latestVelocity}</td><td>{item.previousVelocity}</td><td>{item.latestVelocity > item.previousVelocity ? '↑ Improving' : item.latestVelocity < item.previousVelocity ? '↓ Lower' : '→ Steady'}</td><td><strong>{item.flagCount}</strong></td></tr>)}</tbody></table></div></section>}

      {!isFaculty && (
        <div className="grid two">
          <form className="card raised stack" onSubmit={createTeam}>
            <h2>Create a team</h2>
            <label>Team name
              <input className="input inset" value={create.name} onChange={(e) => setCreate({ ...create, name: e.target.value })} required />
            </label>
            <label>What are you building?
              <textarea className="input inset" rows={2} value={create.description} onChange={(e) => setCreate({ ...create, description: e.target.value })} />
            </label>
            <label>GitHub repository <span className="muted">(optional, owner/name)</span>
              <input className="input inset" placeholder="your-org/your-repo" value={create.githubRepo} onChange={(e) => setCreate({ ...create, githubRepo: e.target.value })} />
            </label>
            <button className="btn btn-primary">Create team</button>
          </form>

          <form className="card raised stack" onSubmit={joinTeam}>
            <h2>Join with a code</h2>
            <p className="muted">Ask a teammate for the 6-character code shown on their team page.</p>
            <label>Join code
              <input className="input inset code-input" maxLength={6} value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} required />
            </label>
            <button className="btn btn-primary">Join team</button>
          </form>
        </div>
      )}
    </>
  );
}
