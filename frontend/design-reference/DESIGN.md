---
name: Apex Inventory
colors:
  surface: '#f8f9ff'
  surface-dim: '#cbdbf5'
  surface-bright: '#f8f9ff'
  surface-container-lowest: '#ffffff'
  surface-container-low: '#eff4ff'
  surface-container: '#e5eeff'
  surface-container-high: '#dce9ff'
  surface-container-highest: '#d3e4fe'
  on-surface: '#0b1c30'
  on-surface-variant: '#434655'
  inverse-surface: '#213145'
  inverse-on-surface: '#eaf1ff'
  outline: '#737686'
  outline-variant: '#c3c6d7'
  surface-tint: '#0053db'
  primary: '#004ac6'
  on-primary: '#ffffff'
  primary-container: '#2563eb'
  on-primary-container: '#eeefff'
  inverse-primary: '#b4c5ff'
  secondary: '#565e74'
  on-secondary: '#ffffff'
  secondary-container: '#dae2fd'
  on-secondary-container: '#5c647a'
  tertiary: '#006329'
  on-tertiary: '#ffffff'
  tertiary-container: '#007f36'
  on-tertiary-container: '#c7ffca'
  error: '#ba1a1a'
  on-error: '#ffffff'
  error-container: '#ffdad6'
  on-error-container: '#93000a'
  primary-fixed: '#dbe1ff'
  primary-fixed-dim: '#b4c5ff'
  on-primary-fixed: '#00174b'
  on-primary-fixed-variant: '#003ea8'
  secondary-fixed: '#dae2fd'
  secondary-fixed-dim: '#bec6e0'
  on-secondary-fixed: '#131b2e'
  on-secondary-fixed-variant: '#3f465c'
  tertiary-fixed: '#7ffc97'
  tertiary-fixed-dim: '#62df7d'
  on-tertiary-fixed: '#002109'
  on-tertiary-fixed-variant: '#005320'
  background: '#f8f9ff'
  on-background: '#0b1c30'
  surface-variant: '#d3e4fe'
typography:
  headline-xl:
    fontFamily: Inter
    fontSize: 32px
    fontWeight: '700'
    lineHeight: 40px
    letterSpacing: -0.02em
  headline-lg:
    fontFamily: Inter
    fontSize: 24px
    fontWeight: '600'
    lineHeight: 32px
    letterSpacing: -0.015em
  headline-md:
    fontFamily: Inter
    fontSize: 20px
    fontWeight: '600'
    lineHeight: 28px
    letterSpacing: -0.01em
  headline-sm:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '600'
    lineHeight: 24px
  body-lg:
    fontFamily: Inter
    fontSize: 16px
    fontWeight: '400'
    lineHeight: 24px
  body-md:
    fontFamily: Inter
    fontSize: 14px
    fontWeight: '400'
    lineHeight: 20px
  body-sm:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '400'
    lineHeight: 18px
  tabular-numeric:
    fontFamily: Inter
    fontSize: 13px
    fontWeight: '500'
    lineHeight: 18px
    letterSpacing: 0.01em
  label-md:
    fontFamily: Inter
    fontSize: 12px
    fontWeight: '600'
    lineHeight: 16px
    letterSpacing: 0.02em
  label-sm:
    fontFamily: Inter
    fontSize: 11px
    fontWeight: '600'
    lineHeight: 14px
    letterSpacing: 0.04em
  headline-xl-mobile:
    fontFamily: Inter
    fontSize: 26px
    fontWeight: '700'
    lineHeight: 34px
    letterSpacing: -0.02em
rounded:
  sm: 0.25rem
  DEFAULT: 0.5rem
  md: 0.75rem
  lg: 1rem
  xl: 1.5rem
  full: 9999px
spacing:
  gutter: 1rem
  gutter-lg: 1.5rem
  margin: 1.5rem
  margin-mobile: 1rem
  space-xxs: 0.125rem
  space-xs: 0.25rem
  space-sm: 0.5rem
  space-md: 0.75rem
  space-lg: 1rem
  space-xl: 1.5rem
  space-2xl: 2rem
---

## Brand & Style

This design system establishes an authoritative, precise, and highly efficient aesthetic tailored for high-velocity supply chain management and automated enterprise logistics. It embodies a **Corporate / Modern** design philosophy centered on functional clarity, structured data density, and frictionless workflow orchestration.

### Brand Personality & Audience
- **Target Audience:** Inventory directors, procurement leads, warehouse floor managers, and supply chain analysts who monitor stock velocity across distributed distribution hubs.
- **Personality Attributes:** Methodical, bulletproof, analytical, crisp, and high-performance.
- **Emotional Response:** Inspires absolute operational certainty, reducing anxiety around stockouts, shrinkage, and warehouse lag through clear visual order and real-time clarity.

