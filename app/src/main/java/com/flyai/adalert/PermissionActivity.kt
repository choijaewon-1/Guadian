package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout

/**
 * 권한 설정 (피그마 S03 · 1084:458) — 어르신이 직접 눌러야 하는 유일한 곳.
 *
 * 앞의 화면들은 보호자 대행 가능, 권한만은 불가. 안드로이드의 제한이고 옳은 제한 —
 * 남의 폰을 대신 열어 줄 수 있으면 그게 곧 악성 앱의 길.
 *
 * ## 시안과 다른 한 줄
 * 시안은 접근성·배터리 두 줄, 우리는 **알림 허용** 한 줄 추가 — 가족이 보낸 안내 수신에 필요.
 * 줄마다 오른쪽 배지가 상태 표시: 미완료 빨간 '필수', 켜짐 파란 '완료'.
 */
class PermissionActivity : Activity() {

    private class Perm(val no: String, val title: String, val desc: String, val open: () -> Unit)

    private lateinit var perms: List<Perm>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_step)
        Insets.apply(this)

        perms = listOf(
            Perm("1", "접근성 서비스", "화면 속 광고를 읽기 위해 필요해요") {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            Perm("2", "알림 허용", "가족이 보낸 안내를 받을 수 있어요") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 2)
                } else startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                )
            },
            Perm("3", "배터리 사용 예외", "항상 지켜보기 위해 필요해요") {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            },
        )

        Step.bind(
            this,
            title = "권한 설정",
            step = "",
            heading = "마지막으로 휴대폰의\n보호 권한을 켜주세요",
            sub = "이 단계만은 휴대폰 주인이\n직접 허용해야 해요.",
            notice = "권한 요청 화면은 안드로이드가 직접 보여줍니다 · 안심폰이 대신 누를 수 없어요",
            button = "마지막 설정 열기",
        ) { next() }
        Step.senior(this)
    }

    override fun onResume() {
        super.onResume()
        draw()
    }

    /** 미완료 권한 중 첫 번째 열기 */
    private fun next() {
        val undone = perms.indexOfFirst { !granted(it) }
        if (undone < 0) startActivity(Intent(this, DoneActivity::class.java))
        else perms[undone].open()
    }

    private fun granted(p: Perm): Boolean = when (p.no) {
        "1" -> Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true

        "2" -> Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

        else -> getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(packageName)
    }

    private fun draw() {
        val body = findViewById<LinearLayout>(R.id.body)
        body.removeAllViews()

        val done = perms.count { granted(it) }
        body.addView(
            Step.label(
                this, "$done / ${perms.size} 완료",
                if (done == perms.size) Look.MINT else Look.INK_SOFT
            )
        )

        // 피그마 S03: 한 카드에 줄마다 제목 18 Bold · 설명 15 · 오른쪽 알약 배지, 사이 1px 선
        val card = Step.card(this, senior = true)
        perms.forEachIndexed { i, p ->
            if (i > 0) card.addView(Step.divider(this))
            val ok = granted(p)
            card.addView(
                Step.row(
                    this, 0, "", Look.CARD, Look.INK, p.title, p.desc,
                    right = Step.badge(
                        this, if (ok) "완료" else "필수",
                        if (ok) Look.MINT else Look.DANGER,
                        if (ok) Look.MINT_TINT else Look.DANGER_TINT
                    ).apply { textSize = 13f },
                    dot = false, senior = true
                ).apply {
                    isClickable = true
                    setOnClickListener { p.open() }
                }
            )
        }
        body.addView(card)

        findViewById<Button>(R.id.btn_next).text =
            if (done == perms.size) "보호 시작하기" else "마지막 설정 열기"
    }
}
