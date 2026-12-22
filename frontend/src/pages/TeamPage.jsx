import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import api, { errorMessage } from '../api.js';
import { useAuth } from '../AuthContext.jsx';
import Board from '../components/Board.jsx';
import Reports from '../components/Reports.jsx';
import TeamSettings from '../components/TeamSettings.jsx';
import FacultyReport from '../components/FacultyReport.jsx';
import PeerReview from '../components/PeerReview.jsx';

const TABS = [
  { key: 'board', label: 'Sprint board' },
  { key: 'reports', label: 'Reports' },
  { key: 'team', label: 'Team' },
  { key: 'peer-review', label: 'Peer review' },
];

export default function TeamPage() {
  const { teamId } = useParams();
  const { user } = useAuth();
  const canEdit = user.role === 'STUDENT';
  const [tab, setTab] = useState('board');
  const [team, setTeam] = useState(null);
  const [sprints, setSprints] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [error, setError] = useState('');

  const loadTeam = useCallback(() => api.get(`/teams/${teamId}`).then((r) => setTeam(r.data)), [teamId]);
  const loadSprints = useCallback(() => api.get(`/teams/${teamId}/sprints`).then((r) => setSprints(r.data)), [teamId]);
  const loadTasks = useCallback(() => api.get(`/teams/${teamId}/tasks`).then((r) => setTasks(r.data)), [teamId]);

  useEffect(() => {
    Promise.all([loadTeam(), loadSprints(), loadTasks()]).catch((e) => setError(errorMessage(e)));
  }, [loadTeam, loadSprints, loadTasks]);

  if (error) {
    return (
      <>
        <p className="error" role="alert">{error}</p>
        <Link to="/" className="btn">Back to teams</Link>
      </>
    );
  }
  if (!team) return <p className="muted">Loading team…</p>;

  return (
    <>
      <Link to="/" className="back muted">‹ All teams</Link>
      <div className="team-head">
        <div>
          <h1>{team.name}</h1>
          {team.description && <p className="muted">{team.description}</p>}
        </div>
        <span className="chip inset" title="Share this code so teammates can join">Join code <strong>{team.joinCode}</strong></span>
      </div>

      <nav className="segmented inset" role="tablist">
        {[...TABS, ...(!canEdit ? [{ key: 'faculty-report', label: 'Faculty report' }] : [])].map((t) => (
          <button key={t.key} role="tab" aria-selected={tab === t.key}
            className={tab === t.key ? 'active raised-sm' : ''} onClick={() => setTab(t.key)}>
            {t.label}
          </button>
        ))}
      </nav>

      {tab === 'board' && (
        <Board team={team} sprints={sprints} tasks={tasks} canEdit={canEdit}
          reloadSprints={loadSprints} reloadTasks={loadTasks} />
      )}
      {tab === 'reports' && <Reports team={team} sprints={sprints} tasks={tasks} />}
      {tab === 'team' && <TeamSettings team={team} canEdit={canEdit} reloadTeam={loadTeam} />}
      {tab === 'peer-review' && <PeerReview team={team} sprints={sprints} />}
      {tab === 'faculty-report' && !canEdit && <FacultyReport teamId={team.id} />}
    </>
  );
}
