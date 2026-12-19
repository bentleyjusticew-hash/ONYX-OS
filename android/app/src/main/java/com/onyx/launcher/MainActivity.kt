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

class MainActivity : Activity() {
    private val bg = Color.rgb(8, 9, 13)
    private val panel = Color.rgb(19, 20, 27)
    private val red = Color.rgb(255,  forty(),  sixty())
    private lateinit var grid: GridLayout
    private lateinit var search: EditText
    private var apps: List<android.content.pm.ResolveInfo> = emptyList()

    private fun forty() = 55
    private fun sixty() = 65

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        buildHome()
        loadApps()
    }

    private fun rounded(color: Int, radius: Float): GradientDrawable =
        GradientDrawable().apply { setColor(color); cornerRadius = radius }

    private fun label(text: String, size: Float, color: Int, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun buildHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 26, 22, 18)
            setBackgroundColor(bg)
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val brand = label("ONYX", 30f, Color.WHITE, true)
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(label("◆", 23f, red, true))
        root.addView(header)
        root.addView(label("YOUR DEVICE. YOUR CONTROL.", 10f, Color.LTGRAY, true).apply { letterSpacing = .18f })
        val clock = label(java.text.SimpleDateFormat("EEEE, MMM d", java.util.Locale.getDefault()).format(java.util.Date()).uppercase(), 12f, Color.LTGRAY)
        val clockParams = LinearLayout.LayoutParams(-1, -2); clockParams.topMargin = 28
        root.addView(clock, clockParams)

        search = EditText(this).apply {
            hint = "Search apps"; setHintTextColor(Color.GRAY); setTextColor(Color.WHITE)
            textSize = 15f; setSingleLine(true); setPadding(18, 12, 18, 12)
            background = rounded(panel, 22f)
        }
        val sp = LinearLayout.LayoutParams(-1, -2); sp.topMargin = 22
        root.addView(search, sp)
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        val section = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val title = label("APP LIBRARY", 12f, Color.WHITE, true)
        section.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(label("INSTALLED", 10f, red, true))
        val secp = LinearLayout.LayoutParams(-1, -2); secp.topMargin = 24; secp.bottomMargin = 12
        root.addView(section, secp)

        grid = GridLayout(this).apply { columnCount = 4; alignmentMode = GridLayout.ALIGN_BOUNDS }
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(grid) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = TextView(this).apply {
            text = "ONYX  •  ANDROID LAUNCHER  •  v0.1.0"
            textSize = 9f; setTextColor(Color.GRAY); gravity = Gravity.CENTER
            setPadding(0, 16, 0, 4)
        }
        root.addView(footer)
        setContentView(root)
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
        renderApps("")
    }

    private fun renderApps(filter: String) {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val visible = apps.filter { it.loadLabel(packageManager).toString().contains(filter, true) }
        visible.forEach { info ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(4, 12, 4, 12); background = rounded(panel, 18f)
                isClickable = true; isFocusable = true
                setOnClickListener {
                    val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                    if (launch != null) try { startActivity(launch) } catch (_: Exception) {}
                }
                setOnLongClickListener {
                    AlertDialog.Builder(this@MainActivity).setTitle(info.loadLabel(packageManager))
                        .setItems(arrayOf("Open app", "App info")) { _, which ->
                            if (which == 0) {
                                packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) }
                            } else {
                                startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.parse("package:" + info.activityInfo.packageName)))
                            }
                        }.show()
                    true
                }
            }
            val icon = ImageView(this).apply { setImageDrawable(info.loadIcon(packageManager)); contentDescription = info.loadLabel(packageManager) }
            item.addView(icon, LinearLayout.LayoutParams(42, 42))
            val name = label(info.loadLabel(packageManager).toString(), 10f, Color.WHITE)
            name.gravity = Gravity.CENTER; name.maxLines = 2; name.ellipsize = android.text.TextUtils.TruncateAt.END
            val np = LinearLayout.LayoutParams(-1, 34); np.topMargin = 7
            item.addView(name, np)
            val params = GridLayout.LayoutParams().apply {
                width = 0; height = -2; columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(4, 4, 4, 8)
            }
            grid.addView(item, params)
        }
        if (visible.isEmpty()) {
            val empty = label("No matching apps", 14f, Color.GRAY)
            empty.gravity = Gravity.CENTER
            grid.addView(empty, GridLayout.LayoutParams().apply { columnSpec = GridLayout.spec(0, 4); width = -1; height = 120 })
        }
    }

    override fun onResume() { super.onResume(); if (::grid.isInitialized) loadApps() }
}
