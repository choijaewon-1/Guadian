package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 보호 결과 (시안 10G) — 위험 기록 한 건의 **결말** 한 화면.
 *
 * 이벤트 상세(08G)가 "진행 순서"라면 여기는 결론. 파란 머리에 한 줄("안전하게 중단했어요"),
 * 아래에 가디안이 한 일과 결과를 줄마다 표시 —
 * 외부 이동 경고 → 이동 전에 되돌림 · 앱 설치 안내 → 설치 차단됨 · 보호자 안내 → 전달 완료.
 *
 * ## 줄은 기록 기준
 * 시안의 세 줄 그대로 출력 없음. 기록의 유형(APK·도메인·검색)·차단 여부·등급 기준으로
 * 실제로 한 일만 줄로 구성. 보호자 알림은 기록에 미저장 → 알림 규칙
 * ([Family.logEvent]: 고위험 또는 같은 곳 재조우)을 여기서 동일하게 적용해 계산.
 *
 * 받는 extra는 [EventDetailActivity]와 같은 묶음. "확인 완료로 처리"는 상세 화면의
 * "확인 완료"와 같은 [Family.markDone] 호출 후 기록 목록([EventListActivity])으로 복귀.
 */
class ProtectResultActivity : Activity() {

    /** 결과 한 줄 — 한 일 · 결과 · 색 막대 */
    private class Line(val did: String, val result: String, val ink: String)

