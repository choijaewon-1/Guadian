package com.flyai.adalert

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/**
 * 가족 연결. **숫자만 입력.**
 *
 * 보호자 폰 [새 가족 만들기] → 여섯 자리 아이디 + 네 자리 비밀번호 발급, 어르신 폰은
 * 그 두 숫자만 입력. 이메일 주소를 받지 않는 이유: [Family] 참고 — 어르신 폰에서
 * 주소를 오타 없이 치는 것부터가 벽.
 *
 * 피그마 v2에 이 화면 없음(01 계정과 역할 선택 사이의 자리). 01 계정 만들기와 같은
 * 뼈대(앱바 + 24 Bold 제목 + 라벨/BigField + 하단 BigButton)에 DS 토큰만 적용.
 */
class LoginActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        Insets.apply(this)

        findViewById<ImageView>(R.id.btn_back).setOnClickListener { finish() }
        // 만든 아이디·비밀번호 안내 상자 — 연한 파랑 #E8F0FF · r16 · 테두리 없음 (DS v2 카드 규격)
        findViewById<LinearLayout>(R.id.box_made).background =
            Look.box(this, Look.MINT_TINT, null, Look.RADIUS_CARD)

        // 글꼴·굵기: 스타일(BigButton 17 Bold · LineButton 16 Medium · SectionLabel 14 Bold)에서 지정
        val join = findViewById<Button>(R.id.btn_join)
        val create = findViewById<Button>(R.id.btn_create)
        val code = findViewById<EditText>(R.id.input_code)
        val pin = findViewById<EditText>(R.id.input_pin)
        val msg = findViewById<TextView>(R.id.text_message)
        val madeBox = findViewById<LinearLayout>(R.id.box_made)
        val made = findViewById<TextView>(R.id.text_made)

        join.setOnClickListener {
            msg.text = "잠시만요…"
            Family.joinFamily(code.text.toString().trim(), pin.text.toString().trim()) { error ->
                if (error == null) {
                    // 역할을 골라서 온 어르신 폰 → 준비 화면(S01).
                    // 그냥 연결만 하러 온 경우 → 프로필 고르기.
                    val senior = intent.getStringExtra("role") == Family.ROLE_SENIOR
                    startActivity(
                        Intent(
                            this,
                            if (senior) SeniorSetupActivity::class.java
                            else ProfileActivity::class.java
                        )
                    )
                    finish()
                } else msg.text = error
            }
        }

        create.setOnClickListener {
            msg.text = "만드는 중…"
            Family.createFamily(this) { newCode, newPin, error ->
                if (newCode != null && newPin != null) {
                    // 아이디·비밀번호는 **이 화면에서 한 번** 크게 표시. 어르신 폰에
                    // 옮겨 적어야 하는 값 — 곧바로 다음 화면으로 넘어가면 다시 찾기 어려움.
                    msg.text = ""
                    code.setText(newCode)
                    pin.setText(newPin)
                    madeBox.visibility = View.VISIBLE
                    made.text = "이 두 숫자를 어르신 휴대폰의 안심폰에 넣고 " +
                        "[가족 참여하기]를 누르면 연결됩니다.\n적어 두세요."
                    join.text = "이 폰에서 계속하기"
                } else msg.text = error ?: "만들지 못했습니다."
            }
        }
    }
}
