package com.flyai.adalert

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 알림·허용 목록 (시안 13G) — 보호자가 받을 알림과, 재질의 없는 앱·사이트.
 *
 * 값은 전부 이 폰에만 저장(`guardian_alerts` · `allowlist` SharedPreferences).
 * 변경은 "알림 설정 저장" 눌러야 반영, 뒤로 가면 폐기 — 토글 하나 건드린 채 나갔을 때
 * 저장 여부 혼동 방지를 위해 한 버튼으로 통합.
 *
 * TODO: 허용 목록을 AdDetectService·판정에 반영 (현재는 표시·삭제까지만).
 * TODO: 알림 토글을 PushService의 알림 표시에 반영.
 */
class AlertSettingsActivity : Activity() {

    companion object {
        const val PREFS_ALERTS = "guardian_alerts"
        const val KEY_HIGH = "high_risk"
        const val KEY_REPEAT = "repeat_daily"

        const val PREFS_ALLOW = "allowlist"
        const val KEY_ITEMS = "items"
        /** 집합의 원소 한 줄: "이름<TAB>설명". 설명은 빈 값 가능 */
        private const val SEP = "\t"

        /** 시안 13G의 예시 세 줄. 미리보기(`--es screen alerts`) 전용 */
        private val SAMPLES = listOf(
            "news.wec.co.kr" to "뉴스 · 어머니가 자주 봄",
            "배달의민족" to "앱 · 결제 확인 제외",
            "kobis.or.kr" to "공식 사이트",
        )

        /** 허용 목록 읽기 (이름 → 설명). 집합이라 저장 순서 없음 → 이름순 반환 */
        fun allowed(ctx: Context): Map<String, String> =
            ctx.getSharedPreferences(PREFS_ALLOW, Context.MODE_PRIVATE)
                .getStringSet(KEY_ITEMS, emptySet()).orEmpty()
                .associate { it.substringBefore(SEP) to it.substringAfter(SEP, "") }
                .toSortedMap()
    }

    private var high = true
    private var repeat = true
    private val items = linkedMapOf<String, String>()
    private var preview = false

    private lateinit var allowCard: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_alert_settings)
        Insets.apply(this)

        val alerts = getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE)
        high = alerts.getBoolean(KEY_HIGH, true)
        repeat = alerts.getBoolean(KEY_REPEAT, true)
        items.putAll(allowed(this))

        // 개발 중 화면 확인용 — 빈 목록이면 시안의 예시로 채움. 저장은 없음
        val debug = applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        preview = debug && intent.getBooleanExtra("preview", false)
        if (preview && items.isEmpty()) items.putAll(SAMPLES)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }

        val body = findViewById<LinearLayout>(R.id.body)

        // ── 알림 ─────────────────────────────────────────────────────────────
        body.addView(Row.day(this, "알림"))
        body.addView(Row.card(this).apply {
            setPadding(dp(20), dp(6), dp(20), dp(6))
            addView(toggleRow("고위험 차단 알림", "즉시 알림", high) { high = it })
            addView(Row.divider(this@AlertSettingsActivity, 0))
            addView(toggleRow("반복 위험 앱 알림", "하루 1회 요약", repeat) { repeat = it })
        })

        // ── 항상 허용한 앱·사이트 ────────────────────────────────────────────
        body.addView(Row.day(this, "항상 허용한 앱·사이트"))
        allowCard = Row.card(this).apply { setPadding(dp(20), dp(8), dp(20), dp(8)) }
        body.addView(allowCard)
        paintAllow()

        // ── 저장 ─────────────────────────────────────────────────────────────
        findViewById<Button>(R.id.btn_save).apply {
            Look.mintShadow(this)
            setOnClickListener { save(); finish() }
        }
    }

    private fun save() {
        getSharedPreferences(PREFS_ALERTS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_HIGH, high)
            .putBoolean(KEY_REPEAT, repeat)
            .apply()
        // 미리보기의 예시 줄은 진짜 허용 아님 — 이 폰의 목록에 미저장
        if (!preview) getSharedPreferences(PREFS_ALLOW, Context.MODE_PRIVATE).edit()
            .putStringSet(KEY_ITEMS, items.map { (k, v) -> "$k$SEP$v" }.toSet())
            .apply()
    }

    /** 시안 13G 알림 줄: 제목 16 Bold · 설명 13.5 #525C6E, 오른쪽 토글 50×30 */
    private fun toggleRow(title: String, desc: String, on: Boolean, onChange: (Boolean) -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, dp(14))
            addView(titleDesc(title, 16f, desc, 13.5f))
            addView(Step.toggle(this@AlertSettingsActivity, on, onChange).apply {
                (layoutParams as LinearLayout.LayoutParams).leftMargin = dp(12)
            })
        }

    /**
     * 허용 목록 다시 그리기. 줄: 이름 15.5 Bold · 설명 13 #525C6E · 오른쪽 "해제" 13 Bold 파랑.
     * 빈 목록은 안내 두 줄 — 목록은 위험 기록 쪽에서 채워지므로 여기에 추가 버튼 없음.
     */
    private fun paintAllow() {
        allowCard.removeAllViews()
        if (items.isEmpty()) {
            allowCard.addView(TextView(this).apply {
                text = "아직 허용한 곳이 없어요\n위험 기록에서 '항상 허용'을 누르면 여기에 모여요"
                textSize = 13.5f
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.4f)
                includeFontPadding = false
                gravity = Gravity.CENTER
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(18), 0, dp(18))
            })
            return
        }
        items.entries.forEachIndexed { i, (name, desc) ->
            if (i > 0) allowCard.addView(Row.divider(this, 0))
            allowCard.addView(LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, dp(12))
                addView(titleDesc(name, 15.5f, desc.ifEmpty { null }, 13f))
                addView(TextView(this@AlertSettingsActivity).apply {
                    text = "해제"
                    textSize = 13f
                    letterSpacing = -0.015f
                    includeFontPadding = false
                    typeface = Look.bold(this@AlertSettingsActivity)
                    setTextColor(Look.color(Look.BRAND_INK))
                    // 글자는 13이지만 누르는 자리는 넉넉히 — 시안의 44 터치 영역 규칙
                    setPadding(dp(12), dp(12), 0, dp(12))
                    isClickable = true
                    setOnClickListener { items.remove(name); paintAllow() }
                })
            })
        }
    }

    /** 제목 + (있으면) 설명 한 덩이. 남은 너비 전체 사용 */
    private fun titleDesc(title: String, titleSize: Float, desc: String?, descSize: Float): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(this@AlertSettingsActivity).apply {
                text = title
                textSize = titleSize
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@AlertSettingsActivity)
                setTextColor(Look.color(Look.INK))
            })
            if (desc != null) addView(TextView(this@AlertSettingsActivity).apply {
                text = desc
                textSize = descSize
                letterSpacing = -0.015f
                setLineSpacing(0f, 1.4f)
                includeFontPadding = false
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(3), 0, 0)
            })
        }

    private fun dp(v: Int) = Look.dp(this, v)
}
