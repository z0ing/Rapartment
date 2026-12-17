// 前端四步：抓元素 → 绑事件 → 发请求 → 改 DOM
// Ajax 四要素：URL / method / headers / body，缺一不可

const state = {
    token: sessionStorage.getItem('adminToken') || '',
    captchaKey: ''
};

const els = {
    form: document.getElementById('login-form'),
    username: document.getElementById('username'),
    password: document.getElementById('password'),
    captchaCode: document.getElementById('captcha-code'),
    captchaImg: document.getElementById('captcha-img'),
    loginBtn: document.getElementById('login-btn'),
    loginMessage: document.getElementById('login-message'),
    userBox: document.getElementById('user-box'),
    userName: document.getElementById('user-name'),
    refreshBtn: document.getElementById('refresh-btn'),
    tableMessage: document.getElementById('table-message'),
    table: document.getElementById('apartment-table'),
    tbody: document.querySelector('#apartment-table tbody')
};

function setMessage(element, text, type = '') {
    element.textContent = text;
    element.className = 'message' + (type ? ' ' + type : '');
}

async function request(path, options = {}) {
    const headers = { ...(options.headers || {}) };
    if (state.token) {
        // 登录态放在自定义头里，和后台拦截器约定的 access-token 对齐
        headers['access-token'] = state.token;
    }
    const response = await fetch(path, { ...options, headers });
    const body = await response.json();
    // 本工程约定：HTTP 统一 200，body.code 区分业务结果；裸返回的接口没有 code 字段
    if (body && body.code && body.code !== 200) {
        throw new Error(body.message || ('业务错误码 ' + body.code));
    }
    return body;
}

async function loadCaptcha() {
    setMessage(els.loginMessage, '');
    try {
        const body = await request('/admin/login/captcha');
        state.captchaKey = body.data.key;
        els.captchaImg.src = body.data.image;
    } catch (error) {
        setMessage(els.loginMessage, '验证码加载失败：' + error.message, 'error');
    }
}

async function login(event) {
    event.preventDefault();
    els.loginBtn.disabled = true;
    setMessage(els.loginMessage, '登录中…');
    try {
        const body = await request('/admin/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
                username: els.username.value.trim(),
                password: els.password.value,
                captchaKey: state.captchaKey,
                captchaCode: els.captchaCode.value.trim()
            })
        });
        state.token = body.data;
        sessionStorage.setItem('adminToken', state.token);
        setMessage(els.loginMessage, '登录成功', 'ok');
        await loadUser();
        await loadApartments();
    } catch (error) {
        setMessage(els.loginMessage, '登录失败：' + error.message, 'error');
        await loadCaptcha();
    } finally {
        els.loginBtn.disabled = false;
    }
}

async function loadUser() {
    const body = await request('/admin/info');
    els.userName.textContent = body.data.name || '(无名)';
    els.userBox.hidden = false;
}

async function loadApartments() {
    setMessage(els.tableMessage, '加载中…');
    try {
        // 该接口裸返回 IPage：records / total 在顶层，不在 Result.data 里
        const page = await request('/admin/apartment/pageItem?current=1&size=5');
        els.tbody.innerHTML = '';
        page.records.forEach(item => {
            const tr = document.createElement('tr');
            appendCell(tr, item.id);
            appendCell(tr, item.name);
            appendCell(tr, item.phone);
            appendCell(tr, item.totalRoomCount ?? 0);
            appendCell(tr, item.freeRoomCount ?? 0);
            appendCell(tr, item.isRelease === 1 ? '已发布' : '未发布');
            els.tbody.appendChild(tr);
        });
        els.table.hidden = false;
        setMessage(els.tableMessage, `共 ${page.total} 条，本页 ${page.records.length} 条`);
    } catch (error) {
        setMessage(els.tableMessage, '加载失败：' + error.message, 'error');
    }
}

function appendCell(tr, value) {
    const td = document.createElement('td');
    // textContent 而不是 innerHTML：数据来自库，不能当 HTML 解释
    td.textContent = value ?? '';
    tr.appendChild(td);
}

els.form.addEventListener('submit', login);
els.captchaImg.addEventListener('click', loadCaptcha);
els.refreshBtn.addEventListener('click', loadApartments);

loadCaptcha();
if (state.token) {
    loadUser()
        .then(loadApartments)
        .catch(() => {
            state.token = '';
            sessionStorage.removeItem('adminToken');
        });
}
