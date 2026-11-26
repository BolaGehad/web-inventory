import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Activity, AlertTriangle, ArrowDownToLine, ArrowUpFromLine, Boxes, ChevronLeft, Package } from 'lucide-react';
import { api } from './api.js';

export default function ProductDetails() {
  const { id } = useParams();
  const [product, setProduct] = useState(null);
  const [state, setState] = useState({ loading: true, error: '' });
  useEffect(() => {
    let alive = true;
    const load = () => api(`/products/${id}`).then(value => { if (alive) { setProduct(value); setState({ loading: false, error: '' }); } })
      .catch(error => alive && setState({ loading: false, error: error.message }));
    load();
    window.addEventListener('apex:branch-changed', load);
    return () => { alive = false; window.removeEventListener('apex:branch-changed', load); };
  }, [id]);
  return <><header className="page-head"><div><div className="eyebrow">PRODUCT CATALOGUE</div><h1>{product?.name || 'Product details'}</h1><p className="muted">{product?.sku ? `SKU ${product.sku} · ${product.categoryName || 'Uncategorised'}` : 'Review product information and branch-level stock.'}</p></div><Link className="button secondary" to="/products"><ChevronLeft size={16}/>Back to products</Link></header>
    {state.error && <div className="notice"><AlertTriangle size={17}/><span><b>Product details unavailable.</b> {state.error}</span></div>}
    {state.loading ? <div className="panel loading">Loading product…</div> : product && <>
      <div className="metric-grid"><Metric label="On hand" value={product.quantityOnHand} sub="Selected branch" Icon={Boxes}/><Metric label="Minimum level" value={product.minimumQuantity} sub="Reorder threshold" Icon={AlertTriangle} tone="amber"/><Metric label="Unit price" value={Number(product.unitPrice).toFixed(2)} sub="Catalogue price" Icon={Package} tone="slate"/><Metric label="Stock status" value={<Status quantity={product.quantityOnHand} minimum={product.minimumQuantity}/>} sub={product.active?'Active product':'Inactive product'} Icon={Activity} tone="green"/></div>
      <div className="dashboard-grid"><section className="panel"><div className="panel-head"><div><h2>Product information</h2><p>Shared catalogue details</p></div></div><div className="detail-grid"><span>SKU</span><b className="mono">{product.sku}</b><span>Category</span><b>{product.categoryName||'—'}</b><span>Description</span><b>{product.description||'—'}</b></div></section><section className="panel"><div className="panel-head"><div><h2>Stock actions</h2><p>Actions are recorded against an authorized branch.</p></div></div><div className="quick-actions"><Link to={`/stock?product=${id}`}><ArrowDownToLine/>Stock in</Link><Link to={`/stock?product=${id}`}><ArrowUpFromLine/>Stock out</Link></div></section></div>
    </>}</>;
}

function Metric({ label, value, sub, Icon, tone }) { return <article className={`metric ${tone||'blue'}`}><div className="metric-top"><span>{label}</span><i><Icon size={18}/></i></div><strong>{value}</strong><small>{sub}</small></article>; }
function Status({ quantity, minimum }) { const out=Number(quantity)<=0, low=!out&&Number(quantity)<=Number(minimum); return <span className={`status ${out?'out':low?'low':'in'}`}><i/>{out?'Out of stock':low?'Low stock':'In stock'}</span>; }
