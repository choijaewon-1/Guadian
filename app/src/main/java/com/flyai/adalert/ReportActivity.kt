package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 주간 안전 리포트 (시안 11G-1 요약 · 11G-2 결과와 조치 — 한 화면 세로 스크롤).
 *
 * ## 숫자는 전부 기록에서 센 값
 * 지어낸 값 없음. 이번 주(최근 7일) 기록 집계 → 막은 건수·확인한 건수·요일별 분포,
 * 지난주 같은 기간과 비교해 개선/악화 표시. 셀 것이 없으면 없다고 표기.
 * 세는 규칙: [ReportStats].
 *
 * ## 시안과 다른 점
 * - 시안의 '92점' 안전 점수는 앱에 없는 값 → 그 자리에 spec.md 5의 3단계(안전/경고/심각)를
 *   크게 표기. 카드 색도 단계 기준(안전 파랑 · 경고 주황 · 심각 빨강).
 * - 세 번째 지표: '도움 필요' 대신 '확인 필요'. 어르신→보호자 도움 요청 경로가 이 앱에
 *   없어 영원히 0일 숫자 (09G는 반대 방향인 보호자→어르신 도움 보내기).
 * - '서비스가 도운 결과' 첫 줄: 시안 "위험한 설치가" → "위험한 설치·이동이"로 확장.
 *   막은 것에 설치 외 악성 도메인 이동도 포함.
 * - 11G-3·11G-4(판단 근거 · 예방 자료와 추이): [ReportDetailActivity]로 분리,
 *   아래쪽 '상세 분석 보기'로 진입.
 */
class ReportActivity : Activity() {

    private val md = SimpleDateFormat("M월 d일", Locale.KOREA)

