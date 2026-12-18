package com.khoidz.supersoundvip

import android.accessibilityservice.AccessibilityService
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.accessibility.AccessibilityEvent
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.File
import kotlin.math.min

enum class AppMode { UNSELECTED, NON_ROOT, ROOT }

data class SpeakerPreset(
    val id: String,
    val displayName: String,
    val groupTag: String,
    val note: String,
    val safeBassStrength: Short,
    val safeLoudnessMb: Int,
    val bandGainsMb: List<Short>
)

object SpeakerCatalog {
    val presets: MutableList<SpeakerPreset> = mutableListOf(
        SpeakerPreset(
            id = "iphone_stereo_glass",
            displayName = "iPhone Stereo Reference (Trong treo, can bang)",
            groupTag = "iPhone",
            note = "Gia lap vocal sang ro + dai tram gon, han che re",
            safeBassStrength = 340,
            safeLoudnessMb = 320,
            bandGainsMb = listOf(180, 220, 320, 360, 260)
        ),
        SpeakerPreset(
            id = "mi10s_harman_dxo",
            displayName = "Xiaomi Mi 10S Dual Harman (Dam am, day tieng)",
            groupTag = "Xiaomi Mi 10S",
            note = "Tang do am mid-low & do mo san khau kieu Mi 10S",
            safeBassStrength = 520,
            safeLoudnessMb = 390,
            bandGainsMb = listOf(420, 340, 200, 260, 240)
        ),
        SpeakerPreset(
            id = "black_shark_sym",
            displayName = "Black Shark Symmetrical Gaming (Ro chi tiet, it meo)",
            groupTag = "Black Shark",
            note = "Can bang buoc chan/hieu ung game va bass gon",
            safeBassStrength = 380,
            safeLoudnessMb = 360,
            bandGainsMb = listOf(220, 160, 280, 440, 340)
        ),
        SpeakerPreset(
            id = "rog_phone_stereo",
            displayName = "ASUS ROG Dual Front Stereo (Mo rong chien truong)",
            groupTag = "ROG Phone",
            note = "Nhan mid-high tach bach, giu tram kiem soat",
            safeBassStrength = 410,
            safeLoudnessMb = 370,
            bandGainsMb = listOf(260, 210, 260, 380, 320)
        ),
        SpeakerPreset(
            id = "galaxy_akg_warm",
            displayName = "Galaxy AKG Tuned Warm (Muot ma, de nghe)",
            groupTag = "Samsung",
            note = "Giam gat dai cao, can bang loi hat",
            safeBassStrength = 360,
            safeLoudnessMb = 310,
            bandGainsMb = listOf(240, 250, 220, 240, 160)
        ),
        SpeakerPreset(
            id = "xperia_cinema_stage",
            displayName = "Sony Xperia Cinema Dynamic (Chi tiet phim anh)",
            groupTag = "Sony",
            note = "Giu do trung thuc cao, tranh nen tieng qua da",
            safeBassStrength = 300,
            safeLoudnessMb = 290,
            bandGainsMb = listOf(190, 230, 260, 310, 250)
        ),
        SpeakerPreset(
            id = "xiaomi_14_ultra_studio",
            displayName = "Xiaomi Flagship Acoustic Studio (Am muot)",
            groupTag = "Xiaomi",
            note = "Giam choi treble, giu vocal noi tu nhien",
            safeBassStrength = 440,
            safeLoudnessMb = 340,
            bandGainsMb = listOf(300, 260, 190, 240, 180)
        ),
        SpeakerPreset(
            id = "redmi_safe_guard",
            displayName = "Redmi Full Series Anti-Crack (Chong re loa don)",
            groupTag = "Redmi",
            note = "Ha nguong clip an toan cho loa don Redmi",
            safeBassStrength = 180,
            safeLoudnessMb = 240,
            bandGainsMb = listOf(60, 200, 340, 260, 80)
        ),
        SpeakerPreset(
            id = "xiaomi_pad_quad",
            displayName = "Xiaomi Pad Quad Wide Stage (Rong deu 4 loa)",
            groupTag = "Xiaomi Pad",
            note = "Mo rong khong gian phim anh, giu bass khong u",
            safeBassStrength = 480,
            safeLoudnessMb = 380,
            bandGainsMb = listOf(360, 290, 200, 280, 300)
        ),
        SpeakerPreset(
            id = "xiaomi_mix_cinema",
            displayName = "Xiaomi MIX Fold Cinema (Rap hat dam am)",
            groupTag = "Xiaomi MIX",
            note = "Do sau tram vua phai, bao ve mang loa khi mo lon",
            safeBassStrength = 540,
            safeLoudnessMb = 400,
            bandGainsMb = listOf(430, 310, 160, 240, 260)
        ),
        SpeakerPreset(
            id = "night_care_zero_clip",
            displayName = "Night Care Zero-Clip (Em tai ban dem)",
            groupTag = "Universal",
            note = "Gain thap nhat de tranh re va moi tai",
            safeBassStrength = 100,
            safeLoudnessMb = 160,
            bandGainsMb = listOf(20, 140, 240, 180, 40)
        )
    )
}

