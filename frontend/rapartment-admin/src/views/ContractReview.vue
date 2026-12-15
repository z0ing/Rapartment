<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue';
import { adminPost, request, unwrap } from '../api';

const contracts = ref([]);
const selectedId = ref(null);
const reviews = ref([]);
const loadingList = ref(true);
const uploading = ref(false);
const error = ref('');
const notice = ref('');

const streaming = ref(false);
const stages = ref([]);
const stageKey = ref('');
const streamText = ref('');
const report = ref(null);
const streamError = ref(null);
const streamBlock = ref(null);
const fileInput = ref(null);
const humanComment = ref('');
const humanBusy = ref(false);
let esRef = null;

const STATUS_LABEL = {
  1: '已出报告',
  2: '失败留痕',
  3: '待人工',
  4: '人工通过',
  5: '人工驳回'
};

function statusLabel(status) {
  return STATUS_LABEL[status] || `状态 ${status}`;
}

function statusBadgeClass(status) {
  if (status === 1 || status === 4) return 'badge-ok';
  if (status === 3) return 'badge-warn';
  return 'badge-danger';
}

const stagePlan = [
  { key: 'extract', label: '抽取正文', desc: '私有桶取原件；docx 走 POI、pdf 走 PDFBox、md/txt 直读' },
  { key: 'retrieve', label: '条款检索', desc: '按 clause-rules.yml 的规则做词面/正则命中' },
  { key: 'model', label: '模型生成', desc: '装配正文与命中清单，流式输出 JSON 风险点' }
];

const currentContract = computed(
  () => contracts.value.find(c => c.id === selectedId.value) || null
);

const reportFindings = computed(() => {
  const raw = report.value?.findings;
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
});

const confidenceText = computed(() => {
  const c = report.value?.confidence;
  if (c === null || c === undefined) return '—';
  return Math.round(Number(c) * 100) + '%';
});

