const TOKEN_KEY = 'rapartment_app_token';

export const getToken = () => localStorage.getItem(TOKEN_KEY) || '';
export const setToken = (token) => localStorage.setItem(TOKEN_KEY, token);
export const clearToken = () => localStorage.removeItem(TOKEN_KEY);

export async function request(path, options = {}) {
    const headers = { ...(options.headers || {}) };
    const token = getToken();
    if (token) {
        headers['access-token'] = token;
    }

    const response = await fetch(path, { ...options, headers });
    const body = await response.json().catch(() => null);

    // 后端约定：HTTP 200 + body.code 区分业务结果，data 才是载荷
    if (body && body.code && body.code !== 200) {
        if (body.code === 305 || body.code === 602) {
            clearToken();
            if (location.pathname !== '/login') {
                location.href = '/login';
            }
        }
        throw new Error(body.message || ('业务错误 ' + body.code));
    }
    return body ? body.data : null;
}

export const get = (path) => request(path);

export const post = (path) => request(path, { method: 'POST' });

export const postJson = (path, data) => request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
});
