const TOKEN_KEY = 'rapartment_token';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function setToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

async function parseResponse(res) {
  if (!res.ok) {
    throw new Error(`HTTP ${res.status}`);
  }
  const text = await res.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    throw new Error('响应不是合法 JSON');
  }
}

/** 通用请求：默认带 access-token，不自动拆 Result 壳 */
export async function request(path, { method = 'GET', body, form, auth = true } = {}) {
  const headers = {};
  if (auth && getToken()) {
    headers['access-token'] = getToken();
  }
  let payload;
  if (form) {
    payload = form;
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }
  const res = await fetch(path, { method, headers, body: payload });
  return parseResponse(res);
}

/** 后台接口：Result 壳拆掉；305/601/602 清 token 踢回登录页；裸数组/裸 VO 原样返回 */
export async function adminGet(path) {
  const data = await request(path);
  if (data && !Array.isArray(data) && typeof data === 'object' && data.code !== undefined) {
    if (data.code === 305 || data.code === 601 || data.code === 602) {
      clearToken();
      if (!location.pathname.startsWith('/login')) {
        location.href = '/login';
      }
      throw new Error(data.message || '登录已失效');
    }
    if (data.code !== 200) {
      throw new Error(data.message || '请求失败');
    }
    if ('data' in data) return data.data;
  }
  return data;
}

/** 后台 POST（无 JSON body，参数走 query）：拆 Result 壳，305 系列同样踢回登录 */
export async function adminPost(path) {
  const data = await request(path, { method: 'POST' });
  if (data && data.code !== undefined) {
    if (data.code === 305 || data.code === 601 || data.code === 602) {
      clearToken();
      if (!location.pathname.startsWith('/login')) {
        location.href = '/login';
      }
      throw new Error(data.message || '登录已失效');
    }
    if (data.code !== 200) {
      const error = new Error(data.message || '请求失败');
      error.code = data.code;
      throw error;
    }
    return data.data;
  }
  return data;
}

/** ai 接口：统一 Result 壳，只取 code === 200 的 data */
export function unwrap(result) {
  if (!result || result.code !== 200) {
    const error = new Error(result?.message || '请求失败');
    error.code = result?.code;
    throw error;
  }
  return result.data;
}
