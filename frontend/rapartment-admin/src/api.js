const TOKEN_KEY = 'rapartment_admin_token';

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

    // 后端约定：HTTP 200 + body.code 区分业务结果；裸返回的接口没有 code
    if (body && body.code && body.code !== 200) {
        if (body.code === 305) {
            clearToken();
            if (location.pathname !== '/login') {
                location.href = '/login';
            }
        }
        throw new Error(body.message || ('业务错误 ' + body.code));
    }
    return body;
}

export const get = (path) => request(path);

export const post = (path) => request(path, { method: 'POST' });

export const del = (path) => request(path, { method: 'DELETE' });

export const postJson = (path, data) => request(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data)
});
