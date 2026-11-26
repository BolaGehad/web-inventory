import { useEffect, useState } from 'react';
import { AlertTriangle, MapPin, Plus, RefreshCw } from 'lucide-react';
import { api } from './api.js';

export default function Branches({ user }) {
  const administrator = user.roles?.includes('SYSTEM_ADMINISTRATOR');
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [refresh, setRefresh] = useState(0);
  const [form, setForm] = useState({ code: '', name: '', address: '' });
  const path = administrator ? '/branches?includeInactive=true' : '/branches';

  useEffect(() => {
    let alive = true;
    setLoading(true);
    api(path).then(data => { if (alive) { setBranches(Array.isArray(data) ? data : data?.items || []); setError(''); } })
      .catch(error => alive && setError(error.message)).finally(() => alive && setLoading(false));
    return () => { alive = false; };
  }, [path, refresh]);

  async function create(event) {
    event.preventDefault(); setBusy(true); setError('');
    try { await api('/branches', { method: 'POST', body: JSON.stringify(form) }); setOpen(false); setForm({ code: '', name: '', address: '' }); setRefresh(value => value + 1); window.dispatchEvent(new CustomEvent('apex:branches-updated')); }
    catch (error) { setError(error.message); }
    finally { setBusy(false); }
  }

  async function toggle(branch) {
    setBusy(true); setError('');
    try { await api(`/branches/${branch.id}`, { method: 'PATCH', body: JSON.stringify({ active: !branch.active }) }); setRefresh(value => value + 1); window.dispatchEvent(new CustomEvent('apex:branches-updated')); }
    catch (error) { setError(error.message); }
    finally { setBusy(false); }
  }

  return <><header className="page-head"><div><div className="eyebrow">ORGANIZATION</div><h1>Branches</h1><p className="muted">View restaurant locations and control branch availability.</p></div><div className="head-actions">{administrator&&<button className="button primary" onClick={()=>setOpen(true)}><Plus size={17}/>Add branch</button>}<button className="button secondary" onClick={()=>setRefresh(value=>value+1)} title="Refresh"><RefreshCw size={16}/></button></div></header>
    {error&&<div className="notice"><AlertTriangle size={17}/><span>{error}</span></div>}
    <section className="panel table-panel"><div className="table-toolbar"><span className="table-count">{branches.length} {branches.length===1?'branch':'branches'}</span></div>{loading?<div className="loading">Loading branches…</div>:error&&!branches.length?<div className="empty"><MapPin size={23}/><b>Branch service unavailable</b><p>{error}</p></div>:branches.length===0?<div className="empty"><MapPin size={23}/><b>No accessible branches</b><p>Ask a system administrator to assign you to a restaurant branch.</p></div>:<div className="table-scroll"><table><thead><tr><th>BRANCH</th><th>CODE</th><th>ADDRESS</th><th>STATUS</th>{administrator&&<th>ACTION</th>}</tr></thead><tbody>{branches.map(branch=><tr key={branch.id}><td><b>{branch.name}</b></td><td className="mono">{branch.code}</td><td>{branch.address||'—'}</td><td><span className={`status ${branch.active?'in':'out'}`}><i/>{branch.active?'Active':'Inactive'}</span></td>{administrator&&<td><button disabled={busy} className="button secondary compact" onClick={()=>toggle(branch)}>{branch.active?'Deactivate':'Reactivate'}</button></td>}</tr>)}</tbody></table></div>}</section>
    {open&&<div className="modal-scrim" onMouseDown={event=>event.target===event.currentTarget&&setOpen(false)}><section className="modal" role="dialog" aria-modal="true"><header><h2>Add branch</h2><button className="icon-button" onClick={()=>setOpen(false)} aria-label="Close">×</button></header><form className="stack-form branch-form" onSubmit={create}><label>Branch code<input required maxLength="32" value={form.code} onChange={event=>setForm({...form,code:event.target.value})} placeholder="e.g. CAIRO-01"/></label><label>Branch name<input required maxLength="120" value={form.name} onChange={event=>setForm({...form,name:event.target.value})} placeholder="e.g. Downtown"/></label><label>Address<input maxLength="300" value={form.address} onChange={event=>setForm({...form,address:event.target.value})} placeholder="Street, city"/></label>{error&&<div className="error-banner" role="alert">{error}</div>}<div className="modal-actions"><button type="button" className="button secondary" onClick={()=>setOpen(false)}>Cancel</button><button className="button primary" disabled={busy}>{busy?'Saving…':'Create branch'}</button></div></form></section></div>}
  </>;
}
