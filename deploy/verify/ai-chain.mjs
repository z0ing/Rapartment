// b5 链验收：合同上传 → 私有桶落对象 → contract_file 登记 → 回读 → 正文抽取。
// 用法：先起 ai（8081），再 node deploy/verify/ai-chain.mjs
// 会往 contract_file 写行（每次跑多 3 行），其余只读；不碰 web-admin 的表。
import http from 'http';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const BASE = process.env.BASE || 'http://127.0.0.1:8081';
const SAMPLES = path.join(path.dirname(fileURLToPath(import.meta.url)), 'samples');

function postFile(filename, buf, ctype) {
  return new Promise((resolve, reject) => {
    const b = '----rapartment' + Date.now().toString(16);
    const head = Buffer.from(
      `--${b}\r\nContent-Disposition: form-data; name="file"; filename="${filename}"\r\n` +
      `Content-Type: ${ctype}\r\n\r\n`);
    const body = Buffer.concat([head, buf, Buffer.from(`\r\n--${b}--\r\n`)]);
    const r = http.request(BASE + '/ai/contract/upload', {
      method: 'POST',
      // agent:false —— 不复用 keep-alive 连接。经 docker-proxy 映射的端口时，
      // 空闲连接会被对端静默关掉，下一个请求就 ECONNRESET（实测两次跑挂在不同位置）
      agent: false,
      headers: { 'Content-Type': 'multipart/form-data; boundary=' + b, 'Content-Length': body.length }
    }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(out));
    });
    r.on('error', reject); r.write(body); r.end();
  });
}
function get(p) {
  return new Promise((resolve, reject) => {
    http.get(BASE + p, { agent: false }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(out));
    }).on('error', reject);
  });
}
function postJson(p) {
  return new Promise((resolve, reject) => {
    const r = http.request(BASE + p, { method: 'POST', agent: false, headers: { 'content-length': 0 } }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(JSON.parse(out)));
    });
    r.on('error', reject); r.end();
  });
}
const json = async (p) => JSON.parse(await get(p));
const up = async (name, buf, ctype) => JSON.parse(await postFile(name, buf, ctype));
const read = (rel) => fs.readFileSync(path.join(SAMPLES, rel));

let fail = 0;
function check(name, ok, detail) {
  console.log((ok ? '  ok   ' : '  FAIL ') + name + (detail ? '  ' + detail : ''));
  if (!ok) fail++;
}

check('模块与端口', (await get('/ai/ping')) === 'ai-pong', 'ai-pong');

// ---- 正例：三种后缀各走一条解析路 ----
const cases = [
  { file: 'contract-sample.docx', ext: 'docx', must: '房屋租赁合同' },
  { file: 'contract-sample.pdf', ext: 'pdf', must: 'HOUSE LEASE AGREEMENT' },
  { file: 'contract-sample.txt', ext: 'txt', must: '纯文本' },
];
let docxId = null;
for (const c of cases) {
  const buf = read(c.file);
  const r = await up(c.file, buf, 'application/octet-stream');
  check(`${c.ext} 上传登记`, r.code === 200 && r.data?.id > 0 && r.data.objectKey.startsWith('contract/'),
    r.data ? `id=${r.data.id} ${r.data.objectKey}` : JSON.stringify(r));
  if (!r.data) { fail++; continue; }
  if (c.ext === 'docx') docxId = r.data.id;

  const back = await json('/ai/contract/' + r.data.id);
  check(`${c.ext} 库里回读`, back.code === 200 && back.data.objectKey === r.data.objectKey
    && back.data.fileSize === buf.length, `fileSize=${back.data?.fileSize} isDeleted=${back.data?.isDeleted}`);

  const t = await json('/ai/contract/' + r.data.id + '/text');
  check(`${c.ext} 正文抽取`, t.code === 200 && typeof t.data === 'string' && t.data.includes(c.must),
    t.data ? t.data.trim().length + ' 字符' : JSON.stringify(t));
}

// ---- 反例：四类入口拦截 + 一类解析失败 ----
const exe = await up('notexam.exe', Buffer.from('MZ\x90\x03 fake'), 'application/octet-stream');
check('非法后缀 702', exe.code === 702, JSON.stringify(exe));