### Visual Motif
The visual language leverages architectural discipline: sharp separation of concerns via dual-tone structural shells (slate navy infrastructure paired with clinical daylight work surfaces), low-stroke precision framing, and clear semantic signal lights for automated risk mitigation.

## Colors

The palette is engineered for high data clarity, fast scanning, and unambiguous operational status identification across enterprise environments.

### Core Architecture
- **Primary (`#2563EB`):** High-clarity royal blue used for interactive targets, primary conversions, active filters, selected tabs, and dynamic focus states.
- **Secondary / Structure (`#0F172A`):** Deep commanding navy reserved for global navigation framing, persistent sidebar shells, and high-contrast analytical badges.
- **Canvas Base (`#F8FAFC`):** Soft, clinical slate-tinted canvas to reduce optical fatigue during extended monitoring sessions.
- **Surfaces (`#FFFFFF`):** High-purity white designated for tabular data rows, raised analytical cards, modal windows, and flyout sheets.

### Semantic Status Roles
- **Success (`#16A34A`):** Identifies verified items, "In Stock" thresholds, and completed transfers. Surfaces use a 10% tint (`#DCFCE7`) paired with `#166534` text.
- **Warning (`#D97706`):** Highlights "Low Stock", reorder re-routes, and pending sync buffers. Surfaces use a 10% tint (`#FEF3C7`) paired with `#92400E` text.
- **Danger (`#DC2626`):** Communicates "Out of Stock", expired SKU lifecycles, and system-level batch errors. Surfaces use a 10% tint (`#FEE2E2`) paired with `#991B1B` text.

### Typography & Border Tokens
- **Text Main (`#1E293B`):** Deep slate providing high contrast against white and light slate canvases.
- **Text Secondary (`#64748B`):** Mid-tone slate for tabular metadata, column titles, tooltips, and secondary keys.
- **Border Default (`#E2E8F0`):** Precise 1px structural dividing lines across grid structures, metric splitters, and cell walls.

## Typography

The typographic hierarchy utilizes **Inter** across all UI tiers. Engineered specifically for complex digital displays, its neutral shapes, tall x-height, and precise glyph widths deliver legibility in dense data matrices.

### Rules of Usage
- **Tabular Numerics:** All SKU codes, stock volumes, warehouse bay coordinates, currency calculations, and velocity meters must employ `font-feature-settings: "tnum" 1, "cv05" 1` to ensure vertical column alignment across thousands of rows.
- **Labels & Micro-Data:** Use uppercase styling with widened tracking (`label-sm` with `letter-spacing: 0.04em`) exclusively for table column headers, status sub-tags, and audit timestamps.
- **Hierarchy Restraint:** Avoid heavy headline scaling. Dashboards lean on `headline-md` and `headline-sm` to preserve vertical screen real estate for business data.

## Layout & Spacing

The layout model is governed by a **fixed-fluid hybrid enterprise grid**. The primary navigation framework uses a fixed, high-density left sidebar (collapsible from 260px down to 72px icon-only state), paired with a fluid main display workspace that anchors to a 12-column dynamic framework.

### Breakpoint Strategy
- **Desktop (1280px+):** 12-column grid, `gutter-lg` (1.5rem), `margin` (1.5rem). Optimized for simultaneous visibility of global filters, KPI aggregators, and split-screen detail views.
- **Tablet / Small Desktop (768px - 1279px):** 8-column layout, `gutter` (1rem). Sidebar automatically transitions into a floating sheet drawer or compact icon view; tabular data exposes horizontal edge fades for overflow.
- **Mobile (<768px):** 4-column layout, `gutter` (0.75rem), `margin-mobile` (1rem). High-density tabular views reflow into stacked operational summary cards with expandable bottom drawers for metadata inspection.

### Spacing Philosophy
Spacing strictly adheres to a 4px baseline rhythm. Dense internal component gaps (`space-xs`, `space-sm`) are enforced inside data tables, form inputs, and metric tiles to maximize the visible information envelope without causing visual tension.

## Elevation & Depth

This system avoids heavy, blurred drop shadows that introduce visual noise to enterprise software. Depth is achieved via **low-contrast structural borders paired with ambient micro-shadows**.

### Elevation Tiers
- **Tier 0 (Canvas Base):** Plain `#F8FAFC`, flat. Provides a quiet, non-distracting canvas.
- **Tier 1 (Surface Cards & Tabular Grids):** Pure `#FFFFFF` resting directly on `#F8FAFC`, framed by an explicit `1px solid #E2E8F0` border. Shadow is crisp and feather-light: `0 1px 2px 0 rgba(15, 23, 42, 0.05)`.
- **Tier 2 (Popovers, Select Menus, & Flyouts):** Surfaces float with elevated clarity: `0 4px 6px -1px rgba(15, 23, 42, 0.08), 0 2px 4px -2px rgba(15, 23, 42, 0.04)`, bordered by `1px solid #E2E8F0`.
- **Tier 3 (Modals & Confirmation Drawers):** High-priority overlays sit above a dim backdrop scrim (`rgba(15, 23, 42, 0.45)` with `backdrop-filter: blur(2px)`): `0 20px 25px -5px rgba(15, 23, 42, 0.1), 0 8px 10px -6px rgba(15, 23, 42, 0.04)`.

