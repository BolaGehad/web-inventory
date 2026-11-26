// @vitest-environment jsdom
import { afterEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import App from './App.jsx';
import { api } from './api.js';

afterEach(() => { cleanup(); sessionStorage.clear(); vi.restoreAllMocks(); });

describe('Apex Inventory frontend', () => {
  it('routes login to the Inventory API and opens the dashboard on success', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({ accessToken: 'test-jwt', user: { id: 'u1', email: 'manager@example.test', displayName: 'Sam Manager', roles: ['INVENTORY_MANAGER'] } }) }));
    render(<MemoryRouter initialEntries={['/login']}><App /></MemoryRouter>);
    fireEvent.change(screen.getByLabelText('Email address'), { target: { value: 'manager@example.test' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'correct-password' } });
    fireEvent.click(screen.getByRole('button', { name: 'Sign in to workspace' }));
    await waitFor(() => expect(screen.getByRole('heading', { name: 'Inventory overview' })).toBeTruthy());
    expect(fetch).toHaveBeenCalledWith('/api/v1/auth/login', expect.objectContaining({ method: 'POST' }));
    expect(sessionStorage.getItem('apex.accessToken')).toBe('test-jwt');
  });

  it('sends notification requests through the API Gateway prefix with the bearer token', async () => {
    sessionStorage.setItem('apex.accessToken', 'test-jwt');
    sessionStorage.setItem('apex.branchId', 'branch-1');
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({ unreadCount: 1, items: [] }) }));
    await api('/api/notifications');
    expect(fetch).toHaveBeenCalledWith('/api/notifications', expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer test-jwt' }) }));
  });

  it('sends the selected branch as context on Inventory API requests', async () => {
    sessionStorage.setItem('apex.branchId', 'branch-1');
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({}) }));
    await api('/products');
    expect(fetch).toHaveBeenCalledWith('/api/v1/products', expect.objectContaining({ headers: expect.objectContaining({ 'X-Branch-Id': 'branch-1' }) }));
  });

  it('renders live report values from the selected branch API context', async () => {
    sessionStorage.setItem('apex.accessToken', 'test-jwt');
    sessionStorage.setItem('apex.branchId', 'branch-1');
    sessionStorage.setItem('apex.user', JSON.stringify({ id: 'user-1', email: 'manager@example.test', roles: ['INVENTORY_MANAGER'] }));
    const report = { days: 30, deadStockDays: 60, inventoryValue: 10, deadStockValue: 0,
      summary: { totalProducts: 1, lowStockProducts: 1, outOfStockProducts: 0 },
      movementTrend: [{ period: '2026-11-25T00:00:00Z', inbound: 4, outbound: 0 }],
      valuationByCategory: [{ categoryId: 'cat-1', categoryName: 'Pantry', skuCount: 1, valuation: 10 }],
      replenishment: [{ branchId: 'branch-1', productId: 'p-1', branchCode: 'MAIN', productName: 'Flour', sku: 'FLR-1', categoryName: 'Pantry', quantityOnHand: 4, minimumQuantity: 5, reorderQuantity: 1, status: 'LOW_STOCK' }], deadStock: [] };
    vi.stubGlobal('fetch', vi.fn().mockImplementation(url => Promise.resolve({ ok: true, status: 200, json: async () => String(url).includes('/branches') ? [{ id: 'branch-1', name: 'Main', code: 'MAIN', active: true }] : report })));
    render(<MemoryRouter initialEntries={['/reports']}><App /></MemoryRouter>);
    await waitFor(() => expect(screen.getByRole('heading', { name: 'Reports' })).toBeTruthy());
    expect(await screen.findByText('Flour')).toBeTruthy();
    expect(screen.getAllByText('Pantry').length).toBe(2);
    expect(fetch).toHaveBeenCalledWith('/api/v1/reports?days=30&bucket=day&deadStockDays=60', expect.objectContaining({ headers: expect.objectContaining({ 'X-Branch-Id': 'branch-1' }) }));
  });

  it('lists accounts and provisions users through the admin API with branch assignment', async () => {
    sessionStorage.setItem('apex.accessToken', 'admin-jwt');
    sessionStorage.setItem('apex.branchId', 'branch-1');
    sessionStorage.setItem('apex.user', JSON.stringify({ id: 'admin-1', email: 'admin@example.test', roles: ['SYSTEM_ADMINISTRATOR'] }));
    const branches = [{ id: 'branch-1', name: 'Downtown', code: 'DT', active: true }];
    const accounts = [{ id: 'admin-1', displayName: 'Admin User', email: 'admin@example.test', enabled: true, roles: ['SYSTEM_ADMINISTRATOR'], branches: [] }];
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url, options={}) => Promise.resolve({ ok: true, status: options.method==='POST'?201:200, json: async () => String(url).endsWith('/branches') ? branches : String(url).endsWith('/users') && options.method!=='POST' ? accounts : { id: 'new-user' } })));
    render(<MemoryRouter initialEntries={['/users']}><App /></MemoryRouter>);
    expect(await screen.findByText('Admin User')).toBeTruthy();
    fireEvent.change(screen.getByLabelText('Display name'), { target: { value: 'Branch Manager' } });
    fireEvent.change(screen.getByLabelText('Corporate email'), { target: { value: 'manager@example.test' } });
    fireEvent.change(screen.getByLabelText(/Initial password/), { target: { value: 'secure-initial-password' } });
    fireEvent.click(screen.getByLabelText('Downtown · DT'));
    fireEvent.click(screen.getByRole('button', { name: 'Create account' }));
    await waitFor(() => expect(fetch).toHaveBeenCalledWith('/api/v1/users', expect.objectContaining({ method: 'POST', body: expect.stringContaining('secure-initial-password') })));
  });
});
