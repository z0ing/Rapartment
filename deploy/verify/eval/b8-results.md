# b8 条款级评测结果（runId `b8-20261215`）

> 口径先行：只报可复现的量；样本 12 份、规则 11 条，**不是大样本 benchmark**。
> 样本与标注由助手按 `ai/src/main/resources/clause-rules.yml` 生成，**需本人复核标注口径后再对外复述数字**。

## 1 运行设置

| 项 | 值 |
|---|---|
| 日期 | 2026-12-15 |
| 应用 | 本地 `ai` 进程（`ai/target/ai-1.0-SNAPSHOT.jar`），MySQL/Redis/Silo 跑在 VM `192.168.12.129` |
| 模型 | `deepseek-chat`（真上游，非 mock） |
| 阈值 | `contract.audit.confidence-threshold=0.90`（b7 低置信转人工） |
| 样本 | `deploy/verify/eval/contracts/sample-01.txt` ~ `sample-12.txt` |
| 标注 | `deploy/verify/eval/annotations.json`（覆盖全部 11 条规则，其中 2 份为清洁样本） |
| 落库 | `contract_eval_result` 12 行；对应 `contract_review` 12 行、`contract_file` 12 行 |

## 2 指标口径

- 对每份样本：预测规则集合 = 模型 `findings` 里去重后的 `ruleId` 集合（含模型自造 `extra`）；标注集合 = `expectedRules`。
- `TP` = 预测 ∩ 标注；`FP` = 预测 − 标注；`FN` = 标注 − 预测。
- 微平均：`precision = TP/(TP+FP)`、`recall = TP/(TP+FN)`、`F1 = 2PR/(P+R)`。
- 样本级完全命中率：`exactMatchRate = 规则集合完全一致的样本数 / 样本数`。
- 耗时与 token 取 `contract_review.elapsed_ms` / `prompt_tokens` / `completion_tokens`（单次同步审核，无并发）。

## 3 三数（结果）

| 指标 | 数值 |
|---|---|
| 准确率（微平均 precision） | **0.9333**（TP=28，FP=2） |
| 召回率（微平均 recall） | **1.0000**（TP=28，FN=0） |
| F1 | **0.9655** |
| 样本级完全命中率 | **0.8333**（10/12） |
| 平均耗时 | **2329.3 ms**（总 27952 ms / 12） |
| 平均 token | **550.8 输入 / 419.4 输出**（总 6609 / 5033） |

## 4 逐样本明细

| 样本 | 审核状态 | 期望规则数 | 预测规则数 | TP | FP | FN | 完全一致 | 耗时 ms | tokens (in/out) |
|---|---|---|---|---|---|---|---|---|---|
| sample-01.txt | 1 已出报告 | 3 | 3 | 3 | 0 | 0 | 是 | 2937 | 634/416 |
| sample-02.txt | 1 | 2 | 2 | 2 | 0 | 0 | 是 | 2444 | 498/368 |
| sample-03.txt | 1 | 2 | 2 | 2 | 0 | 0 | 是 | 1795 | 521/296 |
| sample-04.txt | 1 | 2 | 2 | 2 | 0 | 0 | 是 | 1648 | 524/275 |
| sample-05.txt | 1 | 2 | 2 | 2 | 0 | 0 | 是 | 1709 | 489/336 |
| sample-06.txt | 1 | 6 | 6 | 6 | 0 | 0 | 是 | 3188 | 934/672 |
| sample-07.txt | 3 待人工 | 0 | 1 | 0 | 1 | 0 | 否 | 4247 | 403/814 |
| sample-08.txt | 3 待人工 | 0 | 1 | 0 | 1 | 0 | 否 | 2826 | 336/492 |
| sample-09.txt | 1 | 3 | 3 | 3 | 0 | 0 | 是 | 2158 | 598/405 |
| sample-10.txt | 1 | 3 | 3 | 3 | 0 | 0 | 是 | 1523 | 597/319 |
| sample-11.txt | 1 | 3 | 3 | 3 | 0 | 0 | 是 | 2335 | 609/449 |
| sample-12.txt | 1 | 2 | 2 | 2 | 0 | 0 | 是 | 1142 | 466/191 |

- 28 条标注规则全部被找回（FN=0）。
- 2 条 FP 都出现在清洁样本（sample-07/08）：模型自行输出了一条 `ruleId=extra`，回指不上规则库，置信度算得 0.000，按 b7 阈值转 `status=3 待人工`——这是链路按设计工作的表现，也是「clean 样本也会模型幻觉」的实证。

## 5 如何复现

```bash
# 起 ai（真上游，8081）与 mock 无关；然后：
BASE=http://127.0.0.1:8081 RUN_ID=b8-20261215 node deploy/verify/eval.mjs
# 只回看库内汇总（不再调模型）：
curl -s 'http://127.0.0.1:8081/ai/eval/summary?runId=b8-20261215'
```

脚本会把 12 份样本逐份上传、同步审核、计算 TP/FP/FN 并 POST 到 `/ai/eval/results`，最后调用 `/ai/eval/summary` 从库内重新聚合校验；本地汇总与库内汇总一致才退出 0。

## 6 已知限制（写简历/口述时一并说明）

1. 样本数只有 12，规则 11 条，数据集小且由助手生成，**不是生产分布**；必须本人复核标注口径。
2. 目前样本主要覆盖规则库的词面/正则命中的典型写法；同义改写导致的漏检尚未系统构造（ClauseRetriever 也明确把这块留给后续 embedding 评估）。
3. 清洁样本上模型会出现 `extra` 误报并把置信度拉到 0 → b7 转人工，这是流程设计的一部分，不应从指标里藏掉。
4. 耗时随模型与宿主负载波动（单次 1.1–4.2 s），只作同环境下的参考量，不做绝对性能承诺。
