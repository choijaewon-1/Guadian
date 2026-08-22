package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 정보 공유 동의 (피그마 P04 · 1084:232).
 *
 * 이 앱에서 가장 중요한 약속을 적어 둔 곳. 부모의 휴대폰에 들어가는 앱이니
 * **무엇을 보지 않는지**를 먼저 분명히. 기록에 남는 것은 등급·유형·호스트·시각뿐
 * ([Family.logEvent]), 화면 내용·사진·검색어는 어디에도 저장 없음.
 *
 * 피그마: 파란 구역 이름 + 체크 아이콘 목록(공유함) / 회색 구역 이름(눈 가림 아이콘) +
 * 회색 아이콘 목록(공유하지 않음). 둘 다 #F5F7FA r16 카드, 글 14.5 Regular.
 */
class ShareActivity : Activity() {

    private var agreed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "정보 공유 동의",
            step = "3/4",
            heading = "어머니께 설명할\n정보 범위를 확인해요",
            sub = "연결 전에 무엇이 공유되고 무엇이 공유되지 않는지 함께 확인해요.",
            notice = "",
            button = "연결 링크 만들기",
        ) {
            if (!agreed) {
                findViewById<TextView>(R.id.text_sub).text = "위 내용을 확인했다고 표시해 주세요."
            } else startActivity(Intent(this, InviteActivity::class.java))
        }

        val body = findViewById<LinearLayout>(R.id.body)

        body.addView(Step.label(this, "공유하는 안전 정보", Look.MINT))
        body.addView(Step.card(this).apply {
            setPadding(dp(20), dp(15), dp(20), dp(15))
            listOf("위험 광고·사이트 감지 기록", "차단하거나 되돌린 횟수", "주간 안전 요약").forEach {
                addView(Step.line(this@ShareActivity, R.drawable.ic_step_check_20, it))
            }
        })

        body.addView(Step.gap(this))
        body.addView(Step.label(this, "공유하지 않는 개인 정보", icon = R.drawable.ic_step_eyeoff))
        body.addView(Step.card(this).apply {
            setPadding(dp(20), dp(15), dp(20), dp(15))
            addView(Step.line(this@ShareActivity, R.drawable.ic_step_message, "통화·문자 내용", Look.INK_SOFT))
            addView(Step.line(this@ShareActivity, R.drawable.ic_step_image, "사진과 연락처", Look.INK_SOFT))
            addView(Step.line(this@ShareActivity, R.drawable.ic_step_search, "앱 사용 시간과 검색어", Look.INK_SOFT))
        })

        body.addView(Step.gap(this, 12))
        body.addView(agreeBox())

        Family.profiles { all ->
            val name = all.firstOrNull { it.isSenior }?.name
            if (name != null) runOnUiThread {
                findViewById<TextView>(R.id.text_heading).text = "${name}께 설명할\n정보 범위를 확인해요"
                agreeLabel.text = "${name}께 내용을 설명하고 사전 동의를 받았어요"
            }
        }
    }

    private lateinit var agreeLabel: TextView

    /** 확인 줄 — 눌러야 다음 진행 가능. 클릭 시 빈 동그라미 → 파란 체크 */
    private fun agreeBox() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(20), dp(16), dp(20), dp(16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        isClickable = true

        val check = ImageView(this@ShareActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                .apply { rightMargin = dp(12) }
        }
        agreeLabel = TextView(this@ShareActivity).apply {
            text = "어머니께 내용을 설명하고 사전 동의를 받았어요"
            textSize = 14.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            setLineSpacing(dp(3).toFloat(), 1f)
            typeface = Look.bold(this@ShareActivity)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        addView(check)
        addView(agreeLabel)

        fun paint() {
            // 누른 줄은 연한 파랑(#E8F0FF)에 파란 글자, 안 누른 줄은 카드색에 회색 글자
            background = Look.box(
                this@ShareActivity, if (agreed) Look.MINT_TINT else Look.CARD, null, 16
            )
            check.setImageResource(
                if (agreed) R.drawable.ic_step_check_20 else R.drawable.ic_step_circle
            )
            agreeLabel.setTextColor(Look.color(if (agreed) Look.MINT else Look.INK_SOFT))
        }
        paint()
        setOnClickListener { agreed = !agreed; paint() }
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
