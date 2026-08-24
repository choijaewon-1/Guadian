package com.flyai.adalert

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView

/**
 * 내 정보 (탭바 마지막 칸). 피그마 A01G(보호자) · A01U(어르신).
 *
 * 순서: 제목 '내 정보' → 프로필 카드(이니셜 원 + 이름 + 역할·가족 아이디) →
 * '로그인 상태' 카드 → 연결·설정 카드들. 카드는 DS 규격(#F5F7FA · r16 · 여백 20),
 * 어르신 화면은 A01U대로 한 치수 큼(r18 · 제목 17 · 값 15).
 *
 * 보는 사람에 따라 내용 분기. 어르신 폰: **이 폰이 지금 지켜지고 있는지** + 알림 방식 필요.
 * 보호자 폰: 감지 설정 불필요 — 광고를 보는 사람이 자기가 아님.
 *
 * **로그인 강제 없음.** 계정 없이도 광고 표시·쉴드는 그대로 동작,
 * 가족 계정은 "보호자에게 알리기"를 원할 때만 필요. 어르신 단독 사용 사례 존재,
 * 로그인을 관문으로 두면 그 사람은 앱 사용 자체 불가.
 */
class MeActivity : Activity() {

    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    /** 어르신 화면이면 true — 카드·글자 한 치수 큼 (A01U) */
    private var big = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)
        Insets.apply(this)
        header()
    }

    override fun onResume() {
        super.onResume()
        draw()
        askNotificationPermission()
    }

    /** 앱바 제목 — 피그마 A01: 20 Bold #0D1220 (y62) */
    private fun header() {
        val header = findViewById<LinearLayout>(R.id.header)
        header.removeAllViews()
        header.addView(TextView(this).apply {
            text = "내 정보"
            textSize = 20f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@MeActivity)
            setTextColor(Look.color(Look.INK))
            setPadding(0, dp(12), 0, dp(18))
        })
    }

    private fun draw() {
        val me = Family.current(this)
        val guardian = me != null && !me.isSenior
        big = me?.isSenior == true
        val body = findViewById<LinearLayout>(R.id.body)
        body.removeAllViews()

        body.addView(profileCard(me))

        body.addView(Home.label(this, "로그인 상태", if (big) 15f else 14f))
        body.addView(loginCard())

        if (guardian) {
            body.addView(Home.label(this, "가족 보호 연결"))
            body.addView(card(linkRow(senior = true)))

            body.addView(Home.label(this, "보호 관리"))
            body.addView(card(
                row("보호 현황", "오늘 감지된 위험 기록") { open(EventListActivity::class.java) },
                divider(),
                row("주간 안전 리포트", "일주일 동안의 흐름") { open(ReportActivity::class.java) },
                divider(),
                row("알림과 허용 목록", "고위험 알림 · 항상 허용한 곳") { open(AlertSettingsActivity::class.java) },
            ))
        } else {
            if (me != null) {
                body.addView(Home.label(this, "현재 보호 연결", 15f))
                body.addView(card(linkRow(senior = false)))
            }

            body.addView(Home.label(this, "보호", 15f))
            body.addView(card(guardRow()))

            body.addView(Home.label(this, "알림 방식", 15f))
            body.addView(card(
                toggleRow("화면에 표시", "광고에 테두리와 배지를 그려요", "visual"),
                divider(),
                borderWidthRow(),
                divider(),
                toggleRow("투터치", "광고는 한 번 더 눌러야 열려요 (기본)", "twotouch"),
                divider(),
                toggleRow("알림음", "위험한 광고를 만나면 소리로 알려요", "sound"),
                divider(),
                toggleRow("진동", "소리 대신 떨림으로 알려요", "vibe"),
            ))
        }

        // 피그마 A01G/A01U 맨 아래 '로그아웃' — Secondary 버튼(#EEF1F5 · 보호자 56/r12 · 어르신 66/r14).
        // 가족 계정 연결 시에만 표시. 연결 전에는 로그아웃할 것 없음
        if (Family.familyId != null) body.addView(logoutButton())

        if (guardian) Home.tabs(this, Home.TABS_GUARDIAN.size - 1, Home.TABS_GUARDIAN) { i ->
            open(if (i == 0) GuardianHomeActivity::class.java else EventListActivity::class.java)
        } else SeniorSummaryActivity.tabs(this, SeniorSummaryActivity.TABS.size - 1)
    }

    /**
     * 맨 위 프로필 카드 (피그마 A01G: 342×110 · r16 · 원 64 · 이름 21 Bold · 설명 14 /
     * A01U: 120 · r18 · 원 68 · 22 Bold · 15). 탭 → 프로필 변경 또는 가족 연결.
     */
    private fun profileCard(me: Family.Profile?) = LinearLayout(this).apply {
        val linked = Family.familyId != null
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = Look.pill(this@MeActivity, Look.CARD, if (big) 18 else Look.RADIUS_CARD)
        setPadding(dp(20), dp(if (big) 26 else 22), dp(20), dp(if (big) 26 else 22))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        isClickable = true
        setOnClickListener {
            open(if (linked) ProfileActivity::class.java else LoginActivity::class.java)
        }

        addView(Home.avatar(
            this@MeActivity, me?.name?.take(1) ?: "?",
            if (big) 68 else 64, if (big) 27f else 26f
        ).apply { (layoutParams as LinearLayout.LayoutParams).rightMargin = dp(16) })
        addView(LinearLayout(this@MeActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(this@MeActivity).apply {
                text = when {
                    me != null -> "${me.name}님"
                    linked -> "프로필을 골라 주세요"
                    else -> "가족에 연결되어 있지 않아요"
                }
                textSize = if (big) 22f else 21f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@MeActivity)
                setTextColor(Look.color(Look.INK))
            })
            addView(TextView(this@MeActivity).apply {
                val role = me?.let { if (it.isSenior) "어르신" else "보호자" }
                val code = Family.code?.let { "가족 아이디 $it" }
                text = when {
                    role != null && code != null -> "$role · $code"
                    code != null -> code
                    else -> "눌러서 가족과 연결하기"
                }
                textSize = if (big) 15f else 14f
                letterSpacing = -0.015f
                includeFontPadding = false
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(4), 0, 0)
            })
        })
    }

    /**
     * '로그인 상태' 카드 (피그마 A01G: 72 · 15.5 Bold + 13.5 / A01U: 78 · r18 · 17 Bold + 14.5).
     * 가족 계정 연결 시 "로그인 유지 중", 아니면 탭 → 연결 화면.
     */
    private fun loginCard() = LinearLayout(this).apply {
        val linked = Family.familyId != null
        orientation = LinearLayout.VERTICAL
        background = Look.pill(this@MeActivity, Look.CARD, if (big) 18 else Look.RADIUS_CARD)
        setPadding(dp(20), dp(if (big) 18 else 16), dp(20), dp(if (big) 18 else 16))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        if (!linked) {
            isClickable = true
            setOnClickListener { open(LoginActivity::class.java) }
        }
        addView(TextView(this@MeActivity).apply {
            text = if (linked) "이 휴대폰에서 로그인 유지 중" else "로그인되어 있지 않아요"
            textSize = if (big) 17f else 15.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@MeActivity)
            setTextColor(Look.color(Look.INK))
        })
        addView(TextView(this@MeActivity).apply {
            text = when {
                !linked -> "눌러서 가족과 연결하기"
                big -> "로그아웃해도 보호는 계속돼요"
                else -> Family.code?.let { "가족 아이디 $it" } ?: "가족 계정에 연결됨"
            }
            textSize = if (big) 14.5f else 13.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            setTextColor(Look.color(Look.INK_SOFT))
            setPadding(0, dp(4), 0, 0)
        })
    }

    /**
     * 연결된 상대 한 줄 — 보호자에게는 어르신, 어르신에게는 보호자 (피그마 A01G '김순자님 (어머니) · 연결됨').
     * 이름은 나중에 도착 → 자리 먼저 생성 후 채움.
     */
    private fun linkRow(senior: Boolean): View {
        val name = TextView(this).apply {
            text = "불러오는 중…"
            textSize = if (big) 17f else 15f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@MeActivity)
            setTextColor(Look.color(Look.INK))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val state = TextView(this).apply {
            text = ""
            textSize = if (big) 15f else 13.5f
            letterSpacing = -0.015f
            includeFontPadding = false
            typeface = Look.bold(this@MeActivity)
            setTextColor(Look.color(Look.MINT))
        }
        Family.profiles { all ->
            val other = all.firstOrNull { it.isSenior == senior }
            runOnUiThread {
                if (other != null) {
                    name.text = "${other.name}님 (${if (senior) "어르신" else "보호자"})"
                    state.text = "연결됨"
                    state.setTextColor(Look.color(Look.MINT))
                } else {
                    name.text = if (senior) "연결된 어르신이 없어요" else "연결된 보호자가 없어요"
                    state.text = "연결 안 됨"
                    state.setTextColor(Look.color(Look.INK_MUTED))
                }
            }
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(if (big) 6 else 2), 0, dp(if (big) 6 else 2))
            addView(name)
            addView(state)
        }
    }

    /**
     * 접근성 권한 줄. **이 앱이 지금 일하고 있는지**를 알리는 유일한 자리 →
     * 꺼져 있으면 색까지 변경 — 목록 속 한 줄로만 두면 꺼진 줄 모르고 지나침.
     */
    private fun guardRow(): View {
        val on = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
        return row(
            if (on) "광고를 지켜보고 있어요" else "보호가 꺼져 있어요",
            if (on) "접근성 권한이 켜져 있어요" else "눌러서 접근성 권한을 켜 주세요",
            right = Step.badge(
                this, if (on) "켜짐" else "꺼짐",
                if (on) Look.MINT_DEEP else Look.WARN_INK,
                if (on) Look.MINT_TINT else Look.WARN_TINT
            )
        ) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    /** 켜고 끄는 줄. 값은 이 폰에만 저장 — 알림 방식은 폰마다 다를 수 있음 */
    private fun toggleRow(title: String, desc: String, key: String) = row(
        title, desc,
        right = Step.toggle(this, prefs.getBoolean(key, true)) { on ->
            prefs.edit().putBoolean(key, on).apply()
        }
    )

    /**
     * 테두리 두께 슬라이더 (이슈 #14).
     *
     * [row]를 쓰지 않는 이유 — 슬라이더는 폭을 다 써야 해서 제목 오른쪽이 아니라 아래로 내려간다.
     *
     * **숫자 대신 미리보기.** "8dp"가 얼마나 굵은지는 아무도 모른다. 오른쪽에 실제 테두리를
     * 그린 상자를 두어 고르는 즉시 보이게 한다 — 광고 화면으로 나가 확인할 필요 없음.
     *
     * "화면에 표시"가 꺼져 있어도 **그대로 둔다.** 껐다 켤 때를 대비해 미리 정해 둘 수 있어야 하고,
     * 흐리게 처리하면 왜 못 만지는지 어르신이 알기 어렵다.
     */
    private fun borderWidthRow(): View {
        val min = Look.AD_BORDER_W
        val max = Look.AD_BORDER_MAX
        val now = prefs.getInt(Look.AD_BORDER_KEY, Look.AD_BORDER_W)
            .coerceIn(min, max)

        // 미리보기 — 광고 테두리와 같은 색·같은 모서리 규칙
        val preview = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(if (big) 68 else 60), dp(if (big) 44 else 38))
        }
        fun paint(w: Int) {
            preview.background = GradientDrawable().apply {
                setStroke(dp(w), Look.color(Look.UNKNOWN))
                setColor(Color.TRANSPARENT)
                cornerRadius = dp(maxOf(Look.AD_BORDER_RADIUS, w)).toFloat()
            }
        }
        paint(now)

        val bar = SeekBar(this).apply {
            this.max = max - min
            progress = now - min
            // 어르신 손가락에 맞춰 손잡이를 기본(실측 약 14dp)의 두 배로 키운다.
            // 트랙 채운 색과 같은 파랑이라 오른쪽으로 갈수록 묻히므로 흰 테를 둘러 구분한다
            val knob = dp(if (big) 32 else 28)
            thumb = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Look.color(Look.MINT))
                setStroke(dp(3), Color.WHITE)
                setSize(knob, knob)
            }
            // setThumb()은 손잡이가 트랙 양 끝에 반씩 걸치도록 offset을 폭의 절반으로 잡는다.
            // 좌우 여백이 0이라 걸친 만큼 뷰 밖으로 나가 반원으로 잘렸다 — 0으로 되돌려
            // 트랙 안쪽에 세운다 (이슈 #14 후속). 여백을 주는 대신 이 방법을 쓴 이유는
            // 트랙 양 끝이 위 제목·설명 글과 같은 세로선에 맞아야 하기 때문
            thumbOffset = 0
            setPadding(0, dp(8), 0, dp(8))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, value: Int, fromUser: Boolean) {
                    val w = value + min
                    paint(w)
                    // 끄는 도중에도 저장 — 서비스는 매 스캔 다시 읽으므로 광고 화면과 나란히
                    // 두고 조절하면 곧바로 반영된다
                    prefs.edit().putInt(Look.AD_BORDER_KEY, w).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar) = Unit
                override fun onStopTrackingTouch(sb: SeekBar) = Unit
            })
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(if (big) 12 else 10), 0, dp(if (big) 12 else 10))
            addView(row("테두리 두께", "광고 테두리를 더 굵게 볼 수 있어요", right = preview))
            addView(bar)
        }
    }

    /**
     * 카드 안의 한 줄 (피그마 A01 카드 줄: 제목 15 Bold #0D1220 · 오른쪽 값/꺾쇠).
     * 설명 있으면 제목 아래 13.5 #525C6E. 탭 가능한 줄은 오른쪽에 꺾쇠.
     */
    private fun row(
        title: String,
        desc: String? = null,
        right: View? = null,
        onTap: (() -> Unit)? = null,
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(if (big) 12 else 10), 0, dp(if (big) 12 else 10))
        if (onTap != null) {
            isClickable = true
            setOnClickListener { onTap() }
        }
        addView(LinearLayout(this@MeActivity).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            addView(TextView(this@MeActivity).apply {
                text = title
                textSize = if (big) 17f else 15f
                letterSpacing = -0.015f
                includeFontPadding = false
                typeface = Look.bold(this@MeActivity)
                setTextColor(Look.color(Look.INK))
            })
            if (desc != null) addView(TextView(this@MeActivity).apply {
                text = desc
                textSize = if (big) 14.5f else 13.5f
                letterSpacing = -0.015f
                includeFontPadding = false
                setTextColor(Look.color(Look.INK_SOFT))
                setPadding(0, dp(4), 0, 0)
            })
        })
        if (right != null) addView(right.apply {
            (layoutParams as? LinearLayout.LayoutParams)?.leftMargin = dp(12)
        })
        if (onTap != null) addView(ImageView(this@MeActivity).apply {
            setImageResource(R.drawable.ic_home_chevron)
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
                .apply { leftMargin = dp(8) }
        })
    }

    /** DS 카드 — #F5F7FA · r16(어르신 r18) · 좌우 20 · 위아래 10 */
    /**
     * 로그아웃 버튼. 탭 시 재확인 — 어르신 폰에서 실수로 눌러 연결이 끊기면
     * 보호자가 기록 수신 불가. 확인 시 [Family.signOut]으로 계정·프로필·설정 삭제 후
     * 처음 화면(소개)으로 복귀. 접근성 서비스는 그대로 켜져 있어 광고 표시·차단은
     * 계속 (어르신 카드의 "로그아웃해도 보호는 계속돼요"가 이 뜻).
     */
    private fun logoutButton(): View {
        val make = if (big) Look::seniorButton else Look::bigButton
        return make(this, "로그아웃", false) {
            AlertDialog.Builder(this)
                .setTitle("로그아웃할까요?")
                .setMessage(
                    if (big) "가족과의 연결이 끊어져요. 광고 표시와 차단은 계속돼요."
                    else "이 휴대폰에서 가족 계정 연결이 끊어져요."
                )
                .setNegativeButton("취소", null)
                .setPositiveButton("로그아웃") { _, _ ->
                    Family.signOut(this)
                    startActivity(
                        Intent(this, IntroActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    finish()
                }
                .show()
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).topMargin = dp(28)
        }
    }

    private fun card(vararg rows: View) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = Look.pill(this@MeActivity, Look.CARD, if (big) 18 else Look.RADIUS_CARD)
        setPadding(dp(20), dp(10), dp(20), dp(10))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        rows.forEach { addView(it) }
    }

    /** 줄 사이 선 — 1px #E6E9EE, 카드 안쪽 여백에서 여백까지 */
    private fun divider() = View(this).apply {
        setBackgroundColor(Look.color(Look.LINE))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1
        )
    }

    private fun open(target: Class<*>) = startActivity(Intent(this, target))

    /**
     * 프로필을 고른 폰에서만 알림 권한 요청. 보호자는 위험 알림, 어르신은 보호자가
     * 보낸 한마디 수신 — 양쪽 다 받을 것이 있으므로 역할 무관.
     * 단, 계정 미연결 폰에는 요청 없음.
     */
    private fun askNotificationPermission() {
        if (Family.current(this) == null) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    private fun dp(v: Int) = Look.dp(this, v)
}
