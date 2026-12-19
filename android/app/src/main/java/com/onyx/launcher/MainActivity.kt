package com.onyx.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val backgroundColor = Color.rgb(10, 10, 13)
    private val secondaryText = Color.rgb(150, 150, 160)
    private val accent = Color.rgb(232, 48, 70)
    private lateinit var appList: LinearLayout
    private lateinit var search: EditText
    private lateinit var scroll: ScrollView
    private var apps: List<android.content.pm.ResolveInfo> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.let { 0 }
        buildHome()
        loadApps()
    }

    private fun rounded(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
            setPadding(dp(24), dp(26), dp(20), dp(12))
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = text("ONYX", 13f, accent, true).apply { letterSpacing = .24f }
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(text("•  YOUR SPACE", 10f, secondaryText, true))
        root.addView(top)

        val time = text(SimpleDateFormat("h:mm", Locale.getDefault()).format(Date()), 54f, Color.WHITE)
        time.setPadding(0, dp(22), 0, 0)
        root.addView(time)

        val date = text(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()), 15f, secondaryText)
        val dateParams = LinearLayout.LayoutParams(-1, -2)
        dateParams.topMargin = dp(1)
        dateParams.bottomMargin = dp(26)
        root.addView(date, dateParams)

        search = EditText(this).apply {
            hint = "Search your apps"
            setHintTextColor(Color.rgb(125, 125, 135))
            setTextColor(Color.WHITE)
            textSize = 15f
            setSingleLine(true)
            background = rounded(Color.rgb(27, 27, 33), dp(18).toFloat())
            setPadding(dp(17), dp(12), dp(17), dp(12))
            compoundDrawablePadding = dp(8)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)))
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(25), 0, dp(10))
        }
        section.addView(text("ALL APPS", 11f, secondaryText, true), LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(text("A–Z", 10f, accent, true))
        root.addView(section)

        scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setVerticalScrollBarEnabled(false)
        }
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = text("LONG-PRESS AN APP FOR OPTIONS", 9f, Color.rgb(95, 95, 105)).apply {
            gravity = Gravity.CENTER
            letterSpacing = .12f
            setPadding(0, dp(12), 0, dp(4))
        }
        root.addView(footer)
        setContentView(root)
    }

    private fun loadApps() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        renderApps(search.text?.toString().orEmpty())
    }

    private fun renderApps(filter: String) {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        val filtered = apps.filter {
            it.loadLabel(packageManager).toString().contains(filter.trim(), true)
        }

        var previousLetter = ""
        for (info in filtered) {
            val name = info.loadLabel(packageManager).toString()
            val firstLetter = name.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            if (filter.isBlank() && firstLetter != previousLetter) {
                val heading = text(firstLetter, 11f, accent, true)
                heading.setPadding(dp(2), dp(13), 0, dp(4))
                appList.addView(heading)
                previousLetter = firstLetter
            }

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(2), dp(8), dp(6), dp(8))
                minimumHeight = dp(62)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let {
                        try { startActivity(it) } catch (_: Exception) {}
                    }
                }
                setOnLongClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(name)
                        .setItems(arrayOf("Open", "App info")) { _, which ->
                            if (which == 0) {
                                packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let {
                                    try { startActivity(it) } catch (_: Exception) {}
                                }
                            } else {
                                val details = Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:" + info.activityInfo.packageName)
                                )
                                startActivity(details)
                            }
                        }.show()
                    true
                }
            }

            val icon = ImageView(this).apply {
                setImageDrawable(info.loadIcon(packageManager))
                contentDescription = name
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(43), dp(43)))
            val title = text(name, 16f, Color.rgb(242, 242, 246))
            title.maxLines = 1
            title.ellipsize = android.text.TextUtils.TruncateAt.END
            val titleParams = LinearLayout.LayoutParams(0, -2, 1f)
            titleParams.leftMargin = dp(17)
            row.addView(title, titleParams)
            row.addView(text("›", 24f, Color.rgb(85, 85, 96)))
            appList.addView(row)
            val divider = View(this).apply { setBackgroundColor(Color.rgb(34, 34, 41)) }
            val dividerParams = LinearLayout.LayoutParams(-1, dp(1))
            dividerParams.leftMargin = dp(60)
            appList.addView(divider, dividerParams)
        }

        if (filtered.isEmpty()) {
            val empty = text("No apps found", 14f, secondaryText)
            empty.gravity = Gravity.CENTER
            empty.setPadding(0, dp(35), 0, dp(35))
            appList.addView(empty)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::appList.isInitialized) loadApps()
    }
}
