package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 보호 대상자 설정 (피그마 P01 · 1084:108) — 보호자가 먼저 걷는 네 걸음의 첫 화면.
 *
 * ## 연결보다 설정이 먼저인 이유
 * 어르신 폰에서 할 일 최소화. 보호자가 위험 대응·알림 범위·큰 글씨까지 미리 정해 두면
 * 어르신 쪽은 **확인·동의만**. 이 화면은 앞으로 정할 것 세 줄 미리보기.
 *
 * 피그마 P01의 카드 줄에는 아이콘 없음 — 제목 16.5 Bold + 설명 13.5 Regular,
 * 줄 사이 1px #E6E9EE 선뿐.
 */
class SetupActivity : Activity() {

    private class Item(val title: String, val desc: String)

    private val items = listOf(
        // 첫 줄 설명은 피그마('막을지 알릴지 정해요')가 아닌 앱 문구 —
        // spec.md대로 보호 방식은 선택이 아닌 고정.
        Item("위험 대응 방식", "고위험은 자동 차단, 중위험은 확인"),
        Item("보호자 알림 범위", "어떤 상황에서 알림을 받을지 정해요"),
        Item("쉬운 화면 설정", "큰 글씨와 단순한 안내를 켜요"),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup)
        Insets.apply(this)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        Step.progress(this, "1/4")

        val list = findViewById<LinearLayout>(R.id.box_list)
        items.forEachIndexed { i, it ->
            if (i > 0) list.addView(Step.divider(this))
            list.addView(Step.row(this, 0, "", Look.CARD, Look.INK, it.title, it.desc, dot = false))
        }

        // 어르신 이름을 알면 "어머니" → 실제 이름
        Family.profiles { all ->
            val name = all.firstOrNull { it.isSenior }?.name
            if (name != null) runOnUiThread {
                findViewById<TextView>(R.id.text_heading).text = "${name}의 안심폰을\n간단하게 준비해요"
                findViewById<TextView>(R.id.text_notice).text =
                    "설정은 나중에 언제든 바꿀 수 있어요.\n${name} 휴대폰에서도 확인할 수 있어요."
            }
        }

        findViewById<Button>(R.id.btn_next).setOnClickListener {
            startActivity(Intent(this, NotifyActivity::class.java))
        }
    }
}
