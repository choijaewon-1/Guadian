package com.flyai.adalert

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.messaging.FirebaseMessaging

/**
 * 가족 계정과 프로필, 그리고 보호자에게 보여줄 기록.
 *
 * ## 계정이 가족 단위인 이유
 * 기기끼리 QR로 짝을 짓는 방식이 아니라 **계정 하나 안에 프로필 둘** — 두 폰이 같은 계정으로
 * 로그인한 뒤 각자 자기 프로필 선택. 어르신 폰의 조작이 "로그인 한 번, 고르기 한 번"으로 끝나는 구조.
 * QR 방식은 두 폰을 동시에 들고 카메라를 맞춰야 해서 도와줄 사람이 옆에 없으면 진행 불가.
 *
 * ## 남기는 것과 남기지 않는 것
 * 광고 판정은 판정 서버 담당. 여기에는 **무슨 일이 있었는지만** 누적.
 * Firestore 사용 이유는 단 하나 — 보호자 화면의 새로고침 없는 갱신.
 *
 * 주소는 사람이 어디를 다녔는지 그대로 드러내므로 **호스트까지만** 저장
 * (`blog.naver.com` 까지, 그 뒤 경로는 폐기). 보호자에게 필요한 것은
 * "위험한 곳에 갔다"이지 "무엇을 봤다"가 아님.
 */
object Family {

    private const val TAG = "Family"
    private const val PREFS = "family"

    class Profile(val id: String, val name: String, val role: String) {
        val isSenior get() = role == ROLE_SENIOR
    }

    const val ROLE_SENIOR = "senior"
    const val ROLE_GUARDIAN = "guardian"

    private val auth get() = FirebaseAuth.getInstance()
    private val db get() = FirebaseFirestore.getInstance()

    /** 로그인한 가족 계정. 이 값이 곧 가족의 열쇠 */
    val familyId: String? get() = auth.currentUser?.uid

    /** 화면에 보여줄 가족 코드 (여섯 자리 숫자) */
    val code: String? get() = auth.currentUser?.email?.removePrefix("f")?.substringBefore('@')

    /** 이 폰에서 가족을 만들었다면 그때의 비밀번호. 참여한 폰에서는 없음 */
    fun pin(ctx: Context): String? = prefs(ctx).getString("pin", null)

    // ── 로그인 ────────────────────────────────────────────────────────────────
    //
    // 이메일·비밀번호 입력 없음. 어르신 폰에서 이메일 주소를 오타 없이 치는 것부터가 벽이고,
    // 가족 공용 계정이라 개인 이메일을 넣을 이유도 없음. 대신 **숫자만** 입력:
    // 여섯 자리 가족 코드(앱이 생성) + 네 자리 비밀번호(가족이 결정).
    //
    // 파이어베이스는 이메일 형식 필수 → 코드로 주소 생성 —
    // 코드 483920이면 `f483920@adalert.app`. 사용자에게는 노출 없음.

    private fun emailOf(code: String) = "f$code@adalert.app"

    /** 파이어베이스 최소 길이(6자)를 넘기려고 코드와 결합. 외울 것은 네 자리뿐 */
    private fun passOf(code: String, pin: String) = "$code-$pin"

    /**
     * 가족 신규 생성(보호자 폰에서 한 번).
     *
     * **아이디와 비밀번호는 앱이 정해서 안내.** 사용자가 정하면 그 자리에서 하나를 지어내야 하고,
     * 나중에 어르신 폰에 넣을 때 무엇이었는지 다시 혼동. 화면에 적힌 두 숫자를 그대로
     * 옮겨 적기만 하는 편이 유리.
     * 같은 코드를 다른 가족이 쓰고 있을 수 있으므로 몇 번 재추첨.
     */
    fun createFamily(ctx: Context, done: (code: String?, pin: String?, error: String?) -> Unit) {
        val pin = (1000..9999).random().toString()
        fun attempt(left: Int) {
            val code = (100000..999999).random().toString()
            auth.createUserWithEmailAndPassword(emailOf(code), passOf(code, pin))
                .addOnSuccessListener {
                    // 만든 폰에 비밀번호 보관. 연결 코드 화면을 다시 열었을 때
                    // "그때 뭐였더라"가 되면 어르신 폰에 넣을 방법이 없음
                    prefs(ctx).edit().putString("pin", pin).apply()
                    stamp(code)
                    done(code, pin, null)
                }
                .addOnFailureListener { e ->
                    val taken = e.message?.contains("already in use") == true
                    if (taken && left > 0) attempt(left - 1) else done(null, null, message(e))
                }
        }
        attempt(4)
    }

