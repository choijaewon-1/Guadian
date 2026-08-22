package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 위험 이벤트 상세 (시안 08G).
 *
 * 목록이 "무슨 일이 있었나"라면 여기는 **진행 순서**. 광고 클릭부터 차단까지 시간 순 나열 —
 * 보호자가 어르신에게 설명할 때 필요한 것은 결론보다 과정.
 *
 * ## 과정 일부는 빈 상태
 * 기록은 한 줄(등급·유형·사이트·이유·시각)뿐 → 단계별 시각 기재 불가.
 * 확실한 것만 채우고 나머지는 **빈 동그라미**. 시안처럼 모든 줄에 그럴듯한 시각을 넣으면
 * 기록에 없는 것을 있는 것처럼 보이게 하는 문제.
 */
class EventDetailActivity : Activity() {

    private val hhmm = SimpleDateFormat("a h:mm", Locale.KOREA)

    private companion object {
        /** 주황 연한 바탕(#FFF1E0) 위의 글자 — 시안 08G·11G-2 값 */
        const val WARN_CARD_INK = "#8A4A00"
        /** 미발생 단계의 동그라미 — 타임라인 연결선과 같은 회색 (시안 08G) */
        const val STEP_IDLE = "#D7DBE2"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_event_detail)
        Insets.apply(this)

        val id = intent.getStringExtra("id").orEmpty()
        val risk = intent.getStringExtra("risk").orEmpty()
        val type = intent.getStringExtra("type").orEmpty()
        val host = intent.getStringExtra("host").orEmpty()
        val reason = intent.getStringExtra("reason").orEmpty()
        val who = intent.getStringExtra("who").orEmpty()
        val blocked = intent.getBooleanExtra("blocked", false)
        val done = intent.getBooleanExtra("done", false)
        val atMs = intent.getLongExtra("atMs", 0L)
        val repeat = intent.getIntExtra("repeat", 1)

        val at = if (atMs > 0) Date(atMs) else null
        val time = at?.let { hhmm.format(it) } ?: "방금"
        val tone = Look.tone(risk)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        // 시안(08G): 감지 시각은 요약 카드 안. 제목 아래 줄은 도움말·오류 시에만 표시.
        val when_ = findViewById<TextView>(R.id.text_when)
        findViewById<ImageView>(R.id.btn_info).setOnClickListener {
            when_.text = "판정은 광고가 데려간 페이지를 읽고 내린 것입니다. ($time)"
            when_.visibility = android.view.View.VISIBLE
        }

        val body = findViewById<LinearLayout>(R.id.body)

        // ── 무엇이 위험했나 ──────────────────────────────────────────────────
        body.addView(alertCard(tone, risk, type, host, at, time, blocked))

        // ── 무슨 일이 있었나요 (시안 08G의 타임라인) ──────────────────────────
        body.addView(Row.day(this, "무슨 일이 있었나요"))
        // 동그라미 색 = 단계의 성격 — 위험 단계는 등급 색, 차단으로 끝난 단계는 파랑(완료)
        val steps = mutableListOf(
            Row.line(
                this, tone.tint, tone.line, "",
                "광고를 눌렀어요", "화면에서 광고로 표시된 자리를 눌렀습니다"
            ),
            Row.line(
                this, tone.tint, tone.line, "",
                if (blocked) "이동을 막았어요" else "외부 사이트로 이동",
                host.ifEmpty { "주소를 확인하지 못함" },
                time = at?.let { SimpleDateFormat("HH:mm", Locale.KOREA).format(it) } ?: ""
            ),
            Row.line(
                this,
                if (blocked) Look.MINT_TINT else tone.tint,
                if (blocked) Look.MINT else tone.line,
                "",
                if (blocked) "설치·이동 중단" else "위험 확인",
                reason.ifEmpty { "확인 결과에 따라 안내했습니다" }
            ),
        )
        if (!blocked) steps.add(
            Row.line(
                this, Look.FIELD, STEP_IDLE, "",
                "이후 행동", "여기까지가 지금 남는 기록입니다", dim = true
            )
        )
        Row.endLine(steps.last())
        // 카드 안쪽: 가로 20 · 위 22 (아래 여백 20은 마지막 단계 소유)
        body.addView(Row.card(this).apply {
            setPadding(dp(20), dp(22), dp(20), 0)
            steps.forEach { addView(it) }
        })

        // ── 반복 위험 사이트 ─────────────────────────────────────────────────
        if (repeat >= 2 && host.isNotEmpty()) body.addView(repeatBox(host, repeat))

