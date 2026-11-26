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
});