    /**
     * 가족 문서에 **사람이 읽을 수 있는 표시** 기록.
     *
     * 문서 이름 = 로그인 계정의 uid — 보안 규칙이 `families/{문서이름} == 내 uid`로
     * 남의 가족을 막고 있어 변경 불가. 그런데 이 문서에 필드가 하나도 없어
     * 콘솔에서는 뜻 모를 글자 스무 자로만 표시(기울임꼴 = 빈 문서).
     * 하위 컬렉션만 있는 문서라도 필드 한 줄이면 어느 가족인지 바로 식별 가능.
     *
     * 필드 이름이 한글인 이유: **읽는 곳이 콘솔뿐**. 코드에서 이 값으로 검색하지 않음 —
     * 검색하게 되면 그때 영문 이름으로 변경 필요.
     */
    private fun stamp(code: String) {
        val id = familyId ?: return
        db.collection("families").document(id)
            .set(
                mapOf(
                    "가족아이디" to code,
                    "만든날짜" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            )
            .addOnFailureListener { Log.w(TAG, "가족 표시를 남기지 못했다: $it") }
    }

    /** 기존 가족 참여(어르신 폰). 코드와 비밀번호만 필요 */
    fun joinFamily(code: String, pin: String, done: (String?) -> Unit) {
        if (code.length != 6) return done("가족 코드는 여섯 자리 숫자입니다.")
        if (pin.length < 4) return done("비밀번호 네 자리를 적어 주세요.")
        auth.signInWithEmailAndPassword(emailOf(code), passOf(code, pin))
            // 참여 시에도 한 번 기록. 이 표시가 생기기 전에 만든 가족은 문서가 비어 있는데,
            // 어르신 폰이 들어오는 순간 채워짐(merge라 덮어쓰기 없음)
            .addOnSuccessListener { stamp(code); done(null) }
            .addOnFailureListener { done(message(it)) }
    }

    fun signOut(ctx: Context) {
        auth.signOut()
        prefs(ctx).edit().clear().apply()
    }

    /**
     * 파이어베이스 오류 → 어르신도 읽을 수 있는 말로 변환.
     * 원문은 영어 기술 문구라 그대로 띄우면 무슨 일인지 파악 불가
     */
    private fun message(e: Exception): String {
        val m = e.message ?: return "연결에 실패했습니다. 잠시 뒤 다시 해보세요."
        return when {
            "password is invalid" in m || "credential is incorrect" in m ->
                "코드나 비밀번호가 맞지 않습니다."
            "no user record" in m -> "그런 가족 코드가 없습니다."
            "network" in m.lowercase() -> "인터넷 연결을 확인해 주세요."
            else -> "문제가 생겼습니다: $m"
        }
    }

    // ── 프로필 ────────────────────────────────────────────────────────────────

    private fun profilesRef() = db.collection("families")
        .document(familyId ?: "-").collection("profiles")

    fun profiles(done: (List<Profile>) -> Unit) {
        if (familyId == null) return done(emptyList())
        profilesRef().get()
            .addOnSuccessListener { snap ->
                done(snap.documents.map {
                    Profile(
                        it.id,
                        it.getString("name") ?: "이름 없음",
                        it.getString("role") ?: ROLE_SENIOR
                    )
                })
            }
            .addOnFailureListener { Log.w(TAG, "프로필 조회 실패: $it"); done(emptyList()) }
    }

    /**
     * 01-2([NameActivity])에서 받아 둔 이름으로 이 폰의 프로필을 세운다.
     *
     * 그 이름은 여태 이 폰의 [NameActivity.PREFS]에만 있었고 아무도 읽지 않았다 —
     * 프로필을 만드는 곳이 「누가 쓰는 폰인가요?」([ProfileActivity])뿐이었는데
     * 보호자도 어르신도 그 화면을 지나지 않는다. 그래서 홈이 「안녕하세요」에서 멈추고
     * 이름을 부르지 못했다.
     *
     * 가족에 들어간 **직후**에 부른다. 그 전에는 [familyId]가 없어 쓸 곳이 없다.
     * 이미 고른 프로필이 있으면 그대로 둔다 — 두 번 만들면 같은 사람이 둘이 된다.
     */
    fun claimProfile(ctx: Context, role: String, done: () -> Unit = {}) {
        if (current(ctx) != null) return done()
        val name = NameActivity.savedName(ctx as Activity)
        if (name.isBlank()) return done()
        addProfile(name, role) { p ->
            if (p != null) select(ctx, p)
            done()
        }
    }

    fun addProfile(name: String, role: String, done: (Profile?) -> Unit) {
        if (familyId == null) return done(null)
        val data = mapOf("name" to name, "role" to role, "createdAt" to FieldValue.serverTimestamp())
        profilesRef().add(data)
            .addOnSuccessListener { done(Profile(it.id, name, role)) }
            .addOnFailureListener { Log.w(TAG, "프로필 만들기 실패: $it"); done(null) }
    }

    // ── 이 폰이 누구인가 ──────────────────────────────────────────────────────

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * 이 폰에서 고른 프로필 기억. 앱을 다시 열 때마다 고르게 하면
     * 어르신에게는 그것부터가 벽 — 한 번 고르면 계속 그 프로필
     */
    fun select(ctx: Context, p: Profile) {
        prefs(ctx).edit()
            .putString("profileId", p.id)
            .putString("profileName", p.name)
            .putString("role", p.role)
            .apply()
        registerToken(ctx)
    }

    fun current(ctx: Context): Profile? {
        val pr = prefs(ctx)
        val id = pr.getString("profileId", null) ?: return null
        return Profile(
            id,
            pr.getString("profileName", "") ?: "",
            pr.getString("role", ROLE_SENIOR) ?: ROLE_SENIOR
        )
    }

    /**
     * 이 폰의 알림 주소(FCM 토큰)를 프로필에 기록.
     * 지금은 미사용 — 보호자 폰에 알림을 보내려면 서버가 이 값을 알아야 함
     */
    private fun registerToken(ctx: Context) {
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { saveToken(ctx, it) }
            .addOnFailureListener { Log.w(TAG, "토큰 조회 실패: $it") }
    }

    /** 알림 주소를 이 폰의 프로필에 기록 ([PushService]가 새 토큰을 받았을 때도 호출) */
    fun saveToken(ctx: Context, token: String) {
        val p = current(ctx) ?: return
        if (familyId == null) return
        profilesRef().document(p.id)
            .update(mapOf("fcmToken" to token, "tokenAt" to FieldValue.serverTimestamp()))
            .addOnFailureListener { Log.w(TAG, "토큰 저장 실패: $it") }
    }

    // ── 기록 ──────────────────────────────────────────────────────────────────

    private fun eventsRef() = db.collection("families")
        .document(familyId ?: "-").collection("events")

    /**
     * 위험한 곳 도착 또는 위험한 광고 클릭 차단 기록. **어르신 프로필일 때만** 저장.
     * 미로그인 시 아무 동작 없음 — 계정 없이도 앱 본래 기능은 그대로 동작
     */
    fun logEvent(
        ctx: Context,
        risk: String,
        reason: String,
        host: String?,
        type: String = "none",
        blocked: Boolean = false,
    ) {
        val p = current(ctx) ?: return
        if (!p.isSenior || familyId == null) return
        val data = mapOf(
            "at" to FieldValue.serverTimestamp(),
            "risk" to risk,
            "type" to type,                  // 사칭·개인정보 요구 같은 유형
            "reason" to reason,
            "host" to (host ?: ""),          // 호스트까지만 — 경로 저장 없음
            "blocked" to blocked,
            "profileId" to p.id,
            "profileName" to p.name
        )
        eventsRef().add(data)
            .addOnFailureListener { Log.w(TAG, "기록 실패: $it") }

        // 보호자 알림. **보낼 주소를 여기서 읽어 서버에 함께 전달** —
        // 서버가 파이어베이스를 읽게 하면 모든 가족의 기록을 볼 자격이 생기므로,
        // 그 자격을 만들지 않으려고 방향을 뒤집은 구조.
        // 고위험은 항상 알림. 주의는 **같은 곳을 다시 만났을 때만** —
        // 주의 광고는 하루에도 여러 번 나오므로 매번 알리면 보호자가 알림을 꺼 버림
        val again = seenBefore(ctx, host)
        if (risk == "HIGH" || again)
            notifyGuardians(p.name, risk, type, reason, host, blocked)
    }

    /** 두 주 안에 이 호스트를 이미 만난 적이 있는지 여부. 확인하면서 이번 시각 기록 */
    private fun seenBefore(ctx: Context, host: String?): Boolean {
        if (host.isNullOrEmpty()) return false
        val pr = prefs(ctx)
        val key = "seen_$host"
        val last = pr.getLong(key, 0L)
        val now = System.currentTimeMillis()
        pr.edit().putLong(key, now).apply()
        return last > 0L && now - last < 14L * 24 * 60 * 60 * 1000
    }

    /** 보호자 프로필들의 알림 주소를 읽어 서버에 발송 요청 */
    private fun notifyGuardians(
        who: String, risk: String, type: String, reason: String, host: String?, blocked: Boolean,
    ) {
        profilesRef().whereEqualTo("role", ROLE_GUARDIAN).get()
            .addOnSuccessListener { snap ->
                val tokens = snap.documents.mapNotNull { it.getString("fcmToken") }
                if (tokens.isEmpty()) return@addOnSuccessListener
                // 알림은 **펼치지 않고도** 내용 파악 가능해야 함. 첫 줄에 누구·무슨 유형·어디,
                // 둘째 줄에 판정 이유 그대로.
                // 문구 새로 짓지 않음 — 판정 때 받은 문장 사용(어르신이 읽으라고
                // 쉬운 말로 쓴 문장이라 보호자에게도 그대로 읽힘).
                // spec.md 6 · 위험 유형별 내용 — 제목에 유형(위험 검색 / 악성 도메인 / APK 설치),
                // 본문에 누구·어디·왜.
                val kind = kindOf(type)
                val title = if (risk == "HIGH") when (kind) {
                    KIND_SEARCH -> "위험한 검색 결과를 막았습니다"
                    KIND_APK -> "APK 설치를 막았습니다"
                    else -> "악성 도메인 접속을 막았습니다"
                } else "$kind · 주의가 필요해요"
                val body = buildString {
                    append("$who 님")
                    if (blocked) append("이 위험한 광고를 눌렀습니다") else append("의 휴대폰")
                    append(" · $kind")
                    if (!blocked && !host.isNullOrEmpty()) append("\n$host")
                    append("\n")
                    append(reason)
                }
                tokens.forEach { HttpJudge.notify(it, title, body) }
            }
            .addOnFailureListener { Log.w(TAG, "보호자 조회 실패: $it") }
    }

    // ── 기록 조회 ─────────────────────────────────────────────────────────────

    class Event(
        val at: java.util.Date?,
        val risk: String,
        val type: String,
        val reason: String,
        val host: String,
        val blocked: Boolean,
        val who: String,
        /** 기록 문서의 이름. 보호자가 "확인 완료"를 누를 때 어느 줄인지 가리키는 용도 */
        val id: String = "",
        /** 보호자가 확인을 끝냈다고 표시한 기록 */
        val done: Boolean = false,
    ) {
        /**
         * 위험 유형 — spec.md가 정한 세 가지. 1. 위험 검색 2. 악성 도메인 3. "APK" 설치.
         * 서버가 붙이는 세부 유형(사칭·결제 유도·…)은 모두 "악성 도메인"으로 통합 —
         * 광고가 데려간 **곳**이 위험했다는 뜻
         */
        val typeLabel: String get() = kindOf(type)

        /**
         * **진행이 실제로 멈췄는가** — 차단 지표는 전부 이것으로 센다 (이슈 #46).
         *
         * [blocked]만 세면 안 되는 이유: 그 필드가 true인 경로는 마스크 탭·가드 차단
         * 둘뿐이라(광고가 이미 위험 표시된 뒤라야 함) 실사용에서 거의 안 쌓이고,
         * 제일 흔한 "착지 후 HIGH 쉴드(돌아가기만)"는 blocked=false로 남아 있었다.
         * 그 결과 리포트가 "차단 0건" 아래 "고위험 N건 자동 차단"을 나란히 보여줬다.
         *
         * 기록 쪽도 이제 HIGH 쉴드·APK를 blocked=true로 남기지만, **이미 쌓인 옛
         * 기록**(HIGH+false)이 그대로라 여기서 보정한다. 검색 탐지(type="search")는
         * 제외 — 막은 것이 아니라 알린 것이라 blocked=false가 의도다.
         */
        val stopped: Boolean get() = blocked || (risk == "HIGH" && type != "search")
    }

    const val KIND_SEARCH = "위험 검색"
    const val KIND_DOMAIN = "악성 도메인"
    const val KIND_APK = "APK 설치"
    val KINDS = listOf(KIND_SEARCH, KIND_DOMAIN, KIND_APK)

    /** 기록의 type 값 → 위험 유형 3종 */
    fun kindOf(type: String): String = when (type) {
        "search" -> KIND_SEARCH
        "apk" -> KIND_APK
        else -> KIND_DOMAIN
    }

    /**
     * 보호자 화면에서 호출. 서버 재질의 없이 **바뀔 때마다** 콜백 —
     * 어르신 폰에서 방금 일어난 일이 보호자 화면에 그대로 반영
     */
    fun watchEvents(limit: Long = 50, onChange: (List<Event>) -> Unit): ListenerRegistration? {
        if (familyId == null) return null
        return eventsRef()
            .orderBy("at", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snap, err ->
                if (err != null) { Log.w(TAG, "기록 구독 실패: $err"); return@addSnapshotListener }
                onChange(snap?.documents.orEmpty().map {
                    Event(
                        it.getTimestamp("at")?.toDate(),
                        it.getString("risk") ?: "",
                        it.getString("type") ?: "none",
                        it.getString("reason") ?: "",
                        it.getString("host") ?: "",
                        it.getBoolean("blocked") ?: false,
                        it.getString("profileName") ?: "",
                        it.id,
                        it.getBoolean("done") ?: false
                    )
                })
            }
    }

    /**
     * 한 번만 읽기(주간 리포트). 구독이 필요 없는 화면까지 [watchEvents]로 붙들면
     * 화면을 떠난 뒤에도 연결 잔류
     */
    fun loadEvents(limit: Long = 300, done: (List<Event>) -> Unit) {
        if (familyId == null) return done(emptyList())
        eventsRef().orderBy("at", Query.Direction.DESCENDING).limit(limit).get()
            .addOnSuccessListener { snap ->
                done(snap.documents.map {
                    Event(
                        it.getTimestamp("at")?.toDate(),
                        it.getString("risk") ?: "",
                        it.getString("type") ?: "none",
                        it.getString("reason") ?: "",
                        it.getString("host") ?: "",
                        it.getBoolean("blocked") ?: false,
                        it.getString("profileName") ?: "",
                        it.id,
                        it.getBoolean("done") ?: false
                    )
                })
            }
            .addOnFailureListener { Log.w(TAG, "기록 조회 실패: $it"); done(emptyList()) }
    }

    /**
     * "확인 완료로 처리" (시안 10G). 보호자가 이 건은 끝났다고 표시.
     *
     * 삭제 대신 표시만 남기는 이유: 같은 사이트가 다시 나타났을 때 **전에도 있었다**를
     * 셀 수 있어야 함(반복 위험 사이트). 목록에서는 흐리게 표시
     */
    fun markDone(id: String, done: (Boolean) -> Unit = {}) {
        if (familyId == null || id.isEmpty()) return done(false)
        eventsRef().document(id).update("done", true)
            .addOnSuccessListener { done(true) }
            .addOnFailureListener { Log.w(TAG, "확인 표시 실패: $it"); done(false) }
    }
}