function formatSize(bytes) {
  if (bytes === null || bytes === undefined) return '—';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`;
}

function riskClass(risk) {
  if (risk === '高') return 'risk-high';
  if (risk === '中') return 'risk-mid';
  return 'risk-low';
}

function stageState(key) {
  const seen = stages.value.some(s => s.stage === key);
  if (streaming.value && stageKey.value === key) return 'active';
  if (seen) return 'done';
  return 'pending';
}

function closeEs() {
  if (esRef) {
    try {
      esRef.close();
    } catch {
      // 已经关闭则忽略
    }
    esRef = null;
  }
}

function finishStream() {
  streaming.value = false;
  closeEs();
}

function scrollStream() {
  nextTick(() => {
    if (streamBlock.value) {
      streamBlock.value.scrollTop = streamBlock.value.scrollHeight;
    }
  });
}

async function loadReviews() {
  if (!selectedId.value) {
    reviews.value = [];
    return;
  }
  try {
    reviews.value = unwrap(await request(`/ai/contract/${selectedId.value}/reviews`)) || [];
  } catch {
    reviews.value = [];
  }
}

async function selectContract(id) {
  if (streaming.value) return;
  closeEs();
  selectedId.value = id;
  stages.value = [];
  stageKey.value = '';
  streamText.value = '';
  streamError.value = null;
  report.value = null;
  await loadReviews();
  report.value = reviews.value[0] || null;
}

async function loadContracts() {
  loadingList.value = true;
  try {
    contracts.value = unwrap(await request('/ai/contract/list')) || [];
    if (contracts.value.length) {
      await selectContract(contracts.value[0].id);
    }
  } catch (e) {
    error.value = '合同列表加载失败：' + e.message;
  } finally {
    loadingList.value = false;
  }
}

function pickFile() {
  fileInput.value?.click();
}

function onFileChange(event) {
  const file = event.target.files?.[0];
  event.target.value = '';
  if (!file) return;
  if (file.size === 0) {
    error.value = '未选择文件或文件为空（业务码 701）';
    return;
  }
  if (file.size > 10 * 1024 * 1024) {
    error.value = '文件超过 10MB 上限（业务码 703）';
    return;
  }
  uploadFile(file);
}

async function uploadFile(file) {
  uploading.value = true;
  error.value = '';
  notice.value = '';
  try {
    const form = new FormData();
    form.append('file', file);
    const saved = unwrap(await request('/ai/contract/upload', { method: 'POST', form }));
    notice.value = `已上传 ${saved.originalName}，登记 id=${saved.id}`;
    contracts.value = [saved, ...contracts.value.filter(c => c.id !== saved.id)];
    await selectContract(saved.id);
  } catch (e) {
    error.value = '上传失败：' + e.message;
  } finally {
    uploading.value = false;
  }
}

function startAudit() {
  if (!selectedId.value || streaming.value) return;
  closeEs();
  error.value = '';
  notice.value = '';
  report.value = null;
  streamError.value = null;
  streamText.value = '';
  stages.value = [];
  stageKey.value = 'extract';
  streaming.value = true;

  const es = new EventSource(`/ai/contract/${selectedId.value}/review/stream`);
  esRef = es;

  const safeParse = data => {
    try {
      return JSON.parse(data);
    } catch {
      return null;
    }
  };

  es.addEventListener('stage', event => {
    if (esRef !== es) return;
    const data = safeParse(event.data);
    if (!data) return;
    stages.value = [...stages.value, data];
    stageKey.value = data.stage;
  });

  es.addEventListener('delta', event => {
    if (esRef !== es) return;
    const data = safeParse(event.data);
    if (data?.text) {
      streamText.value += data.text;
      scrollStream();
    }
  });

  // 必须主动 close：EventSource 在连接正常结束后会自动重连，不关会再触发一次审核
  es.addEventListener('done', event => {
    if (esRef !== es) return;
    const row = safeParse(event.data);
    finishStream();
    if (row) {
      report.value = row;
      loadReviews();
    }
  });

  es.addEventListener('error', event => {
    if (esRef !== es) return;
    if (event.data) {
      // 业务错误事件（704/706/707）与连接层错误同名，用 data 是否存在区分
      const data = safeParse(event.data) || {};
      streamError.value = { code: data.code, message: data.message || '审核失败' };
      finishStream();
      loadReviews();
    } else if (streaming.value) {
      streamError.value = { code: -1, message: '连接中断或超时，审核流已关闭' };
      finishStream();
    }
  });
}

function viewReview(row) {
  report.value = row;
  humanComment.value = '';
}

async function humanReview(action) {
  if (!report.value || humanBusy.value) return;
  humanBusy.value = true;
  error.value = '';
  try {
    const comment = humanComment.value.trim();
    const qs = comment ? `?comment=${encodeURIComponent(comment)}` : '';
    const row = await adminPost(`/admin/contract/review/${report.value.id}/${action}${qs}`);
    report.value = row;
    humanComment.value = '';
    await loadReviews();
  } catch (e) {
    error.value = e.message || '人工审核操作失败';
  } finally {
    humanBusy.value = false;
  }
}

onMounted(loadContracts);
onBeforeUnmount(closeEs);
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <div class="eyebrow">CONTRACT AUDIT · b5⑧</div>
        <h1>合同审核</h1>
        <p class="page-sub">
          上传合同 → 抽取正文 → 条款检索 → 模型流式输出；成败都写一行 <code>contract_review</code>，失败留痕不丢。
        </p>
      </div>
      <div class="head-stats">
        <div class="stat">
          <strong>{{ contracts.length }}</strong>
          <span>合同文件</span>
        </div>
      </div>
    </header>

    <p v-if="error" class="banner error">{{ error }}</p>

    <div class="audit-grid">
      <section class="panel contract-side">
        <header class="panel-head">
          <h3>合同文件</h3>
          <span class="panel-count">{{ contracts.length }}</span>
        </header>

        <div class="upload-row">
          <input
            ref="fileInput"
            type="file"
            accept=".pdf,.docx,.md,.txt"
            hidden
            @change="onFileChange"
          />
          <button class="btn-primary small" type="button" :disabled="uploading || streaming" @click="pickFile">
            {{ uploading ? '上传中…' : '上传合同' }}
          </button>
          <span class="upload-hint">pdf / docx / md / txt ≤ 10MB</span>
        </div>

        <p v-if="notice" class="notice">{{ notice }}</p>

        <div v-if="loadingList" class="muted pad">加载中…</div>
        <ul v-else-if="contracts.length" class="contract-list">
          <li v-for="c in contracts" :key="c.id">
            <button
              type="button"
              class="contract-item"
              :class="{ active: selectedId === c.id }"
              :disabled="streaming"
              @click="selectContract(c.id)"
            >
              <span class="ext-tag">{{ (c.fileExt || '?').toUpperCase() }}</span>
              <span class="contract-meta">
                <span class="contract-name">{{ c.originalName }}</span>
                <span class="contract-sub">id={{ c.id }} · {{ formatSize(c.fileSize) }}</span>
              </span>
            </button>
          </li>
        </ul>
        <p v-else class="muted pad">还没有合同，先上传一份。</p>
      </section>

      <section class="panel audit-main">
        <header class="audit-head">
          <div>
            <h3>审核工作台</h3>
            <p v-if="currentContract" class="audit-sub">
              当前：{{ currentContract.originalName }}（id={{ currentContract.id }}）
            </p>
            <p v-else class="audit-sub">从左侧选择一份合同</p>
          </div>
          <button class="btn-primary" type="button" :disabled="!selectedId || streaming" @click="startAudit">
            {{ streaming ? '审核中…' : '开始审核（SSE）' }}
          </button>
        </header>

        <ol v-if="streaming || stages.length" class="stage-list">
          <li v-for="(item, index) in stagePlan" :key="item.key" class="stage-item" :class="'is-' + stageState(item.key)">
            <span class="stage-index">{{ index + 1 }}</span>
            <div>
              <strong>{{ item.label }}</strong>
              <span>{{ item.desc }}</span>
            </div>
          </li>
        </ol>

        <div v-if="streaming" class="stream-block">
          <div class="stream-head"><span class="pulse"></span>模型实时输出（SSE delta）</div>
          <pre ref="streamBlock" class="stream-pre">{{ streamText || '等待模型首字…' }}<span class="caret"></span></pre>
        </div>

        <p v-if="streamError" class="banner error">
          审核失败（code={{ streamError.code }}）：{{ streamError.message }}
        </p>

        <div v-if="report" class="report">
          <div class="report-head">
            <div>
              <div class="eyebrow">REPORT #{{ report.id }}</div>
              <h3>{{ report.status === 2 ? '未产出报告' : '审核报告' }}</h3>
            </div>
            <span class="badge" :class="statusBadgeClass(report.status)">
              {{ statusLabel(report.status) }}
            </span>
          </div>

          <p v-if="report.status === 2 && report.errorMsg" class="report-error">{{ report.errorMsg }}</p>

          <div v-if="report.status === 3" class="pending-box">
            <p>置信度低于阈值，已转人工并保存中间快照；请审核通过或驳回。</p>
            <div class="human-row">
              <input v-model="humanComment" type="text" placeholder="审核意见（可选）" maxlength="500" />
              <button class="btn-primary small" type="button" :disabled="humanBusy" @click="humanReview('approve')">
                {{ humanBusy ? '提交中…' : '通过' }}
              </button>
              <button class="btn-outline small" type="button" :disabled="humanBusy" @click="humanReview('reject')">
                驳回
              </button>
            </div>
          </div>

          <p v-if="(report.status === 4 || report.status === 5) && report.humanComment" class="human-summary">
            人工{{ report.status === 4 ? '通过' : '驳回' }}：{{ report.humanComment }}
            <span v-if="report.humanReviewer">（{{ report.humanReviewer }}）</span>
          </p>

          <div class="metric-grid">
            <div class="metric">
              <span>置信度</span>
              <strong>{{ confidenceText }}</strong>
              <small>可回指原文占比</small>
            </div>
            <div class="metric">
              <span>规则命中</span>
              <strong>{{ report.ruleHits ?? '—' }}</strong>
              <small>条</small>
            </div>
            <div class="metric">
              <span>风险点</span>
              <strong>{{ reportFindings.length }}</strong>
              <small>条</small>
            </div>
            <div class="metric">
              <span>Token</span>
              <strong>{{ report.promptTokens ?? '—' }} / {{ report.completionTokens ?? '—' }}</strong>
              <small>输入 / 输出</small>
            </div>
            <div class="metric">
              <span>耗时</span>
              <strong>{{ report.elapsedMs ?? '—' }}</strong>
              <small>ms</small>
            </div>
            <div class="metric">
              <span>模型</span>
              <strong class="metric-model">{{ report.model || '—' }}</strong>
              <small>上游标识</small>
            </div>
          </div>

          <template v-if="report.status !== 2">
            <div v-if="reportFindings.length" class="finding-list">
              <article v-for="(f, index) in reportFindings" :key="index" class="finding-card">
                <header>
                  <span class="risk-badge" :class="riskClass(f.risk)">{{ f.risk || '—' }}风险</span>
                  <code class="rule-id">{{ f.ruleId }}</code>
                </header>
                <blockquote>{{ f.clause || '（未给出原文）' }}</blockquote>
                <p class="finding-reason"><span>原因</span>{{ f.reason || '—' }}</p>
                <p class="finding-advice"><span>建议</span>{{ f.advice || '—' }}</p>
              </article>
            </div>
            <p v-else class="muted">模型未报告风险点，置信度按口径留 NULL。</p>
          </template>
        </div>

        <div v-else-if="!streaming && !streamError" class="empty-hint">
          <p>选择合同后点击「开始审核」，流会依次推送 stage → delta → done 事件。</p>
        </div>

        <div v-if="reviews.length" class="history">
          <h4>历史报告（{{ reviews.length }}）</h4>
          <div class="history-list">
            <button
              v-for="r in reviews"
              :key="r.id"
              type="button"
              class="history-item"
              :class="{ active: report?.id === r.id }"
              @click="viewReview(r)"
            >
              <span>#{{ r.id }}</span>
              <span class="badge small" :class="statusBadgeClass(r.status)">
                {{ statusLabel(r.status) }}
              </span>
              <span class="history-meta">
                {{ r.confidence == null ? '—' : Math.round(Number(r.confidence) * 100) + '%' }} · {{ r.elapsedMs }}ms
              </span>
            </button>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>