    private lateinit var footer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_protect_result)
        Insets.apply(this)

        var id = intent.getStringExtra("id").orEmpty()
        var risk = intent.getStringExtra("risk").orEmpty()
        var type = intent.getStringExtra("type").orEmpty()
        var who = intent.getStringExtra("who").orEmpty()
        var blocked = intent.getBooleanExtra("blocked", false)
        var done = intent.getBooleanExtra("done", false)
        var repeat = intent.getIntExtra("repeat", 1)

        // 기록 없이 열린 경우(미리보기): 시안 10G의 예시 — 어머니 · 설치 파일 차단 고위험 한 건
        if (id.isEmpty() && intent.getBooleanExtra("preview", false)) {
            risk = "HIGH"; type = Family.KIND_APK; who = "어머니"; blocked = true; done = false; repeat = 1
        }

        val body = findViewById<LinearLayout>(R.id.body)
        val hero = hero(blocked)
        body.addView(hero)

        // 어르신 이름 — 기록의 이름 우선, 없으면 프로필에서 조회 (08G·보호자 홈과 같은 경로)
        val sub = hero.findViewWithTag<TextView>("sub")
        fun name(n: String?) { sub.text = subtitle(n?.ifEmpty { null } ?: "어르신", blocked) }
        name(who)
        if (who.isEmpty()) Family.profiles { all ->
            val senior = all.firstOrNull { it.isSenior }?.name
            if (senior != null) runOnUiThread { name(senior) }
        }

        // ── 보호 결과 ────────────────────────────────────────────────────────
        body.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // 시안: 머리 아래 30에 라벨, 라벨 아래 6에 카드. 좌우 24
            setPadding(dp(24), dp(30), dp(24), 0)
            addView(Row.day(this@ProtectResultActivity, "보호 결과"))
            addView(resultCard(lines(type, risk, blocked, repeat)))
        })

        // ── 아래 버튼 ────────────────────────────────────────────────────────
        footer = findViewById(R.id.footer)
        val btn = Look.bigButton(this, if (done) "확인 완료됨" else "확인 완료로 처리") {}
        Look.mintShadow(btn)
        btn.isEnabled = !done
        btn.alpha = if (done) 0.5f else 1f
        btn.setOnClickListener {
            // 기록 없음(미리보기) → 표시할 줄 없음 — 목록으로만 이동
            if (id.isEmpty()) { toList(); return@setOnClickListener }
            btn.isEnabled = false
            Family.markDone(id) { ok ->
                runOnUiThread {
                    if (ok) toList() else {
                        btn.isEnabled = true
                        note("확인 표시를 저장하지 못했습니다. 잠시 뒤 다시 눌러 주세요.")
                    }
                }
            }
        }
        footer.addView(btn.apply { (layoutParams as LinearLayout.LayoutParams).bottomMargin = 0 })
    }

    /**
     * 시안 10G의 파란 머리 — 390×268 · #1F63E0. 위 50에 흰 원 체크 48, 그 아래 26에
     * 제목 26 Bold 흰색/132%, 그 아래 10에 설명 15 Regular 흰색/150%. 전부 가운데.
     * 차단 없이 안내만 한 기록은 "안전하게 중단했어요"가 거짓 → 제목 교체.
     */
    private fun hero(blocked: Boolean) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Look.color(Look.MINT))
        setPadding(dp(24), dp(50), dp(24), dp(78))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        addView(ImageView(this@ProtectResultActivity).apply {
            setImageResource(R.drawable.ic_success_48_on_mint)
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        })
        addView(TextView(this@ProtectResultActivity).apply {
            text = if (blocked) "안전하게 중단했어요" else "위험을 안내했어요"
            textSize = 26f
            gravity = Gravity.CENTER
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.32f)
            includeFontPadding = false
            typeface = Look.bold(this@ProtectResultActivity)
            setTextColor(Look.color(Look.ON_MINT))
            setPadding(0, dp(26), 0, 0)
        })
        addView(TextView(this@ProtectResultActivity).apply {
            tag = "sub"
            textSize = 15f
            gravity = Gravity.CENTER
            letterSpacing = -0.015f
            setLineSpacing(0f, 1.5f)
            includeFontPadding = false
            setTextColor(Look.color(Look.ON_MINT))
            setPadding(0, dp(10), 0, 0)
        })
    }

    /** "어머니는 아무 정보도 입력하지 않았어요" — 막은 기록에서만 사실 */
    private fun subtitle(name: String, blocked: Boolean) =
        if (blocked) "${name}${topic(name)} 아무 정보도 입력하지 않았어요"
        else "${name}${topic(name)} 안내를 보고 직접 확인했어요"

    /** 은/는 — 받침 있음 '은'. 한글 아님 '는' */
    private fun topic(name: String): String {
        val c = name.lastOrNull() ?: return "는"
        if (c !in '가'..'힣') return "는"
        return if ((c - '가') % 28 == 0) "는" else "은"
    }

    /**
     * 기록 → 결과 줄. 시안 문구 그대로, 실제로 한 일만 유지.
     *  - APK 설치: "앱 설치 안내" → 차단 시 "설치 차단됨" (빨강)
     *  - 도메인·검색 차단: "외부 이동 경고" → "이동 전에 되돌림" (주황)
     *  - 차단 없이 안내만: "위험 안내" → "사용자가 확인" (등급 색)
     *  - 보호자 알림 전송(고위험 · 같은 곳 반복): "보호자 안내" → "전달 완료" (파랑)
     */
    private fun lines(type: String, risk: String, blocked: Boolean, repeat: Int): List<Line> {
        val out = mutableListOf<Line>()
        when {
            type == Family.KIND_APK ->
                out.add(Line("앱 설치 안내", if (blocked) "설치 차단됨" else "사용자가 확인", Look.DANGER))
            blocked -> out.add(Line("외부 이동 경고", "이동 전에 되돌림", Look.WARN))
            else -> out.add(Line("위험 안내", "사용자가 확인", Look.tone(risk).line))
        }
        if (risk == "HIGH" || repeat >= 2) out.add(Line("보호자 안내", "전달 완료", Look.MINT))
        return out
    }

    /**
     * 결과 카드 (시안 10G: #F5F7FA · r16 · 안쪽 12/20 · 줄 48 · 사이 1px #E6E9EE).
     * 줄: 왼쪽 색 막대 6×26 r3 · 14 띄우고 제목 15.5 Bold 먹색 · 오른쪽 끝 결과 13.5 Bold 막대색.
     */
    private fun resultCard(lines: List<Line>) = Row.card(this).apply {
        setPadding(dp(20), dp(12), dp(20), dp(12))
        lines.forEachIndexed { i, l ->
            if (i > 0) addView(Row.divider(this@ProtectResultActivity, 0))
            addView(LinearLayout(this@ProtectResultActivity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(48)
                )
                addView(View(this@ProtectResultActivity).apply {
                    background = Look.pill(this@ProtectResultActivity, l.ink, 3)
                    layoutParams = LinearLayout.LayoutParams(dp(6), dp(26))
                        .apply { rightMargin = dp(14) }
                })
                addView(TextView(this@ProtectResultActivity).apply {
                    text = l.did
                    textSize = 15.5f
                    letterSpacing = -0.015f
                    setLineSpacing(0f, 1.3f)
                    includeFontPadding = false
                    typeface = Look.bold(this@ProtectResultActivity)
                    setTextColor(Look.color(Look.INK))
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    )
                })
                addView(TextView(this@ProtectResultActivity).apply {
                    text = l.result
                    textSize = 13.5f
                    letterSpacing = -0.015f
                    setLineSpacing(0f, 1.4f)
                    includeFontPadding = false
                    typeface = Look.bold(this@ProtectResultActivity)
                    setTextColor(Look.color(l.ink))
                    setPadding(dp(8), 0, 0, 0)
                })
            })
        }
    }

    /** 버튼 아래 회색 한 줄 — 저장 실패 시에만 */
    private fun note(text: String) {
        footer.findViewWithTag<TextView>("note")?.let { footer.removeView(it) }
        footer.addView(Row.note(this, text).apply { tag = "note" })
    }

    /**
     * 기록 목록으로 이동. 보통 [EventListActivity] → [EventDetailActivity] → 여기 순 스택 →
     * CLEAR_TOP으로 목록까지 정리. 홈에서 바로 온 경우 목록 새로 열기.
     */
    private fun toList() {
        startActivity(
            Intent(this, EventListActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
