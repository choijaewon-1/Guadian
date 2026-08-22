package com.flyai.adalert

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * 보호자 홈 (피그마 H2) — 자녀가 아침에 여는 화면.
 *
 * 어르신 홈 = "괜찮다", 여기 = **"오늘 무슨 일이 있었나"**. 같은 기록, 보는 사람이 달라 첫 줄도 다름.
 *
 * 순서: 워드마크·이니셜 → 인사 → 파랑 히어로 카드(오늘의 보호 상태 3단계 + 결과 요약)
 * → 오늘의 기록 목록 → 유형별 막대 → 주간 리포트 버튼.
 * 히어로 카드의 '지금 확인하기' = 이 화면의 목적 — 보고 끝이 아니라 확인하러 가게 유도.
 * 오늘 기록 없는 날: 피그마 E02대로 비움 — 인사 한 줄 · 최근 7일 막대 · 리포트 버튼뿐.
 *
 * 피그마 값: 히어로 342×160 · r18 · #1F63E0 / 기록 카드 #F5F7FA · r16 · 줄 72 ·
 * 색 막대 4×40 r2 · 칩 #EEF1F5 h24 r999 / 보조 버튼 56 · r12 · #EEF1F5.
 */
class GuardianHomeActivity : Activity() {

    private val hhmm = SimpleDateFormat("a h:mm", Locale.KOREA)

    /** 어르신 이름 + 마지막으로 그린 기록 — 이름 늦게 도착 시 재그리기용 보관 */
    private var seniorName: String? = null
    private var lastEvents: List<Family.Event> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        Insets.apply(this)

        header()
        Home.tabs(this, 0, Home.TABS_GUARDIAN) { i ->
            when (i) {
                1 -> Home.open(this, EventListActivity::class.java)
                else -> Home.open(this, MeActivity::class.java)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Family.loadEvents(100) { all -> runOnUiThread { lastEvents = all; draw(all) } }
    }

    private fun header() {
        val header = findViewById<LinearLayout>(R.id.header)
        header.removeAllViews()

        // 피그마 H2: 워드마크 20 (y52~92) + 오른쪽 이니셜 40 원
        val avatar = Home.avatar(this, "")
        header.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
            addView(Home.wordmark(this@GuardianHomeActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            })
            addView(avatar)
        })

        // 피그마: 24 Bold /132% #0D1220 (y112) · 아래 15 Regular /145% #525C6E (y152)
        val hello = TextView(this).apply {
            text = "안녕하세요"
            textSize = 24f
            letterSpacing = -0.015f
            includeFontPadding = false
            setLineSpacing(0f, 1.32f)
            typeface = Look.bold(this@GuardianHomeActivity)
            setTextColor(Look.color(Look.INK))
            setPadding(0, dp(20), 0, 0)
        }
        header.addView(hello)
        header.addView(TextView(this).apply {
            tag = "mood"
            text = "오늘은"
            textSize = 15f
            letterSpacing = -0.015f
            includeFontPadding = false
            setLineSpacing(0f, 1.45f)
            setTextColor(Look.color(Look.INK_SOFT))
            setPadding(0, dp(6), 0, dp(4))
        })

