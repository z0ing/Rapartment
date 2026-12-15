// b7 验收：低置信转人工 + 人审列表/通过/驳回 + 幂等 + 快照续跑重试上限
// 依赖：
//   1) 一个指到 mock-llm 的 ai 实例（mock 固定掺 extra → confidence=0.833 < 0.90 必走待人工）
//      例：node deploy/verify/mock-llm.mjs 9099
//          java -jar ai/target/ai-1.0-SNAPSHOT.jar --server.port=8083 --spring.ai.openai.base-url=http://127.0.0.1:9099
//   2) web-admin（8080，人审接口与登录拦截器）
//   3) 可选：一个指到不可达上游的 ai 实例验失败/续跑/重试上限
//      例：java -jar ai/target/ai-1.0-SNAPSHOT.jar --server.port=8082 --spring.ai.openai.base-url=http://127.0.0.1:9999
// 用法：
//   BASE_AI=http://127.0.0.1:8083 BASE_ADMIN=http://127.0.0.1:8080 \
//   BASE_AI_FAIL=http://127.0.0.1:8082 node deploy/verify/b7-review.mjs
import http from 'http';
import net from 'net';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const AI = process.env.BASE_AI || 'http://127.0.0.1:8083';
const ADMIN = process.env.BASE_ADMIN || 'http://127.0.0.1:8080';
const AI_FAIL = process.env.BASE_AI_FAIL || '';
const REDIS_HOST = process.env.REDIS_HOST || '192.168.12.129';
const REDIS_PORT = +(process.env.REDIS_PORT || 6379);
const SAMPLE = path.join(path.dirname(fileURLToPath(import.meta.url)), 'samples', 'contract-sample.docx');

