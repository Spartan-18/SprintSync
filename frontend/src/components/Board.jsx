import { useEffect, useState } from 'react';
import api, { errorMessage } from '../api.js';
import Avatar from './Avatar.jsx';
import Modal from './Modal.jsx';

const COLUMNS = [
  { key: 'TODO', label: 'To do' },
  { key: 'IN_PROGRESS', label: 'In progress' },
  { key: 'DONE', label: 'Done' },
];
const STATUS_LABEL = { PLANNED: 'Planned', ACTIVE: 'Active', COMPLETED: 'Completed' };
const BACKLOG = 'backlog';

const isoDay = (d) => d.toISOString().slice(0, 10);
const fmt = (iso) => new Date(iso + 'T00:00:00').toLocaleDateString(undefined, { day: 'numeric', month: 'short' });

export default function Board({ team, sprints, tasks, canEdit, reloadSprints, reloadTasks }) {
  const [selected, setSelected] = useState(null);
  const [taskModal, setTaskModal] = useState(null); // { task } where task may be null for "new"
  const [sprintModal, setSprintModal] = useState(false);
  const [error, setError] = useState('');

  // Pick the active sprint (or the latest one) the first time sprints arrive.
  useEffect(() => {
    if (selected !== null) return;
    const active = sprints.find((s) => s.status === 'ACTIVE') || sprints[sprints.length - 1];
    setSelected(active ? active.id : BACKLOG);
  }, [sprints, selected]);

  const sprint = sprints.find((s) => s.id === selected);
  const visible = tasks.filter((t) => (selected === BACKLOG ? t.sprintId === null : t.sprintId === selected));
  const points = visible.reduce((sum, t) => sum + t.storyPoints, 0);
  const donePoints = visible.filter((t) => t.status === 'DONE').reduce((sum, t) => sum + t.storyPoints, 0);

  const run = async (fn) => {
    setError('');
    try { await fn(); } catch (err) { setError(errorMessage(err)); }
  };

  const moveTask = (taskId, status) => run(async () => {
    await api.patch(`/tasks/${taskId}/status`, { status });
    await reloadTasks();
  });

  const changeSprintStatus = (status) => run(async () => {
    await api.patch(`/sprints/${sprint.id}/status`, { status });
    await reloadSprints();
  });

  const deleteSprint = () => run(async () => {
    const confirmed = window.confirm(`Delete “${sprint.name}”? Its tasks will move to the backlog, and peer ratings for this sprint will be deleted.`);
    if (!confirmed) return;
    await api.delete(`/sprints/${sprint.id}`);
    setSelected(BACKLOG);
    await Promise.all([reloadSprints(), reloadTasks()]);
  });

  return (
    <section>
      <div className="toolbar">
        <div className="chips" role="group" aria-label="Choose sprint">
          <button className={`chip ${selected === BACKLOG ? 'inset' : 'raised-sm'}`} onClick={() => setSelected(BACKLOG)}>Backlog</button>
          {sprints.map((s) => (
            <button key={s.id} className={`chip ${selected === s.id ? 'inset' : 'raised-sm'}`} onClick={() => setSelected(s.id)}>
              {s.name}
            </button>
          ))}
        </div>
        {canEdit && (
          <div className="actions">
            <button className="btn" onClick={() => setSprintModal(true)}>New sprint</button>
            <button className="btn btn-primary" onClick={() => setTaskModal({ task: null })}>New task</button>
          </div>
        )}
      </div>

      {error && <p className="error" role="alert">{error}</p>}

      {sprint && (
        <div className="sprint-info raised">
          <div>
            <h2>{sprint.name} <span className={`badge badge-${sprint.status.toLowerCase()}`}>{STATUS_LABEL[sprint.status]}</span></h2>
            <p className="muted">{fmt(sprint.startDate)} to {fmt(sprint.endDate)}{sprint.goal ? ` · Goal: ${sprint.goal}` : ''}</p>
          </div>
          <div className="sprint-side">
            <div className="progress-label">{donePoints} of {points} points done</div>
            <div className="progress inset"><span style={{ width: points ? `${(donePoints / points) * 100}%` : 0 }} /></div>
            {canEdit && sprint.status === 'PLANNED' && <button className="btn" onClick={() => changeSprintStatus('ACTIVE')}>Start sprint</button>}
            {canEdit && sprint.status === 'ACTIVE' && <button className="btn" onClick={() => changeSprintStatus('COMPLETED')}>Complete sprint</button>}
            {canEdit && <button className="btn btn-danger" onClick={deleteSprint}>Delete sprint</button>}
          </div>
        </div>
      )}

      {selected === BACKLOG ? (
        <div className="backlog raised">
          <h2>Product backlog</h2>
          {visible.length === 0 && <p className="empty">The backlog is empty. Add a task, then assign it to a sprint when you are ready.</p>}
          {visible.map((t) => <TaskCard key={t.id} task={t} canEdit={canEdit} onOpen={() => setTaskModal({ task: t })} />)}
        </div>
      ) : (
        <div className="columns">
          {COLUMNS.map((col) => {
            const items = visible.filter((t) => t.status === col.key);
            return (
              <div key={col.key} className="column inset"
                onDragOver={(e) => canEdit && e.preventDefault()}
                onDrop={(e) => {
                  if (!canEdit) return;
                  const id = Number(e.dataTransfer.getData('text/plain'));
                  const task = tasks.find((t) => t.id === id);
                  if (task && task.status !== col.key) moveTask(id, col.key);
                }}>
                <h3>{col.label} <span className="muted">{items.length}</span></h3>
                {items.map((t) => <TaskCard key={t.id} task={t} canEdit={canEdit} draggable onOpen={() => setTaskModal({ task: t })} />)}
                {items.length === 0 && <p className="muted small">{canEdit ? 'Drop a task here' : 'Nothing here'}</p>}
              </div>
            );
          })}
        </div>
      )}

      {taskModal && (
        <TaskModal team={team} sprints={sprints} task={taskModal.task} canEdit={canEdit}
          defaultSprintId={selected === BACKLOG ? null : selected}
          onClose={() => setTaskModal(null)}
          onSaved={async () => { setTaskModal(null); await reloadTasks(); }} />
      )}
      {sprintModal && (
        <SprintModal teamId={team.id} onClose={() => setSprintModal(false)}
          onSaved={async () => { setSprintModal(false); await reloadSprints(); }} />
      )}
    </section>
  );
}

