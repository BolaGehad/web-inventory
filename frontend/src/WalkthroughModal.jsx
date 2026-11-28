import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeftRight, Bell, CheckCircle2, MapPin, Package, ShieldCheck, X } from 'lucide-react';

const STEPS = [
  {
    title: 'Welcome to Poshinki Inventory System',
    icon: MapPin,
    summary: 'Every stock quantity, movement, and report is scoped to a restaurant branch.',
    points: [
      'Use the Active Branch selector in the top bar (or directly inside Stock Operations) to choose which branch you are managing.',
      'Categories and Products are shared across all branches, while stock on hand and low-stock thresholds are tracked per branch.'
    ],
    cta: { label: 'View branches', to: '/branches' }
  },
  {
    title: 'Set Product Price & Low-Stock Threshold',
    icon: Package,
    summary: 'Configure unit prices and the minimum quantity that triggers low-stock alerts.',
    points: [
      'Open Products → Add product (or Edit) to set the Unit price ($) and the Low-stock threshold (minimum qty) for your active branch.',
      'Whenever stock drops at or below the minimum threshold, it is marked Low stock; when it hits 0, it is marked Out of stock.'
    ],
    cta: { label: 'Open products', to: '/products' }
  },
  {
    title: 'Record Stock & Watch Alerts',
    icon: ArrowLeftRight,
    summary: 'Record Stock in, Stock out, and Adjustments for a specific branch.',
    points: [
      'In Stock Operations, pick the Target branch, choose Stock in / Stock out / Adjustment, and submit.',
      'Transitions to Low stock, Out of stock, or back In stock automatically generate in-app alerts in Notifications.'
    ],
    cta: { label: 'Go to stock operations', to: '/stock' }
  },
  {
    title: 'Your Profile & Password',
    icon: ShieldCheck,
    summary: 'Update your display name or change your password anytime.',
    points: [
      'Click your name/avatar in the bottom-left sidebar or top-right header to open Profile & Password.',
      'You can replay this walkthrough anytime from the ? Help button in the top bar or from your Profile page.'
    ],
    cta: { label: 'Open my profile', to: '/profile' }
  }
];

export default function WalkthroughModal({ open, onClose }) {
  const [stepIndex, setStepIndex] = useState(0);
  if (!open) return null;
  const step = STEPS[stepIndex];
  const Icon = step.icon;
  const isLast = stepIndex === STEPS.length - 1;

  return (
    <div className="modal-scrim" onMouseDown={e => e.target === e.currentTarget && onClose()}>
      <section className="modal walkthrough-modal" role="dialog" aria-modal="true" aria-labelledby="walkthrough-title">
        <header>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <span className="brand-mark" style={{ width: 32, height: 32 }}><Icon size={17} /></span>
            <div>
              <div className="eyebrow">QUICK-START WALKTHROUGH · STEP {stepIndex + 1} OF {STEPS.length}</div>
              <h2 id="walkthrough-title" style={{ margin: 0 }}>{step.title}</h2>
            </div>
          </div>
          <button className="icon-button" onClick={onClose} aria-label="Close walkthrough"><X /></button>
        </header>
        <div className="walkthrough-body">
          <p className="muted" style={{ marginTop: 0 }}>{step.summary}</p>
          <ul className="walkthrough-points">
            {step.points.map((point, idx) => (
              <li key={idx}><CheckCircle2 size={16} /><span>{point}</span></li>
            ))}
          </ul>
          <div className="walkthrough-dots" aria-label="Walkthrough progress">
            {STEPS.map((s, idx) => (
              <button
                key={s.title}
                type="button"
                className={idx === stepIndex ? 'active' : ''}
                onClick={() => setStepIndex(idx)}
                aria-label={`Step ${idx + 1}: ${s.title}`}
              />
            ))}
          </div>
        </div>
        <div className="modal-actions walkthrough-actions">
          <Link className="button secondary" to={step.cta.to} onClick={onClose}>{step.cta.label}</Link>
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="button secondary" onClick={onClose}>Skip tour</button>
            {stepIndex > 0 && (
              <button type="button" className="button secondary" onClick={() => setStepIndex(stepIndex - 1)}>Back</button>
            )}
            {isLast ? (
              <button type="button" className="button primary" onClick={onClose}>Finish &amp; start</button>
            ) : (
              <button type="button" className="button primary" onClick={() => setStepIndex(stepIndex + 1)}>Next</button>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}
