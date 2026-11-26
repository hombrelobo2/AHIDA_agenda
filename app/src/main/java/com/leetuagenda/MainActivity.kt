package com.leetuagenda

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/** Pantalla de configuración: permisos, hora diaria y opciones. */
class MainActivity : Activity() {

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    private lateinit var prefs: Prefs
    private lateinit var content: LinearLayout

    private val indigo = Color.parseColor("#3949AB")
    private val ok = Color.parseColor("#2E9E6A")
    private val warn = Color.parseColor("#D9822B")
    private val textMain = Color.parseColor("#1B1D29")
    private val textSoft = Color.parseColor("#646A80")
    /** Naranja de AHIDA (fondo del logo). */
    private val ahidaOrange = Color.parseColor("#ED6436")
    /** Naranja AHIDA oscurecido para textos y botones: contraste 4,9:1 con el blanco (el original da 3,2:1). */
    private val ahidaText = Color.parseColor("#C24A20")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        Notifier.refreshChannel(this)   // nombre del canal en el idioma actual

        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
        }
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F4F5FA"))
            addView(content)
            setOnApplyWindowInsetsListener { v, insets ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val b = insets.getInsets(WindowInsets.Type.systemBars())
                    v.setPadding(b.left, b.top, b.right, b.bottom)
                }
                insets
            }
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    private fun dp(v: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(14), dp(16), dp(14))
        background = GradientDrawable().apply {
            setColor(Color.WHITE); cornerRadius = dp(16).toFloat()
        }
    }

    private fun addCard(c: LinearLayout) {
        content.addView(c, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(14) })
    }

    private fun sectionTitle(t: String, color: Int = textSoft) = TextView(this).apply {
        text = t.uppercase()
        setTextColor(color)
        textSize = 12f
        letterSpacing = 0.08f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(4), dp(8), 0, dp(8))
    }

    private fun button(label: String, primary: Boolean = false, color: Int = indigo, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        setTextColor(if (primary) Color.WHITE else color)
        background = GradientDrawable().apply {
            cornerRadius = dp(22).toFloat()
            if (primary) setColor(color) else { setColor(Color.TRANSPARENT); setStroke(dp(1), color) }
        }
        setOnClickListener { onClick() }
    }

    // ---------- Pantalla ----------

    @SuppressLint("UseSwitchCompatOrMaterialCode")
    private fun render() {
        content.removeAllViews()

        content.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 28f
            setTextColor(textMain)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        content.addView(TextView(this).apply {
            text = getString(R.string.main_intro)
            textSize = 15f
            setTextColor(textSoft)
            setPadding(0, dp(6), 0, dp(14))
        })

        // --- Idioma ---
        val langCard = card()
        val langTag = Lang.current(this)
        val langIdx = Lang.OPTIONS.indexOfFirst { it.first == langTag }.coerceAtLeast(0)
        langCard.addView(settingRow(getString(R.string.language), getString(Lang.OPTIONS[langIdx].second), top = 0) {
            val labels = Lang.OPTIONS.map { getString(it.second) }.toTypedArray()
            android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.language))
                .setSingleChoiceItems(labels, langIdx) { d, which ->
                    d.dismiss()
                    if (which != langIdx) Lang.set(this, Lang.OPTIONS[which].first)
                }
                .show()
        })
        addCard(langCard)

        // --- Permisos ---
        content.addView(sectionTitle(getString(R.string.section_permissions)))
        val perms = card()
        permRow(perms, getString(R.string.perm_calendar), getString(R.string.perm_calendar_desc), CalendarRepo.hasPermission(this), true) {
            requestRuntimePerms()
        }
        permRow(perms, getString(R.string.perm_notifications), getString(R.string.perm_notifications_desc), Notifier.canNotify(this), true) {
            if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) requestRuntimePerms()
            else openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, false) {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        }
        permRow(perms, getString(R.string.perm_fullscreen), getString(R.string.perm_fullscreen_desc), Notifier.canFullScreen(this), true) {
            if (Build.VERSION.SDK_INT >= 34) openSettings(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, true)
        }
        permRow(perms, getString(R.string.perm_exact), getString(R.string.perm_exact_desc), Scheduler.canExact(this), true) {
            if (Build.VERSION.SDK_INT >= 31) openSettings(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, true)
        }
        permRow(
            perms, getString(R.string.perm_overlay), getString(R.string.perm_overlay_desc),
            Notifier.canOverlay(this), false
        ) {
            openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true)
        }
        val pm = getSystemService(PowerManager::class.java)
        permRow(
            perms, getString(R.string.perm_battery), getString(R.string.perm_battery_desc),
            pm.isIgnoringBatteryOptimizations(packageName), false
        ) {
            @SuppressLint("BatteryLife")
            val i = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            safeStart(i)
        }
        addCard(perms)

        // --- Horario ---
        content.addView(sectionTitle(getString(R.string.section_when)))
        val sched = card()
        val enable = Switch(this).apply {
            text = getString(R.string.daily_enable)
            textSize = 17f
            setTextColor(textMain)
            isChecked = prefs.enabled
            setOnCheckedChangeListener { _, checked ->
                prefs.enabled = checked
                Scheduler.scheduleDaily(this@MainActivity)
                if (!checked) Scheduler.cancelNag(this@MainActivity)
                render()
            }
        }
        sched.addView(enable)

        sched.addView(settingRow(getString(R.string.alert_time), "%02d:%02d".format(prefs.hour, prefs.minute)) {
            TimePickerDialog(this, { _, h, m ->
                prefs.hour = h; prefs.minute = m
                Scheduler.scheduleDaily(this)
                render()
            }, prefs.hour, prefs.minute, true).show()
        })

        val nagLabel = if (prefs.nagMinutes == 0) getString(R.string.nag_never) else getString(R.string.nag_every, prefs.nagMinutes)
        sched.addView(settingRow(getString(R.string.nag_label), nagLabel) {
            val options = intArrayOf(5, 10, 15, 30, 60, 0)
            val idx = options.indexOf(prefs.nagMinutes)
            prefs.nagMinutes = options[(idx + 1) % options.size]
            render()
        })

        sched.addView(settingRow(getString(R.string.quiet_from), "%02d:00".format(prefs.quietHour)) {
            TimePickerDialog(this, { _, h, _ ->
                prefs.quietHour = if (h == 0) 23 else h
                render()
            }, prefs.quietHour, 0, true).show()
        })

        sched.addView(Switch(this).apply {
            text = getString(R.string.skip_empty)
            textSize = 15f
            setTextColor(textMain)
            isChecked = prefs.skipEmpty
            setPadding(0, dp(12), 0, 0)
            setOnCheckedChangeListener { _, c -> prefs.skipEmpty = c }
        })

        if (prefs.enabled) {
            val status = getString(if (prefs.isDoneToday()) R.string.status_done else R.string.status_pending)
            sched.addView(TextView(this).apply {
                text = status
                textSize = 14f
                setTextColor(if (prefs.isDoneToday()) ok else warn)
                setPadding(0, dp(12), 0, 0)
            })
        }
        addCard(sched)

        // --- Calendarios ---
        content.addView(sectionTitle(getString(R.string.section_calendars)))
        val calCard = card()
        val cals = CalendarRepo.calendars(this)
        if (cals.isEmpty()) {
            calCard.addView(TextView(this).apply {
                text = getString(R.string.calendars_need_perm)
                textSize = 14f; setTextColor(textSoft)
            })
        } else {
            val included = CalendarRepo.includedIds(this).toMutableSet()
            cals.forEach { cal ->
                calCard.addView(android.widget.CheckBox(this).apply {
                    val name = cal.name.ifEmpty { getString(R.string.calendar_unnamed) }
                    text = name + (if (cal.account.isNotEmpty() && cal.account != cal.name) "\n" + cal.account else "") +
                        (if (!cal.synced) "\n" + getString(R.string.calendar_not_synced) else "")
                    textSize = 15f
                    setTextColor(textMain)
                    buttonTintList = android.content.res.ColorStateList.valueOf(cal.color or 0xFF000000.toInt())
                    isChecked = cal.id in included
                    setPadding(dp(4), dp(6), 0, dp(6))
                    setOnCheckedChangeListener { _, c ->
                        if (c) included.add(cal.id) else included.remove(cal.id)
                        prefs.setChosenCalendars(included)
                    }
                })
            }
        }
        calCard.addView(button(getString(R.string.diag_button)) {
            val tv = TextView(this).apply {
                text = CalendarRepo.diagnose(this@MainActivity)
                textSize = 13f
                setTextIsSelectable(true)
                setPadding(dp(20), dp(12), dp(20), dp(12))
            }
            android.app.AlertDialog.Builder(this)
                .setTitle(getString(R.string.diag_title))
                .setView(ScrollView(this).apply { addView(tv) })
                .setPositiveButton(getString(R.string.close), null)
                .show()
        }, fullWidth().apply { topMargin = dp(10) })
        addCard(calCard)

        // --- Probar ---
        content.addView(sectionTitle(getString(R.string.section_test)))
        val test = card()
        test.addView(button(getString(R.string.open_now), primary = true) {
            startActivity(Notifier.agendaIntent(this))
        }, fullWidth())
        test.addView(button(getString(R.string.simulate)) {
            Scheduler.scheduleTest(this, 15)
            Toast.makeText(this, getString(R.string.simulate_toast), Toast.LENGTH_LONG).show()
        }, fullWidth().apply { topMargin = dp(10) })
        test.addView(button(getString(R.string.reset_today)) {
            getSharedPreferences("cfg", MODE_PRIVATE).edit()
                .remove("doneDate").remove("checked_" + prefs.todayKey()).apply()
            render()
        }, fullWidth().apply { topMargin = dp(10) })
        addCard(test)

        content.addView(TextView(this).apply {
            text = getString(R.string.exit_help)
            textSize = 13f
            setTextColor(textSoft)
            setPadding(dp(4), dp(4), dp(4), 0)
        })

        // --- Acerca de ---
        content.addView(sectionTitle(getString(R.string.section_about), ahidaText))
        val about = card()
        // Logo de AHIDA a todo el ancho, con las esquinas redondeadas
        about.addView(ImageView(this).apply {
            setImageResource(R.drawable.ahida_logo)
            contentDescription = getString(R.string.ahida_logo_desc)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = GradientDrawable().apply { setColor(ahidaOrange); cornerRadius = dp(12).toFloat() }
            clipToOutline = true
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(12) })
        val version = try { packageManager.getPackageInfo(packageName, 0).versionName } catch (e: Exception) { "?" }
        about.addView(TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 17f
            setTextColor(textMain)
            typeface = Typeface.DEFAULT_BOLD
        })
        about.addView(TextView(this).apply {
            text = getString(R.string.version, version, BuildConfig.COMMIT)
            textSize = 14f
            setTextColor(textSoft)
            setPadding(0, dp(2), 0, dp(6))
        })
        about.addView(TextView(this).apply {
            text = getString(R.string.ahida_text)
            textSize = 14f
            setTextColor(ahidaText)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(6))
        })
        about.addView(TextView(this).apply {
            text = getString(R.string.about_text)
            textSize = 14f
            setTextColor(textSoft)
        })
        about.addView(button(getString(R.string.manual_button), primary = true, color = ahidaText) {
            safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(MANUAL_URL)))
        }, fullWidth().apply { topMargin = dp(12) })
        about.addView(button(getString(R.string.source_button), color = ahidaText) {
            safeStart(Intent(Intent.ACTION_VIEW, Uri.parse(REPO_URL)))
        }, fullWidth().apply { topMargin = dp(10) })
        about.addView(button(getString(R.string.updates_button), color = ahidaText) {
            safeStart(Intent(Intent.ACTION_VIEW, Uri.parse("$REPO_URL/releases/latest")))
        }, fullWidth().apply { topMargin = dp(10) })
        addCard(about)

        // Pie de página: autoría del código
        content.addView(TextView(this).apply {
            text = getString(R.string.code_by)
            textSize = 12f
            setTextColor(textSoft)
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(10))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }

    companion object {
        const val REPO_URL = "https://github.com/hombrelobo2/AHIDA_agenda"
        /** Manual de uso en PDF: siempre la última versión publicada en el repositorio. */
        const val MANUAL_URL = "$REPO_URL/raw/main/docs/Guia-instalacion-y-uso.pdf"
    }

    private fun fullWidth() =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48))

    private fun permRow(
        parent: LinearLayout, title: String, desc: String, granted: Boolean, required: Boolean, action: () -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(8))
        }
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(TextView(this).apply {
            text = (if (granted) "✓  " else if (required) "⚠  " else "○  ") + title
            textSize = 16f
            setTextColor(if (granted) ok else if (required) warn else textMain)
            typeface = Typeface.DEFAULT_BOLD
        })
        texts.addView(TextView(this).apply {
            text = desc
            textSize = 13f
            setTextColor(textSoft)
        })
        row.addView(texts, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (!granted) {
            row.addView(button(getString(R.string.grant)) { action() },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)).apply { marginStart = dp(10) })
        }
        parent.addView(row)
    }

    private fun settingRow(label: String, value: String, top: Int = 14, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(0, dp(top), 0, dp(4))
        isClickable = true
        setOnClickListener { onClick() }
        addView(TextView(context).apply {
            text = label
            textSize = 15f
            setTextColor(textMain)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        addView(TextView(context).apply {
            text = value
            textSize = 15f
            setTextColor(indigo)
            typeface = Typeface.DEFAULT_BOLD
        })
    }

    // ---------- Permisos ----------

    private fun requestRuntimePerms() {
        val list = mutableListOf(Manifest.permission.READ_CALENDAR)
        if (Build.VERSION.SDK_INT >= 33) list.add(Manifest.permission.POST_NOTIFICATIONS)
        requestPermissions(list.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        render()
    }

    private fun openSettings(action: String, withPackageUri: Boolean = false, extras: Intent.() -> Unit = {}) {
        val i = if (withPackageUri) Intent(action, Uri.parse("package:$packageName")) else Intent(action)
        i.extras()
        safeStart(i)
    }

    private fun safeStart(i: Intent) {
        try {
            startActivity(i)
        } catch (e: Exception) {
            // Algunos fabricantes no tienen esa pantalla: abrir los ajustes de la app
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }
}
