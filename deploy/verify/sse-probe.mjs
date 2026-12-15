// b5⑧ SSE 流式审核验收：上传一份 docx → GET /ai/contract/{id}/review/stream → 按事件断言。
// 用法：先起 ai（8081），再 node deploy/verify/sse-probe.mjs
//   REVIEW_MODE=real   ：application-local.yml 的真上游
//   REVIEW_MODE=mocked ：ai 的 base-url 指到 mock-llm.mjs（它已支持 stream=true）
//   REVIEW_MODE=fail   ：上游不可用或只说人话，断言收到 error 事件且 code=707
// 与 ai-chain.mjs 一样会往 contract_file / contract_review 写行。
import http from 'http';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const BASE = process.env.BASE || 'http://127.0.0.1:8081';
const MODE = process.env.REVIEW_MODE || 'real';
const SAMPLE = path.join(path.dirname(fileURLToPath(import.meta.url)), 'samples', 'contract-sample.docx');

function postFile(filename, buf, ctype) {
  return new Promise((resolve, reject) => {
    const boundary = '----rapartment' + Date.now().toString(16);
    const head = Buffer.from(
      `--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="${filename}"\r\n` +
      `Content-Type: ${ctype}\r\n\r\n`);
    const body = Buffer.concat([head, buf, Buffer.from(`\r\n--${boundary}--\r\n`)]);
    const req = http.request(BASE + '/ai/contract/upload', {
      method: 'POST',
      agent: false,
      headers: { 'Content-Type': 'multipart/form-data; boundary=' + boundary, 'Content-Length': body.length }
    }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c); res.on('end', () => resolve(JSON.parse(out)));
    });
    req.on('error', reject); req.write(body); req.end();
  });
}

/** 读 SSE 响应，按空行切事件，解析 event: / data: 两行 */
function streamReview(id) {
  return new Promise((resolve, reject) => {
    const events = [];
    let status = 0;
    let contentType = '';
    const req = http.get(BASE + `/ai/contract/${id}/review/stream`, { agent: false }, res => {
      status = res.statusCode;
      contentType = res.headers['content-type'] || '';
      let buf = '';
      res.setEncoding('utf8');
      res.on('data', chunk => {
        buf += chunk;
        let idx;
        while ((idx = buf.indexOf('\n\n')) >= 0) {
          const raw = buf.slice(0, idx);
          buf = buf.slice(idx + 2);
          const event = {};
          for (const line of raw.split('\n')) {
            if (line.startsWith('event:')) event.name = line.slice(6).trim();
            else if (line.startsWith('data:')) event.data = (event.data || '') + line.slice(5).trim();
          }
          if (event.name) events.push(event);
        }
      });
      res.on('end', () => resolve({ status, contentType, events }));
      res.on('error', reject);
    });
    req.on('error', reject);
    req.setTimeout(120000, () => { req.destroy(new Error('SSE 超时')); });
  });
}

let fail = 0;
function check(name, ok, detail) {
  console.log((ok ? '  ok   ' : '  FAIL ') + name + (detail ? '  ' + detail : ''));
  if (!ok) fail++;
}

const upload = await postFile('contract-sample.docx', fs.readFileSync(SAMPLE), 'application/octet-stream');
check('上传待审核合同', upload.code === 200 && upload.data?.id > 0, upload.data ? `id=${upload.data.id}` : JSON.stringify(upload));
if (upload.code !== 200) {
  console.log('\n上传失败，后续断言跳过');
  process.exit(1);
}

const { status, contentType, events } = await streamReview(upload.data.id);
check('SSE 返回 text/event-stream', status === 200 && contentType.includes('text/event-stream'), `${status} ${contentType}`);

const names = events.map(e => e.name);
const stages = events.filter(e => e.name === 'stage').map(e => JSON.parse(e.data).stage);
const deltas = events.filter(e => e.name === 'delta');
const done = events.find(e => e.name === 'done');
const error = events.find(e => e.name === 'error');

if (MODE === 'fail') {
  check('失败时收到 error 事件且 code=707', !!error && JSON.parse(error.data).code === 707,
    error ? error.data.slice(0, 120) : '未收到 error');
  check('失败事件不透业务异常堆栈', !error || !/Exception|at com\./.test(error.data), '');
  check('失败时没有 done 事件', !done, names.join(' → '));
} else {
  check('阶段事件 extract → retrieve → model', stages.join(',') === 'extract,retrieve,model', stages.join(' → '));
  check('收到模型增量 delta', deltas.length >= 2, `${deltas.length} 个 delta`);
  const doneBody = done ? JSON.parse(done.data) : null;
  check('收到 done 事件（落库报告行）', !!doneBody, JSON.stringify(doneBody)?.slice(0, 120) || '无');
  check('报告 status=1/3 且有风险点', doneBody && [1, 3].includes(doneBody.status)
    && JSON.parse(doneBody.findings || '[]').length > 0,
    doneBody ? `status=${doneBody.status} 风险点 ${JSON.parse(doneBody.findings || '[]').length}` : '');
  check('置信度符合口径', doneBody && (MODE === 'mocked'
    ? (+doneBody.confidence > 0 && +doneBody.confidence < 1)
    : (+doneBody.confidence > 0 && +doneBody.confidence <= 1)),
    `confidence=${doneBody?.confidence} mode=${MODE}`);
  check('阈值分流一致', doneBody && doneBody.status === (+doneBody.confidence < 0.9 ? 3 : 1),
    `status=${doneBody?.status} confidence=${doneBody?.confidence}`);
  check('耗时与 token 落库', doneBody && doneBody.elapsedMs > 0 && doneBody.promptTokens > 0 && doneBody.completionTokens > 0,
    `${doneBody?.elapsedMs}ms tokens ${doneBody?.promptTokens}/${doneBody?.completionTokens}`);
  check('事件顺序 stage → delta → done', /stage/.test(names[0]) && names[names.length - 1] === 'done',
    names.join(' → '));
  check('没有 error 事件', !error, error ? error.data.slice(0, 100) : '');
}

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
process.exit(fail === 0 ? 0 : 1);
