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
        val root=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(22),dp(18),dp(22),dp(12))
        }
        rootView = root
        applyWallpaper()
        val top=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        top.addView(txt("onyx",17f,primary,true).apply { letterSpacing=.04f },LinearLayout.LayoutParams(0,-2,1f))
        top.addView(txt("⚙",21f,muted,true).apply {
            letterSpacing=.08f; isClickable=true; setPadding(dp(12),dp(6),0,dp(6))
            setOnClickListener { showCustomize() }
        })
        root.addView(top)

        clock=txt("",prefs.getFloat("clock_size",66f),prefs.getInt("clock_color",primary)).apply { includeFontPadding=false; setPadding(0,dp(22),0,0); typeface=clockTypeface() }
        root.addView(clock)
        val date=txt(SimpleDateFormat("EEEE, MMMM d",Locale.getDefault()).format(Date()),13f,muted)
        root.addView(date,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(5); bottomMargin=dp(22) })
        widgetArea=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(0,0,0,dp(10)) }
        root.addView(widgetArea,LinearLayout.LayoutParams(-1,-2))
        restoreWidgets()

        search=EditText(this).apply {
            hint="Search apps"
            setHintTextColor(muted); setTextColor(primary); textSize=15f
            setSingleLine(true); imeOptions=EditorInfo.IME_ACTION_SEARCH
            background=bgShape(Color.rgb(24,25,30),dp(14).toFloat())
            setPadding(dp(16),0,dp(16),0)
        }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(52)))

        val favTitle=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(0,dp(20),0,dp(9))
        }
        favTitle.addView(txt("Favourites",14f,primary,true),LinearLayout.LayoutParams(0,-2,1f))
        favTitle.addView(txt("Edit",11f,red,true).apply { isClickable=true; setOnClickListener { showCustomize() } })
        root.addView(favTitle)
        favorites=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL }
        root.addView(favorites,LinearLayout.LayoutParams(-1,dp(76)))

        val appTitle=LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(0,dp(22),0,dp(10))
        }
        appTitle.addView(txt("All apps",14f,primary,true),LinearLayout.LayoutParams(0,-2,1f))
        appTitle.addView(txt("${apps.size}",11f,muted))
        root.addView(appTitle)

        val scroll=ScrollView(this).apply { isVerticalScrollBarEnabled=false; isFillViewport=true }
        list=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        
        setContentView(root)
        search.addTextChangedListener(object: TextWatcher {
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
        val name=info.loadLabel(packageManager).toString()
        return LinearLayout(this).apply {
            orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER_VERTICAL
            setPadding(dp(2),dp(7),dp(7),dp(7)); minimumHeight=dp(58)
            isClickable=true; isFocusable=true
            setOnClickListener { launch(info) }
            setOnLongClickListener { appOptions(info); true }
            addView(ImageView(this@MainActivity).apply {
                setImageDrawable(info.loadIcon(packageManager)); contentDescription=name
                scaleType=ImageView.ScaleType.FIT_CENTER
            },LinearLayout.LayoutParams(dp(42),dp(42)))
            addView(txt(name,15f,primary).apply {
                maxLines=1; ellipsize=android.text.TextUtils.TruncateAt.END
            },LinearLayout.LayoutParams(0,-2,1f).apply { leftMargin=dp(15) })
            addView(txt("›",21f,Color.rgb(90,92,101)))
        }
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
            val name=info.loadLabel(packageManager).toString()
            val item=LinearLayout(this).apply {
                orientation=LinearLayout.VERTICAL; gravity=Gravity.CENTER
                isClickable=true; isFocusable=true
                setOnClickListener { launch(info) }
                setOnLongClickListener { appOptions(info); true }
            }
            item.addView(ImageView(this).apply {
                setImageDrawable(info.loadIcon(packageManager)); contentDescription=name
                scaleType=ImageView.ScaleType.FIT_CENTER
            },LinearLayout.LayoutParams(dp(45),dp(45)))
            item.addView(txt(name,10f,muted).apply {
                gravity=Gravity.CENTER; maxLines=1
                ellipsize=android.text.TextUtils.TruncateAt.END
            },LinearLayout.LayoutParams(dp(64),dp(20)).apply { topMargin=dp(6) })
            favorites.addView(item,LinearLayout.LayoutParams(0,-1,1f))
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
                list.addView(txt(letter,10f,red,true).apply { setPadding(dp(2),dp(10),0,dp(4)) })
                last=letter
            }
            list.addView(makeAppRow(info))
            list.addView(View(this).apply { setBackgroundColor(Color.rgb(31,32,38)) },
                LinearLayout.LayoutParams(-1,dp(1)).apply { leftMargin=dp(62) })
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