function req(base, method, urlPath, { token, body } = {}) {
  return new Promise((resolve, reject) => {
    const data = body === undefined ? null : JSON.stringify(body);
    const headers = {};
    if (data) {
      headers['Content-Type'] = 'application/json';
      headers['Content-Length'] = Buffer.byteLength(data);
    }
    if (token) headers['access-token'] = token;
    const r = http.request(base + urlPath, { method, headers, agent: false }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c);
      res.on('end', () => {
        try { resolve(JSON.parse(out)); } catch { resolve({ code: -1, raw: out }); }
      });
    });
    r.on('error', reject);
    if (data) r.write(data);
    r.end();
  });
}
function postFile(base, filename, buf) {
  return new Promise((resolve, reject) => {
    const boundary = '----rapartment' + Date.now().toString(16);
    const head = Buffer.from(
      `--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="${filename}"\r\n` +
      'Content-Type: application/octet-stream\r\n\r\n');
    const body = Buffer.concat([head, buf, Buffer.from(`\r\n--${boundary}--\r\n`)]);
    const r = http.request(base + '/ai/contract/upload', {
      method: 'POST', agent: false,
      headers: { 'Content-Type': 'multipart/form-data; boundary=' + boundary, 'Content-Length': body.length }
    }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(JSON.parse(out)));
    });
    r.on('error', reject); r.write(body); r.end();
  });
}
function redisCmd(cmd) {
  return new Promise(resolve => {
    const s = net.createConnection(REDIS_PORT, REDIS_HOST);
    let buf = '';
    const done = () => { s.destroy(); resolve(buf); };
    s.on('connect', () => s.write(cmd + '\r\n'));
    s.on('data', d => buf += d);
    s.on('error', () => resolve('ERR'));
    setTimeout(done, 900);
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
const sampleBuf = fs.readFileSync(SAMPLE);
const latestReview = async (base, contractId) => {
  const res = await req(base, 'GET', `/ai/contract/${contractId}/reviews`);
  return res.code === 200 && res.data.length ? res.data[0] : null;
};

async function loginAdmin() {
  const cap = await req(ADMIN, 'GET', '/admin/login/captcha');
  const code = await redisGet(cap.data.key);
  const login = await req(ADMIN, 'POST', '/admin/login', {
    body: { username: 'admin', password: '123456', captchaKey: cap.data.key, captchaCode: code }
  });
  return login.code === 200 ? login.data : null;
}

// ---- 1. 低置信 → 待人工 + 快照 + 幂等 ----
const up1 = await postFile(AI, 'b7-low-confidence.docx', sampleBuf);
check('上传合同', up1.code === 200 && up1.data?.id > 0, up1.data ? `id=${up1.data.id}` : JSON.stringify(up1));
const cid1 = up1.data.id;
const r1 = await req(AI, 'POST', `/ai/contract/${cid1}/review`);
check('低置信转待人工 status=3', r1.code === 200 && r1.data?.status === 3,
  `code=${r1.code} status=${r1.data?.status} confidence=${r1.data?.confidence}`);
check('中间快照已落库且非空', !!r1.data?.snapshot && r1.data.snapshot.includes('findings'),
  r1.data?.snapshot ? r1.data.snapshot.length + ' 字符' : '空');
check('幂等键默认 contract:<id>', r1.data?.idempotencyKey === `contract:${cid1}`, r1.data?.idempotencyKey);
const r2 = await req(AI, 'POST', `/ai/contract/${cid1}/review`);
check('同一合同重复提交返回同一行', r2.code === 200 && r2.data?.id === r1.data.id,
  `first=${r1.data?.id} second=${r2.data?.id}`);
const hist1 = await req(AI, 'GET', `/ai/contract/${cid1}/reviews`);
check('同一合同不产生第二份报告', hist1.code === 200 && hist1.data?.length === 1, `行数=${hist1.data?.length}`);

// ---- 2. 人审列表 / 通过 / 驳回 ----
const token = await loginAdmin();
check('管理员登录（人审接口走 /admin 拦截器）', !!token, token ? 'token 长度 ' + token.length : '失败');
const pendingList = await req(ADMIN, 'GET', '/admin/contract/review/list?status=3&limit=100', { token });
const pendingRow = pendingList.code === 200 ? pendingList.data.find(r => r.id === r1.data.id) : null;
check('人审列表 status=3 含待人工行', !!pendingRow && pendingRow.originalName === 'b7-low-confidence.docx',
  JSON.stringify(pendingRow));
const noToken = await req(ADMIN, 'GET', '/admin/contract/review/list?status=3', {});
check('人审接口无 token 被拦 305', noToken.code === 305, JSON.stringify(noToken));

const approved = await req(ADMIN, 'POST',
  `/admin/contract/review/${r1.data.id}/approve?comment=${encodeURIComponent('人工复核通过')}`, { token });
check('人工通过 status=4 并记录意见/审核人',
  approved.code === 200 && approved.data?.status === 4 && approved.data?.humanComment === '人工复核通过'
  && !!approved.data?.humanReviewer,
  `status=${approved.data?.status} reviewer=${approved.data?.humanReviewer}`);
const approveAgain = await req(ADMIN, 'POST', `/admin/contract/review/${r1.data.id}/approve`, { token });
check('重复通过报状态冲突 709', approveAgain.code === 709, JSON.stringify(approveAgain));

const up2 = await postFile(AI, 'b7-reject.docx', sampleBuf);
const cid2 = up2.data.id;
const r3 = await req(AI, 'POST', `/ai/contract/${cid2}/review`);
check('第二份合同转待人工', r3.code === 200 && r3.data?.status === 3, `status=${r3.data?.status}`);
const rejected = await req(ADMIN, 'POST',
  `/admin/contract/review/${r3.data.id}/reject?comment=${encodeURIComponent('风险点依据不足')}`, { token });
check('人工驳回 status=5 并记录意见',
  rejected.code === 200 && rejected.data?.status === 5 && rejected.data?.humanComment === '风险点依据不足',
  `status=${rejected.data?.status}`);
const rejectAgain = await req(ADMIN, 'POST', `/admin/contract/review/${r3.data.id}/reject`, { token });
check('重复驳回报状态冲突 709', rejectAgain.code === 709, JSON.stringify(rejectAgain));

// ---- 3. 失败行从快照续跑 + 重试上限（可选，给了 BASE_AI_FAIL 才跑） ----
if (AI_FAIL) {
  const upF = await postFile(AI_FAIL, 'b7-fail.docx', sampleBuf);
  check('上传到失败上游实例', upF.code === 200 && upF.data?.id > 0, JSON.stringify(upF.data?.id));
  const cidF = upF.data.id;
  const fail1 = await req(AI_FAIL, 'POST', `/ai/contract/${cidF}/review`);
  check('上游不可达仍落失败行 707', fail1.code === 707, JSON.stringify(fail1));
  const rowF = await latestReview(AI_FAIL, cidF);
  check('失败行 status=2 / retryCount=0 / 快照非空',
    rowF?.status === 2 && rowF?.retryCount === 0 && !!rowF?.snapshot,
    `status=${rowF?.status} retry=${rowF?.retryCount} snapshot=${rowF?.snapshot?.length || 0}`);

  const res1 = await req(AI_FAIL, 'POST', `/ai/contract/review/${rowF.id}/resume`);
  check('resume 第 1 次仍失败(707)', res1.code === 707, JSON.stringify(res1));
  const row1 = await latestReview(AI_FAIL, cidF);
  check('retryCount 递增到 1', row1?.retryCount === 1, `retry=${row1?.retryCount}`);

  const res2 = await req(AI_FAIL, 'POST', `/ai/contract/review/${rowF.id}/resume`);
  check('resume 第 2 次仍失败(707)', res2.code === 707, JSON.stringify(res2));
  const row2 = await latestReview(AI_FAIL, cidF);
  check('retryCount 递增到 2', row2?.retryCount === 2, `retry=${row2?.retryCount}`);

  const res3 = await req(AI_FAIL, 'POST', `/ai/contract/review/${rowF.id}/resume`);
  check('超过 max-retry 报 708', res3.code === 708, JSON.stringify(res3));
}

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
process.exit(fail === 0 ? 0 : 1);
