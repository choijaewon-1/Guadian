package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.LinearLayout

/**
 * 알림과 접근성 (피그마 P03 · 1084:184).
 *
 * 피그마: '알림'·'접근성' 두 구역 카드. 고위험 즉시 알림은 가족 설정에 저장 → 어르신 폰이
 * 그대로 따름([Family.Settings]). 접근성 쪽 둘(큰 글씨·소리)은 아직 화면만 존재 —
 * 켜 두면 뭔가 달라지는 것처럼 보이므로 지금은 꺼진 채 유지.
 */
class NotifyActivity : Activity() {

    /**
     * 미구현 스위치 클릭 시. 켜지는 척 없이 그 자리에서 안내 —
     * 화면에 "(준비 중)"을 붙여 두면 시안에 없는 글자가 늘 붙어 있게 됨.
     */
    private fun soon() {
        findViewById<android.widget.TextView>(R.id.text_sub).text =
            "이 기능은 아직 준비 중이에요. 다음 업데이트에서 켤 수 있어요."
    }

    private var high = true      // 고위험 즉시 알림 — 항상 켜짐(끄기 불가)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "알림과 접근성",
            step = "2/4",
            heading = "꼭 필요한 알림과\n쉬운 화면을 선택해요",
            sub = "개인 이용 기록이 아닌 안전 정보만 공유해요",
            notice = "화면 내용·사진·메시지·비밀번호는 보호자에게 공유되지 않아요",
            button = "설정 저장하고 계속",
        ) {
            startActivity(Intent(this, ShareActivity::class.java))
        }

        val body = findViewById<LinearLayout>(R.id.body)

        // 피그마 P03 '알림' 구역 — 줄에 동그라미 없음, 오른쪽 스위치(50×30)만
        body.addView(Step.label(this, "알림"))
        body.addView(Step.card(this).apply {
            addView(
                Step.row(
                    this@NotifyActivity, 0, "", Look.CARD, Look.INK,
                    "고위험 즉시 알림", "설치·결제 차단 시 바로 알림",
                    right = Step.toggle(this@NotifyActivity, high) { high = true },  // 끄기 불가
                    dot = false
                )
            )
        })

        body.addView(Step.gap(this))
        body.addView(Step.label(this, "접근성"))
        body.addView(Step.card(this).apply {
            addView(
                Step.row(
                    this@NotifyActivity, 0, "", Look.CARD, Look.INK,
                    "큰 글씨와 쉬운 안내", "어르신 화면을 크게 보여줘요",
                    right = Step.toggle(this@NotifyActivity, false) { soon() },
                    dot = false
                )
            )
            addView(Step.divider(this@NotifyActivity))
            addView(
                Step.row(
                    this@NotifyActivity, 0, "", Look.CARD, Look.INK,
                    "소리로 함께 알리기", "중요한 순간에 소리로 안내",
                    right = Step.toggle(this@NotifyActivity, false) { soon() },
                    dot = false
                )
            )
        })
    }
}
