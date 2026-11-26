import { useEffect, useState } from 'react';
import { MapPin } from 'lucide-react';
import { api } from './api.js';

export default function BranchSwitcher() {
  const [branches, setBranches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [failed, setFailed] = useState(false);
  const [selected, setSelected] = useState(() => sessionStorage.getItem('apex.branchId') || '');

  useEffect(() => {
    let alive = true;
    function loadBranches() {
      setLoading(true);
      api('/branches').then(data => {
        if (alive) { setBranches(Array.isArray(data) ? data.filter(branch => branch.active) : data?.items || []); setFailed(false); }
      }).catch(() => alive && setFailed(true)).finally(() => alive && setLoading(false));
    }
    function syncSelection(event) {
      setSelected(event.detail?.branchId || sessionStorage.getItem('apex.branchId') || '');
    }
    loadBranches();
    window.addEventListener('apex:branches-updated', loadBranches);
    window.addEventListener('apex:branch-changed', syncSelection);
    return () => {
      alive = false;
      window.removeEventListener('apex:branches-updated', loadBranches);
      window.removeEventListener('apex:branch-changed', syncSelection);
    };
  }, []);

  useEffect(() => {
    if (loading || failed) return;
    if (selected && branches.some(branch => branch.id === selected)) return;
    if (branches.length >= 1) {
      setSelected(branches[0].id);
      sessionStorage.setItem('apex.branchId', branches[0].id);
      window.dispatchEvent(new CustomEvent('apex:branch-changed', { detail: { branchId: branches[0].id } }));
    } else {
      setSelected('');
      sessionStorage.removeItem('apex.branchId');
    }
  }, [branches, failed, loading, selected]);

  function choose(event) {
    const id = event.target.value;
    setSelected(id);
    if (id) sessionStorage.setItem('apex.branchId', id);
    else sessionStorage.removeItem('apex.branchId');
    window.dispatchEvent(new CustomEvent('apex:branch-changed', { detail: { branchId: id || null } }));
  }

  return <label className="branch-switcher" title="Branch scope"><MapPin size={15}/><select aria-label="Active branch" value={selected} onChange={choose} disabled={loading || failed || branches.length === 0}><option value="">{failed ? 'Branches unavailable' : loading ? 'Loading branches…' : branches.length ? 'Choose branch' : 'No branch assigned'}</option>{branches.map(branch => <option key={branch.id} value={branch.id}>{branch.name} · {branch.code}</option>)}</select></label>;
}
