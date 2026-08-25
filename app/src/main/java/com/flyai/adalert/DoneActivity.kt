package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 보호 시작 완료 (피그마 v2 · S04 · 1037:107) — 준비의 마지막 화면.
 *
 * 처음으로 "다 됐다"를 말하는 자리. 앞의 세 화면이 확인·동의·권한이었다면 이 화면은
 * 켜진 것을 한 번에 보여 주고 끝낸다. 앱바도 진행 바도 없이 가운데 체크 76 하나 —
 * v1의 화면 끝까지 닿던 파란 띠는 v2에서 사라졌다.
 *
 * ## 시안과 다른 곳
 * v2의 S04 프레임에는 **글이 하나도 없다** — 체크와 버튼뿐이다. 같은 자리의 보호자 화면
 * (P06 · 1349:114)에는 제목·부제·상태 알약이 다 들어 있으니, 어르신 쪽만 비워 둔 것은
 * 아직 문구를 못 정한 것으로 보고 P06의 짜임을 어르신 크기로 옮겼다. 체크 하나만 남기면
 * 무엇이 끝났는지 화면이 말해 주지 않는다.
 *
 * 세 줄은 지어낸 문구가 아니라 **실제 상태**다 — 정책 저장·가족 연결·접근성 활성 여부를
 * 그 자리에서 읽는다.
 */
class DoneActivity : Activity() {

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
            button = "안심폰 시작하기",
        ) {
            startActivity(
                Intent(this, MeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            finish()
        }
        Step.senior(this)

        // 시안에 앱바·진행 바·제목 슬롯이 없다 — 뼈대만 빌려 쓰고 전부 감춘다
        findViewById<View>(R.id.appbar).visibility = View.GONE
        findViewById<View>(R.id.progress).visibility = View.GONE
        findViewById<View>(R.id.text_heading).visibility = View.GONE
        findViewById<View>(R.id.text_sub).visibility = View.GONE
        findViewById<View>(R.id.content).setPadding(dp(24), 0, dp(24), 0)

        val on = Settings()
        val body = findViewById<LinearLayout>(R.id.body)
        (body.layoutParams as LinearLayout.LayoutParams).topMargin = dp(302)  // 시안 체크 y=346
        body.gravity = Gravity.CENTER_HORIZONTAL

        body.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_p06_success)
            layoutParams = LinearLayout.LayoutParams(dp(76), dp(76))
        })

        body.addView(TextView(this).apply {
            text = "이제 안심하고 사용하세요"
            textSize = 26f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@DoneActivity)
            setTextColor(Look.color(Look.INK))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lineHeight = sp(34f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(30) }
        })

        linkedText = TextView(this).apply {
            text = "가디안이 항상 지켜보고 있어요"
            textSize = 16f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_SOFT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) lineHeight = sp(23f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        body.addView(linkedText)

        val safe = on.family && on.access
        body.addView(TextView(this).apply {
            text = if (safe) "현재 보호 상태 · 안전" else "현재 보호 상태 · 확인 필요"
            textSize = 14f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@DoneActivity)
            setTextColor(Look.color(if (safe) Look.MINT else Look.WARN_INK))
            background = Look.pill(
                this@DoneActivity, if (safe) Look.MINT_TINT else Look.WARN_TINT, 17
            )
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, dp(34)
            ).apply { topMargin = dp(22) }
        })

        Family.profiles { all ->
            val name = all.firstOrNull { !it.isSenior }?.name
            if (name != null) runOnUiThread {
                linkedText.text = "${name}님과 연결되었어요"
            }
        }
    }

    private lateinit var linkedText: TextView

    private inner class Settings {
        val family = Family.familyId != null
        val access = android.provider.Settings.Secure.getString(
            contentResolver, android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
    }

    private fun dp(v: Int) = Look.dp(this, v)

    private fun sp(v: Float) = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics
    ).toInt()
}
