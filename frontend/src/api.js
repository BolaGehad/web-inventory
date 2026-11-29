const INVENTORY_API = import.meta.env.VITE_API_BASE_URL || '/api/v1';

export async function api(path, options = {}) {
  const token = sessionStorage.getItem('apex.accessToken');
  const url = path.startsWith('/api/notifications') ? path : `${INVENTORY_API}${path}`;
  const response = await fetch(url, { ...options, headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}), ...options.headers } });
  if (response.status === 401) { sessionStorage.removeItem('apex.accessToken'); sessionStorage.removeItem('apex.user'); window.location.assign('/login'); }
  if (!response.ok) throw new Error(response.status === 404 ? 'This capability is not available in the current backend yet.' : `Request failed (${response.status}).`);
  return response.status === 204 ? null : response.json();
}
