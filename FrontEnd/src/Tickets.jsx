import { useCallback, useEffect, useState } from 'react';
import { AlertCircle, ArrowRight, Clock3, RefreshCw, TicketCheck } from 'lucide-react';
import { getToken } from './lib/session';

const nextStatus = { OPEN: 'ASSIGNED', ASSIGNED: 'IN_PROGRESS', IN_PROGRESS: 'RESOLVED', RESOLVED: 'CLOSED' };
const actions = { ASSIGNED: 'Take ownership', IN_PROGRESS: 'Start investigation', RESOLVED: 'Mark resolved', CLOSED: 'Close ticket' };
const humanize = (value) => String(value || '').replaceAll('_', ' ').toLowerCase();
const date = (value) => value ? new Date(value).toLocaleString() : '—';
const isActive = (ticket) => !['RESOLVED', 'CLOSED'].includes(ticket.status);
const formatRemaining = (ticket) => {
  if (ticket.firstResponseAt) return 'Response recorded';
  const minutes = Math.ceil((new Date(ticket.dueAt).getTime() - Date.now()) / 60000);
  if (minutes <= 0) return 'Response overdue';
  return minutes < 60 ? `${minutes} min remaining` : `${Math.floor(minutes / 60)}h ${minutes % 60}m remaining`;
};

function Features({ value }) {
  if (!value) return null;
  let features;
  try { features = JSON.parse(value).features; } catch { return null; }
  const detected = Object.entries(features || {}).filter(([, entry]) => entry.state !== 'absent');
  if (!detected.length) return null;
  return (
    <section className="ticket-section">
      <h4>Verified complaint features</h4>
      <div className="ticket-features">
        {detected.map(([key, entry]) => (
          <div key={key}>
            <strong>{humanize(key)}</strong>
            <span>{entry.state === 'unknown' ? 'Needs confirmation' : entry.evidence}</span>
          </div>
        ))}
      </div>
    </section>
  );
}

async function request(base, path, options = {}) {
  const res = await fetch(`${base}${path}`, {
    ...options,
    headers: { Authorization: `Bearer ${getToken()}`, ...(options.body ? { 'Content-Type': 'application/json' } : {}) },
  });
  const body = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(body.error || body.message || 'Unable to complete request');
  return body;
}

