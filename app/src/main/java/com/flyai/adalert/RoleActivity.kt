package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 역할 선택 (피그마 v2 · 02) — 이 휴대폰의 주인.
 *
 * 선택이 앱의 성격 결정. 자녀 폰은 기록을 **보는** 쪽, 부모 폰은 광고를 **막는** 쪽.
 * 같은 앱이지만 두 폰의 역할 중복 없음.
 *
 * 선택 표시는 피그마 02 그대로 **카드 한 장 전체** — 바탕 #F2F7FF · 테두리 3 #2E7DFF ·
 * 픽토그램 타일 파랑. 미선택 카드는 흰 바탕 · 테두리 1.8 #E3E7EC · 회색 타일.
 * 체크 표시·역할별 색(옛 민트/노랑) 없음.
 */
class RoleActivity : Activity() {

    private companion object {
        // 피그마 02 카드 값. DS 토큰(colors.xml)에 없는 색 → 여기에 정의.
        const val PICK_FILL = "#F2F7FF"
        const val PICK_LINE = "#2E7DFF"      // = brand_blue
        const val PICK_STROKE = 3f
        const val REST_FILL = "#FFFFFF"
        const val REST_LINE = "#E3E7EC"
        const val REST_STROKE = 1.8f
        const val TILE_ON = Look.MINT        // 고른 카드의 픽토그램 타일 #1F63E0
        const val TILE_OFF = Look.LINE_SOFT  // 안 고른 카드의 타일 #EEF1F5
        const val GLYPH_ON = Look.ON_MINT
        const val GLYPH_OFF = Look.INK_MUTED
    }

    private class Role(val value: String, val icon: Int, val name: String, val desc: String)

    // 순서·문구는 피그마 02 그대로 (부모가 위, 자녀가 아래)
    private val roles = listOf(
        Role(
            Family.ROLE_SENIOR, R.drawable.ic_p0_person, "부모로 시작하기",
            "이 휴대폰을 직접 사용해요.\n광고 위험을 바로 막아드려요."
        ),
        Role(
            Family.ROLE_GUARDIAN, R.drawable.ic_p0_people, "자녀로 시작하기",
            "부모님 휴대폰을 함께 지켜요.\n위험이 생기면 알림을 받아요."
        ),
    )

    private var picked = Family.ROLE_GUARDIAN

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_role)
        Insets.apply(this)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btn_info).setOnClickListener {
            findViewById<TextView>(R.id.text_sub).apply {
                text = "나중에 프로필에서 바꿀 수 있어요."
                visibility = View.VISIBLE
            }
        }

        val list = findViewById<LinearLayout>(R.id.list_roles)
        roles.forEach { list.addView(card(it)) }
        draw()

        val next = findViewById<Button>(R.id.btn_next)
        next.setOnClickListener {
            // 자녀(보호자)는 다섯 걸음으로 설정 미리 생성,
            // 부모(어르신)는 그 코드 입력만 — 여기서 경로 분기.
            startActivity(
                if (picked == Family.ROLE_GUARDIAN) Intent(this, SetupActivity::class.java)
                else Intent(this, LoginActivity::class.java).putExtra("role", picked)
            )
        }
    }

    /**
     * 카드 한 장 (피그마 02: 342×148 · r16 · 안쪽 20). 왼쪽에 픽토그램 타일 52 r16,
     * 오른쪽 16 띄우고 이름 20 Bold · 설명 14.5/145% #525C6E 두 줄.
     * 자식 순서는 [타일(0) → 글 묶음(1)], [draw]가 이 순서로 색 변경.
     */
    private fun card(r: Role) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(148)
        setPadding(dp(20), dp(20), dp(20), dp(20))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(20) }
        isClickable = true
        tag = r.value
        setOnClickListener { picked = r.value; draw() }

        addView(FrameLayout(this@RoleActivity).apply {
            layoutParams = LinearLayout.LayoutParams(dp(52), dp(52))
                .apply { rightMargin = dp(16) }
            addView(ImageView(this@RoleActivity).apply {
                setImageResource(r.icon)
                layoutParams = FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER)
            })
        })

        addView(LinearLayout(this@RoleActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            addView(TextView(this@RoleActivity).apply {
                text = r.name
                textSize = 20f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@RoleActivity)
                setTextColor(Look.color(Look.INK))
            })
            addView(TextView(this@RoleActivity).apply {
                text = r.desc
                textSize = 14.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                setLineSpacing(0f, 1.45f)
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(6), 0, 0)
            })
        })
    }

    /** 선택 카드만 파랑 — 바탕·테두리·타일·픽토그램 획이 한 벌로 변경 */
    private fun draw() {
        val list = findViewById<LinearLayout>(R.id.list_roles)
        for (i in 0 until list.childCount) {
            val card = list.getChildAt(i) as LinearLayout
            val on = card.tag == picked
            card.background =
                if (on) Look.box(this, PICK_FILL, PICK_LINE, Look.RADIUS_CARD, PICK_STROKE)
                else Look.box(this, REST_FILL, REST_LINE, Look.RADIUS_CARD, REST_STROKE)

            val tile = card.getChildAt(0) as FrameLayout
            tile.background = Look.pill(this, if (on) TILE_ON else TILE_OFF, Look.RADIUS_CARD)
            (tile.getChildAt(0) as ImageView).imageTintList =
                ColorStateList.valueOf(Look.color(if (on) GLYPH_ON else GLYPH_OFF))
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
