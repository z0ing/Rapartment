// b9③ 四步截图生成：用无头 Chrome 打开 Newman(Postman CLI) 的 HTML 报告，展开每个请求卡片，
// 依次截成 docs/assets/b2-step1~4-*.png。Postman 桌面端在无头环境会直接退出，所以走 Postman Collection + Newman，
// 截图是 Newman 报告的真实渲染（不是手绘），集合本身可直接导入 Postman 手动跑。
// 用法：node deploy/verify/postman-screenshots.mjs
import { spawn } from 'child_process';
import fs from 'fs';
import os from 'os';
import path from 'path';

const REPORT = path.join(process.cwd(), 'docs', 'assets', 'b2-postman-report.html');
const OUT_DIR = path.join(process.cwd(), 'docs', 'assets');
const CHROME = process.env.CHROME_PATH || 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe';
const PORT = 9333;
const profile = path.join(os.tmpdir(), 'rapartment-shoot-' + Date.now());

const sleep = ms => new Promise(r => setTimeout(r, ms));
const chrome = spawn(CHROME, [
  '--headless=new', '--disable-gpu', '--no-sandbox', '--hide-scrollbars',
  '--remote-debugging-port=' + PORT,
  '--user-data-dir=' + profile,
  '--window-size=1300,1000',
  'about:blank'
], { stdio: 'ignore' });

async function getTarget() {
  for (let i = 0; i < 60; i++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${PORT}/json/list`)).json();
      const page = list.find(t => t.type === 'page');
      if (page?.webSocketDebuggerUrl) return page.webSocketDebuggerUrl;
    } catch { /* chrome still booting */ }
    await sleep(300);
  }
  throw new Error('Chrome CDP 启动超时');
}

const wsUrl = await getTarget();
const ws = new WebSocket(wsUrl);
await new Promise((resolve, reject) => { ws.onopen = resolve; ws.onerror = reject; });

let seq = 0;
const pending = new Map();
ws.onmessage = ev => {
  const msg = JSON.parse(ev.data);
  if (msg.id && pending.has(msg.id)) {
    const { resolve, reject } = pending.get(msg.id);
    pending.delete(msg.id);
    msg.error ? reject(new Error(JSON.stringify(msg.error))) : resolve(msg.result);
  }
};
function send(method, params = {}) {
  const id = ++seq;
  ws.send(JSON.stringify({ id, method, params }));
  return new Promise((resolve, reject) => pending.set(id, { resolve, reject }));
}
async function evaluate(expression) {
  const r = await send('Runtime.evaluate', { expression, returnByValue: true, awaitPromise: true });
  if (r.exceptionDetails) throw new Error(r.exceptionDetails.text);
  return r.result?.value;
}

await send('Page.enable');
await send('Runtime.enable');
await send('Network.enable');
// 报告的外链 CSS/JS 在离线/受限网络下会长时间挂起；直接挡掉，用自己的样式渲染卡片内容
await send('Network.setBlockedURLs', { urls: ['*cdnjs.cloudflare.com*', '*bootstrapcdn.com*', '*datatables.net*'] });
await send('Emulation.setDeviceMetricsOverride', { width: 1300, height: 1000, deviceScaleFactor: 1, mobile: false });
await send('Page.navigate', { url: 'file:///' + REPORT.replace(/\\/g, '/') });
await sleep(1500);

const STYLE = `
  body { font-family: "Segoe UI", "Microsoft YaHei", sans-serif; background: #f5f1e8; color: #1d2622; margin: 0; padding: 16px; }
  .container { max-width: 1180px !important; margin: 0 auto; }
  .card { border: 1px solid #e6ded0; border-radius: 12px; margin: 14px 0; background: #fffdf8; box-shadow: 0 6px 18px rgba(29,38,34,.08); overflow: hidden; }
  .card-header { padding: 12px 16px; background: #1b3a2c; color: #fffdf8; font-weight: 600; font-size: 15px; }
  .card-header a { color: #fffdf8 !important; text-decoration: none; }
  .card-body { padding: 14px 16px; }
  .collapse { display: block !important; height: auto !important; }
  pre { background: #121d18; color: #d6e8db; padding: 10px 12px; border-radius: 8px; white-space: pre-wrap; word-break: break-word; font-size: 12px; line-height: 1.5; margin: 6px 0; }
  table { width: 100%; border-collapse: collapse; font-size: 12px; margin: 6px 0; }
  td, th { padding: 4px 8px; border-bottom: 1px solid #eee7da; text-align: left; vertical-align: top; word-break: break-word; }
  h5, h6 { font-size: 13px; margin: 10px 0 4px; color: #5d6a63; }
  .badge { display: inline-block; padding: 2px 8px; border-radius: 999px; font-size: 11px; background: #e7efe8; color: #27523e; }
  .text-success { color: #27523e; } .text-danger { color: #b34a3a; }
  .fa, .fas, .far { display: none; }
`;
await evaluate(`(() => {
  const style = document.createElement('style');
  style.textContent = ${JSON.stringify(STYLE)};
  document.head.appendChild(style);
  document.querySelectorAll('link[rel="stylesheet"]').forEach(el => el.remove());
  document.querySelectorAll('.collapse').forEach(el => { el.classList.add('show'); el.style.display = 'block'; });
})()`);
await sleep(300);

// 展开所有 collapse，再取四个请求卡片的标题与页面坐标
const cards = await evaluate(`(() => {
  document.querySelectorAll('.collapse').forEach(el => { el.classList.add('show'); el.style.display = 'block'; });
  const out = [];
  document.querySelectorAll('.card-header a').forEach(a => {
    const text = (a.textContent || '').trim();
    const m = text.match(/Iteration: \\d+ - (0[1-4])/);
    if (!m) return;
    const card = a.closest('.card');
    const rect = card.getBoundingClientRect();
    out.push({ title: text.replace(/\\s+/g, ' '), left: rect.left, top: rect.top + window.scrollY,
               width: rect.width, height: rect.height });
  });
  return out;
})()`);
console.log('cards:', JSON.stringify(cards.map(c => ({ title: c.title, top: Math.round(c.top), h: Math.round(c.height) }))));
if (!cards.length) {
  console.log('debug:', await evaluate(`JSON.stringify({ title: document.title, ready: document.readyState, htmlLen: document.body?.innerHTML?.length, textLen: document.body?.innerText?.length, cards: document.querySelectorAll('.card').length, links: document.querySelectorAll('.card-header a').length, firstCard: document.querySelector('.card-header')?.textContent?.slice(0,120) })`));
}

const names = { '01': 'b2-step1-captcha.png', '02': 'b2-step2-login.png', '03': 'b2-step3-info.png', '04': 'b2-step4-logout.png' };
for (const card of cards) {
  const no = card.title.match(/(0[1-4])/)[1];
  const file = path.join(OUT_DIR, names[no]);
  const shot = await send('Page.captureScreenshot', {
    format: 'png',
    captureBeyondViewport: true,
    clip: {
      x: Math.max(0, card.left - 8),
      y: Math.max(0, card.top - 8),
      width: card.width + 16,
      height: card.height + 16,
      scale: 1
    }
  });
  fs.writeFileSync(file, Buffer.from(shot.data, 'base64'));
  console.log('saved', file, card.width.toFixed(0) + 'x' + card.height.toFixed(0));
}

ws.close();
chrome.kill();
process.exit(0);