    private companion object {
        /** 주황 연한 바탕(#FFF1E0) 위의 글자 — 시안 11G-2 값 */
        const val WARN_CARD_INK = "#8A4A00"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report)
        Insets.apply(this)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btn_info).setOnClickListener {
            findViewById<TextView>(R.id.text_sub).text =
                "최근 7일의 기록을 세어 보여줍니다. 지난 7일과 견주어 좋아졌는지도 말해 줍니다."
        }
        // 시안 11G-2 아래 버튼 '위험 앱 확인하기' — 기록 목록(07G)으로
        val open = findViewById<Button>(R.id.btn_events)
        Look.mintShadow(open)
        open.setOnClickListener {
            startActivity(Intent(this, EventListActivity::class.java))
        }

        val from = ReportStats.weekStart(0)
        findViewById<TextView>(R.id.text_sub).text =
            "${md.format(from)} ~ ${md.format(Date())}"

        Family.loadEvents { all -> runOnUiThread { render(all, from) } }
    }

    private fun render(all: List<Family.Event>, from: Date) {
        val body = findViewById<LinearLayout>(R.id.body)
        body.removeAllViews()

        val week = ReportStats.week(all, 0)
        val prev = ReportStats.week(all, 1)

        // 차단 = 진행이 실제로 멈춘 것 ([Family.Event.stopped] — 옛 기록 보정 포함)
        val blocked = week.count { it.stopped }
        val checked = week.count { !it.stopped }
        val todo = week.count { !it.done }
        val doneN = week.count { it.done }
        val high = week.count { it.risk == "HIGH" }
        val mid = week.count { it.risk == "MEDIUM" }

        // ── 머리글 (시안 11G-1: 22 Bold 두 줄 + 15 설명 + 기간 · 이름) ─────────
        headline(blocked, week.size, high > 0)
        week.firstOrNull { it.who.isNotBlank() }?.who?.let { who ->
            // 시안 "8월 3주차 · 김순자님" — 기간은 이미 표기됨, 이름만 뒤에 추가
            findViewById<TextView>(R.id.text_sub).append(" · ${who}님")
        }

        // ── 안전 상태 카드 ───────────────────────────────────────────────────
        body.addView(safety(week.size, prev.size, high > 0))

        // ── 세 칸 지표 ───────────────────────────────────────────────────────
        body.addView(metrics(blocked, checked, todo))

        // ── 보호 완료 · 확인 필요 (시안 y=476 · 13 #8E97A6) ──────────────────
        body.addView(TextView(this).apply {
            text = "보호 완료 ${doneN}건 · 확인 필요 ${todo}건"
            textSize = 13f
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.4f)
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_MUTED))
            layoutParams = wide().apply { bottomMargin = dp(16) }
        })

        // ── 위험도별 발생 현황 (시안 11G-1: 아이콘 · 이름 · 오른쪽 처리 방식 — 네 줄) ──
        body.addView(ReportUi.sectionTitle(this, "위험도별 발생 현황"))
        body.addView(Row.card(this, bottomGap = 0).apply {
            addView(gradeRow(R.drawable.ic_rpt_ban, "고위험 · ${high}건", "자동 차단", Look.DANGER))
            addView(Row.divider(this@ReportActivity))
            addView(gradeRow(R.drawable.ic_rpt_alert, "중위험 · ${mid}건", "이동 전 확인", Look.WARN))
            addView(Row.divider(this@ReportActivity))
            addView(gradeRow(R.drawable.ic_rpt_alert, "확인 필요 · ${todo}건", "복귀 권고", Look.WARN))
            addView(Row.divider(this@ReportActivity))
            addView(gradeRow(R.drawable.ic_rpt_eye, "광고 표시", "안전한 광고는 기록하지 않아요", Look.UNKNOWN))
        })
        // 시안 11G-1의 맨 아래 한 줄 — 여기서부터 11G-2
        body.addView(Row.note(this, "아래로 내리면 서비스가 도운 결과를 볼 수 있어요").apply {
            setPadding(0, dp(14), 0, dp(22))
        })

        // ── 요일별 발생 추이 (시안 11G-2) ────────────────────────────────────
        val counts = ReportStats.byDay(week)
        body.addView(ReportUi.sectionTitle(this, "요일별 위험 발생 추이"))
        body.addView(ReportUi.sub(this, run {
            val top = counts.maxOrNull() ?: 0
            if (top == 0) "이번 주에는 위험 행동이 없었어요"
            else "${ReportStats.DAYS[counts.indexOf(top)]}요일에 위험 행동이 가장 많이 발생했어요"
        }))
        body.addView(Row.card(this).apply {
            // 시안: 막대 26 너비 · 가장 큰 값이 84 높이
            addView(ReportUi.bars(this@ReportActivity, counts, ReportStats.DAYS, barW = 26, maxH = 84))
        })

        // ── 서비스가 도운 결과 (시안 11G-2: 글 14.5 · 오른쪽 건수 15.5 Bold) ──
        // 세 줄의 숫자 = 위 세 칸 지표와 동일 — 시안도 2·3·0으로 동일
        body.addView(ReportUi.sectionTitle(this, "서비스가 도운 결과"))
        body.addView(Row.card(this).apply {
            addView(resultRow("위험한 설치·이동이 진행되지 않았어요", "${blocked}건", Look.DANGER))
            addView(Row.divider(this@ReportActivity))
            addView(resultRow("원래 화면으로 돌아왔어요", "${checked}건", Look.WARN))
            addView(Row.divider(this@ReportActivity))
            addView(
                resultRow(
                    "보호자가 직접 확인한 상황", "${doneN}건",
                    if (doneN == 0) Look.INK_MUTED else Look.UNKNOWN
                )
            )
        })

        // ── 반복 위험 출처 ───────────────────────────────────────────────────
        repeatBox(ReportStats.repeated(week))?.let { body.addView(it) }

        // 11G-3·11G-4 진입 경로. 시안에 버튼 없음, 화면을 분리해 둔 탓에 문 필요
        body.addView(Look.bigButton(this, "상세 분석 보기", primary = false) {
            startActivity(Intent(this, ReportDetailActivity::class.java))
        }.apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(8) })

        body.addView(Row.note(this, "최근 7일 동안의 기록을 세어 보여드립니다."))
    }

    // ── 조각들 ────────────────────────────────────────────────────────────────

    /** 머리글 두 줄 — 아래 "안전 상태"(안전/경고/심각)와 동일한 메시지 필수 */
    private fun headline(blocked: Int, total: Int, severe: Boolean) {
        findViewById<TextView>(R.id.text_headline).apply {
            text = when {
                total == 0 -> "이번 주도 안전하게\n지켜드렸어요"
                severe -> "이번 주에 위험한 일이\n있었어요"
                else -> "이번 주에 주의할 일이\n있었어요"
            }
            visibility = View.VISIBLE
        }
        findViewById<TextView>(R.id.text_desc).apply {
            // spec.md 5 · 오늘의 보호 결과 요약 — "고위험 행동 2건을 막았고 실제 피해는 없었어요"
            text = when {
                total == 0 -> "광고는 보였지만 위험하다고 판정된 것은 없었어요"
                blocked > 0 -> "고위험 행동 ${blocked}건을 막았고 실제 피해는 없었어요"
                else -> "위험한 곳으로 ${total}건 이동했어요. 아래에서 확인해 주세요"
            }
            visibility = View.VISIBLE
        }
    }

    /**
     * 안전 상태 카드 (시안 11G-1: r18 · 안쪽 22/20 · 흰 글자 · 오른쪽 위 방패).
     * 시안의 '92점' 자리에 spec.md 5의 3단계(안전/경고/심각)를 40 Bold로 표기.
     * 카드 색은 단계 기준 — 안전 파랑(#1F63E0) · 경고 주황 · 심각 빨강.
     */
    private fun safety(now: Int, prev: Int, severe: Boolean) = FrameLayout(this).apply {
        val level = when { now == 0 -> "안전"; severe -> "심각"; else -> "경고" }
        val fill = when (level) { "안전" -> Look.MINT; "심각" -> Look.DANGER; else -> Look.WARN }
        background = Look.box(this@ReportActivity, fill, null, 18)
        setPadding(dp(22), dp(20), dp(22), dp(20))
        layoutParams = wide().apply { bottomMargin = dp(12) }

        addView(LinearLayout(this@ReportActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(this@ReportActivity).apply {
                text = "이번 주 안전 상태"
                textSize = 14f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(Look.ON_MINT))
            })
            addView(TextView(this@ReportActivity).apply {
                text = level
                textSize = 40f
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.1f)
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(Look.ON_MINT))
                setPadding(0, dp(4), 0, 0)
            })
            addView(TextView(this@ReportActivity).apply {
                // 시안 "안전 · 지난주보다 좋아졌어요" — 단계는 위에 크게 있으니 견준 말만
                text = when {
                    now == 0 && prev > 0 -> "지난주보다 좋아졌어요"
                    now == 0 -> "위험 기록이 없어요"
                    now > prev -> "지난주보다 늘었어요"
                    now < prev -> "지난주보다 줄었어요"
                    severe -> "위험한 일이 있었어요"
                    else -> "주의할 일이 있었어요"
                }
                textSize = 15f
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.45f)
                includeFontPadding = false
                setTextColor(Look.color(Look.ON_MINT))
                setPadding(0, dp(6), 0, 0)
            })
        })
        addView(ImageView(this@ReportActivity).apply {
            setImageResource(R.drawable.ic_rpt_shield_check)
            layoutParams = FrameLayout.LayoutParams(dp(24), dp(28), Gravity.END or Gravity.TOP)
                .apply { topMargin = dp(5); rightMargin = dp(11) }
        })
    }

    /**
     * 세 칸 지표 (시안 11G-1: 회색 카드 r16 · 높이 88 · 칸 사이 1px 선 44 높이).
     * 숫자 21 Bold(빨강·주황·파랑) · 이름 12.5 #525C6E.
     */
    private fun metrics(blocked: Int, checked: Int, todo: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = Look.box(this@ReportActivity, Look.CARD, null, 16)
        setPadding(dp(22), dp(20), dp(22), dp(16))
        layoutParams = wide().apply { bottomMargin = dp(12) }

        fun cell(value: String, label: String, tint: String) = LinearLayout(this@ReportActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(this@ReportActivity).apply {
                text = value
                textSize = 21f
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.2f)
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(tint))
            })
            addView(TextView(this@ReportActivity).apply {
                text = label
                textSize = 12.5f
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.4f)
                includeFontPadding = false
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(7), 0, 0)
            })
        }
        fun rule() = View(this@ReportActivity).apply {
            setBackgroundColor(Look.color(Look.LINE))
            layoutParams = LinearLayout.LayoutParams(dp(1), dp(44))
                .apply { rightMargin = dp(12) }
        }

        addView(cell("${blocked}건", "고위험 차단", Look.DANGER))
        addView(rule())
        addView(cell("${checked}건", "이동 전 확인", Look.WARN))
        addView(rule())
        // 확인할 것 없음: 시안처럼 파랑 / 남아 있음: 눈에 띄게 빨강
        addView(cell("${todo}건", "확인 필요", if (todo == 0) Look.MINT else Look.DANGER))
    }

    /** '위험도별 발생 현황'의 한 줄: 아이콘 20 · 이름 15.5 Bold · 오른쪽 처리 방식 13 Bold(색) */
    private fun gradeRow(icon: Int, name: String, how: String, tint: String) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(16), dp(20), dp(16))
            layoutParams = wide()
            addView(ImageView(this@ReportActivity).apply {
                setImageResource(icon)
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                    .apply { rightMargin = dp(14) }
            })
            addView(TextView(this@ReportActivity).apply {
                text = name
                textSize = 15.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(Look.INK))
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            })
            addView(TextView(this@ReportActivity).apply {
                text = how
                textSize = 13f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(tint))
                setPadding(dp(8), 0, 0, 0)
            })
        }

    /** '서비스가 도운 결과'의 한 줄: 글 14.5 Regular · 오른쪽 건수 15.5 Bold(색) — 높이 44 */
    private fun resultRow(text: String, value: String, tint: String) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(12))
            layoutParams = wide()
            addView(TextView(this@ReportActivity).apply {
                this.text = text
                textSize = 14.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                setTextColor(Look.color(Look.INK))
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            })
            addView(TextView(this@ReportActivity).apply {
                this.text = value
                textSize = 15.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@ReportActivity)
                setTextColor(Look.color(tint))
                setPadding(dp(8), 0, 0, 0)
            })
        }

    /**
     * 같은 곳 두 번 이상 → 이번 주에도 안내 (시안 11G-2 '반복해서 위험이 발생한 출처'):
     * 경고 아이콘 + 16 Bold 라벨, #FFF1E0 카드(r16 · 20/18)에
     * [곳 · 고위험 2회] 15.5 Bold → 판정 이유 13 → 선 → '이번 주에 확인하면 좋아요 · …' 12.5 Bold.
     * 시안의 'Clean Booster 앱을 삭제해 주세요'는 예시 → 유형에 맞는 할 일로 교체.
     */
    private fun repeatBox(site: ReportStats.Site?): View? {
        site ?: return null
        val ctx = this
        fun warnText(t: String, sp: Float, bold: Boolean, lines: Float, top: Int = 0) =
            TextView(ctx).apply {
                text = t
                textSize = sp
                letterSpacing = -0.015f
                setLineSpacing(0f, lines)
                includeFontPadding = false
                if (bold) typeface = Look.bold(ctx)
                setTextColor(Look.color(WARN_CARD_INK))
                setPadding(0, dp(top), 0, 0)
            }
        val todo = when (site.kind) {
            Family.KIND_APK -> "${site.name}에서 받은 앱이 설치되어 있다면 삭제해 주세요"
            Family.KIND_SEARCH -> "검색 결과의 광고 링크는 누르지 않도록 알려 주세요"
            else -> "${site.name}에 다시 들어가지 않도록 알려 주세요"
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = wide().apply { bottomMargin = dp(12) }
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, dp(9))
                addView(ImageView(ctx).apply {
                    setImageResource(R.drawable.ic_rpt_alert)
                    layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                        .apply { rightMargin = dp(9) }
                })
                addView(warnText("반복해서 위험이 발생한 출처", 16f, bold = true, lines = 1.3f))
            })
            addView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = Look.box(ctx, Look.WARN_TINT, null, 16)
                setPadding(dp(20), dp(18), dp(20), dp(18))
                addView(warnText("${site.name} · ${ReportStats.riskLabel(site.worst)} ${site.count}회", 15.5f, bold = true, lines = 1.3f))
                // 가장 많이 나온 판정 이유 그대로 — 새 문장 작성 없음
                addView(warnText(site.reasons.first().text, 13f, bold = false, lines = 1.45f, top = 4))
                addView(View(ctx).apply {
                    setBackgroundColor(Look.color(Look.WARN_LINE))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(1))
                        .apply { topMargin = dp(14); bottomMargin = dp(12) }
                })
                addView(warnText("이번 주에 확인하면 좋아요 · $todo", 12.5f, bold = true, lines = 1.45f))
            })
        }
    }

    private fun wide() = ReportUi.wide()

    private fun dp(v: Int) = Look.dp(this, v)
}
