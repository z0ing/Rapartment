// P4 物证：paiAgent 侧装上 MCP starter 后能起 /sse 并完成 initialize + tools/list。
// 用法：先在 paiAgent 起后端（默认 8084），再 node deploy/verify/paiagent-mcp-probe.mjs
// 注：paiAgent 当前只验证引擎侧 MCP server 链路，业务工具由 Rapartment ai(8081) 暴露；
//     所以这里 tools/list 允许 0 个工具，只断言协议握手成功。
import http from 'http';

const BASE = process.env.PAIAGENT_BASE || 'http://127.0.0.1:8084';
const PROTOCOL = process.env.MCP_PROTOCOL || '2025-03-26';

const queue = [];
const waiters = [];
let messageEndpoint = null;
let sseRes = null;

function deliver(msg) {
  const i = waiters.findIndex(w => w.pred(msg));
  if (i >= 0) { const w = waiters.splice(i, 1)[0]; clearTimeout(w.timer); w.resolve(msg); }
  else queue.push(msg);
}
function take(pred, ms, what) {
  const hit = queue.find(pred);
  if (hit) { queue.splice(queue.indexOf(hit), 1); return Promise.resolve(hit); }
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('等 ' + what + ' 超时')), ms);
    waiters.push({ pred, resolve, timer });
  });
}
function openSse() {
  return new Promise((resolve, reject) => {
    sseRes = http.get(BASE + '/sse', { headers: { accept: 'text/event-stream' } }, res => {
      if (res.statusCode !== 200) return reject(new Error('GET /sse -> HTTP ' + res.statusCode));
      let buf = '';
      res.setEncoding('utf8');
      res.on('data', chunk => {
        buf += chunk;
        let at;
        while ((at = buf.indexOf('\n\n')) >= 0) {
          const frame = buf.slice(0, at); buf = buf.slice(at + 2);
          let event = 'message', data = '';
          for (const line of frame.split('\n')) {
            if (line.startsWith('event:')) event = line.slice(6).trim();
            else if (line.startsWith('data:')) data += line.slice(5).trim();
          }
          if (event === 'endpoint') { messageEndpoint = data; resolve(); continue; }
          if (data) deliver(JSON.parse(data));
        }
      });
      res.on('error', reject);
    }).on('error', reject);
  });
}
function post(body) {
  return new Promise((resolve, reject) => {
    const data = JSON.stringify(body);
    const r = http.request(BASE + messageEndpoint, {
      method: 'POST',
      headers: { 'content-type': 'application/json', accept: 'application/json, text/event-stream', 'content-length': Buffer.byteLength(data) }
    }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c);
      res.on('end', () => resolve({ status: res.statusCode, text: out }));
    });
    r.on('error', reject); r.write(data); r.end();
  });
}
async function rpc(id, method, params) {
  const sent = await post(id === null ? { jsonrpc: '2.0', method, params } : { jsonrpc: '2.0', id, method, params });
  if (id === null) return;
  const inline = sent.text && sent.text.trim().startsWith('{') ? JSON.parse(sent.text) : null;
  if (inline && inline.id === id) return inline;
  return take(m => m.id === id, 8000, method);
}
const result = async (id, method, params) => {
  const m = await rpc(id, method, params);
  if (m.error) throw new Error(method + ' -> ' + JSON.stringify(m.error));
  return m.result;
};

let fail = 0;
function check(name, ok, detail) {
  console.log((ok ? '  ok   ' : '  FAIL ') + name + (detail ? '  ' + detail : ''));
  if (!ok) fail++;
}

await openSse();
check('MCP server 可建流并返回消息端点', !!messageEndpoint, messageEndpoint);
const init = await result(1, 'initialize', {
  protocolVersion: PROTOCOL,
  capabilities: {},
  clientInfo: { name: 'paiagent-p4-probe', version: '0.1.0' }
});
check('initialize', init.serverInfo?.name === 'paiagent-skills',
  `${init.serverInfo?.name} ${init.serverInfo?.version} 协议 ${init.protocolVersion}`);
await rpc(null, 'notifications/initialized', {});
const list = await result(2, 'tools/list', {});
check('tools/list 可调用', Array.isArray(list.tools), `tools=${list.tools?.length ?? '非数组'}`);

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
if (sseRes) sseRes.destroy();
process.exit(fail === 0 ? 0 : 1);
