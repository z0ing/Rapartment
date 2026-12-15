// b5⑦ 链验用的假上游：只实现 POST /v1/chat/completions，返回 OpenAI 兼容体。
// 为什么要有它——审核链的装配、JSON 解析、置信度计算、耗时与 token 落库，
// 这些跟模型答得好不好是两回事；没有 key 也能把它们全跑一遍，等 key 到位只剩「答得对不对」。
// 用法：node deploy/verify/mock-llm.mjs [端口，默认 9099]
//      起 ai 时加 --spring.ai.openai.base-url=http://127.0.0.1:9099
//      MOCK_MODE=prose 时只回一句人话（不带 JSON），用来验「上游答了但报告解析不出来」这条失败路
// 它刻意做两件事：把回复裹在 ```json 围栏里（验围栏剥离），并掺一条 ruleId=extra 的编造风险
// （验置信度真的会因为对不上原文而掉下来，而不是恒等于 1）。
import http from 'http';

const PORT = +(process.argv[2] || 9099);
const PROSE = process.env.MOCK_MODE === 'prose';

function findings(prompt) {
  // 必须逐行取：[^]* 与 .* 都会跨行贪婪吞掉后面的命中，5 条会变成 1 条超长 clause
  const hits = [...prompt.matchAll(/- ruleId=(\S+) 风险=(\S+) 要点=([^\n]*?) 原文片段=([^\n]*?) 依据=/g)];
  const list = hits.map(m => ({
    ruleId: m[1],
    clause: m[4].replace(/…$/u, ''),   // 片段被截断时去掉省略号，否则回指不上原文
    risk: m[2],
    reason: '（mock）' + m[3],
    advice: '（mock）按依据列的口径改写'
  }));
  list.push({
    ruleId: 'extra',
    clause: '这句原文是模型编的，合同里并不存在',
    risk: '中',
    reason: '（mock）用来验置信度会把无依据的一条扣掉',
    advice: '（mock）忽略'
  });
  return list;
}

const server = http.createServer((req, res) => {
  if (req.method !== 'POST' || !req.url.endsWith('/chat/completions')) {
    res.writeHead(404).end('{"error":"not found"}');
    return;
  }
  let raw = '';
  req.on('data', c => raw += c);
  req.on('end', () => {
    const body = JSON.parse(raw);
    // 装配提示里最后一段用户消息才是含命中清单的那条
    const user = [...(body.messages || [])].reverse().find(m => m.role === 'user')?.content || '';
    const content = PROSE
      ? '这份合同整体风险不大，建议双方就条款另行协商。（故意不吐 JSON 数组）'
      : '```json\n' + JSON.stringify(findings(user), null, 1) + '\n```';
    const promptTokens = Math.ceil(user.length / 2) + 40;
    const completionTokens = Math.ceil(content.length / 2);
    const usage = { prompt_tokens: promptTokens, completion_tokens: completionTokens, total_tokens: promptTokens + completionTokens };
    const id = 'chatcmpl-mock-' + Date.now();
    const model = body.model || 'mock-chat';

    // b5⑧ SSE 验收也要能脱网跑：请求带 stream=true 时按 OpenAI chunk 协议回 SSE
    if (body.stream === true) {
      res.writeHead(200, {
        'content-type': 'text/event-stream',
        'cache-control': 'no-cache',
        connection: 'keep-alive'
      });
      const base = { id, object: 'chat.completion.chunk', created: Math.floor(Date.now() / 1000), model };
      const send = chunk => res.write('data: ' + JSON.stringify(chunk) + '\n\n');
      let offset = 0;
      const tick = () => {
        if (offset < content.length) {
          const piece = content.slice(offset, offset + 24);
          offset += 24;
          send({ ...base, choices: [{ index: 0, delta: { content: piece }, finish_reason: null }] });
          setTimeout(tick, 8);
          return;
        }
        send({ ...base, choices: [{ index: 0, delta: {}, finish_reason: 'stop' }] });
        send({ ...base, choices: [], usage });
        res.write('data: [DONE]\n\n');
        res.end();
      };
      tick();
      return;
    }

    res.writeHead(200, { 'content-type': 'application/json' });
    res.end(JSON.stringify({
      id,
      object: 'chat.completion',
      created: Math.floor(Date.now() / 1000),
      model,
      choices: [{ index: 0, message: { role: 'assistant', content }, finish_reason: 'stop' }],
      usage
    }));
  });
});

server.listen(PORT, '127.0.0.1', () => console.log('mock llm on http://127.0.0.1:' + PORT));
