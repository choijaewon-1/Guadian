package com.flyai.adalert

import android.app.Activity
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 도움 보내기 (시안 09G) — 위험 기록을 본 보호자가 어르신에게 보내는 안내 한마디.
 *
 * 안내 문구는 **이벤트 유형에서 미리 생성.** 빈 칸에서 글을 지어내면 급할 때 손이 멈춤 →
 * 유형마다 한 문장 미리 채움, 수정 원할 때만 "메시지 내용 바꾸기".
 *
 * ## 현재는 문자 전송만
 * 시안 문구 "보낸 안내는 어르신 화면에 크게 표시돼요" — 어르신 폰 화면 표시(Firestore·푸시)는 미구현.
 * 사실 아닌 안내 방지 → 아래 안내는 "안내는 문자로 전달돼요" — 문자 앱 열고 문구 채워 넘기기까지가 현재 동작.
 * 어르신 전화번호는 [Family]에 저장 없음 → 번호 없이 문자 앱만 열기.
 */
class HelpSendActivity : Activity() {

    private companion object {
        const val CALL = 0
        const val SMS = 1

        /** 시안 09G의 예시 문구. 이벤트 없이 열린 경우(미리보기) 전용 */
        const val SAMPLE = "해당 앱을 설치하지 마세요.\n방금 화면은 카드번호를 요구하는\n가짜 화면이었어요."
    }

    private var message = SAMPLE
    private var how = CALL

