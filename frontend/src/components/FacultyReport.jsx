import { useEffect, useState } from 'react';
import api, { errorMessage } from '../api.js';

const date = (value) => value ? new Date(value).toLocaleDateString() : '—';
const csvCell = (value) => `"${String(value ?? '').replaceAll('"', '""')}"`;

export default function FacultyReport({ teamId }) {
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  useEffect(() => { api.get(`/teams/${teamId}/report`).then((r) => setReport(r.data)).catch((e) => setError(errorMessage(e))); }, [teamId]);

  const downloadCsv = () => {
    const rows = [['Member','Tasks assigned','Tasks completed','Completion rate %','Points delivered','Commits','Pull requests','Active days','Work share %','Fair share %','Difference %','Contribution score %','Average completion days','Flags']];
    report.members.forEach((m) => rows.push([m.user.name,m.tasksAssigned,m.tasksCompleted,m.taskCompletionRate,m.pointsCompleted,m.commits,m.pullRequests,m.activeDays,m.workSharePercent,m.fairSharePercent,m.shareDifferencePercent,m.contributionPercent,m.averageCompletionDays,m.flags.join('; ')]));
    const file = new Blob([rows.map((row) => row.map(csvCell).join(',')).join('\r\n')], { type: 'text/csv;charset=utf-8' });
    const url = URL.createObjectURL(file); const anchor = document.createElement('a'); anchor.href = url; anchor.download = `${report.teamName.replace(/[^a-z0-9_-]+/gi, '-')}-report.csv`; anchor.click(); URL.revokeObjectURL(url);
  };

  if (error) return <p className="error" role="alert">{error}</p>;
  if (!report) return <p className="muted">Loading contribution report…</p>;
  return <section className="stack-lg faculty-report">
    <div className="report-actions"><button className="btn" onClick={downloadCsv}>Download CSV</button><button className="btn btn-primary" onClick={() => window.print()}>Print / Save PDF</button></div>
    <header className="card raised report-header"><div><p className="eyebrow">Faculty contribution report</p><h2>{report.teamName}</h2><p className="muted">{report.githubRepo || 'No repository linked'} · Report date: {date(report.reportDate)}</p><p className="muted">Sprint period: {date(report.periodStart)} – {date(report.periodEnd)}</p></div>
      <div className="report-stats"><div><strong>{report.completedPoints}/{report.committedPoints}</strong><span>Points completed</span></div><div><strong>{report.completionRate}%</strong><span>Completion rate</span></div><div><strong>{report.finishedSprints}</strong><span>Finished sprints</span></div></div></header>
    <div className="card raised"><h2>Member overview</h2><div className="table-wrap"><table><thead><tr><th>Member</th><th>Tasks</th><th>Done</th><th>Rate</th><th>Points</th><th>Commits</th><th>PRs</th><th>Days</th><th>Work share / fair</th><th>Difference</th><th>Score</th></tr></thead><tbody>{report.members.map((m) => <tr key={m.user.id}><td>{m.user.name}</td><td>{m.tasksAssigned}</td><td>{m.tasksCompleted}</td><td>{m.taskCompletionRate}%</td><td>{m.pointsCompleted}</td><td>{m.commits}</td><td>{m.pullRequests}</td><td>{m.activeDays}</td><td>{m.workSharePercent}% / {m.fairSharePercent}%</td><td>{m.shareDifferencePercent > 0 ? '+' : ''}{m.shareDifferencePercent}%</td><td><strong>{m.contributionPercent}%</strong></td></tr>)}</tbody></table></div></div>
    <div className="card raised"><h2>Sprint-by-sprint points completed</h2>{report.sprintBreakdown.length === 0 ? <p className="muted">No sprints yet.</p> : <div className="table-wrap"><table><thead><tr><th>Sprint</th>{report.memberNames.map((name) => <th key={name}>{name}</th>)}</tr></thead><tbody>{report.sprintBreakdown.map((s) => <tr key={s.sprintName}><td>{s.sprintName}</td>{s.pointsByMember.map((points, i) => <td key={i}>{points}</td>)}</tr>)}</tbody></table></div>}</div>
    {report.members.map((m) => <article className="card raised evidence" key={m.user.id}><h2>{m.user.name}</h2><p className="muted">Average task completion time: {m.averageCompletionDays} days</p>{m.flags.length > 0 && <div className="report-flags"><strong>Review flags</strong><ul>{m.flags.map((flag) => <li key={flag}>{flag}</li>)}</ul></div>}<h3>Completed tasks</h3>{m.completedTasks.length ? <ul>{m.completedTasks.map((task, i) => <li key={`${task.title}-${i}`}>{task.title} · {task.points} points · {date(task.completedAt)}</li>)}</ul> : <p className="muted">No completed tasks recorded.</p>}<h3>Recent GitHub activity</h3>{m.recentEvidence.length ? <ul>{m.recentEvidence.map((item, i) => <li key={`${item.type}-${item.activityDate}-${i}`}><span className="badge">{item.type === 'PULL_REQUEST' ? 'PR' : 'Commit'}</span> {item.message || '(no message)'} <span className="muted">· {date(item.activityDate)}</span></li>)}</ul> : <p className="muted">No linked activity recorded. Check the member’s GitHub username.</p>}</article>)}
    <p className="method-note muted">{report.methodNote} Active days count distinct dates with linked GitHub events. Late work flags indicate completed tasks in the final 20% of a sprint; review the task dates as context.</p>
  </section>;
}
