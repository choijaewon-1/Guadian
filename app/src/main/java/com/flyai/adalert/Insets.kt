package com.flyai.adalert

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets

/**
 * 상태 표시줄·내비게이션 바에 화면이 가리지 않게 여백 추가.
 *
 * ## 필요한 이유
 * 안드로이드 15부터 앱 화면은 기본으로 **상태 표시줄 뒤까지** 그려짐. 예전에는 시스템이
 * 알아서 아래로 내려 주었지만 이제는 앱이 스스로 회피 필요. 시안의 상단 막대(뒤로 화살표)와
 * 시계의 겹침 원인.
 *
 * `android:fitsSystemWindows="true"` 한 줄로도 가능하나, 그 방법은 레이아웃에 적어 둔 여백을
 * **덮어써서** 좌우 20dp가 통째로 사라짐(실제로 목록이 화면 끝에 붙어 나옴).
 * 그래서 원래 여백을 기억해 두고 거기에 더하는 방식.
 */
object Insets {

    fun apply(a: Activity) {
        val content = a.findViewById<ViewGroup>(android.R.id.content)
        val v: View = content.getChildAt(0) ?: return
        val l = v.paddingLeft
        val t = v.paddingTop
        val r = v.paddingRight
        val b = v.paddingBottom
        v.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(l + bars.left, t + bars.top, r + bars.right, b + bars.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    l + insets.systemWindowInsetLeft,
                    t + insets.systemWindowInsetTop,
                    r + insets.systemWindowInsetRight,
                    b + insets.systemWindowInsetBottom
                )
            }
            insets
        }
        v.requestApplyInsets()
    }
}
