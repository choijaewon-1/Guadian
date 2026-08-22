package com.flyai.adalert

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 어르신 홈 (피그마 E01 조용한 날 · H1 확인할 일이 있는 날) — 이 폰 사용자가 매일 보는 화면.
 *
 * 화면 한가운데는 상태 카드 한 장. 어르신에게 필요한 것은 목록·숫자가 아니라
 * "괜찮다"는 확인, 아닐 때만 무엇이 있었는지 확인.
 *  - 조용한 날(E01): 회색 카드 · 파란 체크 · "오늘은 조용했어요".
 *  - 확인할 일이 있는 날(H1): 파란 카드 · 큰 숫자 하나 · 한 문장.
 * 그 아래 큰 버튼 둘(이번 주 보호 기록 · 자녀에게 연락)과 '오늘의 보호' 카드 — 둘 다 같은 뼈대.
 *
 * 숫자는 오늘 기록에서 집계 — 지어낸 값 아님 ([SeniorStats]).
 *
 * 피그마 값: 상태 카드 342×196 · r20 · 여백 24 (E01 #F5F7FA · 체크 44 · 26 Bold / 16 Regular ·
 * H1 #1F63E0 · 15 Bold / 44 Bold / 16 Regular) · 버튼 66 · r14 · 19 Bold ·
 * '오늘의 보호' 카드 #F5F7FA · r18 · 여백 22/20 · 지표 14 Regular + 22 Bold.
 */
class SeniorHomeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        Insets.apply(this)

        header()
        SeniorSummaryActivity.tabs(this, 0)
    }

    override fun onResume() {
        super.onResume()
        draw(SeniorStats.Tally(0, 0))
        Family.loadEvents(100) { all ->
            val today = SeniorStats.tally(all, SeniorStats.todayStart())
            runOnUiThread { draw(today) }
        }
    }

    /** 위쪽 — 워드마크, "OO님과 연결됨" 한 줄, 도움말, 오른쪽 이니셜 (피그마 E01: 13.5 Bold #8E97A6 · 원 40) */
    private fun header() {
        val header = findViewById<LinearLayout>(R.id.header)
        header.removeAllViews()

        val linked = TextView(this).apply {
            text = "가족과 연결됨"
            textSize = 13.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@SeniorHomeActivity)
            setTextColor(Look.color(Look.INK_MUTED))
            setPadding(0, dp(4), 0, 0)
        }
        val avatar = Home.avatar(this, "")

        header.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(12))
            addView(LinearLayout(this@SeniorHomeActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
                addView(Home.wordmark(this@SeniorHomeActivity))
                addView(linked)
            })
            // 도움말(권한 안내) — 피그마에 없으나 보호 재활성화 경로라 유지
            addView(TextView(this@SeniorHomeActivity).apply {
                text = "?"
                textSize = 15f
                gravity = Gravity.CENTER
                includeFontPadding = false
                typeface = Look.bold(this@SeniorHomeActivity)
                setTextColor(Look.color(Look.INK_MUTED))
                background = Look.dot(Look.LINE_SOFT)
                layoutParams = LinearLayout.LayoutParams(dp(32), dp(32))
                    .apply { rightMargin = dp(10) }
                isClickable = true
                setOnClickListener { Home.open(this@SeniorHomeActivity, PermissionActivity::class.java) }
            })
            addView(avatar)
        })

        Family.profiles { all ->
            val name = all.firstOrNull { !it.isSenior }?.name
            val me = Family.current(this)?.name ?: all.firstOrNull { it.isSenior }?.name
            runOnUiThread {
                linked.text = if (name != null) "${name}님과 연결됨" else "가족과 연결되지 않음"
                avatar.text = me?.take(1) ?: ""
            }
        }
    }

    /** 가운데 상태 카드, 큰 버튼 둘, 오늘의 보호 */
    private fun draw(today: SeniorStats.Tally) {
        val body = findViewById<LinearLayout>(R.id.body)
        body.removeAllViews()

        val guarding = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true

        body.addView(statusCard(today.total, guarding))
        body.addView(Look.seniorButton(this, "이번 주 보호 기록 보기") {
            Home.open(this, SeniorSummaryActivity::class.java)
        }.apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(12) })
        body.addView(Home.secondary(this, "자녀에게 연락하기", senior = true) { dial() }
            .apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = dp(32) })
        body.addView(today(SeniorStats.adsToday(this), today.total))
    }

    /**
     * 상태 카드 (342×196 · r20 · 여백 24). 뼈대는 하나 — [그림 또는 작은 제목] → 큰 글 → 한 문장.
     *  - 조용한 날(E01): 회색 바탕 · 파란 체크 44 · "오늘은 조용했어요" 26 Bold · 16 Regular.
     *  - 확인할 일이 있는 날(H1): 파란 바탕 · 15 Bold 작은 제목 · "N건" 44 Bold · 16 Regular.
     *  - 보호가 꺼진 날: 회색 뼈대에 켜 달라는 문구만 교체 (체크 제외 — 안심 상태 아님).
     */
    private fun statusCard(total: Int, guarding: Boolean): LinearLayout {
        val risky = guarding && total > 0
        val ink = if (risky) Look.ON_MINT else Look.INK
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = Look.pill(this@SeniorHomeActivity, if (risky) Look.MINT else Look.CARD, 20)
            setPadding(dp(24), dp(24), dp(24), dp(24))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8); bottomMargin = dp(24) }

            if (risky) addView(TextView(this@SeniorHomeActivity).apply {
                text = "오늘 확인할 일이 있어요"
                textSize = 15f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@SeniorHomeActivity)
                setTextColor(Look.color(ink))
            })
            else if (guarding) addView(ImageView(this@SeniorHomeActivity).apply {
                setImageResource(R.drawable.ic_success_44)
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            })
            addView(TextView(this@SeniorHomeActivity).apply {
                text = when {
                    risky -> "${total}건"
                    guarding -> "오늘은 조용했어요"
                    else -> "보호가 꺼져 있어요"
                }
                textSize = if (risky) 44f else 26f
                letterSpacing = -0.015f
                includeFontPadding = false
                setLineSpacing(0f, if (risky) 1.1f else 1.32f)
                typeface = Look.bold(this@SeniorHomeActivity)
                setTextColor(Look.color(ink))
                setPadding(0, dp(if (risky) 6 else 18), 0, 0)
            })
            addView(TextView(this@SeniorHomeActivity).apply {
                text = when {
                    risky -> "위험한 곳으로 갈 뻔한 일을\n가디안이 되돌렸어요"
                    guarding -> "위험한 일이 하나도 없었어요"
                    else -> "‘내 정보’에서 보호를 다시 켜 주세요"
                }
                textSize = 16f
                letterSpacing = -0.015f
                includeFontPadding = false
                setLineSpacing(0f, 1.5f)
                setTextColor(Look.color(if (risky) ink else Look.INK_SOFT))
                setPadding(0, dp(if (risky) 12 else 6), 0, 0)
            })
        }
    }

    /**
     * '오늘의 보호' 카드 (피그마 E01·H1: #F5F7FA · r18 · 제목 15 Bold #525C6E · 지표 14 Regular + 22 Bold).
     * 광고 표시는 이 폰의 카운터, 막아준 일은 오늘 기록 수.
     */
    private fun today(ads: Int, blocked: Int) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Look.pill(this@SeniorHomeActivity, Look.CARD, 18)
        setPadding(dp(22), dp(20), dp(22), dp(20))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(TextView(this@SeniorHomeActivity).apply {
            text = "오늘의 보호"
            textSize = 15f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@SeniorHomeActivity)
            setTextColor(Look.color(Look.INK_SOFT))
        })
        addView(LinearLayout(this@SeniorHomeActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(14), 0, 0)
            addView(stat("광고 표시", "${ads}번"))
            addView(stat("막아준 일", "${blocked}번"))
        })
    }

    /** 지표 한 칸 — 라벨 14 Regular #525C6E 위에 값 22 Bold #0D1220 */
    private fun stat(label: String, value: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        addView(TextView(this@SeniorHomeActivity).apply {
            text = label
            textSize = 14f
            letterSpacing = -0.015f
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_SOFT))
        })
        addView(TextView(this@SeniorHomeActivity).apply {
            text = value
            textSize = 22f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@SeniorHomeActivity)
            setTextColor(Look.color(Look.INK))
            setPadding(0, dp(2), 0, 0)
        })
    }

    /** 전화 직접 걸기 없음 — 전화 앱만 열기 (보호자 홈과 같은 경로) */
    private fun dial() {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        } catch (e: ActivityNotFoundException) {
            // 전화 앱 없는 기기(태블릿)는 아무 동작 없음
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
