// b8 条款级评测：12 份标注样本 → 上传 → 同步审核 → 规则级准确率 / 耗时 / token → 落 contract_eval_result
// 用法：先起 ai（8081），再 node deploy/verify/eval.mjs
//   BASE=http://127.0.0.1:8081 node deploy/verify/eval.mjs
//   RUN_ID=b8-20261215 node deploy/verify/eval.mjs
// 口径：predicted = findings 里去重后的 ruleId 集合（模型自报 extra 计入 FP）；
//      TP/FP/FN 按规则集合算；准确率 = 微平均 precision / recall / F1，另报样本级完全命中率。
// 注意：脚本会写 contract_file / contract_review / contract_eval_result，且上传 12 个对象到桶。
import http from 'http';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const BASE = process.env.BASE || 'http://127.0.0.1:8081';
const RUN_ID = process.env.RUN_ID || `b8-${new Date().toISOString().slice(0, 19).replace(/[:T]/g, '')}`;
const HERE = path.dirname(fileURLToPath(import.meta.url));
const EVAL_DIR = path.join(HERE, 'eval');
const annotations = JSON.parse(fs.readFileSync(path.join(EVAL_DIR, 'annotations.json'), 'utf8'));

function postFile(filename, buf) {
  return new Promise((resolve, reject) => {
    const boundary = '----rapartment' + Date.now().toString(16);
    const head = Buffer.from(
      `--${boundary}\r\nContent-Disposition: form-data; name="file"; filename="${filename}"\r\n` +
      'Content-Type: text/plain\r\n\r\n');
    const body = Buffer.concat([head, buf, Buffer.from(`\r\n--${boundary}--\r\n`)]);
    const req = http.request(BASE + '/ai/contract/upload', {
      method: 'POST',
      agent: false,
      headers: { 'Content-Type': 'multipart/form-data; boundary=' + boundary, 'Content-Length': body.length }
    }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c);
      res.on('end', () => resolve(JSON.parse(out)));
    });
    req.on('error', reject);
    req.write(body);
    req.end();
  });
}

function requestJson(method, urlPath, body) {
  return new Promise((resolve, reject) => {
    const data = body === undefined ? null : JSON.stringify(body);
    const headers = {};
    if (data) {
      headers['Content-Type'] = 'application/json';
      headers['Content-Length'] = Buffer.byteLength(data);
    }
    const req = http.request(BASE + urlPath, { method, headers, agent: false }, res => {
      let out = ''; res.setEncoding('utf8');
      res.on('data', c => out += c);
      res.on('end', () => resolve(JSON.parse(out)));
    });
    req.on('error', reject);
    if (data) req.write(data);
    req.end();
  });
}

const results = [];
let totalTp = 0, totalFp = 0, totalFn = 0, totalExact = 0;
let totalPrompt = 0, totalCompletion = 0, totalElapsed = 0;

for (const sample of annotations.samples) {
  const buf = fs.readFileSync(path.join(EVAL_DIR, 'contracts', sample.file));
  const upload = await postFile(sample.file, buf);
  if (upload.code !== 200 || !upload.data?.id) {
    console.error(`上传失败 ${sample.file}: ${JSON.stringify(upload)}`);
    continue;
  }
  const contractId = upload.data.id;
  const reviewRes = await requestJson('POST', `/ai/contract/${contractId}/review`);
  const review = reviewRes.code === 200 ? reviewRes.data : null;

  let predicted = [];
  let reviewStatus = review?.status ?? 2;
  let reviewId = review?.id ?? null;
  if (review?.findings) {
    try {
      const findings = JSON.parse(review.findings);
      predicted = [...new Set(findings.map(f => f.ruleId).filter(Boolean))];
    } catch {
      predicted = [];
    }
  }
  const expected = [...new Set(sample.expectedRules || [])];
  const expectedSet = new Set(expected);
  const predictedSet = new Set(predicted);
  const tp = [...expectedSet].filter(r => predictedSet.has(r)).length;
  const fp = [...predictedSet].filter(r => !expectedSet.has(r)).length;
  const fn = [...expectedSet].filter(r => !predictedSet.has(r)).length;
  const exactMatch = tp === expected.length && fp === 0 && fn === 0 ? 1 : 0;

  const row = {
    runId: RUN_ID,
    sampleName: sample.file,
    contractFileId: contractId,
    reviewId,
    reviewStatus,
    expectedCount: expected.length,
    predictedCount: predictedSet.size,
    matchCount: tp,
    falsePositiveCount: fp,
    falseNegativeCount: fn,
    exactMatch,
    expectedRules: expected.join(','),
    predictedRules: predicted.join(','),
    promptTokens: review?.promptTokens ?? null,
    completionTokens: review?.completionTokens ?? null,
    elapsedMs: review?.elapsedMs ?? null
  };
  results.push(row);
  totalTp += tp; totalFp += fp; totalFn += fn; totalExact += exactMatch;
  totalPrompt += review?.promptTokens || 0;
  totalCompletion += review?.completionTokens || 0;
  totalElapsed += review?.elapsedMs || 0;

  console.log(
    `${sample.file}  status=${reviewStatus}  TP=${tp} FP=${fp} FN=${fn} exact=${exactMatch}  ` +
    `${review?.elapsedMs ?? '-'}ms  tokens=${review?.promptTokens ?? '-'}/${review?.completionTokens ?? '-'}  ` +
    `expected=[${expected.join(',')}]  predicted=[${predicted.join(',')}]` +
    (reviewRes.code !== 200 ? `  ERROR=${reviewRes.code} ${reviewRes.message}` : '')
  );
}

const precision = totalTp + totalFp === 0 ? 0 : totalTp / (totalTp + totalFp);
const recall = totalTp + totalFn === 0 ? 0 : totalTp / (totalTp + totalFn);
const f1 = precision + recall === 0 ? 0 : (2 * precision * recall) / (precision + recall);
const localSummary = {
  runId: RUN_ID,
  sampleCount: results.length,
  tp: totalTp, fp: totalFp, fn: totalFn,
  precision: +precision.toFixed(4),
  recall: +recall.toFixed(4),
  f1: +f1.toFixed(4),
  exactMatchRate: results.length ? +(totalExact / results.length).toFixed(4) : 0,
  avgElapsedMs: results.length ? +(totalElapsed / results.length).toFixed(1) : 0,
  totalPromptTokens: totalPrompt,
  totalCompletionTokens: totalCompletion,
  avgPromptTokens: results.length ? +(totalPrompt / results.length).toFixed(1) : 0,
  avgCompletionTokens: results.length ? +(totalCompletion / results.length).toFixed(1) : 0
};

console.log('\n本地汇总:', JSON.stringify(localSummary, null, 2));

const saved = await requestJson('POST', '/ai/eval/results', results);
console.log('落库 contract_eval_result:', JSON.stringify(saved));
const summary = await requestJson('GET', `/ai/eval/summary?runId=${encodeURIComponent(RUN_ID)}`);
console.log('库内汇总 /ai/eval/summary:', JSON.stringify(summary, null, 2));

const ok = saved.code === 200 && saved.data === results.length && summary.code === 200;
process.exit(ok ? 0 : 1);
