package com.firelauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Spannable
import android.text.SpannableString
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.view.*
import android.widget.*
import java.util.Calendar

class MainActivity : Activity() {

    // ===== Edite aqui os pacotes dos apps (tenta na ordem) =====
    private val LIVE_TV = arrayOf("com.amazon.tv.livetv")
    private val YOUTUBE = arrayOf("com.amazon.firetv.youtube", "com.google.android.youtube.tv")
    private val NETFLIX = arrayOf("com.netflix.ninja")
    private val PRIME = arrayOf("com.amazon.firebat", "com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient")
    private val DISNEY = arrayOf("com.disney.disneyplus")
    private val FILES = arrayOf("com.android.documentsui", "com.google.android.documentsui", "com.lonelycatgames.Xplore",
        "nextapp.fx", "com.estrongs.android.pop", "com.mixplorer", "com.ghisler.android.TotalCommander")
    // ===========================================================

    private val WHITE = Color.WHITE
    private val GLASS = 0x8C283058.toInt()
    private val FOCUS = 0xB0828CD2.toInt()
    private val DIAS = arrayOf("Domingo", "Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado")
    private val MESES = arrayOf("janeiro", "fevereiro", "março", "abril", "maio", "junho", "julho", "agosto", "setembro", "outubro", "novembro", "dezembro")

