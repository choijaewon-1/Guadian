package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 보호 설정 확인 (피그마 S01 · 1084:388) — **어르신 폰**의 첫 화면.
 *
 * 보호자가 네 걸음으로 정해 둔 것을 여기서 확인만. 어르신이 할 일은 읽고 넘기기뿐 —
 * 고를 것도 적을 것도 없음.
 *
 * 어르신 화면은 글자가 한 단계 큼 — 제목 26, 줄 18/15, 버튼 66. 카드 줄마다
 * 파란 체크(28), 구분선 없음.
 */
class SeniorSetupActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "보호 설정 확인",
            step = "",
            heading = "휴대폰 보호 설정이\n준비되어 있어요",
            sub = "자녀분이 미리 정해둔 내용이에요.",
            notice = "보호자는 위험 등급·결과·시각만 볼 수 있어요",
            button = "다음으로",
            eyebrow = "가족이 준비했어요",
        ) { startActivity(Intent(this, ConsentActivity::class.java)) }

        Step.senior(this)

        val card = Step.card(this, senior = true)
        card.addView(
            Step.row(
                this, R.drawable.ic_step_check, "", Look.MINT, Look.ON_MINT,
                "위험한 설치는 자동 차단", "앱이 몰래 깔리지 않아요", senior = true
            )
        )
        card.addView(
            Step.row(
                this, R.drawable.ic_step_check, "", Look.MINT, Look.ON_MINT,
                "의심 링크는 먼저 확인", "이동하기 전에 물어봐요", senior = true
            )
        )
        card.addView(
            Step.row(
                this, R.drawable.ic_step_check, "", Look.MINT, Look.ON_MINT,
                "큰 글씨와 쉬운 안내", "보기 편하게 보여드려요", senior = true
            )
        )
        findViewById<LinearLayout>(R.id.body).addView(card)

        // 준비한 사람을 이름으로 표시 — "가족"보다 "아들 김민수"가 더 안심
        Family.profiles { all ->
            val name = all.firstOrNull { !it.isSenior }?.name
            if (name != null) runOnUiThread {
                findViewById<TextView>(R.id.text_eyebrow).text = "${name}님이 준비했어요"
                findViewById<TextView>(R.id.text_notice).text =
                    "보호자(${name} 님)는 위험 등급·결과·시각만 볼 수 있어요."
            }
        }
    }
}
