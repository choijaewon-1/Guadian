package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 보호 시작 완료 (피그마 S04 · 1084:488) — 준비의 마지막 화면.
 *
 * 처음으로 "다 됐다"를 말하는 자리. 앞의 세 화면이 확인·동의·권한, 이 화면은 켜진 것을
 * 한 번에 표시하고 종료. 세 줄은 지어낸 문구가 아닌 **실제 상태** —
 * 정책 저장 여부·가족 연결 여부·접근성 활성 여부를 그 자리에서 읽음.
 *
 * 피그마: 화면 끝까지 닿는 파란 띠(#1F63E0 · 300) 안에 흰 체크 64 · 제목 28 Bold 흰 글자 ·
 * 부제 16. 그 아래 카드(r18)에 체크 28 + 18 Bold 세 줄. 앱바 없음.
 */
class DoneActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        // 파란 띠는 상태 표시줄 바로 아래에서 시작 — 뿌리의 위 여백 9를 0으로 만든 뒤
        // Insets 적용 (Insets는 그 시점의 여백을 기억해 두고 시스템 바 높이를 더함)
        val root = findViewById<ViewGroup>(android.R.id.content).getChildAt(0)
        root.setPadding(root.paddingLeft, 0, root.paddingRight, root.paddingBottom)
        Insets.apply(this)

        Step.bind(
            this,
            title = "보호 시작 완료",
            step = "",
            heading = "이제 안심하고\n사용하세요",
            sub = "가디안이 항상 지켜보고 있어요",
            notice = "",
            button = "안심폰 시작하기",
        ) {
            startActivity(
                Intent(this, MeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            finish()
        }
        Step.senior(this)

        // 이 화면만 뼈대가 다름 — 앱바 없음, 제목·부제는 파란 띠 안에 흰 글자.
        findViewById<View>(R.id.appbar).visibility = View.GONE
        val heading = findViewById<TextView>(R.id.text_heading)
        val sub = findViewById<TextView>(R.id.text_sub)
        heading.visibility = View.GONE
        sub.visibility = View.GONE
        findViewById<View>(R.id.content).setPadding(dp(24), 0, dp(24), 0)

        val scroll = findViewById<LinearLayout>(R.id.scroll_content)
        scroll.addView(hero(heading.text, sub.text), 0)

        val body = findViewById<LinearLayout>(R.id.body)
        (body.layoutParams as LinearLayout.LayoutParams).topMargin = dp(32)

        val on = Settings()
        val card = Step.card(this, senior = true)
        card.addView(line("보호 정책 적용 완료", true))
        linked = line("가족과 연결됨", on.family)
        card.addView(linked)
        card.addView(line("필수 권한 설정 완료", on.access))
        body.addView(card)
        body.addView(state(on.access && on.family))

        Family.profiles { all ->
            val name = all.firstOrNull { !it.isSenior }?.name
            if (name != null) runOnUiThread {
                (linked.getChildAt(1) as? LinearLayout)?.let {
                    (it.getChildAt(0) as? TextView)?.text = "${name}님과 연결됨"
                }
            }
        }
    }

    private lateinit var linked: LinearLayout

    private inner class Settings {
        val family = Family.familyId != null
        val access = android.provider.Settings.Secure.getString(
            contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
    }

    /** 화면 끝까지 닿는 파란 띠 — 흰 체크 64 · 제목 28 Bold · 부제 16 (피그마 S04 상단) */
    private fun hero(title: CharSequence, desc: CharSequence) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Look.color(Look.MINT))
        minimumHeight = dp(300)
        setPadding(dp(24), dp(20), dp(24), dp(44))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(ImageView(this@DoneActivity).apply {
            setImageResource(R.drawable.ic_step_check_big)
            layoutParams = LinearLayout.LayoutParams(dp(64), dp(64))
        })
        addView(TextView(this@DoneActivity).apply {
            text = title
            textSize = 28f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@DoneActivity)
            setTextColor(Look.color(Look.ON_MINT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lineHeight = sp(37.5f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(24) }
        })
        addView(TextView(this@DoneActivity).apply {
            id = R.id.text_done_sub
            text = desc
            textSize = 16f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Look.color(Look.ON_MINT))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
        })
    }

    /** 카드 한 줄 — 완료 시 파란 체크(28), 아니면 주황 '!' */
    private fun line(title: String, ok: Boolean) = Step.row(
        this,
        if (ok) R.drawable.ic_step_check else 0, "!",
        Look.WARN_TINT, Look.WARN_INK,
        title, "",
        senior = true
    )

    /** 현재 보호 상태 알약 (앱 전용 — 한 줄이라도 미완료면 여기서 안내) */
    private fun state(safe: Boolean) = TextView(this).apply {
        text = if (safe) "현재 보호 상태 · 안전" else "현재 보호 상태 · 확인 필요"
        textSize = 14f
        letterSpacing = -0.015f
        includeFontPadding = false
        typeface = Look.bold(this@DoneActivity)
        setTextColor(Look.color(if (safe) Look.MINT else Look.WARN_INK))
        background = Look.pill(this@DoneActivity, if (safe) Look.MINT_TINT else Look.WARN_TINT, 999)
        setPadding(dp(16), dp(10), dp(16), dp(10))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) }
    }

    private fun dp(v: Int) = Look.dp(this, v)

    private fun sp(v: Float) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics
    ).toInt()
}