    private lateinit var root: FrameLayout
    private lateinit var dateTv: TextView
    private lateinit var greetTv: TextView
    private lateinit var subTv: TextView
    private lateinit var tileRow: LinearLayout
    private var overlay: View? = null
    private var sleepV: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable { override fun run() { refresh(); handler.postDelayed(this, 15000) } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun shape(fill: Int, r: Float, stroke: Int = 0, sw: Int = 0) = GradientDrawable().apply {
        setColor(fill); cornerRadius = r; if (sw > 0) setStroke(sw, stroke)
    }

    private fun focusBg(normal: Int, focus: Int, r: Float, nStroke: Int = 0) = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_focused), shape(focus, r, WHITE, dp(3)))
        addState(intArrayOf(), shape(normal, r, nStroke, if (nStroke != 0) dp(1) else 0))
    }

    private fun <T : View> T.ring(): T {
        isFocusable = true
        setOnFocusChangeListener { v, f ->
            val s = if (f) 1.07f else 1f
            v.animate().scaleX(s).scaleY(s).setDuration(140).start()
            v.translationZ = if (f) dp(8).toFloat() else 0f
        }
        return this
    }

    private fun txt(t: CharSequence, size: Float, color: Int = WHITE, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun chip(t: String, on: Boolean = false, a: () -> Unit) = txt(t, 14f, if (on) WHITE else 0xCCFFFFFF.toInt()).apply {
        setPadding(dp(14), dp(7), dp(14), dp(7)); gravity = Gravity.CENTER
        background = focusBg(if (on) 0x73969FDC else 0, 0x55FFFFFF, dp(40).toFloat())
        ring(); setOnClickListener { a() }
    }

    private fun tile(logo: View, label: String, w: Float, a: () -> Unit): View {
        val t = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            background = focusBg(GLASS, FOCUS, dp(16).toFloat(), 0x14FFFFFF)
            ring(); setOnClickListener { a() }
        }
        t.addView(logo, LinearLayout.LayoutParams(-2, dp(52)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        t.addView(txt(label, 15f).apply { gravity = Gravity.CENTER; setPadding(0, dp(6), 0, 0) })
        tileRow.addView(t, LinearLayout.LayoutParams(0, dp(120), w).apply { setMargins(dp(6), 0, dp(6), 0) })
        return t
    }

    private fun logo(t: CharSequence, size: Float, color: Int = WHITE, face: Typeface = Typeface.DEFAULT_BOLD) =
        txt(t, size, color).apply { typeface = face; gravity = Gravity.CENTER }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        root = FrameLayout(this).apply { clipChildren = false }
        root.addView(Wallpaper(this))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false
            setPadding(dp(36), dp(22), dp(36), dp(24))
        }
        root.addView(col, FrameLayout.LayoutParams(-1, -1))

        // Barra superior
        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; clipChildren = false }
        top.addView(chip("🏠  Início", true) { closeOverlay() })
        top.addView(chip("🔔  Aplicativos") { showApps() })
        top.addView(chip("⚙️  Configurações") { openSettings() })
        top.addView(chip("📁  Arquivos") { openFiles() })
        top.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(txt("📶    🔔    ", 15f))
        top.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"; textSize = 17f; setTextColor(WHITE); typeface = Typeface.DEFAULT_BOLD
        })
        col.addView(top, LinearLayout.LayoutParams(-1, -2))

        // Relógio, data e saudação
        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        hero.addView(TextClock(this).apply {
            format24Hour = "HH:mm"; format12Hour = "HH:mm"; textSize = 100f; setTextColor(WHITE)
            typeface = Typeface.DEFAULT_BOLD; letterSpacing = -0.02f
            setShadowLayer(14f, 0f, 4f, 0x59000000)
            includeFontPadding = false
        })
        dateTv = txt("", 18f, 0xFFF2F2FF.toInt()); hero.addView(dateTv)
        hero.addView(View(this).apply { setBackgroundColor(0x38FFFFFF) },
            LinearLayout.LayoutParams(dp(210), dp(1)).apply { setMargins(0, dp(14), 0, dp(12)) })
        greetTv = txt("", 26f, WHITE, true); hero.addView(greetTv)
        subTv = txt("", 16f, 0xCCFFFFFF.toInt()); hero.addView(subTv)
        col.addView(hero, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(18) })

        col.addView(View(this), LinearLayout.LayoutParams(1, 0, 1f))

        // Fileira de apps
        tileRow = LinearLayout(this).apply { clipChildren = false; clipToPadding = false }
        tile(logo("📺", 34f), "TV ao Vivo", 1.15f) { openPkg("TV ao Vivo", LIVE_TV) }
        tile(logo("▶", 20f).apply {
            background = shape(0xFFFF0000.toInt(), dp(10).toFloat()); setPadding(dp(16), dp(4), dp(16), dp(4))
        }, "YouTube", 1f) { openPkg("YouTube", YOUTUBE) }
        tile(logo("N", 44f, 0xFFE50914.toInt()), "Netflix", 1f) { openPkg("Netflix", NETFLIX) }
        val prime = SpannableString("prime\nvideo").apply {
            setSpan(ForegroundColorSpan(0xFF00A8E1.toInt()), 0, 5, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        tile(logo(prime, 16f).apply { setLineSpacing(0f, 0.85f) }, "", 1f) { openPkg("Prime Video", PRIME) }
        tile(logo("Disney+", 24f, WHITE, Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)), "", 1f) { openPkg("Disney+", DISNEY) }
        tile(logo("●●●\n●●●\n●●●", 9f).apply { letterSpacing = 0.4f }, "Aplicativos", 1f) { showApps() }
        col.addView(tileRow, LinearLayout.LayoutParams(-1, -2))

        // Barra inferior
        val dock = LinearLayout(this).apply {
            gravity = Gravity.CENTER; clipChildren = false
            background = shape(0x80283058.toInt(), dp(40).toFloat(), 0x30FFFFFF, dp(1))
            setPadding(dp(14), dp(6), dp(14), dp(6))
        }
        dock.addView(chip("⚙️  Configurações") { openSettings() })
        dock.addView(chip("📁  Meus Arquivos") { openFiles() })
        dock.addView(chip("📡  Espelhamento") { openMirroring() })
        dock.addView(chip("⏻  Desligar") { sleepScreen() })
        col.addView(dock, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(14) })

        setContentView(root)
        focusFirst()
    }

    private fun focusFirst() { tileRow.getChildAt(0).post { tileRow.getChildAt(0).requestFocus() } }

    override fun onResume() { super.onResume(); handler.post(tick) }
    override fun onPause() { super.onPause(); handler.removeCallbacks(tick) }

    override fun onNewIntent(i: Intent?) {
        super.onNewIntent(i)
        closeOverlay(); focusFirst()
    }

    private fun refresh() {
        val c = Calendar.getInstance(); val h = c.get(Calendar.HOUR_OF_DAY)
        dateTv.text = String.format("%s, %02d de %s de %d", DIAS[c.get(Calendar.DAY_OF_WEEK) - 1],
            c.get(Calendar.DAY_OF_MONTH), MESES[c.get(Calendar.MONTH)], c.get(Calendar.YEAR))
        greetTv.text = (if (h < 5) "Boa madrugada" else if (h < 12) "Bom dia" else if (h < 18) "Boa tarde" else "Boa noite") + "!"
        subTv.text = if (h in 5..11) "Tenha um ótimo dia ☀️" else if (h in 12..17) "Aproveite sua tarde 🌤️" else "Que sua noite seja tranquila ✨"
    }

    private fun toast(m: String) = Toast.makeText(this, m, Toast.LENGTH_LONG).show()

    private fun openPkg(name: String, pkgs: Array<String>, hint: String = "não está instalado") {
        for (p in pkgs) {
            val i = packageManager.getLeanbackLaunchIntentForPackage(p) ?: packageManager.getLaunchIntentForPackage(p)
            if (i != null) { try { startActivity(i); return } catch (e: Exception) { } }
        }
        toast("$name $hint")
    }

    private fun tryIntents(name: String, vararg intents: Intent) {
        for (i in intents) {
            try { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); return } catch (e: Exception) { }
        }
        toast("$name indisponível neste aparelho")
    }

    private fun openSettings() = tryIntents("Configurações", Intent(Settings.ACTION_SETTINGS))
    private fun openMirroring() {
        try { startActivity(Intent("android.settings.CAST_SETTINGS")); return } catch (e: Exception) { }
        toast("Espelhamento: segure o botão Início do controle e escolha Espelhamento")
    }
    private fun openFiles() = openPkg("Gerenciador de arquivos", FILES, "não encontrado. Instale um (ex.: X-plore ou FX)")

    // "Desligar": tela preta até apertar qualquer botão (o Fire TV não deixa apps desligarem a TV)
    private fun sleepScreen() {
        val b = View(this).apply { setBackgroundColor(Color.BLACK) }
        root.addView(b, FrameLayout.LayoutParams(-1, -1)); sleepV = b
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (sleepV != null) {
            if (e.action == KeyEvent.ACTION_UP) { root.removeView(sleepV); sleepV = null }
            return true
        }
        return super.dispatchKeyEvent(e)
    }

    override fun onBackPressed() { if (overlay != null) closeOverlay() }

    private fun closeOverlay() { overlay?.let { root.removeView(it) }; overlay = null }

    private fun launch(pkg: String) {
        val i = packageManager.getLeanbackLaunchIntentForPackage(pkg) ?: packageManager.getLaunchIntentForPackage(pkg)
        if (i != null) { closeOverlay(); startActivity(i) }
    }

    private fun showApps() {
        closeOverlay()
        val pm = packageManager
        val seen = HashSet<String>(); val list = ArrayList<ResolveInfo>()
        for (cat in arrayOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER))
            for (r in pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(cat), 0))
                if (r.activityInfo.packageName != packageName && seen.add(r.activityInfo.packageName)) list.add(r)
        list.sortBy { it.loadLabel(pm).toString().lowercase() }

        val box = FrameLayout(this).apply { setBackgroundColor(0xF20B0F17.toInt()); isClickable = true }
        val v = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(48), dp(30), dp(48), dp(20)) }
        v.addView(txt("Aplicativos", 26f, WHITE, true).apply { setPadding(0, 0, 0, dp(14)) })
        val ctx: Context = this
        val g = GridView(this).apply {
            numColumns = 6; stretchMode = GridView.STRETCH_COLUMN_WIDTH
            horizontalSpacing = dp(10); verticalSpacing = dp(10)
            selector = shape(0x40FFFFFF, dp(12).toFloat(), WHITE, dp(2))
            adapter = object : BaseAdapter() {
                override fun getCount() = list.size
                override fun getItem(p: Int): Any = list[p]
                override fun getItemId(p: Int) = p.toLong()
                override fun getView(p: Int, cv: View?, parent: ViewGroup?): View {
                    val r = list[p]
                    val ll = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(0, dp(10), 0, dp(10)) }
                    ll.addView(ImageView(ctx).apply { setImageDrawable(r.loadIcon(pm)) }, LinearLayout.LayoutParams(dp(56), dp(56)))
                    ll.addView(txt(r.loadLabel(pm), 13f).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.CENTER; setPadding(dp(4), dp(6), dp(4), 0) })
                    return ll
                }
            }
            onItemClickListener = AdapterView.OnItemClickListener { _, _, i, _ -> launch(list[i].activityInfo.packageName) }
        }
        v.addView(g, LinearLayout.LayoutParams(-1, 0, 1f))
        box.addView(v, FrameLayout.LayoutParams(-1, -1))
        root.addView(box, FrameLayout.LayoutParams(-1, -1)); overlay = box
        g.post { g.requestFocus() }
    }
}

