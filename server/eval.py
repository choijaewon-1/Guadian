"""판정 정확도 측정 — 라벨 붙은 URL 묶음을 서버에 질의, 적중 개수 집계

    # 배포된 서버
    python eval.py --server https://adalert-judge.azurewebsites.net
    # 로컬 서버 (JUDGE_AGENT=0 으로 띄우면 예전 1회 판정과 비교 가능)
    python eval.py --server http://127.0.0.1:8000

라벨 파일: eval_set.json — [{"url": ..., "expect": "LOW|MEDIUM|HIGH", "why": ...}]
적중 기준: 기대 등급과 동일. HIGH→MEDIUM은 "약함", LOW→HIGH는 "오탐"으로 별도 집계 —
오탐이 미탐보다 나쁘다는 이 앱의 원칙을 숫자에도 적용

기록(/recent·DB)에 남기지 않으려면 서버를 별도 DB_PATH로 실행
"""

import argparse
import json
import sys
import time

import requests


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--server", required=True)
    ap.add_argument("--set", default="eval_set.json")
    ap.add_argument("--timeout", type=float, default=25.0)
    args = ap.parse_args()

    items = json.load(open(args.set, encoding="utf-8"))
    hit = weak = false_alarm = 0
    rows = []
    for it in items:
        t0 = time.monotonic()
        try:
            r = requests.post(f"{args.server}/judge", json={"url": it["url"]}, timeout=args.timeout)
            got = r.json().get("risk", "?")
            reason = r.json().get("reason", "")
        except Exception as e:
            got, reason = f"ERR:{type(e).__name__}", ""
        took = time.monotonic() - t0
        exp = it["expect"]
        mark = "✓" if got == exp else "✗"
        if got == exp:
            hit += 1
        elif exp == "HIGH" and got == "MEDIUM":
            weak += 1
        elif exp == "LOW" and got in ("MEDIUM", "HIGH"):
            false_alarm += 1
        rows.append((mark, exp, got, f"{took:.1f}s", it["url"][:60], reason[:40]))
        print(f"{mark} 기대 {exp:6} 결과 {got:8} {took:5.1f}s  {it['url'][:60]}  {reason[:40]}")

    n = len(items)
    print("\n" + "─" * 60)
    print(f"맞춤 {hit}/{n} ({100 * hit // max(n, 1)}%) · 약함(HIGH→MEDIUM) {weak} · 오탐(LOW→경고) {false_alarm}")
    return 0 if false_alarm == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