    private lateinit var quote: TextView
    private lateinit var footer: LinearLayout
    private val chips = arrayOfNulls<LinearLayout>(2)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help_send)
        Insets.apply(this)

        // [EventDetailActivity]와 같은 extra 묶음. 여기서 사용: 유형·어르신 이름뿐
        val type = intent.getStringExtra("type").orEmpty()
        val who = intent.getStringExtra("who").orEmpty()
        message = defaultMessage(type)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }

        // 제목 "{어르신 이름}께 도움 보내기" — 기록의 이름 우선, 없으면 프로필에서 조회
        val title = findViewById<TextView>(R.id.text_title)
        fun name(n: String?) { title.text = "${n?.ifEmpty { null } ?: "어르신"}께 도움 보내기" }
        name(who)
        if (who.isEmpty()) Family.profiles { all ->
            val senior = all.firstOrNull { it.isSenior }?.name
            if (senior != null) runOnUiThread { name(senior) }
        }

        val body = findViewById<LinearLayout>(R.id.body)

        // ── 보낼 안내 메시지 ─────────────────────────────────────────────────
        body.addView(Row.day(this, "보낼 안내 메시지"))
        body.addView(messageCard())

        // 시안: 카드 아래 24에 Secondary 버튼(#EEF1F5 · 56 · r12). bigButton의 아래 여백 12 포함
        body.addView(Look.bigButton(this, "메시지 내용 바꾸기", primary = false) { editMessage() }
            .apply { (layoutParams as LinearLayout.LayoutParams).topMargin = dp(2) })

        // ── 연락 방법 ────────────────────────────────────────────────────────
        body.addView(Row.day(this, "연락 방법").apply { setPadding(0, dp(14), 0, dp(6)) })
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(chip(CALL, R.drawable.ic_help_phone, "전화하기").also { chips[CALL] = it })
            addView(View(this@HelpSendActivity), LinearLayout.LayoutParams(dp(14), 0))
            addView(chip(SMS, R.drawable.ic_help_message, "메시지").also { chips[SMS] = it })
        })
        paintChips()

        // ── 아래 버튼 + 안내 ─────────────────────────────────────────────────
        footer = findViewById(R.id.footer)
        paintFooter()
    }

    /**
     * 유형별 기본 문구. 기록의 type extra = [Family.kindOf]가 만든 라벨.
     * 유형 불명(미리보기) → 시안의 예시 문구 그대로.
     */
    private fun defaultMessage(type: String) = when (type) {
        Family.KIND_APK -> "해당 앱을 설치하지 마세요. 방금 화면은 출처를 알 수 없는 설치 파일이었어요."
        Family.KIND_DOMAIN -> "방금 연 사이트는 위험한 곳이에요. 아무것도 입력하지 말고 닫아 주세요."
        Family.KIND_SEARCH -> "방금 검색 결과에 위험한 사이트가 있었어요. 누르지 말아 주세요."
        else -> SAMPLE
    }

    /**
     * 시안 09G의 파란 카드 — #E8F0FF · r16 · 안쪽 20/18.
     * 머리: [메시지 아이콘 18 + "가디안 안내" 13 Bold 파랑], 본문: 16 Regular 먹색 · 152%에
     * 큰따옴표 둘러 표기(시안 그대로). 따옴표는 표시용만, 전송 시 제외.
     */
    private fun messageCard() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Look.box(this@HelpSendActivity, Look.MINT_TINT, null, Look.RADIUS_CARD)
        setPadding(dp(20), dp(18), dp(20), dp(20))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(24) }

        addView(LinearLayout(this@HelpSendActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(this@HelpSendActivity).apply {
                setImageResource(R.drawable.ic_help_message_18)
                layoutParams = LinearLayout.LayoutParams(dp(18), dp(18)).apply { rightMargin = dp(6) }
            })
            addView(TextView(this@HelpSendActivity).apply {
                text = "가디안 안내"
                textSize = 13f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@HelpSendActivity)
                setTextColor(Look.color(Look.BRAND_INK))
            })
        })
        quote = TextView(this@HelpSendActivity).apply {
            textSize = 16f
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.52f)
            includeFontPadding = false
            setTextColor(Look.color(Look.INK))
            setPadding(0, dp(6), 0, 0)
        }
        addView(quote)
        paintQuote()
    }

    private fun paintQuote() {
        quote.text = "“$message”"
    }

    /** "메시지 내용 바꾸기" — 입력칸 하나짜리 대화상자. 빈 글 거부 */
    private fun editMessage() {
        val input = EditText(this).apply {
            setText(message)
            textSize = 16f
            setTextColor(Look.color(Look.INK))
            setSelection(text.length)
        }
        val wrap = LinearLayout(this).apply {
            setPadding(dp(20), dp(8), dp(20), 0)
            addView(input, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }
        AlertDialog.Builder(this)
            .setTitle("안내 메시지")
            .setView(wrap)
            .setNegativeButton("취소", null)
            .setPositiveButton("바꾸기") { _, _ ->
                val t = input.text.toString().trim()
                if (t.isNotEmpty()) { message = t; paintQuote() }
            }
            .show()
    }

    /**
     * 연락 방법 칩 (시안 09G: 164×86 · r14 · #F5F7FA, 위 10에 아이콘 상자 40 r12 #E8F0FF,
     * 아래 15 Bold 제목). 시안에 선택 상태 없음 → 선택 칩은 역할 선택 카드와 같은
     * 규칙(파랑 테두리 2px) — 둘 중 무엇이 눌릴지 보여야 버튼 글자 이해 가능.
     */
    private fun chip(which: Int, icon: Int, label: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, dp(10), 0, dp(12))
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        isClickable = true
        setOnClickListener { how = which; paintChips(); paintFooter() }
        addView(ImageView(this@HelpSendActivity).apply {
            setImageResource(icon)
            background = Look.pill(this@HelpSendActivity, Look.MINT_TINT, Look.RADIUS_BUTTON)
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(40))
        })
        addView(TextView(this@HelpSendActivity).apply {
            text = label
            textSize = 15f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@HelpSendActivity)
            setTextColor(Look.color(Look.INK))
            setPadding(0, dp(8), 0, 0)
            // 칩 너비 전체 차지 + 가운데 정렬 — 실기기에서 글자가 왼쪽 테두리에 붙는 문제 방지
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
        })
    }

    private fun paintChips() {
        chips.forEachIndexed { i, v ->
            v?.background = if (i == how)
                Look.box(this, Look.CARD, Look.PICK_LINE, 14, Look.PICK_STROKE.toFloat())
            else Look.box(this, Look.CARD, null, 14)
        }
    }

    /** CTA 문구는 선택한 연락 방법 기준. 아래 안내는 실제로 일어나는 일만 표기 */
    private fun paintFooter() {
        footer.removeAllViews()
        val label = if (how == CALL) "안내 보내고 전화하기" else "안내 보내기"
        footer.addView(Look.bigButton(this, label) { send() }.also { Look.mintShadow(it) }
            .apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = 0 })
        footer.addView(Row.note(this, "안내는 문자로 전달돼요"))
    }

    /**
     * 문자 앱에 문구 채워 열기. 번호는 저장처 없음 → 비움(받는 사람은 보호자 선택).
     * 전화하기 선택 시 전화 앱도 이어서 열기 — 두 앱 차례로 표시 후 이 화면 종료.
     */
    private fun send() {
        // resolveActivity는 Android 11부터 <queries> 선언 없으면 null 반환 — 바로 열고 없으면 무시
        fun open(i: Intent) = try { startActivity(i) } catch (_: ActivityNotFoundException) { }
        open(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).putExtra("sms_body", message))
        if (how == CALL) open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")))
        finish()
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