class Wallpaper(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(cv: Canvas) {
        cv.save(); cv.scale(width / 1600f, height / 900f)
        p.shader = LinearGradient(0f, 0f, 0f, 620f,
            intArrayOf(0xFF2B2F78.toInt(), 0xFF6A4A9C.toInt(), 0xFFD9708A.toInt(), 0xFFF5A36A.toInt()),
            floatArrayOf(0f, .35f, .7f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, 1600f, 620f, p)
        p.shader = LinearGradient(0f, 340f, 0f, 900f,
            intArrayOf(0xFFE58A74.toInt(), 0xFF6B4F90.toInt(), 0xFF1B2252.toInt()), floatArrayOf(0f, .25f, 1f), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 340f, 1600f, 900f, p)
        p.shader = RadialGradient(1360f, 560f, 520f, 0xB3FFB26B.toInt(), 0x00FFB26B, Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, 1600f, 900f, p)
        val ilha = Path().apply {
            moveTo(360f, 400f); lineTo(760f, 255f); lineTo(960f, 195f); lineTo(1120f, 165f); lineTo(1230f, 205f)
            lineTo(1330f, 275f); lineTo(1520f, 380f); lineTo(1480f, 410f); lineTo(1300f, 420f); lineTo(1180f, 480f)
            lineTo(1000f, 560f); lineTo(760f, 570f); lineTo(520f, 440f); close()
        }
        p.shader = LinearGradient(360f, 165f, 1520f, 570f, intArrayOf(0xFF4E4A3E.toInt(), 0xFF8A5A4C.toInt(), 0xFF3B2D3A.toInt()),
            floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
        cv.drawPath(ilha, p)
        p.shader = null; p.color = 0xB36B6A3C.toInt()
        cv.drawPath(Path().apply { moveTo(960f, 195f); lineTo(1120f, 165f); lineTo(1230f, 205f); lineTo(1160f, 280f); lineTo(1080f, 250f); close() }, p)
        p.color = 0x8CB3705A.toInt()
        cv.drawPath(Path().apply { moveTo(1000f, 330f); lineTo(1180f, 300f); lineTo(1300f, 420f); lineTo(1180f, 480f); lineTo(1100f, 520f); close() }, p)
        cv.restore()
        p.shader = LinearGradient(0f, height * .55f, 0f, height.toFloat(), 0x00101030, 0x99101030.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
    }
}
