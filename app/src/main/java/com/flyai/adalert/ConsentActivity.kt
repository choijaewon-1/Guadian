package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 연결 동의 (피그마 S02 · 1084:421) — 어르신이 실제로 "예"라고 답하는 유일한 화면.
 *
 * 앞뒤 화면이 다 설명이라면 여기는 **결정**. 좋은 점(연결 시 도움)과
 * 보지 않는 것(통화·문자·사진)을 한 화면에 나란히 배치. 하나만 보여 주면
 * 설득이지 동의가 아님.
 *
 * 피그마: 파란 카드(#E8F0FF r18 · 17 Bold #1F63E0 + 체크 22 목록) 위,
 * 회색 카드(#F5F7FA · 17 Bold #525C6E + 눈 가림 22 목록) 아래. 버튼 아래 안내 한 줄.
 */
class ConsentActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "연결 동의",
            step = "",
            heading = "가족과 연결하고\n보호 설정을 적용할까요?",
            sub = "",
            notice = "언제든 연결을 해제하거나\n설정을 바꿀 수 있어요",
            button = "동의하고 설정 적용하기",
        ) { startActivity(Intent(this, PermissionActivity::class.java)) }
        Step.senior(this)

        val body = findViewById<LinearLayout>(R.id.body)
        body.addView(
            box(
                Look.MINT_TINT, "연결하면 도움을 받을 수 있어요", Look.MINT,
                R.drawable.ic_step_check_20, Look.INK,
                listOf("위험할 때 자녀에게 바로 알려요", "막아준 일을 함께 확인해요")
            )
        )
        body.addView(Step.gap(this, 16))
        body.addView(
            box(
                Look.CARD, "공유하지 않는 정보", Look.INK_SOFT,
                R.drawable.ic_step_eyeoff, Look.INK_SOFT,
                listOf("통화·문자 내용", "사진과 연락처")
            )
        )

        Family.profiles { all ->
            val name = all.firstOrNull { !it.isSenior }?.name
            if (name != null) runOnUiThread {
                findViewById<TextView>(R.id.text_heading).text =
                    "${name}님과 연결하고\n보호 설정을 적용할까요?"
            }
        }
    }

    /** 제목 한 줄 + 아이콘 목록 카드 (피그마 S02: r18 · 안쪽 20 · 제목 17 Bold · 글 15.5, 줄 사이 36) */
    private fun box(
        fill: String, title: String, titleInk: String,
        icon: Int, ink: String, items: List<String>,
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Look.box(this@ConsentActivity, fill, null, 18)
        setPadding(dp(20), dp(20), dp(20), dp(15))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(TextView(this@ConsentActivity).apply {
            text = title
            textSize = 17f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@ConsentActivity)
            setTextColor(Look.color(titleInk))
            setPadding(0, 0, 0, dp(9))
        })
        items.forEach {
            addView(
                Step.line(this@ConsentActivity, icon, it, ink, iconSize = 22, textSize = 15.5f)
                    .apply { setPadding(0, dp(7), 0, dp(7)) }
            )
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
