import { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, Legend, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import api, { errorMessage } from '../api.js';
import Avatar from './Avatar.jsx';

const INK = '#202C45';
const MUTED = '#64748B';
const ACCENT = '#087F8C';
const SECONDARY = '#5367B8';
const GRID = '#DCE3ED';

const dayLabel = (iso) => new Date(iso + 'T00:00:00').toLocaleDateString(undefined, { day: 'numeric', month: 'short' });
const STATUS_TEXT = { TODO: 'To do', IN_PROGRESS: 'In progress', DONE: 'Done' };

export default function Reports({ team, sprints, tasks }) {
  const [sprintId, setSprintId] = useState('');
  const [burndown, setBurndown] = useState(null);
  const [velocity, setVelocity] = useState([]);
  const [contrib, setContrib] = useState([]);
  const [activity, setActivity] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!sprintId && sprints.length) {
      setSprintId((sprints.find((s) => s.status === 'ACTIVE') || sprints[sprints.length - 1]).id);
    }
  }, [sprints, sprintId]);

  // Reload whenever tasks change so the charts stay in step with the board.
  useEffect(() => {
    Promise.all([
      api.get(`/teams/${team.id}/velocity`),
      api.get(`/teams/${team.id}/contributions`),
      api.get(`/teams/${team.id}/activity`),
    ]).then(([v, c, a]) => { setVelocity(v.data); setContrib(c.data); setActivity(a.data); })
      .catch((e) => setError(errorMessage(e)));
  }, [team.id, tasks]);

  useEffect(() => {
    if (!sprintId) { setBurndown(null); return; }
    api.get(`/sprints/${sprintId}/burndown`).then((r) => setBurndown(r.data)).catch((e) => setError(errorMessage(e)));
  }, [sprintId, tasks]);

  return (
    <section className="stack-lg">
      {error && <p className="error" role="alert">{error}</p>}

      <div className="card raised">
        <div className="card-head">
          <h2>Burndown</h2>
          {sprints.length > 0 && (
            <select className="input inset narrow" value={sprintId} onChange={(e) => setSprintId(Number(e.target.value))} aria-label="Sprint">
              {sprints.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
            </select>
          )}
        </div>
        {!burndown ? <p className="empty">Create a sprint and add tasks with story points to see the burndown.</p> : (
          <>
            <p className="muted">{burndown.totalPoints} points in this sprint. The dashed line is the pace needed to finish on time.</p>
            <div className="chart">
              <ResponsiveContainer>
                <LineChart data={burndown.points.map((p) => ({ ...p, label: dayLabel(p.date) }))}>
                  <CartesianGrid stroke={GRID} strokeDasharray="3 3" />
                  <XAxis dataKey="label" stroke={MUTED} fontSize={12} />
                  <YAxis stroke={MUTED} fontSize={12} allowDecimals={false} />
                  <Tooltip />
                  <Legend />
                  <Line type="linear" dataKey="ideal" name="Ideal pace" stroke={MUTED} strokeDasharray="6 4" dot={false} />
                  <Line type="linear" dataKey="actual" name="Points remaining" stroke={ACCENT} strokeWidth={3} dot={{ r: 3 }} connectNulls={false} />
                </LineChart>
              </ResponsiveContainer>
            </div>
          </>
        )}
      </div>

      <div className="card raised">
        <h2>Velocity</h2>
        {velocity.length === 0 ? <p className="empty">Velocity appears once the team has a sprint.</p> : (
          <div className="chart">
            <ResponsiveContainer>
              <BarChart data={velocity}>
                <CartesianGrid stroke={GRID} strokeDasharray="3 3" />
                <XAxis dataKey="sprintName" stroke={MUTED} fontSize={12} />
                <YAxis stroke={MUTED} fontSize={12} allowDecimals={false} />
                <Tooltip />
                <Legend />
                  <Bar dataKey="committedPoints" name="Committed" fill={SECONDARY} radius={[6, 6, 0, 0]} />
                <Bar dataKey="completedPoints" name="Completed" fill={ACCENT} radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </div>

      <div className="card raised">
        <h2>Who contributed what</h2>
        <p className="muted">Score = 60% share of completed story points + 40% share of linked GitHub commits and pull requests.</p>
        <div className="table-wrap">
          <table>
            <thead>
              <tr><th>Member</th><th>Tasks done</th><th>Points</th><th>Commits</th><th>PRs</th><th>Contribution</th></tr>
            </thead>
            <tbody>
              {contrib.map((c) => (
                <tr key={c.user.id}>
                  <td><span className="who"><Avatar name={c.user.name} small />{c.user.name}</span></td>
                  <td>{c.tasksCompleted} / {c.tasksAssigned}</td>
                  <td>{c.pointsCompleted}</td>
                  <td>{c.commits}</td>
                  <td>{c.pullRequests}</td>
                  <td>
                    <div className="meter">
                      <div className="progress inset"><span style={{ width: `${Math.min(c.contributionPercent, 100)}%` }} /></div>
                      <strong>{c.contributionPercent}%</strong>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {!team.githubRepo && <p className="muted small">Link a GitHub repository on the Team tab to include commits and pull requests.</p>}
      </div>

      <div className="card raised">
        <h2>Recent activity</h2>
        {activity.length === 0 ? <p className="empty">Moves between To do, In progress and Done will show up here.</p> : (
          <ul className="feed">
            {activity.map((a, i) => (
              <li key={i}>
                <strong>{a.changedBy}</strong> moved <em>{a.taskTitle}</em> from {STATUS_TEXT[a.fromStatus]} to {STATUS_TEXT[a.toStatus]}
                <span className="muted small"> · {new Date(a.changedAt).toLocaleString()}</span>
              </li>
            ))}
          </ul>
        )}
      </div>
    </section>
  );
}