object RootDetector {
    private val suPaths = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su",
        "/product/bin/su", "/apex/com.android.runtime/bin/su",
        "/data/local/bin/su", "/data/local/xbin/su", "/su/bin/su"
    )

    fun isDeviceRooted(): Boolean {
        if (suPaths.any { File(it).exists() }) return true
        return try {
            val proc = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val out = proc.inputStream.bufferedReader().use { it.readText() }
            proc.waitFor()
            out.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }
}

object AntiCrackLimiter {
    const val MAX_BASS_STRENGTH: Short = 600
    const val MAX_LOUDNESS_MB: Int = 550
    const val MAX_BAND_GAIN_MB: Short = 600

    fun sanitize(preset: SpeakerPreset): SpeakerPreset {
        return preset.copy(
            safeBassStrength = min(preset.safeBassStrength.toInt(), MAX_BASS_STRENGTH.toInt()).toShort(),
            safeLoudnessMb = min(preset.safeLoudnessMb, MAX_LOUDNESS_MB),
            bandGainsMb = preset.bandGainsMb.map { it.coerceIn((-450).toShort(), MAX_BAND_GAIN_MB) }
        )
    }
}

class AudioEngineService : Service() {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(303, buildNotification())
        val prefs = getSharedPreferences("supersound_vip_prefs", MODE_PRIVATE)
        val presetId = intent?.getStringExtra("preset_id")
            ?: prefs.getString("active_preset", "mi10s_harman_dxo")
            ?: "mi10s_harman_dxo"
        val mode = intent?.getStringExtra("mode") ?: prefs.getString("app_mode", "NON_ROOT")

        val selected = SpeakerCatalog.presets.find { it.id == presetId } ?: SpeakerCatalog.presets.first()
        val safe = AntiCrackLimiter.sanitize(selected)
        applyEffects(safe)
        if (mode == "ROOT" && RootDetector.isDeviceRooted()) {
            // Safe hook placeholder
        }
        return START_STICKY
    }

    private fun applyEffects(preset: SpeakerPreset) {
        releaseEffects()
        try {
            equalizer = Equalizer(0, 0).apply {
                enabled = true
                val bands = numberOfBands.toInt()
                for (i in 0 until bands) {
                    val gain = preset.bandGainsMb.getOrElse(i) { 0 }
                    val clamped = gain.coerceIn(bandLevelRange[0], bandLevelRange[1]).toShort()
                    setBandLevel(i.toShort(), clamped)
                }
            }
            bassBoost = BassBoost(0, 0).apply {
                enabled = preset.safeBassStrength > 0
                setStrength(preset.safeBassStrength)
            }
            loudness = LoudnessEnhancer(0).apply {
                enabled = preset.safeLoudnessMb > 0
                setTargetGain(preset.safeLoudnessMb)
            }
        } catch (_: Exception) { }
    }

    private fun releaseEffects() {
        equalizer?.release(); equalizer = null
        bassBoost?.release(); bassBoost = null
        loudness?.release(); loudness = null
    }

    private fun buildNotification(): Notification {
        val channelId = "supersound_vip_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(channelId, "Supersound VIP Engine", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
        return Notification.Builder(this, channelId)
            .setContentTitle("Supersound xiaomi vip pro")
            .setContentText("Chong re & giu cau hinh loa dang hoat dong")
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .build()
    }

    override fun onDestroy() {
        releaseEffects()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

class SpeakerAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val prefs = getSharedPreferences("supersound_vip_prefs", MODE_PRIVATE)
            val presetId = prefs.getString("active_preset", "mi10s_harman_dxo")
            val mode = prefs.getString("app_mode", "NON_ROOT")
            startForegroundService(
                Intent(this, AudioEngineService::class.java)
                    .putExtra("preset_id", presetId)
                    .putExtra("mode", mode)
            )
        }
    }
    override fun onInterrupt() {}
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_QUICKBOOT_POWERON) {
            val prefs = context.getSharedPreferences("supersound_vip_prefs", MODE_PRIVATE)
            val presetId = prefs.getString("active_preset", "mi10s_harman_dxo")
            val mode = prefs.getString("app_mode", "NON_ROOT")
            context.startForegroundService(
                Intent(context, AudioEngineService::class.java)
                    .putExtra("preset_id", presetId)
                    .putExtra("mode", mode)
            )
        }
    }
}

