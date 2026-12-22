import { useEffect, useMemo, useState } from 'react';
import api, { errorMessage } from '../api.js';
import { useAuth } from '../AuthContext.jsx';

const CRITERIA = [
  ['effort', 'Effort'], ['quality', 'Quality'],
  ['communication', 'Communication'], ['reliability', 'Reliability'],
];
const blankRating = () => ({ effort: 0, quality: 0, communication: 0, reliability: 0, comment: '' });

export default function PeerReview({ team, sprints }) {
  const { user } = useAuth();
  const isFaculty = user.role === 'FACULTY';
  const completed = useMemo(() => sprints.filter((s) => s.status === 'COMPLETED'), [sprints]);
  const [sprintId, setSprintId] = useState('');
  const [mine, setMine] = useState(null);
  const [summary, setSummary] = useState(null);
  const [ratings, setRatings] = useState({});
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  useEffect(() => {
    if (!completed.length) { setSprintId(''); return; }
    if (!completed.some((s) => String(s.id) === String(sprintId))) setSprintId(String(completed[0].id));
  }, [completed, sprintId]);

  useEffect(() => {
    if (!sprintId) { setMine(null); setSummary(null); return; }
    let active = true;
    setLoading(true); setError(''); setMessage('');
    const requests = [api.get(`/sprints/${sprintId}/peer-evaluations/summary`)];
    if (!isFaculty) requests.push(api.get(`/sprints/${sprintId}/peer-evaluations/mine`));
    Promise.all(requests).then(([summaryResponse, mineResponse]) => {
      if (!active) return;
      setSummary(summaryResponse.data);
      if (mineResponse) {
        setMine(mineResponse.data);
        setRatings(Object.fromEntries(mineResponse.data.teammates.map(({ teammate, rating }) => [teammate.id, {
          ...blankRating(), ...(rating || {}),
        }])));
      }
    }).catch((e) => { if (active) setError(errorMessage(e)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [sprintId, isFaculty]);

  const updateRating = (memberId, key, value) => setRatings((current) => ({
    ...current, [memberId]: { ...current[memberId], [key]: value },
  }));

  const save = async () => {
    setError(''); setMessage('');
    const incomplete = mine.teammates.find(({ teammate }) => CRITERIA.some(([key]) => !ratings[teammate.id]?.[key]));
    if (incomplete) { setError(`Please rate all four criteria for ${incomplete.teammate.name}.`); return; }
    setSaving(true);
    try {
      const { data } = await api.put(`/sprints/${sprintId}/peer-evaluations`, {
        ratings: mine.teammates.map(({ teammate }) => ({ rateeId: teammate.id, ...ratings[teammate.id] })),
      });
      setMine(data);
      setMessage('Your ratings have been saved. You can update them until the sprint review ends.');
      const { data: updatedSummary } = await api.get(`/sprints/${sprintId}/peer-evaluations/summary`);
      setSummary(updatedSummary);
    } catch (e) { setError(errorMessage(e)); }
    finally { setSaving(false); }
  };

  if (!completed.length) return <p className="empty raised">Complete a sprint to start peer review.</p>;
  const ownAverage = summary?.members?.[0];
  const ratedCount = mine?.teammates.filter(({ teammate }) => mine && ratings[teammate.id] &&
    CRITERIA.every(([key]) => ratings[teammate.id][key] >= 1 && ratings[teammate.id][key] <= 5)).length ?? 0;

  return <section className="stack-lg peer-review">
    <div className="peer-toolbar">
      <label htmlFor="peer-sprint">Completed sprint</label>
      <select id="peer-sprint" className="input inset narrow" value={sprintId} onChange={(e) => setSprintId(e.target.value)}>
        {completed.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
      </select>
    </div>
    {error && <p className="error" role="alert">{error}</p>}
    {message && <p className="ok" role="status">{message}</p>}
    {loading && <p className="muted" role="status">Loading peer review…</p>}

    {!loading && isFaculty && summary && <FacultySummary summary={summary} />}
    {!loading && !isFaculty && mine && <>
      <p className="peer-count" role="status">You have rated {ratedCount} of {mine.teammates.length} teammates.</p>
      {mine.teammates.length === 0 ? <p className="empty raised">There are no other student teammates to rate.</p> : <>
        <div className="peer-cards">{mine.teammates.map(({ teammate }) => <article className="card raised peer-card" key={teammate.id}>
          <h2>{teammate.name}</h2>
          {CRITERIA.map(([key, label]) => <fieldset className="rating-field" key={key}>
            <legend>{label}</legend><div className="rating-buttons" role="group" aria-label={`${label} rating for ${teammate.name}`}>
              {[1, 2, 3, 4, 5].map((score) => <button type="button" key={score} className={`rating-button ${ratings[teammate.id]?.[key] === score ? 'selected' : ''}`}
                aria-label={`${score} out of 5`} aria-pressed={ratings[teammate.id]?.[key] === score}
                onClick={() => updateRating(teammate.id, key, score)}>{score}</button>)}
            </div>
          </fieldset>)}
          <label htmlFor={`comment-${teammate.id}`}>Optional comment
            <textarea id={`comment-${teammate.id}`} className="input" maxLength={500} rows={3}
              value={ratings[teammate.id]?.comment || ''} onChange={(e) => updateRating(teammate.id, 'comment', e.target.value)}
              placeholder="Share constructive feedback" />
          </label>
        </article>)}</div>
        <div><button type="button" className="btn btn-primary" disabled={saving} onClick={save}>{saving ? 'Saving…' : 'Save ratings'}</button></div>
      </>}
      <ReceivedAverage average={ownAverage} />
    </>}
  </section>;
}

function ReceivedAverage({ average }) {
  if (!average) return null;
  return <section className="card raised received-average"><h2>Your received feedback</h2>
    {!average.raterCount ? <p className="muted">No teammate ratings have been submitted for this sprint yet.</p> : <>
      <p className="muted">Based on {average.raterCount} teammate{average.raterCount === 1 ? '' : 's'} · Overall {average.overallAverage}/5 ({average.peerScorePercent}%)</p>
      {CRITERIA.map(([key, label]) => <div className="average-row" key={key}><span>{label}</span><div className="progress inset" role="progressbar" aria-label={`${label} average`} aria-valuemin="0" aria-valuemax="5" aria-valuenow={average[`${key}Average`] ?? 0}><span style={{ width: `${(average[`${key}Average`] || 0) * 20}%` }} /></div><strong>{average[`${key}Average`]}/5</strong></div>)}
      {average.receivedComments.length > 0 && <div className="received-comments"><h3>Anonymous comments</h3>{average.receivedComments.map((comment, i) => <blockquote key={i}>{comment}</blockquote>)}</div>}
      {average.raterCount < 2 && <p className="muted small">Comments appear after at least two teammates have rated you.</p>}
    </>}
  </section>;
}

function FacultySummary({ summary }) {
  return <div className="stack-lg">
    <section className="card raised"><h2>Submission status</h2>
      <p className="muted">{summary.submittedCount} of {summary.expectedSubmissions} teammate ratings submitted.</p>
      <div className="table-wrap"><table><thead><tr><th>Student</th><th>Submitted</th><th>Expected</th><th>Status</th></tr></thead><tbody>{summary.submissionStatus.map((item) => <tr key={item.member.id}><td>{item.member.name}</td><td>{item.submittedCount}</td><td>{item.expectedCount}</td><td>{item.complete ? 'Complete' : 'Pending'}</td></tr>)}</tbody></table></div>
    </section>
    <section className="card raised"><h2>Member averages</h2><div className="table-wrap"><table><thead><tr><th>Member</th><th>Effort</th><th>Quality</th><th>Communication</th><th>Reliability</th><th>Overall</th><th>Peer score</th><th>Raters</th></tr></thead>
      <tbody>{summary.members.map((item) => <tr key={item.member.id}><td>{item.member.name}</td><td>{item.effortAverage ?? '—'}</td><td>{item.qualityAverage ?? '—'}</td><td>{item.communicationAverage ?? '—'}</td><td>{item.reliabilityAverage ?? '—'}</td><td>{item.overallAverage ?? '—'}</td><td>{item.peerScorePercent == null ? '—' : `${item.peerScorePercent}%`}</td><td>{item.raterCount}</td></tr>)}</tbody></table></div>
    </section>
    <section className="card raised"><h2>Individual ratings</h2>{summary.members.every((m) => !m.ratings.length) ? <p className="muted">No ratings submitted yet.</p> : <div className="table-wrap"><table><thead><tr><th>Rater</th><th>Ratee</th><th>Effort</th><th>Quality</th><th>Communication</th><th>Reliability</th><th>Comment</th></tr></thead><tbody>{summary.members.flatMap((m) => m.ratings).map((rating, i) => <tr key={`${rating.rater.id}-${rating.ratee.id}-${i}`}><td>{rating.rater.name}</td><td>{rating.ratee.name}</td><td>{rating.effort}</td><td>{rating.quality}</td><td>{rating.communication}</td><td>{rating.reliability}</td><td>{rating.comment || '—'}</td></tr>)}</tbody></table></div>}</section>
  </div>;
}