        Family.profiles { all ->
            val me = Family.current(this)?.name ?: all.firstOrNull { !it.isSenior }?.name
            val senior = all.firstOrNull { it.isSenior }?.name
            runOnUiThread {
                hello.text = if (me != null) "안녕하세요, ${me}님" else "안녕하세요"
                avatar.text = me?.take(1) ?: ""
                seniorName = senior
                if (lastEvents.isNotEmpty()) draw(lastEvents)
            }
        }
    }

    private fun draw(all: List<Family.Event>) {
        val body = findViewById<LinearLayout>(R.id.body)
        body.removeAllViews()

        val from = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.time
        val yesterdayFrom = Calendar.getInstance().apply {
            time = from; add(Calendar.DAY_OF_YEAR, -1)
        }.time

        val today = all.filter { it.at?.after(from) == true }
        val yesterday = all.filter {
            it.at?.after(yesterdayFrom) == true && it.at.before(from)
        }

        // 인사 아래 한 줄 — 피그마 H2 '오늘 확인할 일이 있어요' · E02 '오늘도 조용히 보호 중이에요'
        findViewById<LinearLayout>(R.id.header).findViewWithTag<TextView>("mood")?.text =
            if (today.isEmpty()) "오늘도 조용히 보호 중이에요" else "오늘 확인할 일이 있어요"

        // 조용한 날(E02): 히어로·기록 목록 없음 — 최근 7일 막대와 리포트 버튼뿐
        if (today.isEmpty()) { quietDay(body, all); return }

        body.addView(hero(today))
        body.addView(Home.label(this, "오늘의 기록"))
        body.addView(records(today))
        body.addView(kinds(today, yesterday))
        body.addView(Home.secondary(this, "주간 리포트 보기") {
            Home.open(this, ReportActivity::class.java)
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).topMargin = dp(12)
        })
    }

    /**
     * 조용한 날 (피그마 E02 · 보호자 조용한 날).
     *
     * 위험 없는 날 빨간 막대·알약 표시 불필요. 시안: 인사 아래 비움, 아래쪽에 '최근 7일'
     * 막대 카드와 '주간 리포트 보기'만 — 오늘은 조용해도 이번 주는 한눈에.
     * 인사 끝(y≈164)~라벨(y356) 빈 자리 그대로 유지.
     */
    private fun quietDay(body: LinearLayout, all: List<Family.Event>) {
        body.addView(Look.gap(this, 172))
        body.addView(Home.label(this, "최근 7일"))
        body.addView(weekBars(all))
        body.addView(Home.secondary(this, "주간 리포트 보기") {
            Home.open(this, ReportActivity::class.java)
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).topMargin = dp(28)
        })
    }

    /**
     * 최근 7일 막대 (피그마 E02: 카드 342×140 · #F5F7FA · r16 · 막대 26 폭 · r6 · 최대 18 높이 ·
     * 0건은 3 높이 회색 · 아래 10에 요일 12 Bold #8E97A6). 건수 숫자 표기 없음 —
     * 조용한 날의 카드라 "어느 요일에 있었나"만 표시. 자세한 수는 주간 리포트 담당.
     * 요일 순서·세는 규칙은 리포트와 동일([ReportStats.byDay]).
     */
    private fun weekBars(all: List<Family.Event>) = LinearLayout(this).apply {
        val counts = ReportStats.byDay(ReportStats.week(all, 0))
        val top = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.BOTTOM
        background = Look.pill(this@GuardianHomeActivity, Look.CARD, Look.RADIUS_CARD)
        setPadding(dp(30), 0, dp(30), dp(28))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(140)
        )
        ReportStats.DAYS.forEachIndexed { i, day ->
            val n = counts[i]
            addView(LinearLayout(this@GuardianHomeActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
                addView(View(this@GuardianHomeActivity).apply {
                    // 시안의 0건 막대색(#D7DBE2)은 토큰에 없음 → 가장 가까운 구분선 색 사용
                    background = Look.pill(
                        this@GuardianHomeActivity, if (n == 0) Look.LINE else Look.UNKNOWN, 6
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        dp(26), if (n == 0) dp(3) else dp(18 * n / top).coerceAtLeast(dp(6))
                    )
                })
                addView(TextView(this@GuardianHomeActivity).apply {
                    text = day
                    textSize = 12f
                    gravity = Gravity.CENTER
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    typeface = Look.bold(this@GuardianHomeActivity)
                    setTextColor(Look.color(Look.INK_MUTED))
                    setPadding(0, dp(10), 0, 0)
                })
            })
        }
    }

    /**
     * 파랑 히어로 카드 (피그마 H2: 342×160 · r18 · #1F63E0 · 여백 24).
     * 첫 줄 "OO의 오늘은" 14 Bold 88% 흰색 → 큰 글자 30 Bold → 요약 14 Regular → 흰 알약 136×36.
     * spec.md 5 · 오늘의 보호 상태 3단계(안전/경고/심각): 오른쪽 위 흰 알약의 글자로 표시.
     */
    private fun hero(today: List<Family.Event>) = LinearLayout(this).apply {
        val quiet = today.isEmpty()
        val severe = today.any { it.risk == "HIGH" }
        val level = when { quiet -> "안전"; severe -> "심각"; else -> "경고" }
        val levelInk = when { quiet -> Look.MINT_DEEP; severe -> Look.ALERT_INK; else -> Look.WARN_PILL_INK }
        val open = today.count { !it.done }
        orientation = LinearLayout.VERTICAL
        background = Look.pill(this@GuardianHomeActivity, Look.MINT, 18)
        setPadding(dp(24), dp(16), dp(24), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }

        addView(LinearLayout(this@GuardianHomeActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(this@GuardianHomeActivity).apply {
                text = seniorName?.let { "${it}의 오늘은" } ?: "오늘은"
                textSize = 14f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(0xE0FFFFFF.toInt()) // 흰색 88%
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            })
            // 3단계 상태 — 흰 알약 안의 글자 색만 분기
            addView(TextView(this@GuardianHomeActivity).apply {
                text = level
                textSize = 12f
                gravity = Gravity.CENTER
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(Look.color(levelInk))
                background = Look.pill(this@GuardianHomeActivity, Look.BG, 12)
                setPadding(dp(10), dp(4), dp(10), dp(4))
            })
        })
        addView(LinearLayout(this@GuardianHomeActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, 0)
            // 빈 상태 아키타입: 체크 픽토그램 + 0건 + 안심 문구
            if (quiet) addView(TextView(this@GuardianHomeActivity).apply {
                text = "✓"
                textSize = 15f
                gravity = Gravity.CENTER
                includeFontPadding = false
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(Look.color(Look.MINT))
                background = Look.dot(Look.BG)
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
                    .apply { rightMargin = dp(10) }
            })
            addView(TextView(this@GuardianHomeActivity).apply {
                text = when {
                    quiet -> "오늘 감지 0건"
                    open > 0 -> "확인 필요 ${open}건"
                    else -> "오늘 감지 ${today.size}건"
                }
                textSize = 30f
                letterSpacing = -0.015f
                includeFontPadding = false
                setLineSpacing(0f, 1.2f)
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(Look.color(Look.ON_MINT))
            })
        })
        addView(TextView(this@GuardianHomeActivity).apply {
            // spec.md 5 · 오늘의 보호 결과 요약
            val blocked = today.count { it.blocked }
            text = when {
                quiet -> "지금 확인할 일은 없어요"
                blocked > 0 -> "고위험 행동 ${blocked}건을 막았고 실제 피해는 없었어요"
                else -> "위험한 곳으로 ${today.size}건 이동했어요 · 아래에서 확인해 주세요"
            }
            textSize = 14f
            letterSpacing = -0.015f
            includeFontPadding = false
            setLineSpacing(0f, 1.4f)
            setTextColor(0xE0FFFFFF.toInt())
            setPadding(0, dp(6), 0, 0)
        })
        if (!quiet) addView(TextView(this@GuardianHomeActivity).apply {
            // 피그마: 흰 알약 136×36 · r18 · 13 Bold #1F63E0
            text = "지금 확인하기"
            textSize = 13f
            gravity = Gravity.CENTER
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@GuardianHomeActivity)
            setTextColor(Look.color(Look.MINT))
            background = Look.pill(this@GuardianHomeActivity, Look.BG, 18)
            layoutParams = LinearLayout.LayoutParams(dp(136), dp(36))
                .apply { topMargin = dp(14) }
            isClickable = true
            setOnClickListener { Home.open(this@GuardianHomeActivity, EventListActivity::class.java) }
        })
    }

    /**
     * 오늘의 기록 (피그마 H2 '오늘의 기록' 카드: #F5F7FA · r16 · 줄 72 · 구분선 1px #E6E9EE).
     * 줄마다 왼쪽 색 막대(설치 유도 빨강 · 위험 링크 주황 · 일반 파랑), 제목 15 Bold,
     * 설명 13 #8E97A6 "시각 · 유형", 오른쪽 칩과 꺾쇠. 탭 → 해당 기록 상세.
     */
    private fun records(today: List<Family.Event>) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Look.pill(this@GuardianHomeActivity, Look.CARD, Look.RADIUS_CARD)
        setPadding(dp(20), 0, dp(20), 0)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(12) }

        if (today.isEmpty()) {
            addView(LinearLayout(this@GuardianHomeActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, dp(22), 0, dp(22))
                addView(TextView(this@GuardianHomeActivity).apply {
                    text = "✓"
                    textSize = 13f
                    gravity = Gravity.CENTER
                    includeFontPadding = false
                    typeface = Look.bold(this@GuardianHomeActivity)
                    setTextColor(Look.color(Look.MINT))
                    background = Look.dot(Look.MINT_TINT)
                    layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
                        .apply { rightMargin = dp(8) }
                })
                addView(TextView(this@GuardianHomeActivity).apply {
                    text = "오늘 감지 0건 · 지금 확인할 일은 없어요"
                    textSize = 13.5f
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    setTextColor(Look.color(Look.INK_MUTED))
                })
            })
            return@apply
        }

        val shown = today.take(4)
        shown.forEachIndexed { i, e ->
            if (i > 0) addView(divider())
            addView(record(e))
        }
        if (today.size > shown.size) {
            addView(divider())
            addView(TextView(this@GuardianHomeActivity).apply {
                text = "기록 ${today.size}건 모두 보기"
                textSize = 13.5f
                gravity = Gravity.CENTER
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(Look.color(Look.MINT))
                setPadding(0, dp(14), 0, dp(14))
                isClickable = true
                setOnClickListener { Home.open(this@GuardianHomeActivity, EventListActivity::class.java) }
            })
        }
    }

    private fun record(e: Family.Event) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(72)
        )
        isClickable = true
        setOnClickListener { open(e) }

        // 유형별 색 막대 — 설치 유도=빨강, 위험 링크=주황, 일반=파랑
        val bar = when {
            e.typeLabel == Family.KIND_APK -> Look.BAR_APK
            e.risk == "LOW" -> Look.UNKNOWN
            else -> Look.BAR_LINK
        }
        addView(View(this@GuardianHomeActivity).apply {
            background = Look.pill(this@GuardianHomeActivity, bar, 2)
            layoutParams = LinearLayout.LayoutParams(dp(4), dp(40))
                .apply { rightMargin = dp(14) }
        })
        addView(LinearLayout(this@GuardianHomeActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            addView(TextView(this@GuardianHomeActivity).apply {
                text = e.host.ifEmpty { e.typeLabel }
                textSize = 15f
                letterSpacing = -0.015f
                includeFontPadding = false
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                typeface = Look.bold(this@GuardianHomeActivity)
                setTextColor(Look.color(Look.INK))
            })
            addView(TextView(this@GuardianHomeActivity).apply {
                text = buildString {
                    e.at?.let { append(hhmm.format(it)); append(" · ") }
                    append(e.typeLabel)
                    if (e.blocked) append(" 차단")
                }
                textSize = 13f
                letterSpacing = -0.015f
                includeFontPadding = false
                maxLines = 1
                setTextColor(Look.color(Look.INK_MUTED))
                setPadding(0, dp(4), 0, 0)
            })
        })
        // 상태 칩 (피그마 Chip/State: #EEF1F5 · h24 · r999 · 12 Bold #525C6E)
        addView(TextView(this@GuardianHomeActivity).apply {
            text = when {
                e.done -> "확인"
                e.blocked -> "차단"
                e.risk == "HIGH" -> "위험"
                e.risk == "MEDIUM" -> "주의"
                else -> "안내"
            }
            textSize = 12f
            gravity = Gravity.CENTER
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@GuardianHomeActivity)
            setTextColor(Look.color(Look.INK_SOFT))
            background = Look.pill(this@GuardianHomeActivity, Look.LINE_SOFT, 999)
            setPadding(dp(10), 0, dp(10), 0)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(24)
            ).apply { rightMargin = dp(1) }
        })
        addView(ImageView(this@GuardianHomeActivity).apply {
            setImageResource(R.drawable.ic_home_chevron)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
        })
    }

    private fun divider() = View(this).apply {
        setBackgroundColor(Look.color(Look.LINE))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1
        )
    }

    /** 기록 한 줄 → 상세. 보호자 기록 화면(EventListActivity)과 동일한 화면 */
    private fun open(e: Family.Event) {
        startActivity(
            Intent(this, EventDetailActivity::class.java)
                .putExtra("id", e.id)
                .putExtra("risk", e.risk)
                .putExtra("type", e.typeLabel)
                .putExtra("host", e.host)
                .putExtra("reason", e.reason)
                .putExtra("who", e.who)
                .putExtra("blocked", e.blocked)
                .putExtra("done", e.done)
                .putExtra("atMs", e.at?.time ?: 0L)
                .putExtra("repeat", lastEvents.count { it.host.isNotEmpty() && it.host == e.host })
        )
    }

    /**
     * 유형별 막대 — 오늘 무엇이 몇 번이었나 (spec.md 5 · 위험 유형별 횟수).
     * DS 카드: #F5F7FA · r16 · 안쪽 여백 20.
     */
    private fun kinds(today: List<Family.Event>, yesterday: List<Family.Event>) =
        Home.card(this).apply {
            addView(LinearLayout(this@GuardianHomeActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(this@GuardianHomeActivity).apply {
                    text = "유형별 위험 감지"
                    textSize = 15f
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    typeface = Look.bold(this@GuardianHomeActivity)
                    setTextColor(Look.color(Look.INK))
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    )
                })
                addView(TextView(this@GuardianHomeActivity).apply {
                    text = "오늘 합계 ${today.size}건"
                    textSize = 12f
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    setTextColor(Look.color(Look.INK_MUTED))
                    setPadding(0, 0, dp(8), 0)
                })
                addView(TextView(this@GuardianHomeActivity).apply {
                    val all = today.all { it.blocked || it.done }
                    text = if (today.isEmpty()) "기록 없음" else if (all) "모두 경고함" else "확인 필요"
                    textSize = 12f
                    gravity = Gravity.CENTER
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    typeface = Look.bold(this@GuardianHomeActivity)
                    setTextColor(Look.color(Look.INK_SOFT))
                    background = Look.pill(this@GuardianHomeActivity, Look.LINE_SOFT, 999)
                    setPadding(dp(10), dp(4), dp(10), dp(4))
                })
            })

            addView(TextView(this@GuardianHomeActivity).apply {
                val diff = today.size - yesterday.size
                text = when {
                    yesterday.isEmpty() && today.isEmpty() -> "어제도 오늘도 조용했어요"
                    diff < 0 -> "어제 ${yesterday.size}건보다 ${-diff}건 줄었어요"
                    diff > 0 -> "어제 ${yesterday.size}건보다 ${diff}건 늘었어요"
                    else -> "어제와 같은 ${today.size}건이에요"
                }
                textSize = 13f
                letterSpacing = -0.015f
                includeFontPadding = false
                setTextColor(Look.color(Look.INK_MUTED))
                setPadding(0, dp(6), 0, 0)
            })

            // spec.md 5 · 위험 유형별 횟수 — 1. 위험 검색 2. 악성 도메인 3. APK 설치
            addView(chart(Family.KINDS.map { k -> today.count { it.typeLabel == k } }))
            addView(LinearLayout(this@GuardianHomeActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(10), 0, 0)
                Family.KINDS.forEach { name ->
                    addView(TextView(this@GuardianHomeActivity).apply {
                        text = name
                        textSize = 12f
                        gravity = Gravity.CENTER
                        letterSpacing = -0.015f
                        includeFontPadding = false
                        setTextColor(Look.color(Look.INK_SOFT))
                        layoutParams = LinearLayout.LayoutParams(
                            0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                        )
                    })
                }
            })
        }

    /**
     * 막대 셋 + 점선 평균선.
     *
     * 최댓값 = 50, 나머지는 그 비율로 축소. 점선은 세 값의 평균 높이.
     * 막대 색은 유형별 색(위험 검색=주황 · 악성 도메인=주황 · APK 설치=빨강) —
     * 설치 유도 빨강·링크 주황이라는 기록 목록 규칙과 동일.
     */
    private fun chart(values: List<Int>) = FrameLayout(this).apply {
        val colors = listOf(Look.BAR_LINK, Look.BAR_LINK, Look.BAR_APK)
        val top = values.max().coerceAtLeast(1)
        val full = 50f
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(66)
        ).apply { topMargin = dp(14) }

        addView(LinearLayout(this@GuardianHomeActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            values.forEachIndexed { i, v ->
                addView(LinearLayout(this@GuardianHomeActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
                    )
                    addView(TextView(this@GuardianHomeActivity).apply {
                        text = "${v}회"
                        textSize = 11f
                        gravity = Gravity.CENTER
                        letterSpacing = -0.01f
                        includeFontPadding = false
                        typeface = Look.bold(this@GuardianHomeActivity)
                        setTextColor(Look.color(if (v == 0) Look.INK_MUTED else Look.INK))
                        setPadding(0, 0, 0, dp(4))
                    })
                    if (v > 0) addView(View(this@GuardianHomeActivity).apply {
                        background = Look.pill(this@GuardianHomeActivity, colors[i], 4)
                        layoutParams = LinearLayout.LayoutParams(
                            dp(44), dp(full * v / top)
                        )
                    })
                })
            }
        })

        // 평균선 — 1px 점선(4,4) #8E97A6. 오른쪽 끝에 '평균' 표기
        val avg = values.sum().toFloat() / values.size
        addView(Dash(this@GuardianHomeActivity).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(2), Gravity.BOTTOM
            ).apply {
                bottomMargin = dp(full * avg / top)
                rightMargin = dp(30)
            }
        })
        addView(TextView(this@GuardianHomeActivity).apply {
            text = "평균"
            textSize = 9f
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_MUTED))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply {
                // 값이 전부 0이면 평균선이 맨 아래 → 글자 아래쪽 잘림 — 0 아래로 내려가지 않게 고정
                bottomMargin = (dp(full * avg / top) - dp(5)).coerceAtLeast(0)
            }
        })
    }

    /** 가로 점선 한 줄. 안드로이드에 점선 View 없음 → 직접 그리기 */
    private class Dash(ctx: Context) : View(ctx) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Look.color(Look.INK_MUTED)
            strokeWidth = Look.dp(ctx, 1).toFloat()
            pathEffect = DashPathEffect(
                floatArrayOf(Look.dp(ctx, 4).toFloat(), Look.dp(ctx, 4).toFloat()), 0f
            )
        }

        init {
            // 점선을 하드웨어 캔버스에서 무시하는 기기 존재 → 이 View만 소프트웨어 렌더링
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        }

        override fun onDraw(canvas: Canvas) {
            val y = height / 2f
            canvas.drawLine(0f, y, width.toFloat(), y, paint)
        }
    }

    /** 직접 발신 없음 — 전화 앱 열기만 */
    private fun dial() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        } catch (e: ActivityNotFoundException) {
            // 전화 앱 없는 기기(태블릿): 아무 동작 없음
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)

    private fun dp(v: Float) = Look.dp(this, v)
}