const empty = await up('empty.txt', Buffer.alloc(0), 'text/plain');
check('空文件 701', empty.code === 701, JSON.stringify(empty));

const missing = await json('/ai/contract/9999999');
check('不存在的 id 704', missing.code === 704, JSON.stringify(missing));

const big = await up('huge.pdf', Buffer.alloc(11 * 1024 * 1024), 'application/pdf');
check('超大 703', big.code === 703, JSON.stringify(big));

// 后缀合法但字节不是 OOXML 包：上传会成功，抽取必须失败，且不能把堆栈透给调用方
const fake = await up('broken.docx', Buffer.from('this is not a zip package at all'),
  'application/vnd.openxmlformats-officedocument.wordprocessingml.document');
const fakeText = fake.data ? await json('/ai/contract/' + fake.data.id + '/text') : { code: -1 };
check('坏包抽取 706', fakeText.code === 706, JSON.stringify(fakeText));

// ---- b5⑦ 审核链 ----
// REVIEW_MODE=real   ：走 application-local.yml 的真端点，断言出报告、风险点全部可回指
// REVIEW_MODE=mocked ：把 ai 的 base-url 指到 mock-llm.mjs——它故意掺一条 ruleId=extra 的编造风险，
//                     真上游答得规矩时看不到「置信度被扣分」那条路，所以两种模式都得跑
// REVIEW_MODE=fail   ：上游根本没交出可解析的报告（base-url 指向没人监听的端口，
//                     或 mock 开 MOCK_MODE=prose 只说人话）——此时接口返 707，
//                     但库里必须照样有一行 status=2 的留痕（这一条靠 JdbcRun 查）
const REVIEW_MODE = process.env.REVIEW_MODE || 'real';
const review = await postJson('/ai/contract/' + docxId + '/review');
if (REVIEW_MODE === 'fail') {
  const body = JSON.stringify(review);
  check('上游未产出报告 → 707', review.code === 707, body);
  check('失败不把堆栈透给调用方', !/at com\.|Exception|Caused by/.test(body), body.slice(0, 60));
} else {
  const findings = JSON.parse(review.data?.findings ?? '[]');
  // b7：低置信转人工时 status=3，仍是「已出报告」，不再是只有 1
  check('审核出报告', review.code === 200 && [1, 3].includes(review.data?.status) && findings.length > 0,
    `status=${review.data?.status} 命中规则 ${review.data?.ruleHits} 条 风险点 ${findings.length} 条`);
  if (REVIEW_MODE === 'mocked') {
    check('置信度按依据回指扣分', findings.some(f => f.ruleId === 'extra')
      && +review.data?.confidence > 0 && +review.data?.confidence < 1,
      `confidence=${review.data?.confidence}（${findings.filter(f => f.ruleId !== 'extra').length}/${findings.length} 条可回指）`);
    check('低置信转待人工(3)', review.data?.status === 3 && +review.data?.confidence < 0.9,
      `status=${review.data?.status} confidence=${review.data?.confidence}`);
  } else {
    check('真上游风险点全部可回指', +review.data?.confidence > 0 && +review.data?.confidence <= 1
      && findings.every(f => f.clause && f.ruleId), `confidence=${review.data?.confidence}`);
    check('阈值分流一致', review.data?.status === (+review.data?.confidence < 0.9 ? 3 : 1),
      `status=${review.data?.status} confidence=${review.data?.confidence}`);
  }
  check('耗时与 token 落库', review.data?.elapsedMs > 0 && review.data?.promptTokens > 0
    && review.data?.completionTokens > 0,
    `${review.data?.elapsedMs}ms tokens ${review.data?.promptTokens}/${review.data?.completionTokens} model=${review.data?.model}`);
}
// 这两种情况根本没进审核，不该产生报告行（返回码可验，行数用 JdbcRun 复核）
const noFile = await postJson('/ai/contract/9999999/review');
check('审核不存在的合同 704', noFile.code === 704, JSON.stringify(noFile));
const brokenReview = await postJson('/ai/contract/' + fake.data.id + '/review');
check('抽不出正文的合同 706', brokenReview.code === 706, JSON.stringify(brokenReview));

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
process.exit(fail === 0 ? 0 : 1);
