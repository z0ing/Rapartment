// b6 链验收：对 ai(8081) 的 MCP server 走一遍 HTTP+SSE 传输的 JSON-RPC 握手。
// 用法：先起 ai（8081），再 node deploy/verify/mcp-probe.mjs
// 不吃大模型 key——tools/list 与 tools/call 都是服务端本地算的。
// 依赖 VM 的 MySQL 与 MinIO 仅在调 contractText 时需要（要回读原件）。
import http from 'http';

const BASE = process.env.BASE || 'http://127.0.0.1:8081';
const PROTOCOL = '2025-03-26';

// ---- SSE 侧：一条长连接收服务端所有回包 ----
const queue = [];
const waiters = [];
let messageEndpoint = null;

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
    http.get(BASE + '/sse', { headers: { accept: 'text/event-stream' } }, res => {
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
  // 回包可能在 POST 响应体里直接回来，也可能从 SSE 流里推过来，两种都接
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
check('SSE 建流并拿到回话端点', !!messageEndpoint, messageEndpoint);

const init = await result(1, 'initialize', {
  protocolVersion: PROTOCOL,
  capabilities: {},
  clientInfo: { name: 'rapartment-verify', version: '0.1.0' }
});
check('initialize', init.serverInfo?.name === 'rapartment-contract-audit',
  `${init.serverInfo?.name} ${init.serverInfo?.version} 协议 ${init.protocolVersion}`);
await rpc(null, 'notifications/initialized', {});

const list = await result(2, 'tools/list', {});
const names = list.tools.map(t => t.name);
check('tools/list 三个工具', names.length === 3 && names.includes('contractText')
  && names.includes('riskClauseHits') && names.includes('riskRuleCatalog'), names.join(' | '));
check('工具带中文描述与入参 schema',
  list.tools.every(t => (t.description || '').length > 10 && t.inputSchema?.type === 'object'),
  list.tools.map(t => Object.keys(t.inputSchema?.properties || {}).join(',')).join(' / '));

// 正文直接写在调用参数里，不依赖数据库，单验检索这一段。
// 样本刻意覆盖 高/中/低 三档，否则「按风险排序」那条断言是空的
const sample = '第二条 乙方于起租日前一次性支付全年租金，甲方概不退还。'
  + '第三条 租赁期内房屋一切维修费用（含房屋结构性损坏）由乙方承担。'
  + '第五条 乙方逾期支付租金的，每日按欠付金额的 5% 支付违约金。'
  + '第七条 乙方逾期三日，甲方可停水断电并强制清退。'
  + '第八条 乙方违约的，押金不予退还。'
  + '第九条 本合同争议由甲方所在地法院管辖。';
const call = await result(3, 'tools/call', { name: 'riskClauseHits', arguments: { contractText: sample } });
const hits = JSON.parse(call.content[0].text);
const ids = hits.map(h => h.ruleId);
check('tools/call 条款检索命中', call.isError !== true
  && ids.includes('rent-prepay-all') && ids.includes('repair-shifted-to-tenant') && ids.includes('penalty-daily-rate')
  && ids.includes('self-help-eviction') && ids.includes('deposit-forfeit') && ids.includes('jurisdiction-clause'), ids.join(' | '));
check('命中按风险等级排序', hits[0].risk === '高' && hits.at(-1).risk === '低'
  && hits.every(h => h.excerpt && h.basis), [...new Set(hits.map(h => h.risk))].join('→'));
check('原文片段可回指（未改写）', hits[0].excerpt.length <= 160 && sample.includes(hits[0].excerpt),
  hits[0].excerpt.slice(0, 30) + '…');

const empty = await result(4, 'tools/call', { name: 'riskClauseHits', arguments: { contractText: '本合同一式两份，双方各执一份。' } });
check('无命中返回空数组而非报错', JSON.parse(empty.content[0].text).length === 0);

const text = await result(5, 'tools/call', { name: 'contractText', arguments: { contractId: 1 } });
const body = JSON.parse(text.content[0].text);
check('tools/call 正文抽取（走私有桶回读）', typeof body === 'string' && body.includes('房屋租赁合同'),
  (body || '').trim().length + ' 字符');

const bad = await result(6, 'tools/call', { name: 'contractText', arguments: { contractId: 9999999 } });
check('取不到的合同报错不外泄堆栈', bad.isError === true && !/at com\.|Exception/.test(bad.content[0].text),
  (bad.content?.[0]?.text || '').slice(0, 60));

// 真样本判精度：docx 里写着「自 2026 年 1 月 1 日起」，检索不得把它当成 26 年租期
const real = await result(7, 'tools/call', { name: 'riskClauseHits', arguments: { contractText: body } });
const realIds = JSON.parse(real.content[0].text).map(h => h.ruleId).sort();
const want = ['jurisdiction-clause', 'penalty-daily-rate', 'repair-shifted-to-tenant', 'rent-prepay-all', 'unrestricted-entry'].sort();
check('真样本命中集合精确（无误报）', JSON.stringify(realIds) === JSON.stringify(want), realIds.join(' | '));

// 第三个工具（b6③）：注册处与主流程都没动，只给工具类加了一个方法
const cat = await result(8, 'tools/call', { name: 'riskRuleCatalog', arguments: { risk: '高' } });
const high = JSON.parse(cat.content[0].text);
const all = JSON.parse((await result(9, 'tools/call', { name: 'riskRuleCatalog', arguments: { risk: '' } })).content[0].text);
check('目录工具可按风险档筛', high.length > 0 && high.every(r => r.risk === '高') && all.length > high.length,
  `高 ${high.length} 条 / 全量 ${all.length} 条`);

console.log(fail === 0 ? '\n全部通过' : `\n失败 ${fail} 项`);
process.exit(fail === 0 ? 0 : 1);
