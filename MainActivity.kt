package com.nasiriya.balyvibrator

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.preference.PreferenceManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var accessText: TextView
    private lateinit var lastEventText: TextView
    private lateinit var enableSwitch: Switch
    private val prefs by lazy { PreferenceManager.getDefaultSharedPreferences(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 42, 67)
        window.navigationBarColor = Color.rgb(16, 42, 67)
        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) refreshStatus()
    }

    private fun buildScreen() {
        val scroll = ScrollView(this).apply { setBackgroundColor(Color.rgb(245, 248, 252)) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(28))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        scroll.addView(root)

        val heading = TextView(this).apply {
            text = "هزاز طلبات بالي"
            textSize = 25f
            setTextColor(Color.rgb(16, 42, 67))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(heading, matchWrap())

        val subtitle = TextView(this).apply {
            text = "يهز الهاتف عند ظهور إشعار جديد من Baly Biker"
            textSize = 15f
            setTextColor(Color.rgb(75, 85, 99))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(22))
        }
        root.addView(subtitle, matchWrap())

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(Color.WHITE, 18)
            elevation = dp(2).toFloat()
        }
        root.addView(card, matchWrap())

        statusText = TextView(this).apply {
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(16, 42, 67))
        }
        card.addView(statusText, matchWrap())

        accessText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(75, 85, 99))
            setPadding(0, dp(10), 0, dp(14))
        }
        card.addView(accessText, matchWrap())

        val permissionButton = Button(this).apply {
            text = "تفعيل صلاحية الوصول للإشعارات"
            setOnClickListener {
                runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    .onFailure { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        }
        card.addView(permissionButton, matchWrap())

        enableSwitch = Switch(this).apply {
            text = "تشغيل الاهتزاز لإشعارات Baly"
            textSize = 16f
            isChecked = prefs.getBoolean(BalyNotificationListener.KEY_ENABLED, true)
            setPadding(0, dp(14), 0, dp(8))
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean(BalyNotificationListener.KEY_ENABLED, checked).apply()
                refreshStatus()
            }
        }
        card.addView(enableSwitch, matchWrap())

        val testButton = Button(this).apply {
            text = "اختبار الاهتزاز الآن"
            setOnClickListener { VibrationHelper.vibrate(this@MainActivity) }
        }
        card.addView(testButton, matchWrap())

        lastEventText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.rgb(75, 85, 99))
            setPadding(0, dp(18), 0, 0)
        }
        card.addView(lastEventText, matchWrap())

        val note = TextView(this).apply {
            text = "مهم: هذا التطبيق يعتمد على إشعار يصدره Baly عند وصول الطلب. إذا كان الطلب يظهر داخل Baly فقط من دون إشعار أندرويد، فلن يستطيع التطبيق المساعد اكتشافه. التطبيق لا يقرأ محتوى الإشعار ولا يرسل أي بيانات إلى الإنترنت."
            textSize = 14f
            setTextColor(Color.rgb(75, 85, 99))
            setPadding(dp(4), dp(18), dp(4), 0)
        }
        root.addView(note, matchWrap())
        setContentView(scroll)
        refreshStatus()
    }

    private fun refreshStatus() {
        if (!::statusText.isInitialized) return
        val access = hasNotificationAccess()
        val enabled = prefs.getBoolean(BalyNotificationListener.KEY_ENABLED, true)
        statusText.text = when {
            !access -> "الحالة: يحتاج تفعيل الصلاحية"
            !enabled -> "الحالة: الاهتزاز متوقف"
            else -> "الحالة: جاهز لمراقبة إشعارات Baly"
        }
        accessText.text = if (access) {
            "صلاحية الإشعارات مفعّلة لهذا التطبيق."
        } else {
            "اضغط زر الصلاحية، ثم اختر «هزاز طلبات بالي» وفعّل السماح بالوصول إلى الإشعارات."
        }
        val count = prefs.getInt(BalyNotificationListener.KEY_EVENT_COUNT, 0)
        val last = prefs.getLong(BalyNotificationListener.KEY_LAST_EVENT_WALL_MS, 0L)
        val lastText = if (last == 0L) "لم يُرصد إشعار بعد" else {
            SimpleDateFormat("HH:mm:ss - yyyy/MM/dd", Locale.getDefault()).format(Date(last))
        }
        lastEventText.text = "عدد الإشعارات التي تم رصدها: $count\nآخر إشعار: $lastText"
    }

    private fun hasNotificationAccess(): Boolean {
        val enabledListeners = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val expected = ComponentName(this, BalyNotificationListener::class.java)
        return TextUtils.SimpleStringSplitter(':').run {
            setString(enabledListeners)
            var found = false
            while (hasNext()) {
                val component = ComponentName.unflattenFromString(next())
                if (component == expected) found = true
            }
            found
        }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
