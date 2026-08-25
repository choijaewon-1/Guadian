package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 연결 완료 (피그마 v2 · P06 · 1349:114) — 보호자 쪽 준비의 마지막 화면.
 *
 * 어르신 폰이 코드를 넣고 들어온 순간에만 열린다([InviteActivity.check]). 앱바도 진행 바도
 * 없이 가운데 정렬 한 덩어리 — 체크 76 · 제목 26 Bold · 부제 16 · 상태 알약 · 홈으로 가는 버튼.
 *
 * 알약의 「안전」은 지어낸 값이 아니라 지금 상태다 — 가족이 연결됐고 준비한 설정이
 * 저장됐으면 안전, 하나라도 비면 「확인 필요」.
 */
class LinkedActivity : Activity() {

    companion object {
        const val EXTRA_NAME = "name"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "",
            step = "",
            heading = "",
            sub = "",
            notice = "",
            button = "보호자 홈으로 가기",
        ) {
            startActivity(
                Intent(this, GuardianHomeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            finish()
        }

        // 시안에 앱바·진행 바·제목 슬롯이 없다 — 뼈대만 빌려 쓰고 전부 감춘다
        findViewById<View>(R.id.appbar).visibility = View.GONE
        findViewById<View>(R.id.progress).visibility = View.GONE
        findViewById<View>(R.id.text_heading).visibility = View.GONE
        findViewById<View>(R.id.text_sub).visibility = View.GONE
        findViewById<View>(R.id.content).setPadding(dp(24), 0, dp(24), 0)

        val name = intent.getStringExtra(EXTRA_NAME)?.takeIf { it.isNotBlank() } ?: "가족"
        val body = findViewById<LinearLayout>(R.id.body)
        (body.layoutParams as LinearLayout.LayoutParams).topMargin = dp(188)   // 시안 체크 y=232
        body.gravity = Gravity.CENTER_HORIZONTAL

        body.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_p06_success)
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(76))
        })

        body.addView(TextView(this).apply {
            text = "${name}님과 연결되었어요"
            textSize = 26f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@LinkedActivity)
            setTextColor(Look.color(Look.INK))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lineHeight = sp(34f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(30) }        // 시안: 체크 끝 308 → 제목 338
        })

        body.addView(TextView(this).apply {
            text = "준비한 보호 설정이 적용되었어요"
            textSize = 16f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_SOFT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lineHeight = sp(23f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }        // 시안: 제목 끝 372 → 부제 382
        })

        val safe = Family.familyId != null
        body.addView(TextView(this).apply {
            text = if (safe) "현재 보호 상태 · 안전" else "현재 보호 상태 · 확인 필요"
            textSize = 14f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@LinkedActivity)
            setTextColor(Look.color(if (safe) Look.MINT else Look.WARN_INK))
            background = Look.pill(
                this@LinkedActivity, if (safe) Look.MINT_TINT else Look.WARN_TINT, 17
            )
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(34)
            ).apply { topMargin = dp(22) }        // 시안: 부제 끝 405 → 알약 427
        })

        // 이름을 넘겨받지 못한 채 열렸을 때(재진입 등)를 위한 보정
        if (intent.getStringExtra(EXTRA_NAME).isNullOrBlank()) Family.profiles { all ->
            val senior = all.firstOrNull { it.isSenior }?.name
            if (senior != null) runOnUiThread {
                (body.getChildAt(1) as TextView).text = "${senior}님과 연결되었어요"
            }
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)

    private fun sp(v: Float) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics
    ).toInt()
}
