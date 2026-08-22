package com.flyai.adalert

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * 보호자 폰의 알림 수신 자리.
 *
 * 앱이 화면에 떠 있을 때는 [EventListActivity]가 이미 실시간 갱신 — 알림 없이도 보임.
 * 이 서비스의 필요 시점: **보호자가 앱을 보고 있지 않을 때**.
 *
 * 알림 클릭 → 보호 현황으로 바로 이동 — 무슨 일이 있었는지가 거기 있기 때문.
 */
class PushService : FirebaseMessagingService() {

    private companion object {
        const val TAG = "PushService"
        const val CHANNEL = "guardian"
    }

    /**
     * 토큰은 앱 재설치·폰 교체 시 새로 발급. 새로 받으면 프로필에 기록 —
     * 없으면 보호자 폰이 바뀐 뒤로 알림이 조용히 사라짐.
     */
    override fun onNewToken(token: String) {
        Family.saveToken(this, token)
    }

    override fun onMessageReceived(msg: RemoteMessage) {
        val title = msg.notification?.title ?: msg.data["title"] ?: "광고 알리미"
        val body = msg.notification?.body ?: msg.data["body"] ?: ""
        Log.i(TAG, "알림 받음: $title")

        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "보호 알림", NotificationManager.IMPORTANCE_HIGH)
        )
        // 알림 클릭 시 이동 — 위험 기록 목록. 알림을 지워도 거기에 유지.
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, EventListActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        nm.notify(
            System.currentTimeMillis().toInt(),
            Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }
}