export default function Tickets({ BACKEND_URL, canManage, demo }) {
  const [tickets, setTickets] = useState([]);
  const [selected, setSelected] = useState(null);
  const [filter, setFilter] = useState('ALL');
  const [note, setNote] = useState('');
  const [loading, setLoading] = useState(true);
  const [changing, setChanging] = useState(false);
  const [error, setError] = useState('');
  const [detail, setDetail] = useState(null);

  const reload = useCallback(async () => {
    try {
      const data = await request(BACKEND_URL, '/tickets');
      setTickets(data);
      setSelected(current => data.some(t => t.id === current) ? current : (data[0]?.id ?? null));
      setError('');
    } catch (err) { setError(err.message); }
    finally { setLoading(false); }
  }, [BACKEND_URL]);

  useEffect(() => {
    reload();
    const timer = setInterval(reload, 15000);
    return () => clearInterval(timer);
  }, [reload]);

  useEffect(() => {
    if (!selected) return;
    let current = true;
    request(BACKEND_URL, `/tickets/${selected}`)
      .then(value => { if (current) setDetail(value); })
      .catch(err => { if (current) setError(err.message); });
    return () => { current = false; };
  }, [BACKEND_URL, selected, tickets]);

  const visible = tickets.filter(t => filter === 'ALL' || (filter === 'URGENT' ? t.priority === 'P1' && isActive(t) : t.status === filter));
  const active = tickets.filter(isActive);
  const selectedTicket = detail?.id === selected ? detail : null;
  const transition = async () => {
    if (!selectedTicket || !nextStatus[selectedTicket.status]) return;
    const target = nextStatus[selectedTicket.status];
    if (target === 'RESOLVED' && !note.trim()) {
      setError('Add a resolution note before resolving this complaint.');
      return;
    }
    setChanging(true);
    setError('');
    try {
      const updated = await request(BACKEND_URL, `/tickets/${selectedTicket.id}/transition`, {
        method: 'POST', body: JSON.stringify({ status: target, note: note.trim() }),
      });
      setDetail(updated);
      setNote('');
      await reload();
    } catch (err) { setError(err.message); }
    finally { setChanging(false); }
  };

  return (
    <div className="ticket-workspace">
      <header className="ticket-heading">
        <div><span className="ticket-eyebrow">{canManage ? 'Support operations' : 'Customer support'}</span><h2>{canManage ? 'Complaint management' : 'My support tickets'}</h2><p>{demo ? 'Private demo workspace · no real emails are sent.' : 'Track every complaint from acknowledgement to resolution.'}</p></div>
        <button className="btn-ghost" onClick={reload} aria-label="Refresh tickets"><RefreshCw size={15} /> Refresh</button>
      </header>
      <div className="ticket-metrics">
        <div><span>Open workload</span><strong>{active.length}</strong></div>
        <div><span>Urgent P1</span><strong className="ticket-danger">{active.filter(t => t.priority === 'P1').length}</strong></div>
        <div><span>Escalated</span><strong>{active.filter(t => t.escalatedAt).length}</strong></div>
        <div><span>Resolved</span><strong>{tickets.length - active.length}</strong></div>
      </div>
      {error && <div className="ticket-error" role="alert"><AlertCircle size={16} /> {error}</div>}
      <div className="ticket-layout">
        <aside className="ticket-list">
          <label className="ticket-filter">Filter tickets
            <select className="input-field" value={filter} onChange={e => { setFilter(e.target.value); }}>
              <option value="ALL">All tickets</option><option value="URGENT">Urgent P1</option><option value="OPEN">Open</option>
              <option value="ASSIGNED">Assigned</option><option value="IN_PROGRESS">In progress</option><option value="RESOLVED">Resolved</option><option value="CLOSED">Closed</option>
            </select>
          </label>
          {loading ? <p className="ticket-empty">Loading tickets…</p> : !visible.length ? <p className="ticket-empty">No tickets match this filter.</p> : visible.map(ticket => (
            <button key={ticket.id} className={`ticket-list-item ${selected === ticket.id ? 'selected' : ''}`}
              onClick={() => { setSelected(ticket.id); setNote(''); setError(''); }}>
              <span className="ticket-list-top"><strong>{ticket.code}</strong><span className={`ticket-priority ${ticket.priority.toLowerCase()}`}>{ticket.priority}</span></span>
              <span>{ticket.complaint}</span>
              <small>{humanize(ticket.status)} · Product {ticket.productId}</small>
            </button>
          ))}
        </aside>
        <section className="ticket-detail">
          {selectedTicket ? <>
            <div className="ticket-detail-heading">
              <div><span className={`ticket-priority ${selectedTicket.priority.toLowerCase()}`}>{selectedTicket.priority} priority</span><h3>{selectedTicket.code}</h3><span className="ticket-status">{humanize(selectedTicket.status)}</span></div>
              <span className={`ticket-deadline ${selectedTicket.escalatedAt ? 'ticket-danger' : ''}`}><Clock3 size={16} /> {formatRemaining(selectedTicket)}</span>
            </div>
            <section className="ticket-section">
              <h4>Customer complaint</h4><p>{selectedTicket.complaint}</p>
              <div className="ticket-meta"><span>Product {selectedTicket.productId}</span><span>{selectedTicket.customer}</span><span>{date(selectedTicket.createdAt)}</span></div>
            </section>
            <section className="ticket-section ticket-rule"><h4>Decision & SLA</h4><p>{selectedTicket.reason}</p><div className="ticket-meta"><span>Response due {date(selectedTicket.dueAt)}</span><span>Assigned to {selectedTicket.assignee || 'Unassigned'}</span></div>{selectedTicket.escalatedAt && <p className="ticket-danger">Escalated to manager attention.</p>}</section>
            <Features value={selectedTicket.verifiedFeatures} />
            {selectedTicket.resolutionNote && <section className="ticket-section"><h4>Resolution</h4><p>{selectedTicket.resolutionNote}</p></section>}
            {canManage && nextStatus[selectedTicket.status] && <section className="ticket-section ticket-action"><h4>Update ticket</h4>
              <textarea className="input-field" rows={2} value={note} maxLength={1000} onChange={e => setNote(e.target.value)}
                placeholder={selectedTicket.status === 'IN_PROGRESS' ? 'Describe the confirmed resolution (required)' : 'Optional update for the ticket history'} />
              <button className="btn-primary" disabled={changing} onClick={transition}>{changing ? 'Saving…' : actions[nextStatus[selectedTicket.status]]} <ArrowRight size={15} /></button>
            </section>}
            <section className="ticket-section"><h4>Activity history</h4><ol className="ticket-history">{selectedTicket.history.map((event, index) => <li key={`${event.occurredAt}-${index}`}><span /><div><strong>{humanize(event.action)}</strong><small>{event.actor} · {date(event.occurredAt)}</small>{event.note && <p>{event.note}</p>}</div></li>)}</ol></section>
          </> : <div className="ticket-blank"><TicketCheck size={38} /><h3>Complaint details</h3><p>Select a ticket or submit a complaint to start the workflow.</p></div>}
        </section>
      </div>
    </div>
  );
}
