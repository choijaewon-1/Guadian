package com.flyai.adalert

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 연결 보내기 (피그마 P05 · 1084:279) — 보호자 네 걸음의 마지막.
 *
 * **진짜 가족 계정 생성 지점**. 앞의 세 화면은 설명·설정, 이 화면 진입 순간 계정 생성 + 코드 발급.
 * 어르신 폰에서는 이 숫자만 입력.
 *
 * ## 시안과 다른 것
 * 시안의 코드는 영문+숫자 여섯 자리 하나, 우리는 **여섯 자리 코드 + 네 자리 비밀번호** 둘.
 * 이유: 어르신 폰에서 코드만으로 남의 가족 진입 방지. 큰 코드 아래 비밀번호를 작은 글씨로,
 * 문자 전송 시에도 둘 다 포함.
 */
class InviteActivity : Activity() {

    private var code: String? = null
    private var pin: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        Step.bind(
            this,
            title = "연결 보내기",
            step = "4/4",
            heading = "이 코드만 넣으면\n준비한 설정이 적용돼요",
            sub = "문자로 간단하게 전달할 수 있어요",
            notice = "코드는 어르신 휴대폰에서 한 번만 넣으면 돼요 · 잃어버리면 이 화면에서 다시 볼 수 있어요",
            button = "연결 상태 확인",
        ) { check() }

        val body = findViewById<LinearLayout>(R.id.body)
        body.addView(codeBox())
        body.addView(actions())

        // 가족 없음 → 지금 생성. 이미 있음 → 그 코드 표시.
        if (Family.familyId == null) {
            Family.createFamily(this) { c, p, error ->
                runOnUiThread {
                    if (error != null) {
                        findViewById<TextView>(R.id.text_sub).text = error
                    } else {
                        code = c; pin = p; showCode()
                    }
                }
            }
        } else {
            code = Family.code
            pin = Family.pin(this)
            showCode()
        }
    }

    private lateinit var codeText: TextView
    private lateinit var pinText: TextView

    /** 피그마: #E8F0FF r18 · 링크 아이콘 24 · 코드 40 Bold #1F63E0 가운데 · 아래 13 Regular #525C6E */
    private fun codeBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        background = Look.box(this@InviteActivity, Look.MINT_TINT, null, 18)
        setPadding(dp(20), dp(16), dp(20), dp(20))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )

        addView(ImageView(this@InviteActivity).apply {
            setImageResource(R.drawable.ic_step_link)
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
        })

        codeText = TextView(this@InviteActivity).apply {
            text = "······"
            textSize = 40f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            typeface = Look.bold(this@InviteActivity)
            setTextColor(Look.color(Look.MINT))
            setPadding(0, dp(8), 0, 0)
        }
        addView(codeText)

        pinText = TextView(this@InviteActivity).apply {
            text = "비밀번호 ····"
            textSize = 13f
            letterSpacing = -0.015f
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_SOFT))
            setPadding(0, dp(10), 0, 0)
        }
        addView(pinText)
    }

    /** 문자로 보내기(Primary 54 · 아이콘 18) · 코드 복사(Secondary) — 피그마 P05 */
    private fun actions() = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(20) }

        addView(iconButton(R.drawable.ic_step_sms, "문자로 보내기", primary = true) { sms() }.apply {
            (layoutParams as LinearLayout.LayoutParams).rightMargin = dp(14)
        })
        addView(iconButton(R.drawable.ic_step_copy, "코드 복사", primary = false) { copy() })
    }

    /** 아이콘 + 글자가 가운데 나란히 놓이는 버튼 (54 · r12 · 15.5) */
    private fun iconButton(icon: Int, label: String, primary: Boolean, onTap: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = getDrawable(if (primary) R.drawable.btn_mint else R.drawable.btn_line)
            isClickable = true
            layoutParams = LinearLayout.LayoutParams(0, dp(54), 1f)
            addView(ImageView(this@InviteActivity).apply {
                setImageResource(icon)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18))
                    .apply { rightMargin = dp(8) }
            })
            addView(TextView(this@InviteActivity).apply {
                text = label
                textSize = 15.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = if (primary) Look.bold(this@InviteActivity)
                else Look.medium(this@InviteActivity)
                setTextColor(Look.color(if (primary) Look.ON_MINT else Look.INK_BODY))
            })
            setOnClickListener { onTap() }
        }

    private fun showCode() {
        codeText.text = code ?: "······"
        pinText.text = pin?.let { "비밀번호 $it" }
            ?: "비밀번호는 이 가족을 만든 휴대폰에 있어요"
    }

    /** **문자 전용** 문구. 클립보드는 [copy]가 코드만 담는다 — 붙여넣을 곳이 코드 입력칸이라서 */
    private fun message() = buildString {
        append("안심폰 연결 코드입니다.\n")
        append("가족 아이디: ${code ?: "-"}")
        pin?.let { append("\n비밀번호: $it") }
    }

    /**
     * 코드 **여섯 자리만** 클립보드에 담는다.
     *
     * 문자 전용 문구인 [message]를 그대로 쓰면 안내 문장과 비밀번호까지 딸려 가, 받는 쪽이
     * 어르신 폰의 코드 입력칸에 그대로 붙여넣지 못하고 손으로 코드만 골라내야 했다.
     *
     * 비밀번호를 뺀 이유는 하나 더 있다 — 클립보드는 다른 앱도 읽는다. 비밀번호는 화면에
     * 떠 있고([showCode]) 문자로 보내면([sms]) 함께 나가므로 전달 경로는 그대로 남는다.
     */
    private fun copy() {
        val sub = findViewById<TextView>(R.id.text_sub)
        val c = code
        if (c == null) {
            // 계정 생성 직후 코드 발급 전에 누른 경우. 빈 클립보드를 만들면 붙여넣기 때
            // 직전에 복사해 둔 남의 값이 들어가므로, 아무것도 담지 않고 다시 누르게 한다
            sub.text = "코드를 아직 받지 못했어요. 잠시 뒤 다시 눌러 주세요."
            return
        }
        getSystemService(ClipboardManager::class.java)
            .setPrimaryClip(ClipData.newPlainText("안심폰 연결 코드", c))
        sub.text = "코드를 복사했어요. 비밀번호까지 보내려면 문자로 보내기를 쓰세요."
    }

    private fun sms() {
        // 앱의 직접 문자 전송 없음 — 문자 앱 열기 + 내용 채우기만. 전송은 보호자 몫.
        try {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("smsto:"))
                    .putExtra("sms_body", message())
            )
        } catch (e: ActivityNotFoundException) {
            findViewById<TextView>(R.id.text_sub).text = "문자 앱을 열 수 없어요. 코드를 복사해 주세요."
        }
    }

    /** 어르신 폰의 이 가족 참여 여부 확인 */
    private fun check() {
        val sub = findViewById<TextView>(R.id.text_sub)
        sub.text = "확인하는 중…"
        Family.profiles { all ->
            runOnUiThread {
                val senior = all.firstOrNull { it.isSenior }
                if (senior != null) {
                    startActivity(Intent(this, ProfileActivity::class.java))
                } else {
                    sub.text = "아직 어르신 휴대폰이 들어오지 않았어요. 코드를 넣으면 여기에 나타납니다."
                }
            }
        }
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