        // ── 아래 버튼 ────────────────────────────────────────────────────────
        // 보호자 확인 표시 — 주간 리포트의 "보호 완료 / 확인 필요" 구분 기준 값 (spec.md 5)
        val btn = findViewById<Button>(R.id.btn_help)
        Look.mintShadow(btn)
        btn.text = if (done) "확인 완료됨" else "확인 완료"
        btn.isEnabled = !done
        btn.setOnClickListener {
            btn.isEnabled = false
            Family.markDone(id) { ok ->
                runOnUiThread {
                    if (ok) finish() else {
                        btn.isEnabled = true
                        when_.text = "확인 표시를 저장하지 못했습니다. 잠시 뒤 다시 눌러 주세요."
                        when_.visibility = android.view.View.VISIBLE
                    }
                }
            }
        }
        // 09G 도움 보내기 — 받은 extra 묶음 그대로 전달 (유형으로 안내 문구 선택)
        (btn.parent as LinearLayout).addView(Look.bigButton(this, "도움 보내기", primary = false) {
            startActivity(Intent(this, HelpSendActivity::class.java).putExtras(intent))
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).setMargins(dp(24), dp(12), dp(24), 0)
        })
        // 10G 보호 결과 — 같은 extra 묶음. 거기서 "확인 완료로 처리" 누르면 목록으로 복귀
        (btn.parent as LinearLayout).addView(Look.bigButton(this, "보호 결과 보기", primary = false) {
            startActivity(Intent(this, ProtectResultActivity::class.java).putExtras(intent))
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).setMargins(dp(24), dp(12), dp(24), 0)
        })
    }

    /**
     * 시안 08G 맨 위의 색 깔린 요약 상자.
     * 값은 피그마 그대로 — 등급 연한 바탕 · 반경 16 · 안쪽 20 · 흰 알약(24 · r999 · 12 Bold)
     * "중위험 · 되돌림" · 제목 17 Bold/132% · 시각 13.5. 글자는 전부 등급의 진한 색 한 가지.
     *
     * 판정 이유 문장은 여기 제외. 아래 타임라인의 마지막 단계에 그대로 존재,
     * 시안도 이 상자에는 한 줄(무엇을 · 어디서)만.
     */
    private fun alertCard(
        tone: Look.Tone, risk: String, type: String,
        host: String, at: Date?, time: String, blocked: Boolean,
    ) = LinearLayout(this).apply {
        // 연한 바탕 위의 글자색. 주황 바탕은 시안 값 #8A4A00, 빨강·파랑은 DS의 진한 색
        val ink = when (risk) {
            "HIGH" -> Look.DANGER
            "MEDIUM" -> WARN_CARD_INK
            else -> Look.MINT
        }
        orientation = LinearLayout.VERTICAL
        background = Look.box(this@EventDetailActivity, tone.tint, null, 16)
        setPadding(dp(20), dp(20), dp(20), dp(20))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(22) }

        addView(TextView(this@EventDetailActivity).apply {
            val grade = when (risk) {
                "HIGH" -> "고위험"
                "MEDIUM" -> "중위험"
                else -> "저위험"
            }
            text = "$grade · ${if (blocked) "차단됨" else "안내함"}"
            textSize = 12f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@EventDetailActivity)
            setTextColor(Look.color(ink))
            background = Look.pill(this@EventDetailActivity, Look.BG, 999)
            setPadding(dp(10), 0, dp(10), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(24)
            )
        })

        addView(TextView(this@EventDetailActivity).apply {
            text = "${host.ifEmpty { "주소를 확인하지 못함" }} · ${type.ifEmpty { "위험한 페이지" }}"
            textSize = 17f
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.32f)
            includeFontPadding = false
            typeface = Look.bold(this@EventDetailActivity)
            setTextColor(Look.color(ink))
            setPadding(0, dp(10), 0, 0)
        })
        addView(TextView(this@EventDetailActivity).apply {
            // "오늘 10:30 · 3분 전" — 시안과 같은 꼴. 경과 시간은 시각에서 계산
            text = buildString {
                append(dayWord(at)); append(time)
                ago(at)?.let { append(" · "); append(it) }
            }
            textSize = 13.5f
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.4f)
            includeFontPadding = false
            setTextColor(Look.color(ink))
            setPadding(0, dp(10), 0, 0)
        })
    }

    /** "3분 전" · "2시간 전" · "3일 전". 시각 없으면 null */
    private fun ago(at: Date?): String? {
        if (at == null) return null
        val m = (System.currentTimeMillis() - at.time) / 60_000L
        return when {
            m < 1 -> "방금"
            m < 60 -> "${m}분 전"
            m < 60 * 24 -> "${m / 60}시간 전"
            else -> "${m / (60 * 24)}일 전"
        }
    }

    /**
     * 반복 위험 사이트 — 시안 11G-2 '반복해서 위험이 발생한 출처' 꼴:
     * 경고 아이콘 + 16 Bold 라벨, 그 아래 #FFF1E0 카드(r16 · 20/18)에 15.5 Bold 한 줄.
     */
    private fun repeatBox(host: String, count: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(LinearLayout(this@EventDetailActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(9))
            addView(ImageView(this@EventDetailActivity).apply {
                setImageResource(R.drawable.ic_rpt_alert)
                layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                    .apply { rightMargin = dp(9) }
            })
            addView(TextView(this@EventDetailActivity).apply {
                text = "반복해서 위험이 발생한 출처"
                textSize = 16f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@EventDetailActivity)
                setTextColor(Look.color(WARN_CARD_INK))
            })
        })
        addView(TextView(this@EventDetailActivity).apply {
            text = "$host · ${count}회 방문"
            textSize = 15.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@EventDetailActivity)
            setTextColor(Look.color(WARN_CARD_INK))
            background = Look.box(this@EventDetailActivity, Look.WARN_TINT, null, 16)
            setPadding(dp(20), dp(18), dp(20), dp(18))
        })
    }

    /** 오늘 것은 "오늘 ", 아니면 "8월 12일 " */
    private fun dayWord(at: Date?): String {
        if (at == null) return ""
        val c = java.util.Calendar.getInstance().apply { time = at }
        val now = java.util.Calendar.getInstance()
        val today = c.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR) &&
            c.get(java.util.Calendar.DAY_OF_YEAR) == now.get(java.util.Calendar.DAY_OF_YEAR)
        return if (today) "오늘 " else SimpleDateFormat("M월 d일 ", Locale.KOREA).format(at)
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