function TaskCard({ task, canEdit, draggable = false, onOpen }) {
  return (
    <article className="task raised-sm" draggable={canEdit && draggable} tabIndex={0}
      onDragStart={(e) => e.dataTransfer.setData('text/plain', String(task.id))}
      onClick={onOpen} onKeyDown={(e) => e.key === 'Enter' && onOpen()}>
      <div className="task-top">
        <span className={`dot dot-${task.priority.toLowerCase()}`} title={`${task.priority.toLowerCase()} priority`} />
        <strong>{task.title}</strong>
      </div>
      <div className="task-bottom">
        <span className="pill inset">{task.storyPoints} pt{task.storyPoints === 1 ? '' : 's'}</span>
        {task.assignee ? <Avatar name={task.assignee.name} small /> : <span className="muted small">Unassigned</span>}
      </div>
    </article>
  );
}

function TaskModal({ team, sprints, task, canEdit, defaultSprintId, onClose, onSaved }) {
  const [form, setForm] = useState({
    title: task?.title ?? '',
    description: task?.description ?? '',
    priority: task?.priority ?? 'MEDIUM',
    storyPoints: task?.storyPoints ?? 1,
    sprintId: task ? task.sprintId ?? '' : defaultSprintId ?? '',
    assigneeId: task?.assignee?.id ?? '',
    status: task?.status ?? 'TODO',
  });
  const [error, setError] = useState('');
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setError('');
    const body = {
      title: form.title,
      description: form.description,
      priority: form.priority,
      storyPoints: Number(form.storyPoints),
      sprintId: form.sprintId === '' ? null : Number(form.sprintId),
      assigneeId: form.assigneeId === '' ? null : Number(form.assigneeId),
    };
    try {
      if (task) {
        await api.put(`/tasks/${task.id}`, body);
        if (form.status !== task.status) await api.patch(`/tasks/${task.id}/status`, { status: form.status });
      } else {
        await api.post(`/teams/${team.id}/tasks`, body);
      }
      await onSaved();
    } catch (err) { setError(errorMessage(err)); }
  };

  const remove = async () => {
    if (!window.confirm('Delete this task? This cannot be undone.')) return;
    try { await api.delete(`/tasks/${task.id}`); await onSaved(); } catch (err) { setError(errorMessage(err)); }
  };

  return (
    <Modal title={task ? (canEdit ? 'Edit task' : 'Task details') : 'New task'} onClose={onClose}>
      <form onSubmit={save} className="stack">
        <fieldset disabled={!canEdit} className="stack plain">
          <label>Title
            <input className="input inset" value={form.title} onChange={set('title')} required autoFocus />
          </label>
          <label>Description
            <textarea className="input inset" rows={3} value={form.description} onChange={set('description')} />
          </label>
          <div className="row">
            <label>Priority
              <select className="input inset" value={form.priority} onChange={set('priority')}>
                <option value="LOW">Low</option><option value="MEDIUM">Medium</option><option value="HIGH">High</option>
              </select>
            </label>
            <label>Story points
              <input className="input inset" type="number" min={0} max={100} value={form.storyPoints} onChange={set('storyPoints')} />
            </label>
          </div>
          <div className="row">
            <label>Sprint
              <select className="input inset" value={form.sprintId} onChange={set('sprintId')}>
                <option value="">Backlog (no sprint)</option>
                {sprints.map((s) => <option key={s.id} value={s.id}>{s.name}</option>)}
              </select>
            </label>
            <label>Assignee
              <select className="input inset" value={form.assigneeId} onChange={set('assigneeId')}>
                <option value="">Unassigned</option>
                {team.members.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
              </select>
            </label>
          </div>
          {task && (
            <label>Status
              <select className="input inset" value={form.status} onChange={set('status')}>
                {COLUMNS.map((c) => <option key={c.key} value={c.key}>{c.label}</option>)}
              </select>
            </label>
          )}
        </fieldset>
        {error && <p className="error" role="alert">{error}</p>}
        {canEdit && (
          <div className="actions end">
            {task && <button type="button" className="btn btn-danger" onClick={remove}>Delete task</button>}
            <button className="btn btn-primary">{task ? 'Save changes' : 'Create task'}</button>
          </div>
        )}
      </form>
    </Modal>
  );
}

function SprintModal({ teamId, onClose, onSaved }) {
  const today = new Date();
  const [form, setForm] = useState({
    name: '', goal: '', startDate: isoDay(today), endDate: isoDay(new Date(today.getTime() + 13 * 86400000)),
  });
  const [error, setError] = useState('');
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setError('');
    try { await api.post(`/teams/${teamId}/sprints`, form); await onSaved(); } catch (err) { setError(errorMessage(err)); }
  };

  return (
    <Modal title="New sprint" onClose={onClose}>
      <form onSubmit={save} className="stack">
        <label>Sprint name
          <input className="input inset" placeholder="Sprint 1" value={form.name} onChange={set('name')} required autoFocus />
        </label>
        <label>Sprint goal
          <input className="input inset" value={form.goal} onChange={set('goal')} />
        </label>
        <div className="row">
          <label>Start date<input className="input inset" type="date" value={form.startDate} onChange={set('startDate')} required /></label>
          <label>End date<input className="input inset" type="date" value={form.endDate} onChange={set('endDate')} required /></label>
        </div>
        {error && <p className="error" role="alert">{error}</p>}
        <div className="actions end"><button className="btn btn-primary">Create sprint</button></div>
      </form>
    </Modal>
  );
}
