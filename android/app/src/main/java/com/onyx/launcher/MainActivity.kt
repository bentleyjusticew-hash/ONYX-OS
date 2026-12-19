package com.onyx.launcher

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val bg = Color.rgb(9, 10, 13)
    private val primary = Color.rgb(245, 245, 248)
    private val muted = Color.rgb(145, 146, 155)
    private var red = Color.rgb(239, 48, 67)
    private lateinit var prefs: android.content.SharedPreferences
    private lateinit var clock: TextView
    private lateinit var search: EditText
    private lateinit var favorites: LinearLayout
    private lateinit var rootView: LinearLayout
    private lateinit var widgetArea: LinearLayout
    private lateinit var widgetHost: AppWidgetHost
    private val widgetRequest = 7101
    private val wallpaperRequest = 7102
    private lateinit var list: LinearLayout
    private var apps: List<ResolveInfo> = emptyList()
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) updateClock()
            handler.postDelayed(this, 30000)
        }
    }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()
    private fun txt(s: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply { text=s; textSize=size; setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD) }
    private fun bgShape(color: Int, radius: Float) =
        GradientDrawable().apply { setColor(color); cornerRadius=radius }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("onyx_launcher", MODE_PRIVATE)
        widgetHost = AppWidgetHost(this, 4821)
        red = prefs.getInt("accent", Color.rgb(239, 48, 67))
        window.statusBarColor=bg
        window.navigationBarColor=bg
        window.decorView.systemUiVisibility=0
        build()
        refreshApps()
    }

    private fun build() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(20), dp(14), dp(20), dp(10))
        }
        rootView = root
        applyWallpaper()
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        top.addView(TextView(this).apply {
            text = "O"; textSize = 17f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
            setTextColor(Color.WHITE); background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(red) }
        }, LinearLayout.LayoutParams(dp(36), dp(36)))
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(10), 0, 0, 0) }
        brand.addView(txt("ONYX", 15f, primary, true).apply { letterSpacing = .16f })
        brand.addView(txt("HOME", 9f, muted, true).apply { letterSpacing = .18f })
        top.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(TextView(this).apply {
            text = "⚙"; textSize = 19f; gravity = Gravity.CENTER; setTextColor(primary)
            background = bgShape(Color.rgb(29,30,36), dp(15).toFloat())
            setOnClickListener { showCustomize() }
        }, LinearLayout.LayoutParams(dp(42), dp(42)))
        root.addView(top)

        val clockPanel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2), dp(24), 0, dp(18)) }
        clock = txt("", prefs.getFloat("clock_size", 58f), prefs.getInt("clock_color", primary)).apply {
            includeFontPadding = false; typeface = clockTypeface()
        }
        clockPanel.addView(clock)
        clockPanel.addView(txt(SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date()), 12f, muted).apply { setPadding(dp(2), dp(7), 0, 0) })
        root.addView(clockPanel)

        widgetArea = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0,0,0,dp(10)) }
        root.addView(widgetArea, LinearLayout.LayoutParams(-1,-2))
        restoreWidgets()

        val searchWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = bgShape(Color.rgb(27,28,34), dp(17).toFloat()); setPadding(dp(15),0,dp(12),0)
        }
        searchWrap.addView(txt("⌕",25f,muted), LinearLayout.LayoutParams(dp(28),-2))
        search = EditText(this).apply {
            hint = "Find an app"; setHintTextColor(muted); setTextColor(primary); textSize = 14f
            setSingleLine(true); imeOptions = EditorInfo.IME_ACTION_SEARCH; background = null; setPadding(dp(5),0,0,0)
        }
        searchWrap.addView(search, LinearLayout.LayoutParams(0,-1,1f))
        root.addView(searchWrap, LinearLayout.LayoutParams(-1,dp(52)))

        val favHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(2),dp(22),dp(2),dp(10)) }
        favHeader.addView(txt("Pinned",14f,primary,true), LinearLayout.LayoutParams(0,-2,1f))
        favHeader.addView(txt("EDIT",10f,red,true).apply { letterSpacing=.12f; setOnClickListener { showCustomize() } })
        root.addView(favHeader)
        favorites = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        root.addView(favorites, LinearLayout.LayoutParams(-1,dp(82)))

        val appHeader = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(dp(2),dp(20),dp(2),dp(9)) }
        appHeader.addView(txt("Applications",14f,primary,true), LinearLayout.LayoutParams(0,-2,1f))
        appHeader.addView(txt("A–Z",10f,muted,true).apply { letterSpacing=.1f })
        root.addView(appHeader)
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled=false; isFillViewport=true }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { render(s?.toString().orEmpty()) }
            override fun afterTextChanged(s:Editable?) {}
        })
    }

    private fun refreshApps() {
        val intent=Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps=packageManager.queryIntentActivities(intent,0)
            .filter { it.activityInfo.packageName!=packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        if (!prefs.getBoolean("favorites_initialized", false)) {
            val preferred = listOf("com.google.android.youtube", "com.android.chrome", "com.spotify.music", "com.discord", "com.google.android.apps.maps")
            val initial = preferred.filter { pkg -> apps.any { it.activityInfo.packageName == pkg } }
                .ifEmpty { apps.take(5).map { it.activityInfo.packageName } }
            prefs.edit().putStringSet("favorites", initial.toSet()).putBoolean("favorites_initialized", true).apply()
        }
        render(search.text?.toString().orEmpty())
    }

    private fun launch(info: ResolveInfo) {
        packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let {
            try { startActivity(it) } catch (_:Exception) {}
        }
    }

    private fun appOptions(info: ResolveInfo) {
        val name=info.loadLabel(packageManager).toString()
        val pinned = prefs.getStringSet("favorites", emptySet())?.contains(info.activityInfo.packageName) == true
        val actions = arrayOf("Open app", "App info", if (pinned) "Remove from favourites" else "Add to favourites")
        AlertDialog.Builder(this).setTitle(name).setItems(actions) { _,which ->
            when (which) {
                0 -> launch(info)
                1 -> startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:"+info.activityInfo.packageName)))
                2 -> toggleFavourite(info)
            }
        }.show()
    }

    private fun makeAppRow(info: ResolveInfo): View {
        val name = info.loadLabel(packageManager).toString()
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10),dp(8),dp(12),dp(8))
            background = bgShape(Color.rgb(20,21,26),dp(15).toFloat())
            isClickable = true; isFocusable = true
            setOnClickListener { launch(info) }
            setOnLongClickListener { appOptions(info); true }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(info.loadIcon(packageManager)); contentDescription=name; scaleType=ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(40),dp(40)))
            addView(txt(name,14f,primary,true).apply { maxLines=1; ellipsize=android.text.TextUtils.TruncateAt.END },
                LinearLayout.LayoutParams(0,-2,1f).apply { leftMargin=dp(13) })
            addView(txt("›",22f,muted))
        }.also { it.layoutParams=LinearLayout.LayoutParams(-1,dp(58)).apply { bottomMargin=dp(7) } }
    }

    private fun toggleFavourite(info: ResolveInfo) {
        val current = (prefs.getStringSet("favorites", emptySet()) ?: emptySet()).toMutableSet()
        val pkg = info.activityInfo.packageName
        if (!current.add(pkg)) current.remove(pkg)
        prefs.edit().putStringSet("favorites", current).apply()
        render(search.text?.toString().orEmpty())
    }

    private fun showSettings() {
        val labels = arrayOf("ONYX Red", "Crimson", "Electric Blue", "Violet", "Emerald")
        val colors = intArrayOf(Color.rgb(239,48,67), Color.rgb(190,35,55), Color.rgb(55,145,255), Color.rgb(155,95,255), Color.rgb(45,190,125))
        AlertDialog.Builder(this).setTitle("ONYX settings")
            .setItems(labels) { _, index ->
                red = colors[index]
                prefs.edit().putInt("accent", red).apply()
                build()
                refreshApps()
            }.setNegativeButton("Close", null).show()
    }

    private fun renderFavorites() {
        favorites.removeAllViews()
        val pinnedPackages = prefs.getStringSet("favorites", emptySet()) ?: emptySet()
        val pinned = apps.filter { it.activityInfo.packageName in pinnedPackages }.take(5)
        pinned.forEach { info ->
            val name = info.loadLabel(packageManager).toString()
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                background = bgShape(Color.rgb(23,24,30),dp(16).toFloat())
                isClickable = true; isFocusable = true
                setOnClickListener { launch(info) }; setOnLongClickListener { appOptions(info); true }
            }
            item.addView(ImageView(this).apply {
                setImageDrawable(info.loadIcon(packageManager)); contentDescription=name; scaleType=ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(35),dp(35)))
            item.addView(txt(name,9f,muted).apply {
                gravity=Gravity.CENTER; maxLines=1; ellipsize=android.text.TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(dp(66),dp(17)).apply { topMargin=dp(5) })
            favorites.addView(item,LinearLayout.LayoutParams(0,dp(78)).apply { weight=1f; marginEnd=dp(7) })
        }
    }

    private fun render(filter:String) {
        if (!::list.isInitialized) return
        val q=filter.trim()
        favorites.visibility=if(q.isEmpty()) View.VISIBLE else View.GONE
        if(q.isEmpty()) renderFavorites()
        list.removeAllViews()
        val shown=apps.filter { it.loadLabel(packageManager).toString().contains(q,true) }
        var last=""
        shown.forEach { info ->
            val name=info.loadLabel(packageManager).toString()
            val letter=name.firstOrNull()?.uppercaseChar()?.toString() ?: "#"
            if(q.isEmpty() && letter!=last) {
                list.addView(txt(letter,10f,red,true).apply { letterSpacing=.14f; setPadding(dp(3),dp(9),0,dp(5)) })
                last=letter
            }
            list.addView(makeAppRow(info))
        }
        if(shown.isEmpty()) list.addView(txt("No matching apps",14f,muted).apply {
            gravity=Gravity.CENTER; setPadding(0,dp(35),0,dp(35))
        })
    }


    private fun clockTypeface() = when (prefs.getString("clock_font","light")) {
        "serif" -> Typeface.create("serif",Typeface.NORMAL)
        "mono" -> Typeface.create("monospace",Typeface.NORMAL)
        "bold" -> Typeface.create("sans-serif",Typeface.BOLD)
        else -> Typeface.create("sans-serif-light",Typeface.NORMAL)
    }
    private fun updateClock() {
        clock.text=SimpleDateFormat(prefs.getString("clock_format","h:mm") ?: "h:mm",Locale.getDefault()).format(Date())
        clock.textSize=prefs.getFloat("clock_size",66f)
        clock.setTextColor(prefs.getInt("clock_color",primary))
        clock.typeface=clockTypeface()
    }
    private fun showCustomize() {
        AlertDialog.Builder(this).setTitle("Home screen")
            .setItems(arrayOf("Clock","Wallpaper","Add widget","Accent colour")) { _,i ->
                when(i) { 0->clockOptions(); 1->backgroundOptions(); 2->pickWidget(); 3->showSettings() }
            }.show()
    }
    private fun clockOptions() {
        val options=arrayOf("12-hour clock","24-hour clock","12-hour + seconds","24-hour + seconds",
            "Clean font","Bold font","Serif font","Monospace font","Smaller clock","Larger clock",
            "White text","ONYX red text","Blue text")
        AlertDialog.Builder(this).setTitle("Clock style").setItems(options) { _,i ->
            val e=prefs.edit()
            when(i) {
                0->e.putString("clock_format","h:mm"); 1->e.putString("clock_format","HH:mm")
                2->e.putString("clock_format","h:mm:ss"); 3->e.putString("clock_format","HH:mm:ss")
                4->e.putString("clock_font","light"); 5->e.putString("clock_font","bold")
                6->e.putString("clock_font","serif"); 7->e.putString("clock_font","mono")
                8->e.putFloat("clock_size",54f); 9->e.putFloat("clock_size",76f)
                10->e.putInt("clock_color",Color.WHITE); 11->e.putInt("clock_color",Color.rgb(239,48,67))
                12->e.putInt("clock_color",Color.rgb(70,155,255))
            }
            e.apply(); updateClock()
        }.show()
    }
    private fun backgroundOptions() {
        AlertDialog.Builder(this).setTitle("Wallpaper")
            .setItems(arrayOf("ONYX black","Crimson glow","Midnight blue","Purple dusk","Choose photo")) { _,i ->
                when(i) {
                    0,1,2,3 -> { prefs.edit().remove("wallpaper").putString("background",arrayOf("black","red","blue","purple")[i]).apply(); applyWallpaper() }
                    4 -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),wallpaperRequest)
                }
            }.show()
    }
    private fun applyWallpaper() {
        if (!::rootView.isInitialized) return
        val saved=prefs.getString("wallpaper",null)
        if(saved!=null) try {
            contentResolver.openInputStream(Uri.parse(saved))?.use { rootView.background=Drawable.createFromStream(it,null) }
            return
        } catch(_:Exception) { prefs.edit().remove("wallpaper").apply() }
        val colors=when(prefs.getString("background","black")) {
            "red"->intArrayOf(Color.rgb(48,8,18),Color.rgb(10,10,14),bg)
            "blue"->intArrayOf(Color.rgb(8,22,54),Color.rgb(10,10,14),bg)
            "purple"->intArrayOf(Color.rgb(38,12,55),Color.rgb(10,10,14),bg)
            else->intArrayOf(bg,bg)
        }
        rootView.background=GradientDrawable(GradientDrawable.Orientation.TL_BR,colors)
    }
    private fun pickWidget() {
        val id=widgetHost.allocateAppWidgetId()
        startActivityForResult(Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id),widgetRequest)
    }
    private fun restoreWidgets() {
        try {
            widgetHost.startListening()
            widgetHost.appWidgetIds.forEach { id ->
                AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.let { attachWidget(id,it) }
            }
        } catch(_:Exception) {}
    }
    private fun attachWidget(id:Int,info:AppWidgetProviderInfo) {
        try {
            val v=widgetHost.createView(this,id,info)
            v.setAppWidget(id,info)
            widgetArea.addView(v,LinearLayout.LayoutParams(-1,-2).apply { bottomMargin=dp(12) })
        } catch(_:Exception) {}
    }
    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?) {
        super.onActivityResult(requestCode,resultCode,data)
        if(requestCode==wallpaperRequest && resultCode==RESULT_OK) data?.data?.let { uri ->
            try { contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch(_:Exception) {}
            prefs.edit().putString("wallpaper",uri.toString()).apply(); applyWallpaper()
        }
        if(requestCode==widgetRequest) {
            val id=data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1) ?: -1
            if(resultCode==RESULT_OK && id>=0) {
                val info=AppWidgetManager.getInstance(this).getAppWidgetInfo(id)
                if(info!=null) attachWidget(id,info) else widgetHost.deleteAppWidgetId(id)
            } else if(id>=0) widgetHost.deleteAppWidgetId(id)
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(tick); tick.run()
        if(::list.isInitialized) refreshApps()
    }
    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onDestroy() { try { widgetHost.stopListening() } catch (_:Exception) {}; super.onDestroy() }
}