class MainActivity : AppCompatActivity() {

    private var currentMode: AppMode = AppMode.UNSELECTED

    private fun styleRoot(root: LinearLayout, glass: Boolean) {
        root.background = if (glass) {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#070A12"), Color.parseColor("#111B33"), Color.parseColor("#1B122B"))
            )
        } else {
            GradientDrawable().apply { setColor(Color.parseColor("#10131A")) }
        }
    }

    private fun styleCard(card: LinearLayout, glass: Boolean, borderColor: String = "#66FFFFFF") {
        card.background = if (glass) {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#337CE8FF"), Color.parseColor("#1A1E2B46"), Color.parseColor("#29B59BFF"))
            ).apply {
                cornerRadius = 64f
                setStroke(3, Color.parseColor(borderColor))
            }
        } else {
            GradientDrawable().apply {
                cornerRadius = 28f
                setColor(Color.parseColor("#1A1F2B"))
                setStroke(2, Color.parseColor(borderColor))
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            card.setRenderEffect(
                if (glass) RenderEffect.createBlurEffect(0.4f, 0.4f, Shader.TileMode.CLAMP) else null
            )
        }
    }

    private fun makeButton(label: String, bgHex: String, glass: Boolean): Button = Button(this).apply {
        text = label
        isAllCaps = false
        setTextColor(Color.parseColor("#F7FAFF"))
        textSize = 15f
        background = GradientDrawable().apply {
            cornerRadius = if (glass) 999f else 20f
            setColor(Color.parseColor(bgHex))
            setStroke(2, Color.parseColor("#77FFFFFF"))
        }
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 18 }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("supersound_vip_prefs", MODE_PRIVATE)
        var glassEnabled = prefs.getBoolean("liquid_glass_enabled", true)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 68, 36, 56)
        }
        styleRoot(root, glassEnabled)

        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(container)

        fun renderGateScreen(errorRedMsg: String? = null) {
            container.removeAllViews()
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(44, 44, 44, 44)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 28 }
            }
            styleCard(card, glassEnabled, if (errorRedMsg != null) "#FF3B5C" else "#66FFFFFF")

            card.addView(TextView(this).apply {
                text = "SUPERSOUND XIAOMI VIP PRO • CHON CHE DO"
                setTextColor(Color.parseColor("#7CE8FF"))
                textSize = 12f
            })
            card.addView(TextView(this).apply {
                text = "Chon Root hoac Non-Root"
                setTextColor(Color.parseColor("#F5F8FF"))
                textSize = 24f
                setPadding(0, 8, 0, 12)
            })

            val glassSwitch = SwitchMaterial(this).apply {
                text = "Bat giao dien Liquid Glass iOS"
                isChecked = glassEnabled
                setTextColor(Color.parseColor("#F5F8FF"))
                setOnCheckedChangeListener { _, checked ->
                    glassEnabled = checked
                    prefs.edit().putBoolean("liquid_glass_enabled", checked).apply()
                    styleRoot(root, glassEnabled)
                    renderGateScreen(errorRedMsg)
                }
            }
            card.addView(glassSwitch)

            if (errorRedMsg != null) {
                card.addView(TextView(this).apply {
                    text = errorRedMsg
                    setTextColor(Color.parseColor("#FF3B5C"))
                    textSize = 14f
                    setPadding(0, 18, 0, 6)
                })
            }

            val btnRoot = makeButton("Vao giao dien ROOT (Can thiep sau)", "#553B1D36", glassEnabled)
            btnRoot.setOnClickListener {
                if (RootDetector.isDeviceRooted()) {
                    currentMode = AppMode.ROOT
                    prefs.edit().putString("app_mode", "ROOT").apply()
                    renderWorkspace(isRoot = true)
                } else {
                    renderGateScreen("May ban khong root, vui long chon Non-Root.")
                }
            }

            val btnNonRoot = makeButton("Vao giao dien NON-ROOT (Tro nang + Shizuku + Autostart)", "#442B7CFF", glassEnabled)
            btnNonRoot.setOnClickListener {
                currentMode = AppMode.NON_ROOT
                prefs.edit().putString("app_mode", "NON_ROOT").apply()
                renderWorkspace(isRoot = false)
            }

            card.addView(btnRoot)
            card.addView(btnNonRoot)

            card.addView(TextView(this).apply {
                text = "Canh bao Root: Can thiep sau co the gay bootloop, mat bao hanh hoac hong loa neu ep gain vuot nguong. May thuong nen chon Non-Root."
                setTextColor(Color.parseColor("#FF8A9B"))
                textSize = 12f
                setPadding(0, 22, 0, 0)
            })
            container.addView(card)
        }

        renderWorkspace = { isRoot ->
            container.removeAllViews()

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 36, 40, 36)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 28 }
            }
            styleCard(header, glassEnabled, if (isRoot) "#FF3B5C" else "#7CE8FF")

            header.addView(TextView(this).apply {
                text = if (isRoot) "CHE DO ROOT • CAN THIEP SAU" else "CHE DO NON-ROOT • TRO NANG + SHIZUKU + AUTOSTART"
                setTextColor(Color.parseColor(if (isRoot) "#FF6B81" else "#7CE8FF"))
                textSize = 12f
            })
            header.addView(TextView(this).apply {
                text = "Supersound xiaomi vip pro"
                setTextColor(Color.parseColor("#F5F8FF"))
                textSize = 22f
                setPadding(0, 6, 0, 8)
            })
            val status = TextView(this).apply {
                text = if (isRoot)
                    "Da xac minh Root • Canh bao: chi dung khi nam ro ROM & mixer"
                else
                    "Can bat: Tro nang + Shizuku/ADB + Autostart de khong bi tat app"
                setTextColor(Color.parseColor("#C7D4EC"))
                textSize = 13f
            }
            header.addView(status)

            header.addView(SwitchMaterial(this).apply {
                text = "Bat giao dien Liquid Glass iOS"
                isChecked = glassEnabled
                setTextColor(Color.parseColor("#F5F8FF"))
                setPadding(0, 14, 0, 0)
                setOnCheckedChangeListener { _, checked ->
                    glassEnabled = checked
                    prefs.edit().putBoolean("liquid_glass_enabled", checked).apply()
                    styleRoot(root, glassEnabled)
                    renderWorkspace(isRoot)
                }
            })
            container.addView(header)

            val pickerCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 36, 40, 36)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 28 }
            }
            styleCard(pickerCard, glassEnabled)

            val labels = SpeakerCatalog.presets.map { "[${it.groupTag}] ${it.displayName}" }
            val spinner = Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, labels)
                setPopupBackgroundResource(android.R.color.background_dark)
            }
            pickerCard.addView(spinner)

            val note = TextView(this).apply {
                text = SpeakerCatalog.presets.first().note
                setTextColor(Color.parseColor("#9FB0CC"))
                textSize = 13f
                setPadding(0, 14, 0, 8)
            }
            pickerCard.addView(note)

            pickerCard.addView(makeButton("Ap dung loa & chong re", "#442B7CFF", glassEnabled).apply {
                setOnClickListener {
                    val item = SpeakerCatalog.presets[spinner.selectedItemPosition]
                    prefs.edit().putString("active_preset", item.id).apply()
                    note.text = item.note
                    startForegroundService(
                        Intent(this@MainActivity, AudioEngineService::class.java)
                            .putExtra("preset_id", item.id)
                            .putExtra("mode", if (isRoot) "ROOT" else "NON_ROOT")
                    )
                    status.text = "Dang bat: ${item.displayName}"
                }
            })
            container.addView(pickerCard)

            val permCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(40, 36, 40, 36)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 28 }
            }
            styleCard(permCard, glassEnabled)

            permCard.addView(makeButton("Mo Tro nang (Accessibility)", "#337CE8FF", glassEnabled).apply {
                setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            })
            permCard.addView(makeButton("Mo Autostart / Quan ly app", "#33B59BFF", glassEnabled).apply {
                setOnClickListener {
                    runCatching { startActivity(Intent("miui.intent.action.OP_AUTO_START")) }
                        .onFailure {
                            startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:$packageName")
                                }
                            )
                        }
                }
            })
            permCard.addView(makeButton("Doi lai Root / Non-Root", "#33FFFFFF", glassEnabled).apply {
                setOnClickListener {
                    currentMode = AppMode.UNSELECTED
                    renderGateScreen()
                }
            })
            container.addView(permCard)
        }

        renderGateScreen()

        setContentView(ScrollView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            gravity = Gravity.TOP
            addView(root)
        })
    }

    private lateinit var renderWorkspace: (Boolean) -> Unit
}
