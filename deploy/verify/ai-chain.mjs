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
    http.get(BASE + p, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(out));
    }).on('error', reject);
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
for (const c of cases) {
  const buf = read(c.file);
  const r = await up(c.file, buf, 'application/octet-stream');
  check(`${c.ext} 上传登记`, r.code === 200 && r.data?.id > 0 && r.data.objectKey.startsWith('contract/'),
    r.data ? `id=${r.data.id} ${r.data.objectKey}` : JSON.stringify(r));
  if (!r.data) { fail++; continue; }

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

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
process.exit(fail === 0 ? 0 : 1);