## Shapes

The geometric architecture balances modern product design with the structural stability of enterprise tools. The system defaults to standard **Rounded** geometry.

### Radius Enforcement
- **Form Controls & Action Triggers:** Inputs, buttons, segmented controls, and dropdown triggers uniformly share `rounded-md` (0.375rem / 6px) to maintain a crisp, precise silhouette.
- **Structural Containers:** Cards, table view wrappers, analytical chart containers, and modal dialogs use `rounded-lg` (0.5rem / 8px).
- **Status Badges & Pill Indicators:** System status markers, counts, and filter pills employ fully circular capsules (`rounded-full`) to immediately distinguish informational status from actionable rectangular components.

## Components

### Buttons & Actions
- **Primary Button:** Solid Royal Blue (`#2563EB`) fill, text `#FFFFFF`, font-weight 500, `rounded-md`, 1px subtle top highlight. Hover state shifts to `#1D4ED8`. Active state shifts to `#1E40AF`.
- **Secondary Button:** Surface `#FFFFFF`, border `1px solid #E2E8F0`, text `#1E293B`. Hover state shifts surface to `#F1F5F9` with text `#0F172A`.
- **Destructive Button:** Subtle `#FEE2E2` fill, text `#DC2626`, border `1px solid #FECACA`. Hover changes to solid `#DC2626` with text `#FFFFFF`.
- **Icon Sizing:** Lucide icons embedded inside actions are strictly fixed to 16px × 16px with a 1.75px stroke width.

### Status Badge Pills
Status badges communicate stock states using a 3-part layout: 6px solid circular status indicator, capitalized label text (`label-sm`), and a soft tinted background capsule.
- **In Stock:** Background `#DCFCE7`, text `#166534`, dot `#16A34A`.
- **Low Stock:** Background `#FEF3C7`, text `#92400E`, dot `#D97706`.
- **Out of Stock:** Background `#FEE2E2`, text `#991B1B`, dot `#DC2626`.
- **Pending / Syncing:** Background `#E0F2FE`, text `#075985`, dot `#0284C7`.
- **Resolved / Audited:** Background `#F1F5F9`, text `#334155`, dot `#64748B`.

### High-Clarity Data Tables
- **Header:** Height 40px, surface `#F8FAFC`, border-bottom `1px solid #E2E8F0`. Text styled with `label-md`, color `#64748B`, left-aligned (numerics right-aligned).
- **Rows:** Height 48px, base `#FFFFFF`, border-bottom `1px solid #F1F5F9`. Hover state shifts the entire row to `#F8FAFC`.
- **Selected Row:** Surface `#EFF6FF`, left border highlighted with a 3px vertical `#2563EB` strip.
- **Cells:** Vertical padding `space-sm`, horizontal padding `space-lg`. SKU strings and numbers render via `tabular-numeric`.

### Form Inputs & Filters
- **Standard Input:** Height 36px, surface `#FFFFFF`, border `1px solid #CBD5E1`, text `#1E293B`, placeholder `#94A3B8`, `rounded-md`.
- **Focus State:** Border `#2563EB`, paired with a sharp 2px focus ring: `ring-2 ring-blue-500/20`.
- **Search Query Inputs:** Include a persistent 16px Lucide search icon inset at left padding 12px; placeholder text uses `body-sm`.

### Checkboxes & Radios
- **Checkbox:** 16px × 16px, `rounded` (4px), border `1px solid #CBD5E1`. Checked state uses `#2563EB` fill with a crisp white check vector.
- **Radio:** 16px × 16px, `rounded-full`, border `1px solid #CBD5E1`. Selected state features an inset 6px dot filled with `#2563EB`.

### Cards & Dashboards KPIs
- **Metric Tiles:** Raised on `#FFFFFF`, framed with `border border-slate-200`, `rounded-lg`, interior padding `space-lg`. Metrics pair a bold 24px `headline-lg` figure with a secondary trend badge showing a directional arrow and delta percentage.

### Modals & Drawers
- **Modal Dialog:** Center-aligned, maximum width 640px for routine actions, 960px for inventory audits. Framed by `rounded-lg` `#FFFFFF` surface, explicit 48px footer bar with `#F8FAFC` background and `border-t border-slate-200`. Actions are right-aligned.
- **Inventory Flyout Drawer:** Right-aligned slide-in panel (480px width) anchored flush to the screen edge. Header contains SKU breadcrumb, real-time stock pill, and quick exit trigger.