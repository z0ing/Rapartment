// Rapartment 回归脚本：登录链 + 全部只读接口 + 文档分组。
// 用法：先起 web-admin（8080），再 node deploy/verify/regression.mjs
// 只读不改数据，可随时重跑。Redis 走裸 RESP，不依赖任何客户端二进制。
import http from 'http';
import net from 'net';

const BASE = process.env.BASE || 'http://127.0.0.1:8080';
const REDIS_HOST = process.env.REDIS_HOST || '192.168.12.129';
const REDIS_PORT = +(process.env.REDIS_PORT || 6379);

function req(method, path, opts = {}) {
  return new Promise((resolve, reject) => {
    const data = opts.body ? JSON.stringify(opts.body) : null;
    const headers = {};
    if (data) { headers['Content-Type'] = 'application/json'; headers['Content-Length'] = Buffer.byteLength(data); }
    if (opts.token) headers['access-token'] = opts.token;
    const r = http.request(BASE + path, { method, headers }, res => {
      let b = ''; res.setEncoding('utf8');
      res.on('data', c => b += c); res.on('end', () => resolve({ status: res.statusCode, body: b }));
    });
    r.on('error', reject); if (data) r.write(data); r.end();
  });
}
function redisCmd(cmd) {
  return new Promise(resolve => {
    const s = net.createConnection(REDIS_PORT, REDIS_HOST);
    let buf = '';
    const done = () => { s.destroy(); resolve(buf); };
    s.on('connect', () => s.write(cmd + '\r\n'));
    s.on('data', d => buf += d);
    s.on('error', () => resolve('ERR')); setTimeout(done, 900);
  });
}
async function redisGet(key) {
  const raw = await redisCmd('GET ' + key);
  const m = raw.match(/^\$(\d+)\r\n/);
  return m ? raw.slice(m[0].length, m[0].length + Number(m[1])) : null;
}

let fail = 0;
function check(name, ok, detail) {
  console.log((ok ? '  ok   ' : '  FAIL ') + name + (detail ? '  ' + detail : ''));
  if (!ok) fail++;
}

const cap = JSON.parse((await req('GET', '/admin/login/captcha')).body);
check('验证码接口', cap.code === 200 && cap.data && cap.data.key, cap.data && cap.data.key);
const code = await redisGet(cap.data.key);
check('验证码落在 Redis', !!code, code);

const login = JSON.parse((await req('POST', '/admin/login', {
  body: { username: 'admin', password: '123456', captchaKey: cap.data.key, captchaCode: code }
})).body);
const token = login.data;
check('BCrypt 登录', login.code === 200 && !!token, token ? 'token ' + token.length + ' 字符' : JSON.stringify(login));

check('登录态键写入', (await redisGet('admin:token:1')) === token);
check('无 token 被拦', JSON.parse((await req('GET', '/admin/payment/list')).body).code === 305);

const reads = [
  ['枚举转换 ?type=1', '/admin/label/list?type=1', 4],
  ['枚举转换 ?type=2', '/admin/facility/list?type=2', 12],
  ['XML 两表聚合', '/admin/attr/list', 5],
  ['分页插件', '/admin/payment/page?current=1&size=2', null],
  ['分页插件', '/admin/fee/page?current=1&size=2', null],
  ['分页插件', '/admin/feeValue/page?current=1&size=2', null],
  ['列表', '/admin/payment/list', 4],
  ['租期', '/admin/term/list', 4],
  ['按 key 查值', '/admin/feeValue/ListByTypeId?id=1', 3],
  ['地区三级', '/admin/region/province/list', 31],
  ['地区三级', '/admin/region/city/listByProvinceId?id=11', 1],
  ['地区三级', '/admin/region/district/listByCityId?id=1101', 16],
  ['ThreadLocal 身份', '/admin/info', null],
];
for (const [tag, path, expect] of reads) {
  const r = await req('GET', path, { token });
  let ok = r.status === 200;
  let detail = '';
  try {
    const j = JSON.parse(r.body);
    if (Array.isArray(j)) { ok = ok && (expect === null || j.length === expect); detail = '数组 ' + j.length; }
    else if (j && Array.isArray(j.records)) { detail = 'total=' + j.total; }
    else if (j && j.code !== undefined) { ok = ok && j.code === 200; detail = 'code=' + j.code; }
    else detail = '对象';
  } catch { detail = '非JSON'; ok = false; }
  check('[' + tag + '] ' + path, ok, detail);
}

const detail = JSON.parse((await req('GET', '/admin/room/detail?id=2', { token })).body);
check('b1 房源详情聚合', detail && detail.roomNumber === '101' && (detail.graphInfoList || []).length === 3,
  detail ? detail.roomNumber + ' / 图 ' + (detail.graphInfoList || []).length + ' / 标签 ' + (detail.labelInfoList || []).length : '');
check('b1 空值缓存标记', (await redisGet('app:room:9999')) === null, '未查过，应为 nil（首次请求后才写入）');

const groups = JSON.parse((await req('GET', '/v3/api-docs/swagger-config')).body);
const names = (groups.urls || []).map(u => u.name);
check('文档分组=4 个空分组已裁掉', names.length === 4, names.join(' | '));

await req('GET', '/admin/room/detail?id=9999', { token });
check('空值防穿透写入', (await redisGet('app:room:9999')) === '__NULL__');
check('枚举可反序列化(缓存回读)', JSON.parse((await req('GET', '/admin/room/detail?id=2', { token })).body).isRelease !== undefined);

const logoutOk = (await req('POST', '/admin/login/logout', { token })).status === 200;
check('登出', logoutOk);
check('登出后旧 token 失效', JSON.parse((await req('GET', '/admin/info', { token })).body).code === 305);

console.log('\n' + (fail === 0 ? '全部通过' : fail + ' 项失败'));
process.exit(fail === 0 ? 0 : 1);
