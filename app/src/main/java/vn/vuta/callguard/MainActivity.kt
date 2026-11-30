package vn.vuta.callguard

import android.Manifest
import android.app.role.RoleManager
import android.app.TimePickerDialog
import android.content.Context
import android.content.res.Configuration
import androidx.biometric.BiometricPrompt
import androidx.appcompat.app.AppCompatDelegate
import java.util.Locale
import org.json.JSONObject
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.view.Gravity
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.Paint
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import android.graphics.drawable.GradientDrawable
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Constraints
import androidx.work.NetworkType
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {
    private lateinit var store: SpamStore
    private lateinit var status: TextView
    private lateinit var protectionSwitch: SwitchMaterial
    private var adminUnlocked = false
    private var pendingReportBytes: ByteArray? = null
    private var pendingReportMime: String = "text/csv"
    private var gateDialog: AlertDialog? = null
    private val requestPermissions = 2203
    private val pickBlockedContact = 2204
    private val pickProfileAvatar = 2214
    private val txCache = HashMap<String, String>()
    private fun tx(value: String): String = txCache.getOrPut(value) {
        // Translation text is stored in Android resources (values/ and values-en/).
        // Keep the original value as a safe fallback for dynamic or not-yet-migrated text.
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        val resourceName = "tx_" + digest.take(6).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        val resourceId = resources.getIdentifier(resourceName, "string", packageName)
        if (resourceId != 0) getString(resourceId) else value
    }

    private fun historyKindLabel(kind: String): String = when (kind) {
        "CUỘC GỌI" -> tx("CUỘC GỌI")
        "SMS" -> tx("SMS")
        else -> tx(kind)
    }

    /** Translate display text only; persisted history remains unchanged for search/export/backup. */
    private fun historyReasonLabel(reason: String): String {
        val risk = Regex("\\s*•\\s*Risk (\\d+/100)$").find(reason)
        val base = if (risk != null) reason.removeRange(risk.range).trim() else reason
        val aiReason = Regex("^Caller Intelligence: (LOW|MEDIUM|HIGH|CRITICAL) \\((\\d+)\\)$").matchEntire(base)
        val translated = when {
            aiReason != null -> {
                val level = when (aiReason.groupValues[1]) {
                    "LOW" -> getString(R.string.history_ai_level_low)
                    "MEDIUM" -> getString(R.string.history_ai_level_medium)
                    "HIGH" -> getString(R.string.history_ai_level_high)
                    else -> getString(R.string.history_ai_level_critical)
                }
                getString(R.string.history_ai_reason, level, aiReason.groupValues[2].toInt())
            }
            base.startsWith("Quy tắc đầu số ") -> tx("Quy tắc đầu số") + " " + base.removePrefix("Quy tắc đầu số ")
            else -> tx(base)
        }
        return if (risk != null) "$translated • ${tx("Risk")} ${risk.groupValues[1]}" else translated
    }

    private fun historyRowText(row: Array<String>): String {
        val date = java.text.DateFormat.getDateTimeInstance().format(java.util.Date(row[3].toLong()))
        return "$date\n${historyKindLabel(row[1])} • ${row[0]}\n${historyReasonLabel(row[2])}"
    }

    private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
    private fun lp(w:Int=-1,h:Int=-2)=LinearLayout.LayoutParams(w,h)
    private fun isNightMode() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES
    private fun adaptiveColor(light:Int,dark:Int)=if(isNightMode()) dark else light
    private fun primaryTextColor()=adaptiveColor(0xFF122B4C.toInt(),0xFFF1F6FC.toInt())
    private fun secondaryTextColor()=adaptiveColor(0xFF52657D.toInt(),0xFFB6C7DA.toInt())
    private fun inputSurfaceColor()=adaptiveColor(0xFFF1F5F9.toInt(),0xFF24364B.toInt())
    private fun inputStrokeColor()=adaptiveColor(0xFFE2E8F0.toInt(),0xFF40566F.toInt())
    private fun listSurfaceColor()=adaptiveColor(0xFFF8FAFC.toInt(),0xFF1E293B.toInt())
    private fun listSelectedColor()=adaptiveColor(0xFFEFF6FF.toInt(),0xFF203B59.toInt())
    private fun label(s:String,size:Float,color:Int,bold:Boolean=false)=TextView(this).apply {
        text=tx(s); textSize=size
        val luminance=(android.graphics.Color.red(color)*299+android.graphics.Color.green(color)*587+android.graphics.Color.blue(color)*114)/1000
        // Dark surfaces must never inherit near-black fixed text colors from light-mode layouts.
        val resolved=if(isNightMode() && luminance<150) {
            if(color==0xFF1D4E89.toInt() || color==0xFF2678D8.toInt()) 0xFF80BFFF.toInt() else 0xFFE5EDF7.toInt()
        } else color
        setTextColor(resolved)
        if(bold)setTypeface(typeface,android.graphics.Typeface.BOLD)
    }
    private fun card()=MaterialCardView(this).apply { radius=dp(18).toFloat();cardElevation=dp(2).toFloat();strokeWidth=dp(1);strokeColor=adaptiveColor(0xFFE5EAF1.toInt(),0xFF334155.toInt());setCardBackgroundColor(adaptiveColor(-1,0xFF1E293B.toInt())) }
    private fun roundedInputBackground():android.graphics.drawable.Drawable = GradientDrawable().apply { setColor(inputSurfaceColor());cornerRadius=dp(12).toFloat();setStroke(dp(1),inputStrokeColor()) }

    private fun section(parent: LinearLayout, title: String) {
        val heading = label(title, 11f, secondaryTextColor(), true).apply {
            letterSpacing = 0.08f
            setPadding(dp(4), dp(20), dp(4), dp(8))
        }
        parent.addView(heading, lp())
    }

    private fun action(parent: LinearLayout, title: String, subtitle: String, iconRes: Int, onClick: () -> Unit) {
        val item = card().apply {
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(0xFF2374B8.toInt())
            contentDescription = title
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(30), dp(30)).apply { rightMargin = dp(13) })
        val texts = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        texts.addView(label(title, 15f, primaryTextColor(), true), lp())
        texts.addView(label(subtitle, 12f, secondaryTextColor()).apply {
            setPadding(0, dp(4), 0, 0)
        }, lp())
        row.addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label("›", 24f, secondaryTextColor(), true))
        item.addView(row)
        parent.addView(item, lp().apply { topMargin = dp(7) })
    }

    /** Request only low-risk runtime permissions needed for contact matching and notifications.
     * SMS and call-log permissions remain user-initiated from their dedicated settings screens.
     */
    private fun requestNeededPermissions() {
        val missing = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            missing += Manifest.permission.READ_CONTACTS
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            missing += Manifest.permission.POST_NOTIFICATIONS
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), requestPermissions)
        }
    }

    override fun attachBaseContext(newBase:Context) {
        val lang=newBase.getSharedPreferences("vuta_ui",0).getString("language","vi")?:"vi"
        val config=Configuration(newBase.resources.configuration);config.setLocale(Locale(lang))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }
    override fun onCreate(savedInstanceState:Bundle?) {
        val mode=getSharedPreferences("vuta_ui",0).getString("theme","system")
        AppCompatDelegate.setDefaultNightMode(when(mode){"light"->AppCompatDelegate.MODE_NIGHT_NO;"dark"->AppCompatDelegate.MODE_NIGHT_YES;else->AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM})
        super.onCreate(savedInstanceState);store=SpamStore(this);scheduleUsageMonitor();buildScreen();requestNeededPermissions();refreshStatus()
        if(PinSecurity.configured(this)) authenticateGate() else adminUnlocked=true
    }

    private fun buildScreen() {
        val scroll=ScrollView(this).apply { val night=(resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;setBackgroundColor(if(night)0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()) }
        val page=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(18),dp(18),dp(28)) }
        scroll.addView(page);setContentView(scroll)
        val hero=card().apply { setCardBackgroundColor(0xFF122B4C.toInt());strokeWidth=0 }
        val hc=LinearLayout(this).apply { orientation=1;gravity=Gravity.CENTER;setPadding(dp(20),dp(22),dp(20),dp(22)) }
        hc.addView(ImageView(this).apply {
            setImageResource(R.drawable.vuta_logo)
            scaleType=ImageView.ScaleType.FIT_CENTER
            background=android.graphics.drawable.GradientDrawable().apply {
                shape=android.graphics.drawable.GradientDrawable.RECTANGLE
                setColor(0xFFF7FBFF.toInt())
                cornerRadius=dp(20).toFloat()
                setStroke(dp(2),0xFF35B8FF.toInt())
            }
            setPadding(dp(5),dp(5),dp(5),dp(5))
            elevation=dp(5).toFloat()
            clipToOutline=true
        },lp(dp(88),dp(88)))
        hc.addView(label("VutaCallGuard",24f,-1,true).apply { gravity=Gravity.CENTER;setPadding(0,dp(10),0,0) },lp())
        hc.addView(label("BẢO VỆ CUỘC GỌI & TIN NHẮN",11f,0xFFD9E6F5.toInt(),true).apply { gravity=Gravity.CENTER;letterSpacing=.12f;setPadding(0,dp(5),0,0) },lp())
        hc.addView(label("Phiên bản 5.3.0 • Smart Protection",12f,0xFFB7CBE3.toInt()).apply { gravity=Gravity.CENTER;setPadding(0,dp(8),0,0) },lp());hero.addView(hc);page.addView(hero,lp())

        val summary=card();val sb=LinearLayout(this).apply { orientation=1;setPadding(dp(16),dp(16),dp(16),dp(16)) }
        sb.addView(label("TỔNG QUAN BẢO VỆ",12f,0xFF64748B.toInt(),true),lp())
        status=label("",14f,0xFF1E293B.toInt()).apply { setLineSpacing(dp(4).toFloat(),1f);setPadding(0,dp(10),0,0) };sb.addView(status,lp());summary.addView(sb);page.addView(summary,lp().apply { topMargin=dp(14) })

        val pc=card();val row=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(10),dp(12),dp(10)) }
        val texts=LinearLayout(this).apply { orientation=1 };texts.addView(label("Bảo vệ tự động",16f,0xFF122B4C.toInt(),true),lp());texts.addView(label("Lọc số không có trong danh bạ",12f,0xFF64748B.toInt()).apply { setPadding(0,dp(3),0,0) },lp())
        row.addView(texts,LinearLayout.LayoutParams(0,-2,1f))
        var updatingProtectionSwitch=false
        protectionSwitch=SwitchMaterial(this).apply {
            isChecked=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE).getBoolean(SpamPolicy.ENABLED,true)
            setOnCheckedChangeListener { _,requested ->
                if(updatingProtectionSwitch) return@setOnCheckedChangeListener
                updatingProtectionSwitch=true
                isChecked=!requested
                updatingProtectionSwitch=false
                requireFreshAdmin {
                    getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE).edit().putBoolean(SpamPolicy.ENABLED,requested).apply()
                    updatingProtectionSwitch=true
                    isChecked=requested
                    updatingProtectionSwitch=false
                    refreshStatus()
                }
            }
        };row.addView(protectionSwitch);pc.addView(row);page.addView(pc,lp().apply { topMargin=dp(12) })

        action(page,"Security Dashboard","Tổng quan trạng thái bảo vệ, cuộc gọi, SMS và cảnh báo",R.drawable.ic_analytics) { showSecurityDashboard() }
        action(page,"Hồ sơ người dùng","Tên hiển thị, số liên hệ và ảnh đại diện cá nhân",R.drawable.ic_contacts) { requireAdmin { showUserProfile() } }
        action(page,"Tìm kiếm toàn ứng dụng","Tìm số điện thoại, nhật ký cuộc gọi, SMS và danh sách",R.drawable.ic_analytics) { requireAdmin { showGlobalSearch() } }
        section(page,"CÀI ĐẶT & BẢO MẬT / SETTINGS")
        action(page,"PIN & sinh trắc học","Thiết lập khóa ứng dụng an toàn",R.drawable.ic_security) { if (PinSecurity.configured(this)) requireAdmin { securitySettings() } else securitySettings() }
        action(page,"Ngôn ngữ","Tiếng Việt và English",R.drawable.ic_language) { requireAdmin { chooseLanguage() } }
        action(page,"Giao diện","Sáng, tối hoặc theo hệ thống",R.drawable.ic_theme) { requireAdmin { chooseTheme() } }
        action(page,"Sao lưu & khôi phục","Tệp sao lưu mã hóa AES-GCM",R.drawable.ic_backup) { requireAdmin { backupMenu() } }
        action(page,"Lịch bảo vệ & ban đêm","Tự động bật/tắt bảo vệ theo giờ",R.drawable.ic_schedule) { requireAdmin { scheduleSettings() } }
        action(page,"Khóa quản trị VutaCallGuard","PIN phụ huynh, tự khóa và bảo vệ thiết lập",R.drawable.ic_security) { if (PinSecurity.configured(this)) requireAdmin { securitySettings() } else securitySettings() }
        section(page,"SMART CALL CONTROL")
        action(page,"Quản lý cuộc gọi","Chế độ lọc, VIP, số ẩn danh và quyền gọi",R.drawable.ic_phone_shield) { requireAdmin { callControlSettings() } }
        section(page,"SMART PROTECTION 4.2")
        action(page,"Security Center","Tình trạng quyền, bảo vệ và sự kiện an ninh",R.drawable.ic_security) { showSecurityCenter() }
        action(page,"AI Caller Intelligence","Đánh giá rủi ro cuộc gọi bằng quy tắc cục bộ",R.drawable.ic_phone_shield) { requireAdmin { callerIntelligenceSettings() } }
        action(page,"SMS Scam Detection","Phân tích dấu hiệu lừa đảo và URL trong SMS",R.drawable.ic_sms) { requireAdmin { smsScamSettings() } }
        action(page,"Anti-Tampering","Kiểm tra quyền và trạng thái bảo vệ",R.drawable.ic_security) { showSecurityCenter() }
        action(page,"Smart Automation","Tự động hạn chế số lạ theo khung giờ",R.drawable.ic_schedule) { requireAdmin { smartAutomationSettings() } }
        section(page,"SMART CALL FIREWALL")
        addSettingSwitch(page,"Chặn số ngoài danh bạ","Chỉ chặn khi bật tùy chọn này",SpamPolicy.BLOCK_NOT_CONTACTS,false)
        addSettingSwitch(page,"Chặn số ẩn danh","Áp dụng cho cuộc gọi/SMS không có số hiển thị",SpamPolicy.BLOCK_UNKNOWN,false)
        action(page,"Cách xử lý cuộc gọi bị chặn","Từ chối hoặc chỉ im lặng cuộc gọi",R.drawable.ic_call) { requireAdmin { chooseCallMode() } }
        action(page,"Quy tắc đầu số","Chặn theo tiền tố số điện thoại",R.drawable.ic_prefix) { requireAdmin { managePrefixes() } }
        action(page,"Bộ lọc SMS","Chặn SMS theo danh sách chặn, số ẩn danh hoặc ngoài danh bạ",R.drawable.ic_sms) { requireAdmin { smsBlockSettings() } }
        section(page,"VUTACALLGUARD FAMILY")
        action(page,"Quản lý trẻ em / Family","Liên hệ được duyệt, giờ nghỉ, giới hạn và SOS",R.drawable.ic_contacts) { requireAdmin { showFamilyDashboard() } }
        action(page,"Danh sách liên hệ trẻ em",getString(R.string.home_family_contacts_subtitle, store.numbers("FAMILY_ALLOW").size),R.drawable.ic_allow) { requireAdmin { familyContacts() } }
        section(page,"THIẾT LẬP QUYỀN")
        action(page,"Cấp quyền SMS","Kiểm tra và cấp quyền SMS/nhật ký cần cho bản lưu riêng; không cần SMS mặc định",R.drawable.ic_sms) { requireAdmin { manageSmsPermissions() } }
        action(page,"Sàng lọc cuộc gọi","Bật quyền Call Screening của Android",R.drawable.ic_phone_shield) { requireAdmin { requestCallRole() } }
        action(page,"Quyền ứng dụng","Quản lý quyền danh bạ và thông báo",R.drawable.ic_settings) { requireAdmin { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) } }
        section(page,"QUẢN LÝ DANH SÁCH")
        action(page,"Chặn liên hệ từ danh bạ","Chọn một, nhiều hoặc toàn bộ số trong danh bạ",R.drawable.ic_contacts) { requireAdmin { pickContactsToBlock() } }
        action(page,"Thêm số thủ công","Nhập số vào danh sách cho phép hoặc chặn",R.drawable.ic_add) { requireAdmin { chooseManualList() } }
        action(page,"Danh sách chặn",getString(R.string.home_blocked_numbers_subtitle, store.numbers("BLOCK").size),R.drawable.ic_block) { requireAdmin { showNumbers("BLOCK","Danh sách chặn") } }
        action(page,"Danh sách cho phép",getString(R.string.home_allowed_numbers_subtitle, store.numbers("ALLOW").size),R.drawable.ic_allow) { requireAdmin { showNumbers("ALLOW","Danh sách cho phép") } }
        section(page,"NHẬT KÝ & TIN NHẮN")
        action(page,"Lịch sử đã chặn","Lưu toàn bộ • phân trang, mới nhất trước • PIN/vân tay",R.drawable.ic_history) { requireAdmin { searchHistoryDialog() } }
        action(page,"Hộp thư SMS","Hộp thư có bảo vệ PIN/vân tay",R.drawable.ic_inbox) { requireAdmin { showInbox() } }
        action(page,"Cuộc gọi đi","Bản lưu đầy đủ cuộc gọi đi • phân trang",R.drawable.ic_history) { requireAdmin { showOutgoingCalls() } }
        action(page,"Nhật ký cuộc gọi tổng hợp","Tổng hợp cuộc gọi đến và đi, nhỡ, bị chặn • phân trang",R.drawable.ic_history) { requireAdmin { showSystemCallLog() } }
        action(page,"Cuộc gọi đến","Bản lưu đầy đủ • phân trang, mới nhất trước",R.drawable.ic_call) { requireAdmin { showIncomingCalls() } }
        action(page,"Khóa màn hình điện thoại","Cần bật quyền quản trị thiết bị một lần",R.drawable.ic_security) { requireAdmin { deviceLockMenu() } }
        action(page,"Khả năng ghi âm cuộc gọi","Kiểm tra giới hạn tương thích của Android/nhà sản xuất",R.drawable.ic_call) { showCallRecordingInfo() }
        action(page,"Khóa ứng dụng","PIN/vân tay bảo vệ VutaCallGuard; ứng dụng khác cần quyền đặc biệt",R.drawable.ic_security) { requireAdmin { showAppLockInfo() } }
        action(page,"Thống kê sử dụng","Thời gian dùng điện thoại, ứng dụng và cuộc gọi",R.drawable.ic_analytics) { requireAdmin { showUsageAnalytics() } }
        action(page,"Phân tích cuộc gọi","Thống kê nhật ký đã chặn theo ngày / tuần / tháng",R.drawable.ic_analytics) { requireAdmin { showAnalytics() } }
        action(page,"Xuất nhật ký CSV","Lưu dữ liệu phân tích ra tệp CSV",R.drawable.ic_export) { requireAdmin { exportCsv() } }
        action(page,"Xóa lịch sử","Xóa nhật ký các mục đã chặn",R.drawable.ic_delete) { clearHistory() }
        action(page,"Xóa kho cuộc gọi & SMS đã lưu","Chỉ xóa bản lưu trong ứng dụng sau khi xác thực",R.drawable.ic_delete) { clearSavedArchive() }

        val contact=card();val cb=LinearLayout(this).apply { orientation=1;setPadding(dp(16),dp(15),dp(16),dp(15)) }
        cb.addView(label("THÔNG TIN NHÀ PHÁT TRIỂN",11f,secondaryTextColor(),true),lp())
        val brandRow=LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(10),0,dp(8)) }
        val miniHalo=FrameLayout(this).apply {
            background=GradientDrawable().apply { shape=GradientDrawable.OVAL;setColor(adaptiveColor(0xFFEAF4FF.toInt(),0xFF183653.toInt()));setStroke(dp(2),adaptiveColor(0xFF4DA3FF.toInt(),0xFF65B8FF.toInt())) }
            elevation=dp(5).toFloat()
        }
        val miniAvatar=ImageView(this).apply { scaleType=ImageView.ScaleType.CENTER_CROP;background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(inputSurfaceColor())};clipToOutline=true;setImageResource(R.drawable.vuta_logo) }
        loadProfileAvatar(miniAvatar)
        miniHalo.addView(miniAvatar,FrameLayout.LayoutParams(dp(34),dp(34),Gravity.CENTER))
        brandRow.addView(miniHalo,lp(dp(44),dp(44)).apply{rightMargin=dp(12)})
        val brandText=LinearLayout(this).apply{orientation=1}
        brandText.addView(label("VutaCallGuard",16f,primaryTextColor(),true),lp())
        brandText.addView(label("Privacy first • Smart protection",11f,secondaryTextColor()),lp())
        brandRow.addView(brandText,lp(0).apply{width=0;weight=1f})
        cb.addView(brandRow,lp())
        cb.addView(label("Chủ sở hữu: Trương Anh Vũ",13f,secondaryTextColor()).apply { setPadding(0,dp(5),0,dp(4)) },lp())
        cb.addView(label("Điện thoại: 0918 369 468",13f,adaptiveColor(0xFF1D4E89.toInt(),0xFF80BFFF.toInt())).apply { setPadding(0,dp(4),0,dp(4)); setOnClickListener { startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:0918369468"))) } },lp())
        cb.addView(label("Email: contact@truonganhvu.com",13f,adaptiveColor(0xFF1D4E89.toInt(),0xFF80BFFF.toInt())).apply { setPadding(0,dp(4),0,dp(4)); setOnClickListener { startActivity(Intent(Intent.ACTION_SENDTO,Uri.parse("mailto:contact@truonganhvu.com"))) } },lp())
        cb.addView(label("Website: truonganhvu.com",14f,adaptiveColor(0xFF1D4E89.toInt(),0xFF80BFFF.toInt())).apply { setPadding(0,dp(4),0,dp(4)); setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW,Uri.parse("https://truonganhvu.com"))) } },lp())
        cb.addView(label("Địa chỉ: NKS - Khu 106/7 Đặng Thị Thanh, Hóc Môn, TP. HCM",13f,secondaryTextColor()).apply { setPadding(0,dp(4),0,dp(4)) },lp())
        cb.addView(label("VutaCallGuard 5.3.0 • Privacy first",11f,secondaryTextColor()).apply { setPadding(0,dp(9),0,0) },lp());contact.addView(cb);page.addView(contact,lp().apply { topMargin=dp(12) })
    }


    private fun showUserProfile() {
        val prefs=getSharedPreferences("vuta_profile",MODE_PRIVATE)
        val name=EditText(this).apply { hint=tx("Tên hiển thị");setText(prefs.getString("display_name",""));setSingleLine();textSize=15f;setTextColor(primaryTextColor());setHintTextColor(secondaryTextColor());background=roundedInputBackground();setPadding(dp(14),dp(12),dp(14),dp(12)) }
        val phone=EditText(this).apply { hint=tx("Số điện thoại (không bắt buộc)");inputType=android.text.InputType.TYPE_CLASS_PHONE;setText(prefs.getString("phone",""));setSingleLine();textSize=15f;setTextColor(primaryTextColor());setHintTextColor(secondaryTextColor());background=roundedInputBackground();setPadding(dp(14),dp(12),dp(14),dp(12)) }
        val avatar=ImageView(this).apply { scaleType=ImageView.ScaleType.CENTER_CROP;background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(inputSurfaceColor());setStroke(dp(2),adaptiveColor(0xFF60A5FA.toInt(),0xFF60B8FF.toInt()))};clipToOutline=true;elevation=dp(5).toFloat();setImageResource(R.drawable.vuta_logo) }
        loadProfileAvatar(avatar)
        val halo=FrameLayout(this).apply { background=GradientDrawable().apply{shape=GradientDrawable.OVAL;setColor(adaptiveColor(0xFFEAF4FF.toInt(),0xFF183653.toInt()));setStroke(dp(3),adaptiveColor(0xFF93C5FD.toInt(),0xFF4DA3FF.toInt()))};elevation=dp(7).toFloat() }
        halo.addView(avatar,FrameLayout.LayoutParams(dp(104),dp(104),Gravity.CENTER))
        val choose=Button(this).apply { text=tx("Chọn / đổi ảnh đại diện");isAllCaps=false;setOnClickListener{val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="image/*"};startActivityForResult(intent,pickProfileAvatar)} }
        val remove=TextView(this).apply { text=tx("Xóa ảnh đại diện");gravity=Gravity.CENTER;textSize=13f;setTextColor(adaptiveColor(0xFFB42318.toInt(),0xFFFF8A80.toInt()));setPadding(dp(12),dp(10),dp(12),dp(10));isClickable=true;setOnClickListener{File(filesDir,"profile_avatar.jpg").delete();prefs.edit().remove("avatar_present").apply();avatar.setImageResource(R.drawable.vuta_logo)} }
        val box=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL;setPadding(dp(20),dp(8),dp(20),dp(4));gravity=Gravity.CENTER_HORIZONTAL
            addView(halo,lp(dp(124),dp(124)))
            addView(label("Tùy chỉnh hồ sơ",14f,secondaryTextColor(),true).apply{gravity=Gravity.CENTER;setPadding(0,dp(12),0,dp(4))},lp())
            addView(choose,lp(-1));addView(remove,lp(-1))
            addView(label("Thông tin cá nhân",11f,secondaryTextColor(),true).apply{letterSpacing=.08f;setPadding(0,dp(12),0,dp(7))},lp())
            addView(name,lp(-1).apply{bottomMargin=dp(10)})
            addView(phone,lp(-1).apply{bottomMargin=dp(8)})
            addView(label("Thông tin lưu trên thiết bị này. Ảnh đại diện không thay đổi logo chính thức VutaCallGuard.",12f,secondaryTextColor()).apply{setPadding(0,dp(8),0,dp(4))},lp())
        }
        val dialog=AlertDialog.Builder(this).setTitle(tx("Hồ sơ người dùng")).setView(box).setNegativeButton(tx("Đóng"),null).setPositiveButton(tx("Lưu thay đổi")){_,_->prefs.edit().putString("display_name",name.text.toString().trim()).putString("phone",phone.text.toString().trim()).apply();Toast.makeText(this,tx("Đã lưu hồ sơ"),Toast.LENGTH_SHORT).show()}.create()
        dialog.setOnShowListener { dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(adaptiveColor(0xFF1D4E89.toInt(),0xFF80BFFF.toInt()));dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(secondaryTextColor()) }
        dialog.show()
    }

    private fun loadProfileAvatar(view:ImageView) { val f=File(filesDir,"profile_avatar.jpg");if(f.exists()){val bitmap=BitmapFactory.decodeFile(f.absolutePath);if(bitmap!=null)view.setImageBitmap(bitmap)} }

    private fun saveProfileAvatar(uri:Uri) {
        try {
            contentResolver.openInputStream(uri)?.use { input ->
                val bytes=input.readBytes()
                if(bytes.size>10*1024*1024)throw IllegalArgumentException("Ảnh vượt giới hạn 10 MB")
                val bounds=BitmapFactory.Options().apply{inJustDecodeBounds=true};BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
                if(bounds.outWidth<=0||bounds.outHeight<=0)throw IllegalArgumentException("Tệp ảnh không hợp lệ")
                val options=BitmapFactory.Options().apply{inSampleSize=maxOf(1,Integer.highestOneBit(maxOf(bounds.outWidth,bounds.outHeight)/512).coerceAtLeast(1))}
                val source=BitmapFactory.decodeByteArray(bytes,0,bytes.size,options) ?: throw IllegalArgumentException("Không giải mã được ảnh")
                val side=512;val scale=minOf(side.toFloat()/source.width,side.toFloat()/source.height,1f)
                val resized=Bitmap.createScaledBitmap(source,(source.width*scale).toInt().coerceAtLeast(1),(source.height*scale).toInt().coerceAtLeast(1),true)
                FileOutputStream(File(filesDir,"profile_avatar.jpg")).use { resized.compress(Bitmap.CompressFormat.JPEG,88,it) }
                if(resized!==source)resized.recycle();source.recycle()
                getSharedPreferences("vuta_profile",MODE_PRIVATE).edit().putBoolean("avatar_present",true).apply()
                Toast.makeText(this,tx("Đã cập nhật ảnh đại diện"),Toast.LENGTH_SHORT).show()
            } ?: throw IllegalStateException("Không đọc được ảnh")
        } catch(e:Exception) { Toast.makeText(this,getString(R.string.tx_profile_image_failed, e.message ?: ""),Toast.LENGTH_LONG).show() }
    }

    private fun showGlobalSearch() {
        val input=EditText(this).apply{hint=tx("Nhập số điện thoại, tên hoặc nội dung SMS");setSingleLine()}
        val list=ListView(this);val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(8),dp(16),dp(8));addView(input,lp(-1));addView(list,lp(-1,dp(360)))}
        val all=mutableListOf<Pair<String,String>>()
        store.numbers("BLOCK").forEach{all+=Pair("CHẶN • ${it.first}",it.second)}
        store.numbers("ALLOW").forEach{all+=Pair("CHO PHÉP • ${it.first}",it.second)}
        store.savedCalls(limit=1000).forEach{all+=Pair("CUỘC GỌI • ${it[0]} • ${it[1]} • ${it[2]}",it[3])}
        listOf("IN","OUT").forEach{b->store.savedSms(b,limit=500).forEach{all+=Pair("SMS • ${it[1]} • ${it[2]}",it[3])}}
        store.historyRows(System.currentTimeMillis()-90L*24*60*60*1000).forEach{all+=Pair("LỊCH SỬ CHẶN • ${it[0]} • ${it[1]} • ${it[2]}",it[3])}
        fun update(q:String){val filtered=if(q.isBlank()) emptyList() else all.filter{it.first.contains(q,true)||it.second.contains(q,true)}.take(100);list.adapter=ArrayAdapter(this,android.R.layout.simple_list_item_1,filtered.map{it.first+"\n"+it.second})}
        input.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){update(s?.toString().orEmpty())};override fun afterTextChanged(s:android.text.Editable?){}})
        AlertDialog.Builder(this).setTitle(tx("Tìm kiếm toàn ứng dụng")).setView(box).setPositiveButton(tx("Đóng"),null).show()
    }

    private fun showSecurityDashboard() {
        val now = System.currentTimeMillis()
        val dayAgo = now - 24L * 60 * 60 * 1000
        val weekAgo = now - 7L * 24 * 60 * 60 * 1000
        val prefs = getSharedPreferences(SpamPolicy.PREFS, MODE_PRIVATE)
        val calls = store.savedCalls()
        val callsToday = calls.count { (it.getOrNull(3)?.toLongOrNull() ?: 0L) >= dayAgo }
        val callsWeek = calls.count { (it.getOrNull(3)?.toLongOrNull() ?: 0L) >= weekAgo }
        val missed = calls.count { it.getOrNull(2) == "MISSED" }
        val blocked = store.historyCount()
        val incomingSms = store.savedSms("IN")
        val outgoingSms = store.savedSms("OUT")
        val smsAll = incomingSms + outgoingSms
        val highRiskSms = smsAll.count { (it.getOrNull(5)?.toIntOrNull() ?: 0) >= 70 }
        val mediumRiskSms = smsAll.count { (it.getOrNull(5)?.toIntOrNull() ?: 0) in 30..69 }
        val callPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
        val smsPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        val contactsPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val roleManager = getSystemService(RoleManager::class.java)
        val screeningRole = Build.VERSION.SDK_INT >= 29 && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        val permissionText = tx("Đã cấp")
        val missingPermissionText = tx("Chưa cấp")
        val text = buildString {
            append(getString(if (prefs.getBoolean(SpamPolicy.ENABLED, true)) R.string.security_dash_protection_on else R.string.security_dash_protection_off)).append("\n\n")
            append(getString(R.string.security_dash_calls_heading)).append('\n')
            append(getString(R.string.security_dash_calls_saved, calls.size)).append('\n')
            append(getString(R.string.security_dash_calls_24h, callsToday)).append('\n')
            append(getString(R.string.security_dash_calls_week, callsWeek)).append('\n')
            append(getString(R.string.security_dash_calls_missed, missed)).append('\n')
            append(getString(R.string.security_dash_calls_blocked, blocked)).append("\n\n")
            append(getString(R.string.security_dash_sms_heading)).append('\n')
            append(getString(R.string.security_dash_sms_saved, smsAll.size)).append('\n')
            append(getString(R.string.security_dash_sms_high, highRiskSms)).append('\n')
            append(getString(R.string.security_dash_sms_medium, mediumRiskSms)).append('\n')
            append(getString(R.string.security_dash_security_events, store.securityEventCount())).append("\n\n")
            append(getString(R.string.security_dash_lists_heading)).append('\n')
            append(getString(R.string.security_dash_block_numbers, store.numbers("BLOCK").size)).append('\n')
            append(getString(R.string.security_dash_allow_numbers, store.numbers("ALLOW").size)).append('\n')
            append(getString(R.string.security_dash_prefixes, store.prefixes().size)).append("\n\n")
            append(getString(R.string.security_dash_permissions_heading)).append('\n')
            append(getString(R.string.security_dash_call_log, if (callPermission) permissionText else missingPermissionText)).append('\n')
            append(getString(R.string.security_dash_sms_permission, if (smsPermission) permissionText else missingPermissionText)).append('\n')
            append(getString(R.string.security_dash_contacts, if (contactsPermission) permissionText else missingPermissionText)).append('\n')
            append(getString(R.string.security_dash_screening, if (screeningRole) permissionText else missingPermissionText)).append('\n')
            append(getString(R.string.security_dash_admin_pin, tx(if (PinSecurity.configured(this@MainActivity)) "Đã thiết lập" else "Chưa thiết lập"))).append("\n\n")
            append(getString(R.string.security_dash_note))
        }
        AlertDialog.Builder(this)
            .setTitle(tx("VutaCallGuard • Security Dashboard"))
            .setMessage(text)
            .setNeutralButton(tx("Security Center")) { _, _ -> showSecurityCenter() }
            .setPositiveButton(tx("Nhật ký cuộc gọi")) { _, _ -> showSystemCallLog() }
            .setNegativeButton(tx("Đóng"), null)
            .show()
    }

    private fun showSecurityCenter() {
        val checks = AntiTampering.snapshot(this)
        val lines = checks.joinToString("\n\n") { "${if (it.ok) "✓" else "⚠"} ${it.name}\n${it.detail}" }
        val events = store.recentSecurityEvents(12).joinToString("\n")
        val message = "TRẠNG THÁI BẢO VỆ\n\n$lines\n\nSỰ KIỆN GẦN ĐÂY\n${if (events.isBlank()) "Chưa có sự kiện." else events}\n\nLưu ý: ứng dụng chỉ phát hiện và cảnh báo trạng thái có thể quan sát; không thể ngăn tuyệt đối việc gỡ ứng dụng hoặc thu hồi quyền Android."
        AlertDialog.Builder(this).setTitle(tx("VutaCallGuard Security Center")).setMessage(message).setPositiveButton(tx("Đóng"), null).setNeutralButton(tx("Cài đặt ứng dụng")) { _, _ -> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))) }.show()
    }

    private fun callerIntelligenceSettings() {
        val p = getSharedPreferences("vuta_ai", MODE_PRIVATE)
        val autoBlock = SwitchMaterial(this).apply { text=tx("Tự động chặn số có rủi ro từ 80/100"); isChecked = p.getBoolean("auto_block_high_risk_calls", false) }
        val box = LinearLayout(this).apply { orientation = 1; setPadding(dp(20), dp(8), dp(20), 0); addView(autoBlock) }
        box.addView(label("Phân tích hiện tại dùng quy tắc cục bộ, danh sách VIP/blacklist và dấu hiệu định dạng. Đây chưa phải mô hình AI được huấn luyện hoặc xác minh danh tính người gọi.", 12f, 0xFF64748B.toInt()).apply { setPadding(0, dp(10), 0, 0) })
        AlertDialog.Builder(this).setTitle(tx("AI Caller Intelligence")).setView(box).setNegativeButton(tx("Hủy"), null).setPositiveButton(tx("Lưu")) { _, _ -> p.edit().putBoolean("auto_block_high_risk_calls", autoBlock.isChecked).apply(); Toast.makeText(this,tx("Đã lưu chính sách Caller Intelligence"), Toast.LENGTH_SHORT).show() }.show()
    }

    private fun smsScamSettings() {
        val box = LinearLayout(this).apply { orientation = 1; setPadding(dp(20), dp(8), dp(20), 0) }
        box.addView(label("Bộ phân tích offline nhận diện mẫu OTP, yêu cầu chuyển tiền, giả danh, APK và URL. Tin nhắn vẫn được giữ trong hộp thư; ứng dụng chỉ hiển thị cảnh báo để tránh làm mất SMS hợp lệ. Kết quả có thể sai và không chứng minh tin nhắn là lừa đảo.", 12f, 0xFF64748B.toInt()).apply { setPadding(0, dp(10), 0, 0) })
        AlertDialog.Builder(this).setTitle(tx("SMS Scam Detection")).setView(box).setPositiveButton(tx("Đóng"), null).show()
    }

    private fun smartAutomationSettings() {
        val p = getSharedPreferences("vuta_automation", MODE_PRIVATE)
        var start = p.getInt(SmartAutomation.START_MINUTE, 21 * 60 + 30)
        var end = p.getInt(SmartAutomation.END_MINUTE, 6 * 60)
        val enabled = SwitchMaterial(this).apply { text=tx("Bật Smart Automation"); isChecked = p.getBoolean(SmartAutomation.ENABLED, false) }
        val unknown = SwitchMaterial(this).apply { text=tx("Hạn chế số lạ trong khung giờ"); isChecked = p.getBoolean(SmartAutomation.UNKNOWN_AT_NIGHT, true) }
        val startButton = Button(this).apply { text=tx("Bắt đầu: %02d:%02d").format(start / 60, start % 60) }
        val endButton = Button(this).apply { text=tx("Kết thúc: %02d:%02d").format(end / 60, end % 60) }
        startButton.setOnClickListener { TimePickerDialog(this, { _, h, m -> start = h * 60 + m; startButton.text=tx("Bắt đầu: %02d:%02d").format(h, m) }, start / 60, start % 60, true).show() }
        endButton.setOnClickListener { TimePickerDialog(this, { _, h, m -> end = h * 60 + m; endButton.text=tx("Kết thúc: %02d:%02d").format(h, m) }, end / 60, end % 60, true).show() }
        val box = LinearLayout(this).apply { orientation = 1; setPadding(dp(20), dp(8), dp(20), 0); addView(enabled); addView(unknown); addView(startButton); addView(endButton) }
        box.addView(label("Quy tắc được đánh giá trực tiếp khi cuộc gọi đến. Không dùng tác vụ nền để quyết định chặn cuộc gọi. VIP và số khẩn cấp vẫn được ưu tiên.", 12f, 0xFF64748B.toInt()).apply { setPadding(0, dp(10), 0, 0) })
        AlertDialog.Builder(this).setTitle(tx("Smart Automation")).setView(box).setNegativeButton(tx("Hủy"), null).setPositiveButton(tx("Lưu")) { _, _ -> p.edit().putBoolean(SmartAutomation.ENABLED, enabled.isChecked).putBoolean(SmartAutomation.UNKNOWN_AT_NIGHT, unknown.isChecked).putInt(SmartAutomation.START_MINUTE, start).putInt(SmartAutomation.END_MINUTE, end).apply(); Toast.makeText(this,tx("Đã lưu quy tắc tự động"), Toast.LENGTH_SHORT).show(); refreshStatus() }.show()
    }

    private fun addSettingSwitch(p:LinearLayout,title:String,sub:String,key:String,default:Boolean) {
        val c=card()
        val r=LinearLayout(this).apply { gravity=Gravity.CENTER_VERTICAL;setPadding(dp(14),dp(11),dp(12),dp(11)) }
        val t=LinearLayout(this).apply { orientation=1 }
        t.addView(label(title,15f,0xFF1E293B.toInt(),true),lp())
        t.addView(label(sub,12f,0xFF64748B.toInt()).apply{setPadding(0,dp(3),0,0)},lp())
        r.addView(t,LinearLayout.LayoutParams(0,-2,1f))
        val sw=SwitchMaterial(this).apply { isChecked=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE).getBoolean(key,default) }
        bindProtectedSwitch(sw,key,default)
        r.addView(sw);c.addView(r);p.addView(c,lp().apply{bottomMargin=dp(8)})
    }
    private fun bindProtectedSwitch(sw:SwitchMaterial,key:String,default:Boolean) {
        val prefs=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE)
        sw.setOnCheckedChangeListener { _, requested ->
            sw.setOnCheckedChangeListener(null)
            sw.isChecked=!requested
            bindProtectedSwitch(sw,key,default)
            requireFreshAdmin {
                prefs.edit().putBoolean(key,requested).apply()
                sw.setOnCheckedChangeListener(null)
                sw.isChecked=requested
                bindProtectedSwitch(sw,key,default)
                refreshStatus()
            }
        }
    }
    private fun onSettingSwitchChanged(context:Context,key:String,value:Boolean){
        if(PinSecurity.configured(context) && !adminUnlocked){requireAdmin{context.getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE).edit().putBoolean(key,value).apply();refreshStatus()}}
        else context.getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE).edit().putBoolean(key,value).apply()
    }
    private fun chooseCallMode(){
        val prefs=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE)
        val modes=arrayOf("REJECT","SILENCE","SMART_REJECT","VOIP","FORWARD","REVERSE")
        val labels=arrayOf(
            "Từ chối — Từ chối cuộc gọi đến",
            "Im lặng — Chặn chuông, không phát âm thanh",
            "Từ chối thông minh — Từ chối, đếm số lần gọi và gửi cảnh báo trên máy này",
            "VoIP — Chế độ tích hợp VoIP (cần máy chủ/tài khoản VoIP; hiện chỉ ghi nhận và từ chối cuộc gọi bị chặn)",
            "Chuyển tiếp A → B — Cần dịch vụ chuyển tiếp của nhà mạng; ứng dụng chưa thể tự chuyển cuộc gọi SIM",
            "Chuyển ngược về A — Ghi nhật ký lựa chọn đảo chiều; thông báo/đọc lời nhắn cho A cần VoIP hoặc tổng đài"
        )
        val current=prefs.getString(SpamPolicy.CALL_MODE,"REJECT")
        val selected=modes.indexOf(current).coerceAtLeast(0)
        AlertDialog.Builder(this).setTitle(tx("Xử lý cuộc gọi bị chặn"))
            .setSingleChoiceItems(labels.map(::tx).toTypedArray(),selected){d,i->
                d.dismiss()
                if (modes[i] == "FORWARD") {
                    val numberInput = EditText(this).apply {
                        hint = tx("Nhập số điện thoại B")
                        inputType = android.text.InputType.TYPE_CLASS_PHONE
                        setSingleLine(true)
                        setText(prefs.getString("forward_number_b", "") ?: "")
                    }
                    val content = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(dp(20), dp(8), dp(20), 0)
                        addView(label(tx("Số B nhận cuộc gọi chuyển tiếp"), 14f, 0xFF334155.toInt()))
                        addView(numberInput, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
                        addView(label(tx("Số B chỉ được lưu làm cấu hình. Muốn chuyển cuộc gọi SIM thật cần đăng ký dịch vụ chuyển tiếp với nhà mạng; ứng dụng không tự chuyển cuộc gọi và không gửi SMS."), 12f, 0xFF64748B.toInt()).apply { setPadding(0, dp(8), 0, 0) })
                    }
                    AlertDialog.Builder(this).setTitle(tx("Cấu hình chuyển tiếp A → B"))
                        .setView(content).setNegativeButton(tx("Hủy"), null)
                        .setPositiveButton(tx("Lưu số B")) { _, _ ->
                            val target = numberInput.text.toString().trim()
                            if (target.isBlank() || target.any { !(it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')') }) {
                                Toast.makeText(this, tx("Vui lòng nhập số điện thoại B hợp lệ"), Toast.LENGTH_LONG).show()
                            } else requireFreshAdmin {
                                prefs.edit().putString("forward_number_b", target).putString(SpamPolicy.CALL_MODE, "FORWARD").apply()
                                Toast.makeText(this, tx("Đã lưu số B và chế độ chuyển tiếp"), Toast.LENGTH_LONG).show()
                            }
                        }.show()
                } else {
                    requireFreshAdmin {
                        prefs.edit().putString(SpamPolicy.CALL_MODE,modes[i]).apply()
                        Toast.makeText(this,tx("Đã lưu chế độ: ")+labels[i].substringBefore(" —"),Toast.LENGTH_LONG).show()
                    }
                }
            }.setNegativeButton(tx("Đóng"),null).show()
    }
    private fun managePrefixes(){val items=store.prefixes();val options=items.map{"${it.first}  •  ${it.second}"}.toMutableList();options.add(tx("＋ Thêm đầu số"));AlertDialog.Builder(this).setTitle(tx("Quy tắc đầu số")).setItems(options.toTypedArray()){_,i->if(i==items.size){val input=EditText(this).apply{hint=tx("Ví dụ: 1900 hoặc 024");inputType=2};AlertDialog.Builder(this).setTitle(tx("Thêm đầu số chặn")).setView(input).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->val v=input.text.toString().trim();if(v.isNotEmpty()) requireFreshAdmin { store.addPrefix(v);Toast.makeText(this,getString(R.string.tx_prefix_added, v),Toast.LENGTH_SHORT).show() }}.show()}else{AlertDialog.Builder(this).setMessage(getString(R.string.tx_prefix_delete, items[i].first)).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Xóa")){_,_->requireFreshAdmin { store.removePrefix(items[i].first) }}.show()}}.setPositiveButton(tx("Đóng"),null).show()}
    private fun scheduleUsageMonitor(){
        try {
            val request=PeriodicWorkRequestBuilder<UsageLimitWorker>(15,TimeUnit.MINUTES).build()
            WorkManager.getInstance(this).enqueueUniquePeriodicWork("vuta_usage_limit_monitor",ExistingPeriodicWorkPolicy.KEEP,request)
        } catch (_:Exception) { }
    }

    private fun showUsageAnalytics(){
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CALL_LOG),2250);Toast.makeText(this,tx("Cấp quyền Nhật ký cuộc gọi rồi mở lại Thống kê sử dụng."),Toast.LENGTH_LONG).show();return}
        val analytics=UsageAnalytics(this)
        if(!analytics.hasUsageAccess()){
            AlertDialog.Builder(this).setTitle(tx("Cấp quyền thống kê sử dụng"))
                .setMessage(tx("Android yêu cầu bạn bật quyền Truy cập dữ liệu sử dụng cho VutaCallGuard. Quyền này giúp thống kê thời gian dùng ứng dụng và số lần mở khóa. Dữ liệu được đọc cục bộ trên thiết bị."))
                .setNegativeButton(tx("Để sau"),null).setPositiveButton(tx("Mở cài đặt")){_,_->
                    try{startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))}catch(_:Exception){startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName")))}
                }.show();return
        }
        val periods=arrayOf("Hôm nay","7 ngày","30 ngày")
        AlertDialog.Builder(this).setTitle(tx("Thống kê sử dụng & cuộc gọi"))
            .setItems(periods.map(::tx).toTypedArray()){_,which->renderUsageReport(periods[which])}
            .setNeutralButton(tx("Cảnh báo thời gian"),null).setNegativeButton(tx("Đóng"),null).create().also{d->
                d.setOnShowListener{d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{usageLimitSettings()}}
                d.show()
            }
    }

    private fun renderUsageReport(period:String){
        val a=UsageAnalytics(this);val r=a.report(period)
        val reportText=buildString {
            append(getString(R.string.usage_report_section_usage)).append('\n')
            append(getString(R.string.usage_report_total_label)).append(' ').append(UsageAnalytics.duration(r.totalUsage, this@MainActivity)).append('\n')
            append(getString(R.string.usage_report_night_label)).append(' ').append(UsageAnalytics.duration(r.nightUsage, this@MainActivity)).append('\n')
            append(getString(R.string.usage_report_unlocks_label)).append(' ').append(r.unlocks).append("\n\n")
            append(getString(R.string.usage_report_top_apps)).append('\n')
            if (r.apps.isEmpty()) append(getString(R.string.usage_report_no_data)).append('\n')
            r.apps.take(10).forEachIndexed { i, x ->
                append(getString(R.string.usage_report_app_line, i + 1, x.label, UsageAnalytics.duration(x.millis, this@MainActivity), x.launches)).append('\n')
            }
            append("\n").append(getString(R.string.usage_report_section_calls)).append('\n')
            append(getString(R.string.usage_report_call_counts, r.calls.incoming, r.calls.outgoing, r.calls.missed, r.calls.blocked)).append('\n')
            append(getString(R.string.usage_report_call_total, UsageAnalytics.duration(r.calls.totalSeconds * 1000L, this@MainActivity))).append('\n')
            append(getString(R.string.usage_report_call_average, r.calls.averageSeconds)).append("\n\n")
            append(getString(R.string.usage_report_contacts)).append('\n')
            if (r.contacts.isEmpty()) append(getString(R.string.usage_report_contacts_empty)).append('\n')
            r.contacts.take(10).forEach { contact ->
                append(getString(R.string.usage_report_contact_line, contact.name, contact.number, contact.count, UsageAnalytics.duration(contact.seconds * 1000L, this@MainActivity))).append('\n')
            }
            append("\n").append(getString(R.string.usage_report_daily)).append('\n')
            r.daily.forEach { (day, millis) -> append(day).append(": ").append(UsageAnalytics.duration(millis, this@MainActivity)).append('\n') }
        }
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(8),dp(18),dp(4))}
        val reportContent=LinearLayout(this).apply{orientation=1}
        reportContent.addView(label(getString(R.string.usage_report_chart_heading),13f,primaryTextColor(),true).apply{setPadding(0,0,0,dp(8))})
        val maxDaily=(r.daily.maxOfOrNull{it.second}?:1L).coerceAtLeast(1L)
        r.daily.forEach{(day,ms)->
            val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL;setPadding(0,dp(2),0,dp(2))}
            row.addView(label(day,11f,secondaryTextColor()).apply{maxLines=1},lp(dp(58),-2))
            val progress=ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal).apply{max=1000;progress=((ms*1000L)/maxDaily).toInt().coerceIn(0,1000)}
            row.addView(progress,LinearLayout.LayoutParams(0,dp(12),1f))
            row.addView(label(UsageAnalytics.duration(ms, this@MainActivity),10f,secondaryTextColor()).apply{gravity=Gravity.END},lp(dp(76),-2))
            reportContent.addView(row,lp(-1,dp(22)))
        }
        reportContent.addView(label(reportText,13f,primaryTextColor()).apply{setLineSpacing(dp(3).toFloat(),1f);setPadding(0,dp(12),0,dp(8))},lp())
        val scroll=ScrollView(this).apply{addView(reportContent)};box.addView(scroll,lp(-1,dp(430)))
        AlertDialog.Builder(this).setTitle(getString(R.string.tx_report_period, tx(period))).setView(box)
            .setNegativeButton(tx("Đóng"),null).setNeutralButton(tx("Cảnh báo"),null).setPositiveButton(tx("Xuất báo cáo"),null).create().also{d->
                d.setOnShowListener{
                    d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{usageLimitSettings()}
                    d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{exportUsageMenu(r)}
                };d.show()
            }
    }

    private fun usageLimitSettings(){
        val prefs=getSharedPreferences("vuta_usage_monitor",MODE_PRIVATE)
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0)}
        val enabled=SwitchMaterial(this).apply{text=tx("Bật cảnh báo sử dụng quá lâu");isChecked=prefs.getBoolean("enabled",false)}
        val hours=EditText(this).apply{hint=tx("Giới hạn giờ mỗi ngày (ví dụ 5)");inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText(prefs.getInt("limit_hours",5).toString())}
        box.addView(enabled);box.addView(hours)
        AlertDialog.Builder(this).setTitle(tx("Cảnh báo thời gian sử dụng")).setMessage(tx("Ứng dụng kiểm tra định kỳ khi có quyền Usage Access. Cảnh báo không khóa hoặc giới hạn ứng dụng khác.")).setView(box)
            .setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->
                val h=hours.text.toString().toIntOrNull()?.coerceIn(1,24)?:5
                prefs.edit().putBoolean("enabled",enabled.isChecked).putInt("limit_hours",h).apply()
                Toast.makeText(this,getString(R.string.tx_usage_limit_saved, h),Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun exportUsageMenu(r:UsageAnalytics.Report){
        AlertDialog.Builder(this).setTitle(tx("Xuất báo cáo"))
            .setItems(arrayOf("Excel (CSV tương thích Excel)","PDF").map(::tx).toTypedArray()){_,which->
                try{
                    if(which==0){pendingReportBytes=UsageAnalytics.csv(this, r).toByteArray(Charsets.UTF_8);pendingReportMime="text/csv"}
                    else{pendingReportBytes=makeUsagePdf(r);pendingReportMime="application/pdf"}
                    val ext=if(which==0)"csv" else "pdf"
                    val intent=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type=pendingReportMime;putExtra(Intent.EXTRA_TITLE,"vutacallguard_report_5_1_2.$ext")}
                    startActivityForResult(intent,2212)
                }catch(e:Exception){Toast.makeText(this,getString(R.string.tx_report_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}
            }.setNegativeButton(tx("Hủy"),null).show()
    }

    private fun makeUsagePdf(r:UsageAnalytics.Report):ByteArray{
        val doc=PdfDocument();val page=doc.startPage(PdfDocument.PageInfo.Builder(595,842,1).create());val canvas=page.canvas
        val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.BLACK;textSize=12f}
        var y=48f
        fun line(s:String,bold:Boolean=false){paint.typeface=if(bold)Typeface.create(Typeface.DEFAULT,Typeface.BOLD) else Typeface.DEFAULT;canvas.drawText(s.take(88),40f,y,paint);y+=19f}
        line("${getString(R.string.app_name)} 5.3.0 - ${getString(R.string.usage_report_title)}",true);line("${getString(R.string.usage_from)}: ${Date(r.from)}    ${getString(R.string.usage_to)}: ${Date(r.to)}");y+=8
        line(getString(R.string.tx_usage_report_heading),true);line("${getString(R.string.tx_usage_total_label)} ${UsageAnalytics.duration(r.totalUsage, this@MainActivity)} | ${getString(R.string.tx_usage_night_label)} ${UsageAnalytics.duration(r.nightUsage, this@MainActivity)} | ${getString(R.string.tx_unlock_count_label)} ${r.unlocks}")
        y+=8;line(getString(R.string.usage_report_section_calls),true);line(getString(R.string.usage_report_call_counts,r.calls.incoming,r.calls.outgoing,r.calls.missed,r.calls.blocked));line(getString(R.string.usage_report_pdf_call_total,r.calls.totalSeconds,r.calls.averageSeconds))
        y+=8;line(getString(R.string.tx_top_apps_heading),true);r.apps.take(15).forEach{if(y>790f)return@forEach;line("${it.label}: ${UsageAnalytics.duration(it.millis, this@MainActivity)} - ${getString(R.string.tx_launch_count,it.launches)}")}
        y+=8;line(getString(R.string.usage_report_contacts),true);r.contacts.take(12).forEach{if(y>790f)return@forEach;line(getString(R.string.usage_report_pdf_contact,it.name,it.number,it.count,it.seconds))}
        y+=8;line(getString(R.string.tx_usage_by_day_heading),true);r.daily.take(15).forEach{if(y>790f)return@forEach;line("${it.first}: ${UsageAnalytics.duration(it.second, this@MainActivity)}")}
        doc.finishPage(page);val out=ByteArrayOutputStream();doc.writeTo(out);doc.close();return out.toByteArray()
    }

    private fun showAnalytics(){val now=System.currentTimeMillis();val day=now-86400000L;val week=now-7*86400000L;val month=now-30*86400000L;val rows=listOf("Hôm nay" to day,"7 ngày gần nhất" to week,"30 ngày gần nhất" to month,"Toàn bộ" to 0L);AlertDialog.Builder(this).setTitle(tx("Phân tích nhật ký")).setItems(rows.map{tx(it.first)}.toTypedArray()){_,i->val data=store.historyRows(rows[i].second);val calls=data.count{it[1]=="CUỘC GỌI"};val sms=data.count{it[1]=="SMS"};AlertDialog.Builder(this).setTitle(tx(rows[i].first)).setMessage(getString(R.string.tx_blocked_summary, data.size, calls, sms)).setPositiveButton(tx("Đóng"),null).show()}.setNegativeButton(tx("Hủy"),null).show()}
    private fun exportCsv(){val rows=store.historyRows();val csv=buildString{append("number,type,reason,timestamp\r\n");rows.forEach{r->append(r.joinToString(","){"\""+it.replace("\"","\"\"")+"\""}).append("\r\n")}};val i=Intent(Intent.ACTION_CREATE_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="text/csv";putExtra(Intent.EXTRA_TITLE,"vutacallguard_history.csv")};pendingCsv=csv;startActivityForResult(i,2205)}
    private var pendingCsv:String?=null

    private fun securitySettings(){
        val items=arrayOf(
            if(PinSecurity.configured(this)) "Đổi PIN quản trị" else "Thiết lập PIN quản trị",
            "Kiểm tra sinh trắc học",
            "Tạo / cấp lại mã khôi phục PIN",
            "Tắt PIN quản trị",
            "Thay đổi phương thức xác thực"
        )
        AlertDialog.Builder(this).setTitle(tx("Bảo mật ứng dụng")).setItems(items.map(::tx).toTypedArray()){_,i->
            when(i){
                0 -> if(PinSecurity.configured(this)) requireFreshAdmin { pinDialog() } else pinDialog()
                1 -> requireFreshAdmin { biometricCheck() }
                2 -> requireFreshAdmin {
                    val code=PinSecurity.createRecoveryCode(this)
                    AlertDialog.Builder(this).setTitle(tx("Mã khôi phục PIN"))
                        .setMessage(getString(R.string.tx_recovery_code_display, code))
                        .setPositiveButton(tx("Đã lưu"),null).show()
                }
                3 -> requireFreshAdmin {
                    AlertDialog.Builder(this).setMessage(tx("Tắt khóa PIN quản trị? Các thao tác bảo mật sẽ không còn được bảo vệ bằng PIN cho đến khi thiết lập lại."))
                        .setNegativeButton(tx("Hủy"),null)
                        .setPositiveButton(tx("Tắt")){_,_->
                            getSharedPreferences("vuta_security",0).edit().clear().apply()
                            adminUnlocked=false
                            Toast.makeText(this,tx("Đã tắt PIN quản trị"),Toast.LENGTH_SHORT).show()
                        }.show()
                }
                4 -> requireFreshAdmin { authenticationSettings() }
            }
        }.show()
    }

    private fun authenticationSettings(){
        val enabled=getSharedPreferences("vuta_security",0).getBoolean("biometric_enabled",true)
        val options=arrayOf("PIN + vân tay / sinh trắc học","Chỉ sử dụng PIN")
        AlertDialog.Builder(this).setTitle(tx("Phương thức xác thực"))
            .setSingleChoiceItems(options.map(::tx).toTypedArray(),if(enabled)0 else 1){d,which->
                getSharedPreferences("vuta_security",0).edit().putBoolean("biometric_enabled",which==0).apply()
                d.dismiss()
                Toast.makeText(this,if(which==0)"Đã bật PIN và sinh trắc học" else "Đã chuyển sang chỉ dùng PIN",Toast.LENGTH_LONG).show()
            }.setNegativeButton(tx("Hủy"),null).show()
    }
    private fun pinDialog(afterSave:()->Unit = {}) {
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0)}
        val a=EditText(this).apply{hint=tx("PIN mới (4–6 chữ số)");inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
        val b=EditText(this).apply{hint=tx("Nhập lại PIN");inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD}
        box.addView(a);box.addView(b)
        AlertDialog.Builder(this).setTitle(tx("Thiết lập PIN")).setView(box)
            .setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu"),null).create().also{d->
                d.setOnShowListener{d.getButton(-1).setOnClickListener{
                    val x=a.text.toString()
                    if(x.length !in 4..6||!x.all{c->c.isDigit()}||x!=b.text.toString()) a.error="PIN không hợp lệ hoặc không trùng"
                    else {PinSecurity.set(this,x);d.dismiss();Toast.makeText(this,tx("Đã lưu PIN quản trị"),Toast.LENGTH_LONG).show();afterSave()}
                }}
                d.show()
            }
    }
    private fun styleSecurityDialog(dialog: AlertDialog) {
        val window = dialog.window ?: return
        // Reuse the app-wide dialog surface so the unlock gate follows Light/Dark mode too.
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0.62f)
        val width = (resources.displayMetrics.widthPixels * 0.90f).toInt()
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT)
        val actionColor = adaptiveColor(Color.rgb(38, 120, 216), Color.rgb(101, 169, 255))
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(actionColor)
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(actionColor)
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL)?.setTextColor(adaptiveColor(Color.rgb(82, 101, 125), Color.rgb(182, 199, 218)))
    }

    private fun authenticateGate(){
        val e=EditText(this).apply {
            hint=tx("Nhập PIN")
            inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            textSize=18f
        }
        val d=AlertDialog.Builder(this)
            .setTitle(tx("Mở khóa VutaCallGuard"))
            .setMessage(tx("Nhập PIN để tiếp tục"))
            .setView(e)
            .setCancelable(false)
            .setPositiveButton(tx("Mở khóa"),null)
            .apply { if(getSharedPreferences("vuta_security",0).getBoolean("biometric_enabled",true)) setNegativeButton(tx("Sinh trắc học")){_,_->biometricCheck()} }
            .setNeutralButton(tx("Khôi phục PIN")){_,_->recoveryDialog()}
            .create()
        gateDialog=d
        d.setOnShowListener {
            styleSecurityDialog(d)
            d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if(PinSecurity.verify(this,e.text.toString())){
                    adminUnlocked=true
                    gateDialog=null
                    d.dismiss()
                } else e.error=PinSecurity.pinFailureMessage(this)
            }
        }
        d.show()
    }
    private fun recoveryDialog(){val code=EditText(this).apply{hint=tx("Mã khôi phục 10 chữ số");inputType=android.text.InputType.TYPE_CLASS_NUMBER};val pin=EditText(this).apply{hint=tx("PIN mới (4–6 chữ số)");inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD};val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0);addView(code);addView(pin)};AlertDialog.Builder(this).setTitle(tx("Khôi phục quyền quản trị")).setMessage(tx("Mã khôi phục chỉ dùng một lần.")).setView(box).setCancelable(false).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Đặt lại PIN")){_,_->if(PinSecurity.verifyRecovery(this,code.text.toString()) && pin.text.toString().length in 4..6 && pin.text.toString().all{it.isDigit()}){PinSecurity.set(this,pin.text.toString());adminUnlocked=true;Toast.makeText(this,tx("Đã đặt lại PIN"),Toast.LENGTH_LONG).show()}else Toast.makeText(this,tx("Mã khôi phục hoặc PIN mới không hợp lệ"),Toast.LENGTH_LONG).show()}.show()}
    private fun biometricCheck(onSuccess:()->Unit = {}){val manager=androidx.biometric.BiometricManager.from(this);if(manager.canAuthenticate(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL)!=androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS){Toast.makeText(this,tx("Thiết bị chưa hỗ trợ hoặc chưa thiết lập sinh trắc học"),Toast.LENGTH_LONG).show();return};val prompt=BiometricPrompt(this,mainExecutor,object:BiometricPrompt.AuthenticationCallback(){override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){adminUnlocked=true;gateDialog?.dismiss();gateDialog=null;onSuccess();Toast.makeText(this@MainActivity,tx("Xác thực thành công"),Toast.LENGTH_SHORT).show()}});prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(tx("VutaCallGuard")).setSubtitle(tx("Xác thực để tiếp tục")).setAllowedAuthenticators(androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG or androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL).build())}
    private fun chooseLanguage(){val p=getSharedPreferences("vuta_ui",0);val current=p.getString("language","vi");AlertDialog.Builder(this).setTitle(tx("Chọn ngôn ngữ")).setSingleChoiceItems(arrayOf("Tiếng Việt","English"),if(current=="en")1 else 0){d,i->p.edit().putString("language",if(i==1)"en" else "vi").apply();d.dismiss();recreate()}.setNegativeButton(tx("Hủy"),null).show()}
    private fun chooseTheme(){val p=getSharedPreferences("vuta_ui",0);val values=arrayOf(tx("Theo hệ thống"),tx("Sáng"),tx("Tối"));val keys=arrayOf("system","light","dark");val ix=keys.indexOf(p.getString("theme","system"));AlertDialog.Builder(this).setTitle(tx("Chọn giao diện")).setSingleChoiceItems(values,ix){d,i->p.edit().putString("theme",keys[i]).apply();d.dismiss();recreate()}.setNegativeButton(tx("Hủy"),null).show()}
    private fun backupMenu(){AlertDialog.Builder(this).setTitle(tx("Sao lưu & khôi phục")).setItems(arrayOf("Sao lưu thủ công vào tệp","Khôi phục từ tệp","Kết nối thư mục Google Drive","Sao lưu lên Drive ngay","Cài đặt sao lưu tự động","Xem trạng thái sao lưu").map(::tx).toTypedArray()){_,i->when(i){0->{val intent=Intent(Intent.ACTION_CREATE_DOCUMENT).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE,"VutaCallGuard-backup.vgb");startActivityForResult(intent,2210)};1->{val intent=Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/octet-stream").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(intent,2211)};2->pickCloudFolder();3->runCloudBackup();4->cloudBackupSettings();5->cloudBackupStatus()}}.setNegativeButton(tx("Đóng"),null).show()}
    private fun pickCloudFolder(){val i=Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(i,2213)}
    private fun configureCloudFolder(uri:Uri){try{contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION);getSharedPreferences("vuta_cloud_backup",0).edit().putString("folder_uri",uri.toString()).apply();passwordPrompt("Đặt mật khẩu mã hóa cho sao lưu tự động (ít nhất 8 ký tự)"){pass->try{BackupPassphraseVault.save(this,pass);Toast.makeText(this,getString(R.string.tx_sms_backup_folder_connected),Toast.LENGTH_LONG).show();cloudBackupSettings()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_save_settings_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}}}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_folder_permission_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}}
    private fun runCloudBackup(){val p=getSharedPreferences("vuta_cloud_backup",0);if(p.getString("folder_uri",null)==null){Toast.makeText(this,tx("Hãy kết nối thư mục Google Drive trước"),Toast.LENGTH_LONG).show();pickCloudFolder();return};if(BackupPassphraseVault.read(this)==null){passwordPrompt("Mật khẩu mã hóa sao lưu tự động"){try{BackupPassphraseVault.save(this,it);enqueueCloudBackup();Toast.makeText(this,tx("Đã bắt đầu sao lưu"),Toast.LENGTH_SHORT).show()}catch(e:Exception){Toast.makeText(this,e.message,Toast.LENGTH_LONG).show()}}}else enqueueCloudBackup()}
    private fun enqueueCloudBackup(){val req=OneTimeWorkRequestBuilder<CloudBackupWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(if(getSharedPreferences("vuta_cloud_backup",0).getBoolean("wifi_only",false))NetworkType.UNMETERED else NetworkType.CONNECTED).build()).build();WorkManager.getInstance(this).enqueue(req);Toast.makeText(this,getString(R.string.tx_drive_backup_queued),Toast.LENGTH_LONG).show()}
    private fun cloudBackupSettings(){val p=getSharedPreferences("vuta_cloud_backup",0);val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0)};val folder=TextView(this).apply{text=tx("Thư mục: ")+tx(if(p.getString("folder_uri",null)!=null)"Đã chọn (Google Drive hoặc nhà cung cấp tệp)" else "Chưa chọn")};box.addView(folder);val sw=SwitchMaterial(this).apply{text=tx("Bật sao lưu tự động");isChecked=p.getBoolean("auto",false)};box.addView(sw);val freq=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Hàng ngày","Hàng tuần").map(::tx).toTypedArray());setSelection(if(p.getLong("interval_days",1L)==7L)1 else 0)};box.addView(TextView(this).apply{text=tx("Chu kỳ")});box.addView(freq);val wifi=SwitchMaterial(this).apply{text=tx("Chỉ sao lưu khi có Wi-Fi");isChecked=p.getBoolean("wifi_only",false)};box.addView(wifi);AlertDialog.Builder(this).setTitle(tx("Sao lưu tự động")).setView(box).setNeutralButton(tx("Chọn thư mục Drive")){_,_->pickCloudFolder()}.setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->val days=if(freq.selectedItemPosition==1)7L else 1L;p.edit().putBoolean("auto",sw.isChecked).putLong("interval_days",days).putBoolean("wifi_only",wifi.isChecked).apply();if(sw.isChecked){if(p.getString("folder_uri",null)==null||BackupPassphraseVault.read(this)==null){Toast.makeText(this,tx("Cần chọn thư mục và đặt mật khẩu sao lưu trước"),Toast.LENGTH_LONG).show();pickCloudFolder()}else scheduleCloudBackup(days)}else WorkManager.getInstance(this).cancelUniqueWork("vuta_cloud_backup_periodic");Toast.makeText(this,tx(if(sw.isChecked)"Đã bật sao lưu tự động" else "Đã tắt sao lưu tự động"),Toast.LENGTH_SHORT).show()}.show()}
    private fun scheduleCloudBackup(days:Long){val req=PeriodicWorkRequestBuilder<CloudBackupWorker>(days,TimeUnit.DAYS).setConstraints(Constraints.Builder().setRequiredNetworkType(if(getSharedPreferences("vuta_cloud_backup",0).getBoolean("wifi_only",false))NetworkType.UNMETERED else NetworkType.CONNECTED).build()).build();WorkManager.getInstance(this).enqueueUniquePeriodicWork("vuta_cloud_backup_periodic",ExistingPeriodicWorkPolicy.UPDATE,req)}
    private fun cloudBackupStatus(){val p=getSharedPreferences("vuta_cloud_backup",0);val last=p.getLong("last_success",0L);val folder=tx(if(p.getString("folder_uri",null)!=null)"Đã kết nối thư mục" else "Chưa kết nối");val lastText=if(last>0)java.text.DateFormat.getDateTimeInstance().format(Date(last)) else tx("Chưa có bản sao lưu thành công");val automatic=tx(if(p.getBoolean("auto",false))"Bật" else "Tắt");val wifiOnly=tx(if(p.getBoolean("wifi_only",false))"Có" else "Không");val rawStatus=p.getString("last_status","Chưa chạy")?:"Chưa chạy";val lastStatus=when(rawStatus){"OK"->tx("Thành công");"ERROR"->tx("Lỗi");else->tx(rawStatus)};AlertDialog.Builder(this).setTitle(tx("Trạng thái sao lưu")).setMessage(getString(R.string.tx_backup_status_message,folder,automatic,lastText,wifiOnly,p.getString("last_file","—")?:"—",tx(lastStatus))).setPositiveButton(tx("Sao lưu ngay")){_,_->runCloudBackup()}.setNegativeButton(tx("Đóng"),null).show()}
    private fun passwordPrompt(title:String,done:(String)->Unit){val input=EditText(this).apply{hint=tx("Mật khẩu sao lưu (ít nhất 8 ký tự)");inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD};AlertDialog.Builder(this).setTitle(tx(title)).setView(input).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Tiếp tục")){_,_->done(input.text.toString())}.show()}
    private fun writeBackup(uri:Uri){passwordPrompt("Đặt mật khẩu cho bản sao lưu"){password->try{val bytes=BackupCrypto.encrypt(store.exportJson().toString().toByteArray(Charsets.UTF_8),password);contentResolver.openOutputStream(uri)?.use{it.write(bytes)}?:error("Không mở được tệp đích");Toast.makeText(this,tx("Đã tạo bản sao lưu mã hóa AES-GCM"),Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_backup_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}}}
    private fun readBackup(uri:Uri){passwordPrompt("Nhập mật khẩu bản sao lưu"){password->try{val encrypted=contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("Không đọc được tệp");require(encrypted.size<=100*1024*1024){"Tệp quá lớn (tối đa 100 MB)"};val json=String(BackupCrypto.decrypt(encrypted,password),Charsets.UTF_8);val root=JSONObject(json);AlertDialog.Builder(this).setTitle(tx("Xác nhận khôi phục")).setMessage(tx("Tệp đã giải mã và cấu trúc hợp lệ. Khôi phục sẽ thay thế danh sách và lịch sử hiện tại. Tiếp tục?")).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Khôi phục")){_,_->try{store.restoreJson(root);refreshStatus();Toast.makeText(this,tx("Khôi phục thành công"),Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_invalid_data, e.message ?: ""),Toast.LENGTH_LONG).show()}}.show()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_backup_verify_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}}}
    private fun requireFreshAdmin(action:()->Unit) {
        if(!PinSecurity.configured(this)) {
            AlertDialog.Builder(this).setTitle(tx("Cần thiết lập PIN quản trị"))
                .setMessage(tx("Bạn phải tạo PIN quản trị trước khi thay đổi thiết lập bảo vệ."))
                .setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Thiết lập PIN")){_,_->pinDialog { action() }}.show()
            return
        }
        val input=EditText(this).apply {
            hint=tx("PIN quản trị")
            inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this).setTitle(tx("Xác thực quản trị"))
            .setMessage(tx("Xác thực PIN hoặc sinh trắc học cho thao tác thay đổi thiết lập này."))
            .setView(input)
            .setNegativeButton(tx("Hủy"),null)
            .apply { if(getSharedPreferences("vuta_security",0).getBoolean("biometric_enabled",true)) setNeutralButton(tx("Vân tay / Sinh trắc học")){_,_->biometricCheck { action() }} }
            .setPositiveButton(tx("Xác thực")){_,_->
                if(PinSecurity.verify(this,input.text.toString())) action()
                else Toast.makeText(this,PinSecurity.pinFailureMessage(this)+" Thiết lập chưa được thay đổi.",Toast.LENGTH_LONG).show()
            }.show()
    }

        private fun requireAdmin(action:()->Unit) {
        if(!PinSecurity.configured(this)) {
            AlertDialog.Builder(this).setTitle(tx("Cần thiết lập bảo mật"))
                .setMessage(tx("Hãy tạo PIN trước khi sử dụng nhật ký riêng tư hoặc thay đổi cài đặt."))
                .setPositiveButton(tx("Thiết lập PIN")){_,_->pinDialog { action() }}.setNegativeButton(tx("Hủy"),null).show()
            return
        }
        if(adminUnlocked) { action(); return }
        val input=EditText(this).apply { hint=tx("PIN phụ huynh");inputType=android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD }
        AlertDialog.Builder(this).setTitle(tx("Khóa quản trị VutaCallGuard")).setMessage(tx("Nhập PIN hoặc xác thực sinh trắc học để tiếp tục")).setView(input)
            .apply { if(getSharedPreferences("vuta_security",0).getBoolean("biometric_enabled",true)) setNegativeButton(tx("Vân tay")){_,_->biometricCheck { action() }} }
            .setNeutralButton(tx("Hủy"),null).setPositiveButton(tx("Mở khóa")){_,_->
                if(PinSecurity.verify(this,input.text.toString())) { adminUnlocked=true;action() }
                else Toast.makeText(this,PinSecurity.pinFailureMessage(this),Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun callControlSettings() {
        val p=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE)
        val modes=arrayOf("Cho phép tất cả","Cảnh báo số lạ","Chặn số spam","Chỉ gọi số được duyệt","Chặn số ngoài danh bạ")
        val keys=arrayOf(CallControlPolicy.ALLOW_ALL,CallControlPolicy.WARN_UNKNOWN,CallControlPolicy.BLOCK_SPAM,CallControlPolicy.APPROVED_ONLY,CallControlPolicy.BLOCK_NON_CONTACTS)
        val current=keys.indexOf(CallControlPolicy.mode(this)).coerceAtLeast(2)
        val content=LinearLayout(this).apply { orientation=1;setPadding(dp(20),dp(8),dp(20),0) }
        content.addView(TextView(this).apply{text=tx("Chọn chế độ áp dụng cho cuộc gọi đến. VIP và số khẩn cấp được ưu tiên.");textSize=13f})
        val spinner=Spinner(this).apply { adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,modes);setSelection(current) }
        content.addView(spinner)
        content.addView(TextView(this).apply{text=tx("Cuộc gọi đi: Android không cho ứng dụng thông thường chặn tùy ý cuộc gọi đi. Ở phiên bản này chỉ hiển thị hướng dẫn, không giả lập khả năng chặn.");textSize=12f;setPadding(0,dp(12),0,0)})
        AlertDialog.Builder(this).setTitle(tx("QUẢN LÝ CUỘC GỌI / Smart Call Control")).setView(content).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->
            requireFreshAdmin {
                p.edit().putString(CallControlPolicy.MODE,keys[spinner.selectedItemPosition]).apply()
                Toast.makeText(this,tx("Đã lưu chế độ quản lý cuộc gọi"),Toast.LENGTH_SHORT).show();refreshStatus()
            }
        }.show()
    }

    private fun familySettings() {
        val p=FamilyPolicy.prefs(this)
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0)}
        val enabled=SwitchMaterial(this).apply{text=tx("Bật VutaCallGuard Family");isChecked=p.getBoolean(FamilyPolicy.ENABLED,false)}
        val approved=SwitchMaterial(this).apply{text=tx("Chỉ nhận cuộc gọi từ liên hệ được phụ huynh duyệt");isChecked=p.getBoolean(FamilyPolicy.APPROVED_ONLY,false)}
        val limit=EditText(this).apply{hint=tx("Giới hạn phút/ngày (0 = không đặt)");inputType=android.text.InputType.TYPE_CLASS_NUMBER;setText(p.getInt(FamilyPolicy.DAILY_LIMIT,120).toString())}
        var quietStart=p.getInt(FamilyPolicy.QUIET_START,21*60+30);var quietEnd=p.getInt(FamilyPolicy.QUIET_END,6*60)
        val start=Button(this).apply{text=tx("Giờ bắt đầu nghỉ: %02d:%02d").format(quietStart/60,quietStart%60)}
        val end=Button(this).apply{text=tx("Giờ kết thúc nghỉ: %02d:%02d").format(quietEnd/60,quietEnd%60)}
        start.setOnClickListener{TimePickerDialog(this,{_,h,m->quietStart=h*60+m;start.text=tx("Giờ bắt đầu nghỉ: %02d:%02d").format(h,m)},quietStart/60,quietStart%60,true).show()}
        end.setOnClickListener{TimePickerDialog(this,{_,h,m->quietEnd=h*60+m;end.text=tx("Giờ kết thúc nghỉ: %02d:%02d").format(h,m)},quietEnd/60,quietEnd%60,true).show()}
        box.addView(enabled);box.addView(approved);box.addView(limit);box.addView(start);box.addView(end)
        box.addView(TextView(this).apply{text=tx("Giới hạn thời gian và khung giờ nghỉ là cấu hình/nhắc nhở. Muốn cưỡng chế thời gian dùng ứng dụng khác cần quyền Usage Access cùng cơ chế Accessibility hoặc quản trị thiết bị; bản này không tự khóa ứng dụng khác.");textSize=12f;setPadding(0,dp(10),0,0)})
        AlertDialog.Builder(this).setTitle(tx("VutaCallGuard Family")).setView(box).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->
            val minutes=limit.text.toString().toIntOrNull()?.coerceIn(0,1440)?:120
            p.edit().putBoolean(FamilyPolicy.ENABLED,enabled.isChecked).putBoolean(FamilyPolicy.APPROVED_ONLY,approved.isChecked).putInt(FamilyPolicy.DAILY_LIMIT,minutes).putInt(FamilyPolicy.QUIET_START,quietStart).putInt(FamilyPolicy.QUIET_END,quietEnd).apply()
            refreshStatus();Toast.makeText(this,tx("Đã lưu cấu hình Family"),Toast.LENGTH_SHORT).show()
        }.show()
    }

    private fun familyContacts() {
        AlertDialog.Builder(this).setTitle(tx("Liên hệ được phụ huynh duyệt")).setItems(arrayOf("Thêm số được phép","Xem / xóa danh sách").map(::tx).toTypedArray()){_,i->if(i==0)addNumber("FAMILY_ALLOW") else showNumbers("FAMILY_ALLOW","Liên hệ trẻ em được duyệt")}.setNegativeButton(tx("Đóng"),null).show()
    }

    private fun showFamilyDashboard() {
        val p=FamilyPolicy.prefs(this)
        val start=p.getInt(FamilyPolicy.QUIET_START,21*60+30);val end=p.getInt(FamilyPolicy.QUIET_END,6*60)
        val message=getString(
            R.string.family_dashboard_status,
            tx(if(FamilyPolicy.enabled(this))"Bật" else "Tắt"),
            store.numbers("FAMILY_ALLOW").size,
            tx(if(FamilyPolicy.approvedOnly(this))"Đang hạn chế" else "Theo chế độ cuộc gọi"),
            p.getInt(FamilyPolicy.DAILY_LIMIT,120),
            "%02d:%02d".format(start/60,start%60),
            "%02d:%02d".format(end/60,end%60),
            tx(if(PinSecurity.configured(this))"Đã bật" else "Chưa bật")
        )
        AlertDialog.Builder(this).setTitle(tx("Family Dashboard")).setMessage(message).setNeutralButton(tx("SOS")){_,_->
            val numbers=store.numbers("FAMILY_ALLOW")
            val target=numbers.firstOrNull()?.first
            if(target!=null)startActivity(Intent(Intent.ACTION_DIAL,Uri.parse("tel:${Uri.encode(target)}"))) else Toast.makeText(this,tx("Hãy thêm số phụ huynh/người khẩn cấp trước"),Toast.LENGTH_LONG).show()
        }.setPositiveButton(tx("Quản lý")){_,_->requireAdmin{familySettings()}}.setNegativeButton(tx("Đóng"),null).show()
    }

    private fun scheduleSettings(){val p=getSharedPreferences("vuta_schedule",0);var start=p.getInt("start",22*60);var end=p.getInt("end",7*60);val enabled=p.getBoolean("enabled",false);val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0)};val sw=SwitchMaterial(this).apply{text=tx("Bật lịch bảo vệ");isChecked=enabled};val startBtn=Button(this).apply{text=tx("Bắt đầu: %02d:%02d").format(start/60,start%60)};val endBtn=Button(this).apply{text=tx("Kết thúc: %02d:%02d").format(end/60,end%60)};startBtn.setOnClickListener{TimePickerDialog(this,{_,h,m->start=h*60+m;startBtn.text=tx("Bắt đầu: %02d:%02d").format(h,m)},start/60,start%60,true).show()};endBtn.setOnClickListener{TimePickerDialog(this,{_,h,m->end=h*60+m;endBtn.text=tx("Kết thúc: %02d:%02d").format(h,m)},end/60,end%60,true).show()};box.addView(sw);box.addView(startBtn);box.addView(endBtn);AlertDialog.Builder(this).setTitle(tx("Lịch bảo vệ / hồ sơ ban đêm")).setView(box).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->p.edit().putBoolean("enabled",sw.isChecked).putInt("start",start).putInt("end",end).apply();Toast.makeText(this,tx("Đã lưu lịch bảo vệ"),Toast.LENGTH_SHORT).show()}.show()}
    private fun smsBlockSettings(){
        val p=getSharedPreferences(SpamPolicy.PREFS,MODE_PRIVATE)
        val categories=listOf(
            "network" to "Nhà mạng Viettel, VinaPhone, MobiFone và nhà mạng khác",
            "government" to "Chính phủ, công an, thuế, tòa án, chính quyền",
            "finance" to "Ngân hàng, tài chính và ví điện tử",
            "health" to "Bảo hiểm và y tế",
            "delivery" to "Giao hàng và vận chuyển",
            "marketing" to "Quảng cáo và tiếp thị",
            "brand" to "SMS Brandname / tên định danh doanh nghiệp"
        )
        val switches=categories.map { (key,title) ->
            key to SwitchMaterial(this).apply {
                text=tx("Cho phép: $title")
                isChecked=p.getBoolean("sms_category_$key",true)
            }
        }
        val blockList=SwitchMaterial(this).apply{text=tx("Lọc SMS từ số trong danh sách chặn");isChecked=p.getBoolean("sms_block_list",true)}
        val unknown=SwitchMaterial(this).apply{text=tx("Lọc SMS không có số hiển thị");isChecked=p.getBoolean("sms_block_unknown",false)}
        val nonContacts=SwitchMaterial(this).apply{text=tx("Lọc SMS từ số ngoài danh bạ");isChecked=p.getBoolean("sms_block_not_contacts",false)}
        val note=label("Bật công tắc để cho phép nhóm đó; tắt công tắc để lọc nhóm đó. Nhận diện theo tên người gửi và từ khóa nội dung, có thể phân loại nhầm và không xác thực được danh tính người gửi. Android không cho ứng dụng SMS không mặc định ngăn SMS gốc xuất hiện trong ứng dụng Tin nhắn chính; VutaCallGuard chỉ lưu/đánh dấu bản sao và ngừng thông báo riêng.",12f,0xFF64748B.toInt())
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(10),dp(20),0)}
        switches.forEach { box.addView(it.second) }
        box.addView(blockList);box.addView(unknown);box.addView(nonContacts);box.addView(note)
        val scroll=ScrollView(this).apply{addView(box)}
        AlertDialog.Builder(this).setTitle(tx("Quản lý danh mục SMS")).setView(scroll).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")) { _,_->
            val edit=p.edit()
            switches.forEach { (key,sw) -> edit.putBoolean("sms_category_$key",sw.isChecked) }
            edit.putBoolean("sms_block_list",blockList.isChecked).putBoolean("sms_block_unknown",unknown.isChecked).putBoolean("sms_block_not_contacts",nonContacts.isChecked).apply()
            Toast.makeText(this,tx("Đã lưu quy tắc lọc SMS"),Toast.LENGTH_SHORT).show()
        }.show()
    }

    private fun manageSmsPermissions(){
        val candidates=buildList {
            add(Manifest.permission.READ_SMS);add(Manifest.permission.RECEIVE_SMS)
            if(Build.VERSION.SDK_INT>=23)add(Manifest.permission.SEND_SMS)
            if(Build.VERSION.SDK_INT>=23)add(Manifest.permission.READ_CALL_LOG)
            if(Build.VERSION.SDK_INT>=23)add(Manifest.permission.RECEIVE_MMS)
            if(Build.VERSION.SDK_INT>=23)add(Manifest.permission.RECEIVE_WAP_PUSH)
        }.distinct()
        val labels=mapOf(Manifest.permission.READ_SMS to "Đọc SMS để nhập kho bản sao",Manifest.permission.RECEIVE_SMS to "Nhận SMS để tự lưu bản sao mới",Manifest.permission.SEND_SMS to "Gửi SMS (không cần cho lưu trữ)",Manifest.permission.READ_CALL_LOG to "Đọc nhật ký cuộc gọi để lưu bản sao",Manifest.permission.RECEIVE_MMS to "Nhận MMS (Android/thiết bị có hỗ trợ)",Manifest.permission.RECEIVE_WAP_PUSH to "Nhận WAP Push (Android/thiết bị có hỗ trợ)")
        val granted=candidates.filter{ContextCompat.checkSelfPermission(this,it)==PackageManager.PERMISSION_GRANTED}
        val missing=candidates.filter{ContextCompat.checkSelfPermission(this,it)!=PackageManager.PERMISSION_GRANTED}
        val detail=candidates.joinToString("\n"){p->"${if(p in granted)"✓" else "○"} ${labels[p]?.let(::tx) ?: p.substringAfterLast(".")}"}
        AlertDialog.Builder(this).setTitle(tx("Quyền SMS & nhật ký"))
            .setMessage("${detail}\n\n${tx("VutaCallGuard chỉ lưu bản sao riêng. Ứng dụng Tin nhắn hiện tại vẫn gửi/nhận/hiển thị SMS. Không cần đặt VutaCallGuard làm SMS mặc định.")}")
            .setNegativeButton(tx("Cài đặt ứng dụng")) { _,_-> startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:$packageName"))) }
            .setPositiveButton(tx(if(missing.isEmpty())"Đã cấp đủ" else "Cấp quyền còn thiếu")) { _,_->
                if(missing.isNotEmpty())ActivityCompat.requestPermissions(this,missing.toTypedArray(),2260)
            }.show()
    }
    private fun requestCallRole(){val rm=getSystemService(RoleManager::class.java);if(Build.VERSION.SDK_INT>=29&&rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)&&!rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING))startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),2202) else Toast.makeText(this,tx("Vai trò sàng lọc cuộc gọi đã được cấp hoặc không khả dụng."),Toast.LENGTH_LONG).show()}

    private fun pickContactsToBlock() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CONTACTS),requestPermissions)
            return
        }
        data class ContactNumber(val number:String,val name:String)
        val found=linkedMapOf<String,ContactNumber>()
        try {
            contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                null,null,"${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC")?.use { cursor ->
                while(cursor.moveToNext()) {
                    val number=cursor.getString(0)?.trim().orEmpty()
                    val name=cursor.getString(1)?.trim().orEmpty()
                    if(number.isNotBlank()) found.putIfAbsent(number,ContactNumber(number,name.ifBlank{"Không có tên"}))
                }
            }
        } catch(_:SecurityException) {
            Toast.makeText(this,tx("Không có quyền truy cập danh bạ."),Toast.LENGTH_LONG).show();return
        }
        val contacts=found.values.toList()
        if(contacts.isEmpty()) {
            Toast.makeText(this,tx("Không tìm thấy số điện thoại trong danh bạ."),Toast.LENGTH_LONG).show();return
        }
        val selected=linkedSetOf<String>()
        val root=LinearLayout(this).apply { orientation=1;setPadding(dp(16),dp(10),dp(16),dp(4)) }
        val search=EditText(this).apply {
            hint=tx("Tìm theo tên hoặc số điện thoại");setSingleLine(true)
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search,0,0,0)
            setPadding(dp(12),dp(10),dp(12),dp(10))
            background=android.graphics.drawable.GradientDrawable().apply {
                setColor(inputSurfaceColor());cornerRadius=dp(12).toFloat()
                setStroke(dp(1),inputStrokeColor())
            }
        }
        val info=TextView(this).apply {
            text=getString(R.string.tx_contacts_summary, contacts.size, 0)
            textSize=12f;setTextColor(secondaryTextColor());setPadding(dp(2),dp(8),0,dp(8))
        }
        val list=ListView(this).apply { divider=null;dividerHeight=dp(6);choiceMode=ListView.CHOICE_MODE_NONE }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(48)))
        root.addView(info)
        root.addView(list,LinearLayout.LayoutParams(-1,dp(410)))
        var visibleContacts:List<ContactNumber> = contacts
        lateinit var adapter:android.widget.BaseAdapter
        adapter=object:android.widget.BaseAdapter() {
            override fun getCount()=visibleContacts.size
            override fun getItem(position:Int)=visibleContacts[position]
            override fun getItemId(position:Int)=position.toLong()
            override fun getView(position:Int,convertView:android.view.View?,parent:android.view.ViewGroup?):android.view.View {
                val contact=visibleContacts[position]
                val row=LinearLayout(this@MainActivity).apply {
                    orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL
                    setPadding(dp(12),dp(9),dp(10),dp(9))
                    background=android.graphics.drawable.GradientDrawable().apply {
                        setColor(if(selected.contains(contact.number))listSelectedColor() else listSurfaceColor())
                        cornerRadius=dp(11).toFloat()
                        setStroke(dp(1),if(selected.contains(contact.number))adaptiveColor(0xFF93C5FD.toInt(),0xFF65A9FF.toInt()) else inputStrokeColor())
                    }
                }
                val details=LinearLayout(this@MainActivity).apply { orientation=1 }
                details.addView(TextView(this@MainActivity).apply {
                    text=contact.name;textSize=14f;setTextColor(primaryTextColor())
                    setTypeface(typeface,android.graphics.Typeface.BOLD)
                })
                details.addView(TextView(this@MainActivity).apply {
                    text=contact.number;textSize=12f;setTextColor(secondaryTextColor());setPadding(0,dp(2),0,0)
                })
                row.addView(details,LinearLayout.LayoutParams(0,-2,1f))
                row.addView(CheckBox(this@MainActivity).apply {
                    isClickable=false;isFocusable=false;isChecked=selected.contains(contact.number)
                    buttonTintList=android.content.res.ColorStateList.valueOf(adaptiveColor(0xFF2563EB.toInt(),0xFF65A9FF.toInt()))
                })
                row.setOnClickListener {
                    if(!selected.add(contact.number)) selected.remove(contact.number)
                    info.text=getString(R.string.tx_contacts_summary, contacts.size, selected.size)
                    adapter.notifyDataSetChanged()
                }
                return row
            }
        }
        list.adapter=adapter
        search.addTextChangedListener(object:android.text.TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) {
                val q=s?.toString()?.trim()?.lowercase(java.util.Locale.getDefault()).orEmpty()
                visibleContacts=contacts.filter {
                    it.name.lowercase(java.util.Locale.getDefault()).contains(q) ||
                        it.number.lowercase(java.util.Locale.getDefault()).contains(q)
                }
                adapter.notifyDataSetChanged()
                info.text=getString(R.string.tx_contacts_visible, visibleContacts.size, contacts.size, selected.size)
            }
            override fun afterTextChanged(s:android.text.Editable?) {}
        })
        AlertDialog.Builder(this).setTitle(tx("Chặn liên hệ trong danh bạ"))
            .setView(root)
            .setNeutralButton(getString(R.string.tx_block_all_label, contacts.size)){_,_->
                requireFreshAdmin {
                    contacts.forEach { store.addNumber(it.number,it.name,"BLOCK") }
                    refreshStatus()
                    Toast.makeText(this,getString(R.string.tx_block_all_done, contacts.size),Toast.LENGTH_LONG).show()
                }
            }
            .setNegativeButton(tx("Hủy"),null)
            .setPositiveButton(tx("Chặn đã chọn")){_,_->
                val chosen=contacts.filter { selected.contains(it.number) }
                if(chosen.isNotEmpty()) requireFreshAdmin {
                    chosen.forEach { store.addNumber(it.number,it.name,"BLOCK") }
                    refreshStatus()
                    Toast.makeText(this,getString(R.string.tx_block_selected_done, chosen.size),Toast.LENGTH_LONG).show()
                } else Toast.makeText(this,tx("Bạn chưa chọn liên hệ nào."),Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun pickContactToBlock(){if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CONTACTS),requestPermissions);return};val i=Intent(Intent.ACTION_PICK,ContactsContract.CommonDataKinds.Phone.CONTENT_URI).apply{type=ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE};startActivityForResult(i,pickBlockedContact)}
    private fun pickedContact(data:Intent?){val uri=data?.data?:return;contentResolver.query(uri,arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst()){val n=c.getString(0)?.trim().orEmpty();val name=c.getString(1)?.trim().orEmpty();if(n.isNotBlank()) requireFreshAdmin { store.addNumber(n,name.ifBlank{n},"BLOCK");refreshStatus();Toast.makeText(this,getString(R.string.tx_contact_blocked, name, n),Toast.LENGTH_LONG).show() }}}}
    @Deprecated("Use Activity Result APIs in a future update") override fun onActivityResult(requestCode:Int,resultCode:Int,data:Intent?){super.onActivityResult(requestCode,resultCode,data);if(resultCode==RESULT_OK&&requestCode==pickProfileAvatar&&data?.data!=null)saveProfileAvatar(data.data!!);buildScreen();if(resultCode==RESULT_OK&&requestCode==pickBlockedContact)pickedContact(data);if(resultCode==RESULT_OK&&requestCode==2205&&data?.data!=null){try{contentResolver.openOutputStream(data.data!!)?.use{it.write((pendingCsv?:"").toByteArray(Charsets.UTF_8))};Toast.makeText(this,tx("Đã xuất CSV"),Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_export_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}};if(resultCode==RESULT_OK&&data?.data!=null&&requestCode==2210)writeBackup(data.data!!);if(resultCode==RESULT_OK&&data?.data!=null&&requestCode==2211)readBackup(data.data!!);if(resultCode==RESULT_OK&&data?.data!=null&&requestCode==2213)configureCloudFolder(data.data!!);if(resultCode==RESULT_OK&&data?.data!=null&&requestCode==2212){try{contentResolver.openOutputStream(data.data!!)?.use{it.write(pendingReportBytes?:byteArrayOf())};Toast.makeText(this,tx("Đã xuất báo cáo"),Toast.LENGTH_LONG).show()}catch(e:Exception){Toast.makeText(this,getString(R.string.tx_report_export_failed, e.message ?: ""),Toast.LENGTH_LONG).show()}finally{pendingReportBytes=null}};refreshStatus()}

    private fun deviceLockMenu() {
        val component = android.content.ComponentName(this, VutaDeviceAdminReceiver::class.java)
        val dpm = getSystemService(android.app.admin.DevicePolicyManager::class.java)
        if (!dpm.isAdminActive(component)) {
            val intent = Intent(android.app.admin.DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
                .putExtra(android.app.admin.DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Cho phép VutaCallGuard khóa màn hình khi chính bạn nhấn nút. Quyền này có thể tắt trong Cài đặt bảo mật Android.")
            startActivityForResult(intent, 2251)
            return
        }
        AlertDialog.Builder(this).setTitle(tx("Khóa màn hình ngay?"))
            .setMessage(tx("Thiết bị sẽ khóa màn hình. Bạn cần mở khóa bằng phương thức bảo mật của Android."))
            .setNegativeButton(tx("Hủy"), null)
            .setPositiveButton(tx("Khóa màn hình")) { _, _ ->
                if (dpm.isAdminActive(component)) dpm.lockNow()
                else Toast.makeText(this,tx("Quyền quản trị thiết bị chưa được bật."), Toast.LENGTH_LONG).show()
            }.setNeutralButton(tx("Mở cài đặt quyền")) { _, _ ->
                startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))
            }.show()
    }

    private fun showCallRecordingInfo() {
        AlertDialog.Builder(this).setTitle(tx("Ghi âm cuộc gọi – tương thích Android"))
            .setMessage(tx("VutaCallGuard không tự ghi âm giả lập. Android hiện đại thường hạn chế quyền truy cập âm thanh cuộc gọi đối với ứng dụng bên thứ ba; khả năng ghi âm hai chiều phụ thuộc phiên bản Android, khu vực, nhà sản xuất và API hệ thống.\n\nBản 5.0 chưa bật ghi âm tự động vì chưa thể xác nhận API ghi âm hợp lệ trên thiết bị của bạn. Hãy dùng chức năng ghi âm tích hợp của ứng dụng Điện thoại nếu thiết bị hỗ trợ và tuân thủ quy định về sự đồng ý/riêng tư."))
            .setPositiveButton(tx("Đã hiểu"), null).show()
    }

    private fun showAppLockInfo() {
        AlertDialog.Builder(this).setTitle(tx("Khóa ứng dụng"))
            .setMessage(tx("PIN/vân tay hiện bảo vệ VutaCallGuard và các màn hình dữ liệu nhạy cảm bên trong. Android không cho ứng dụng thông thường khóa trực tiếp ứng dụng khác. Muốn giám sát/khóa ứng dụng khác cần quyền Usage Access và Accessibility hoặc triển khai quản trị thiết bị; các quyền này có tác động lớn đến riêng tư và chưa được tự động bật trong bản này."))
            .setPositiveButton(tx("Mở cài đặt bảo mật"), null)
            .setNegativeButton(tx("Đóng"), null).show()
    }

    private fun chooseManualList(){AlertDialog.Builder(this).setTitle(tx("Chọn loại danh sách")).setItems(arrayOf("Thêm vào danh sách chặn","Thêm vào danh sách cho phép").map(::tx).toTypedArray()){_,i->addNumber(if(i==0)"BLOCK" else "ALLOW")}.show()}
    private fun addNumber(kind:String){val box=LinearLayout(this).apply{orientation=1;setPadding(dp(18),dp(8),dp(18),0)};val number=EditText(this).apply{hint=tx("Số điện thoại");inputType=3};val name=EditText(this).apply{hint=tx("Tên hoặc ghi chú")};box.addView(number);box.addView(name);AlertDialog.Builder(this).setTitle(tx(if(kind=="ALLOW")"Thêm số cho phép" else if(kind=="FAMILY_ALLOW")"Thêm liên hệ trẻ em được duyệt" else "Thêm số chặn")).setView(box).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Lưu")){_,_->if(number.text.isNotBlank()) requireFreshAdmin { store.addNumber(number.text.toString(),name.text.toString(),kind);refreshStatus();Toast.makeText(this,tx("Đã cập nhật danh sách."),Toast.LENGTH_SHORT).show() }}.show()}
    private fun showNumbers(kind:String,title:String){
        val e=store.numbers(kind)
        if(e.isEmpty()){Toast.makeText(this,tx("Danh sách đang trống."),Toast.LENGTH_SHORT).show();return}
        val dialog=AlertDialog.Builder(this).setTitle(tx(title))
            .setItems(e.map{"${it.second} (${it.first})"}.toTypedArray()){_,i->
                val x=e[i]
                AlertDialog.Builder(this).setMessage(getString(R.string.tx_unblock_confirm, x.first))
                    .setNegativeButton(tx("Hủy"),null)
                    .setPositiveButton(tx("Xóa")){_,_->requireFreshAdmin { store.removeNumber(x.first);refreshStatus();Toast.makeText(this,tx("Đã cập nhật danh sách."),Toast.LENGTH_SHORT).show() }}.show()
            }.setPositiveButton(tx("Đóng"),null)
        if(kind=="BLOCK") dialog.setNeutralButton(tx("Bỏ chặn toàn bộ")){_,_->
            AlertDialog.Builder(this).setTitle(tx("Xác nhận bỏ chặn toàn bộ"))
                .setMessage(getString(R.string.tx_clear_blocklist_confirm, e.size))
                .setNegativeButton(tx("Hủy"),null)
                .setPositiveButton(tx("Bỏ chặn")){_,_->requireFreshAdmin { e.forEach{store.removeNumber(it.first)};refreshStatus();Toast.makeText(this,getString(R.string.tx_unblock_all_done, e.size),Toast.LENGTH_LONG).show() }}.show()
        }
        dialog.show()
    }
    private fun showHistory(){
        val rows=store.historyRows()
        val pageSize=50;var page=0
        val text=TextView(this).apply{setTextColor(primaryTextColor());textSize=14f;setPadding(dp(12),dp(10),dp(12),dp(10))}
        val summary=TextView(this).apply{setTextColor(secondaryTextColor());gravity=Gravity.CENTER}
        val root=LinearLayout(this).apply{orientation=1}
        val scroll=ScrollView(this).apply{addView(text)}
        val controls=LinearLayout(this).apply{gravity=Gravity.CENTER}
        val prev=Button(this).apply{this.text=tx("‹ Trang trước")};val next=Button(this).apply{this.text=tx("Trang sau ›")}
        controls.addView(prev);controls.addView(next);root.addView(summary);root.addView(scroll,lp(-1,dp(380)));root.addView(controls)
        fun render(){val items=rows.drop(page*pageSize).take(pageSize);summary.text=getString(R.string.tx_events_page, rows.size, page + 1, maxOf(1, (rows.size + pageSize - 1) / pageSize));text.text=items.joinToString("\n\n────────────\n\n"){r->historyRowText(r)};prev.isEnabled=page>0;next.isEnabled=(page+1)*pageSize<rows.size}
        prev.setOnClickListener{page=(page-1).coerceAtLeast(0);render()};next.setOnClickListener{page++;render()};render()
        AlertDialog.Builder(this).setTitle(getString(R.string.tx_history_count, rows.size)).setView(root).setPositiveButton(tx("Đóng"),null).setNeutralButton(tx("Xóa lịch sử"),null).create().also{d->d.setOnShowListener{d.getButton(-3).setOnClickListener{d.dismiss();clearHistory()}};d.show()}
    }
    private fun searchHistoryDialog(){
        val input=EditText(this).apply{hint=tx("Tìm số điện thoại hoặc lý do");setSingleLine()}
        val kind=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Tất cả","Cuộc gọi","SMS").map(::tx).toTypedArray())}
        val period=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,arrayOf("Toàn bộ","Hôm nay","7 ngày","30 ngày").map(::tx).toTypedArray())}
        val box=LinearLayout(this).apply{orientation=1;setPadding(dp(20),dp(8),dp(20),0);addView(input);addView(kind);addView(period)}
        AlertDialog.Builder(this).setTitle(tx("Tìm kiếm & lọc lịch sử")).setView(box).setNegativeButton(tx("Đóng"),null).setPositiveButton(tx("Tìm"),null).create().also{d->d.setOnShowListener{d.getButton(-1).setOnClickListener{val days=when(period.selectedItemPosition){1->1;2->7;3->30;else->0};val from=if(days==0)0L else System.currentTimeMillis()-days*86400000L;val k=when(kind.selectedItemPosition){1->"CUỘC GỌI";2->"SMS";else->"ALL"};val rows=store.searchHistory(input.text.toString().trim(),k,from);showHistoryResults(rows);d.dismiss()}};d.show()}
    }
    private fun showHistoryResults(rows:List<Array<String>>){var page=0;val size=50;val body=TextView(this).apply{setTextColor(primaryTextColor());textSize=14f;setPadding(dp(12),dp(10),dp(12),dp(10))};val info=TextView(this).apply{gravity=Gravity.CENTER;setTextColor(secondaryTextColor())};val scroll=ScrollView(this).apply{addView(body)};val root=LinearLayout(this).apply{orientation=1;addView(info);addView(scroll,lp(-1,dp(380)))};val nav=LinearLayout(this).apply{gravity=Gravity.CENTER};val prev=Button(this).apply{text=tx("‹ Trước")};val next=Button(this).apply{text=tx("Sau ›")};nav.addView(prev);nav.addView(next);root.addView(nav);fun render(){body.text=rows.drop(page*size).take(size).joinToString("\n\n────────\n\n"){r->historyRowText(r)};info.text=getString(R.string.tx_results_page, rows.size, page + 1, maxOf(1, (rows.size + size - 1) / size));prev.isEnabled=page>0;next.isEnabled=(page+1)*size<rows.size};prev.setOnClickListener{page--;render()};next.setOnClickListener{page++;render()};render();AlertDialog.Builder(this).setTitle(tx("Kết quả tìm kiếm")).setView(root).setPositiveButton(tx("Đóng"),null).show()}
    private fun clearHistory() {
        requireFreshAdmin {
            AlertDialog.Builder(this).setTitle(tx("Xác nhận xóa lịch sử cuộc gọi và SMS"))
                .setMessage(tx("Bạn có chắc chắn muốn xóa toàn bộ lịch sử đã chặn? Thao tác này không thể hoàn tác."))
                .setNegativeButton(tx("Hủy"), null)
                .setPositiveButton(tx("Xóa lịch sử")) { _, _ ->
                    runCatching { store.clearHistory(); refreshStatus() }
                        .onSuccess { Toast.makeText(this,tx("Đã xóa lịch sử thành công."), Toast.LENGTH_LONG).show() }
                        .onFailure { Toast.makeText(this, "Xóa lịch sử thất bại: ${it.localizedMessage ?: "Lỗi không xác định"}", Toast.LENGTH_LONG).show() }
                }.show()
        }
    }
    private fun syncCallLog() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED) return
        val columns=arrayOf(android.provider.CallLog.Calls._ID,android.provider.CallLog.Calls.NUMBER,
            android.provider.CallLog.Calls.CACHED_NAME,android.provider.CallLog.Calls.DATE,
            android.provider.CallLog.Calls.DURATION,android.provider.CallLog.Calls.TYPE)
        fun importLatest(selection:String?,selectionArgs:Array<String>?) {
            try {
                contentResolver.query(android.provider.CallLog.Calls.CONTENT_URI,columns,selection,selectionArgs,
                    "${android.provider.CallLog.Calls.DATE} DESC")?.use { cursor ->
                    while(cursor.moveToNext()) {
                        val type=when(cursor.getInt(5)) {
                            android.provider.CallLog.Calls.INCOMING_TYPE -> "INCOMING"
                            android.provider.CallLog.Calls.OUTGOING_TYPE -> "OUTGOING"
                            android.provider.CallLog.Calls.MISSED_TYPE -> "MISSED"
                            android.provider.CallLog.Calls.REJECTED_TYPE -> "REJECTED"
                            android.provider.CallLog.Calls.BLOCKED_TYPE -> "BLOCKED"
                            else -> "OTHER"
                        }
                        store.saveCall(cursor.getString(0),cursor.getString(1)?:"",
                            cursor.getString(2)?:"",type,cursor.getLong(3),cursor.getLong(4))
                    }
                }
            } catch(_:SecurityException) {
                Toast.makeText(this,tx("Chưa được cấp quyền đọc nhật ký cuộc gọi."),Toast.LENGTH_SHORT).show()
            } catch(_:Exception) {
                Toast.makeText(this,tx("Không thể đọc nhật ký cuộc gọi trên thiết bị này."),Toast.LENGTH_SHORT).show()
            }
        }
        importLatest(null,null)
        importLatest("${android.provider.CallLog.Calls.TYPE}=?",arrayOf(android.provider.CallLog.Calls.INCOMING_TYPE.toString()))
    }

    private fun syncSms(box:String, uri:Uri) {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_SMS)!=PackageManager.PERMISSION_GRANTED) return
        try {
            contentResolver.query(uri,arrayOf(android.provider.Telephony.Sms._ID,android.provider.Telephony.Sms.ADDRESS,
                android.provider.Telephony.Sms.BODY,android.provider.Telephony.Sms.DATE),null,null,"date DESC")?.use { c ->
                while(c.moveToNext()) store.saveSms("$box:${c.getString(0)}",c.getString(1)?:"",c.getString(2)?:"",box,c.getLong(3))
            }
        } catch(_:SecurityException) { }
    }

    private fun showSystemCallLog() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CALL_LOG),2250);return
        }
        syncCallLog()
        showCallLogSearchDialog("Nhật ký cuộc gọi",store.savedCalls())
    }

    private fun showOutgoingCalls() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED) { ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CALL_LOG),2250);return }
        syncCallLog();showCallLogSearchDialog("Cuộc gọi đi",store.savedCalls("OUTGOING"))
    }

    private fun showIncomingCalls() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CALL_LOG)!=PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.READ_CALL_LOG),2250);return
        }
        syncCallLog()
        showCallLogSearchDialog("Cuộc gọi đến",store.savedCalls("INCOMING"))
    }

    private fun showCallLogSearchDialog(title:String,rows:List<Array<String>>) {
        val root=LinearLayout(this).apply { orientation=1;setPadding(dp(18),dp(12),dp(18),dp(8)) }
        val search=EditText(this).apply {
            hint=tx("Tìm tên liên hệ, số điện thoại...")
            setSingleLine(true)
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search,0,0,0)
            setPadding(dp(12),dp(10),dp(12),dp(10))
            background=android.graphics.drawable.GradientDrawable().apply {
                setColor(inputSurfaceColor());cornerRadius=dp(12).toFloat()
                setStroke(dp(1),inputStrokeColor())
            }
        }
        val summary=TextView(this).apply {
            text=getString(R.string.tx_call_count, rows.size)
            textSize=12f;setTextColor(secondaryTextColor());setPadding(dp(2),dp(8),0,dp(8))
        }
        val list=ListView(this).apply { divider=null;dividerHeight=dp(7); overScrollMode=android.view.View.OVER_SCROLL_NEVER }
        val typeFilter=Spinner(this).apply {
            adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,
                arrayOf("Tất cả loại cuộc gọi","Cuộc gọi đến","Cuộc gọi đi","Cuộc gọi nhỡ","Bị từ chối","Bị chặn"))
        }
        root.addView(search,LinearLayout.LayoutParams(-1,dp(48)))
        root.addView(typeFilter,LinearLayout.LayoutParams(-1,dp(44)))
        root.addView(summary)
        root.addView(list,LinearLayout.LayoutParams(-1,dp(390)))
        val pager=LinearLayout(this).apply{orientation=0;gravity=android.view.Gravity.CENTER}
        val prev=Button(this).apply{text=tx("‹ Trang trước")}
        val next=Button(this).apply{text=tx("Trang sau ›")}
        pager.addView(prev);pager.addView(next);root.addView(pager)
        val dateFormat=java.text.DateFormat.getDateTimeInstance()
        fun typeLabel(type:String)=when(type) {
            "INCOMING"->"Cuộc gọi đến";"OUTGOING"->"Cuộc gọi đi";"MISSED"->"Cuộc gọi nhỡ"
            "REJECTED"->"Bị từ chối";"BLOCKED"->"Bị chặn";else->"Cuộc gọi khác"
        }
        fun display(row:Array<String>):String {
            val date=try{dateFormat.format(java.util.Date(row[3].toLong()))}catch(_:Exception){"Không rõ thời gian"}
            val name=row[1].ifBlank{"Chưa có tên liên hệ"}
            return "${typeLabel(row[2])}  •  $date\n$name\n${row[0]}\nThời lượng: ${row[4]} giây"
        }
        val adapter=object:android.widget.BaseAdapter() {
            var data:List<Array<String>> = rows.take(50)
            var filtered:List<Array<String>> = rows
            var page:Int=0
            override fun getCount()=data.size
            override fun getItem(position:Int)=data[position]
            override fun getItemId(position: Int)=position.toLong()
            override fun getView(position:Int,convertView:android.view.View?,parent:android.view.ViewGroup?):android.view.View {
                val item=data[position]
                val cardView=(convertView as? LinearLayout) ?: LinearLayout(this@MainActivity).apply {
                    orientation=1;setPadding(dp(14),dp(12),dp(14),dp(12))
                    background=android.graphics.drawable.GradientDrawable().apply {
                        setColor(listSurfaceColor());cornerRadius=dp(12).toFloat()
                        setStroke(dp(1),inputStrokeColor())
                    }
                }
                cardView.removeAllViews()
                val name=TextView(this@MainActivity).apply {
                    text=item[1].ifBlank{"Số điện thoại chưa lưu tên"}
                    textSize=15f;setTextColor(primaryTextColor());setTypeface(typeface,android.graphics.Typeface.BOLD)
                }
                val number=TextView(this@MainActivity).apply { text=item[0];textSize=14f;setTextColor(adaptiveColor(0xFF2563EB.toInt(),0xFF65A9FF.toInt()));setPadding(0,dp(3),0,dp(3)) }
                val detail=TextView(this@MainActivity).apply {
                    val date=try{dateFormat.format(java.util.Date(item[3].toLong()))}catch(_:Exception){"Không rõ thời gian"}
                    text=getString(R.string.tx_call_item, typeLabel(item[2]), date, item[4])
                    textSize=12f;setTextColor(secondaryTextColor())
                }
                cardView.addView(name);cardView.addView(number);cardView.addView(detail)
                return cardView
            }
        }
        list.adapter=adapter
        // Declare updatePage before applyFilters because Kotlin local functions
        // cannot be referenced before their declaration in this scope.
        fun updatePage(){
            adapter.data=adapter.filtered.drop(adapter.page*50).take(50)
            adapter.notifyDataSetChanged()
            summary.text=getString(R.string.tx_calls_page, adapter.filtered.size, adapter.page + 1, maxOf(1, (adapter.filtered.size + 49) / 50))
            prev.isEnabled=adapter.page>0
            next.isEnabled=(adapter.page+1)*50<adapter.filtered.size
        }
        fun applyFilters(){
            val q=search.text.toString().trim().lowercase(java.util.Locale.getDefault())
            val selectedType=typeFilter.selectedItemPosition
            val wanted=when(selectedType){1->"INCOMING";2->"OUTGOING";3->"MISSED";4->"REJECTED";5->"BLOCKED";else->null}
            adapter.filtered=rows.filter { row ->
                (wanted==null || row[2]==wanted) && listOf(row[0],row[1],row[2],typeLabel(row[2])).any { it.lowercase(java.util.Locale.getDefault()).contains(q) }
            }
            adapter.page=0
            updatePage()
        }
        prev.setOnClickListener{adapter.page=(adapter.page-1).coerceAtLeast(0);updatePage()}
        next.setOnClickListener{adapter.page++;updatePage()}
        updatePage()
        search.addTextChangedListener(object:android.text.TextWatcher {
            override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
            override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) { applyFilters() }
            override fun afterTextChanged(s:android.text.Editable?) {}
        })
        typeFilter.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent:android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent:android.widget.AdapterView<*>?,view:android.view.View?,position:Int,id:Long) { applyFilters() }
        }
        list.setOnItemLongClickListener { _,_,position,_ ->
            val item=adapter.getItem(position);val number=item[0].trim()
            if(number.isBlank() || number.equals("-1",true)) { Toast.makeText(this,tx("Không thể quản lý số điện thoại ẩn."),Toast.LENGTH_SHORT).show();true }
            else {
                val current=store.matchingKind(number)
                val options=when(current){"BLOCK"->arrayOf("Bỏ chặn số này","Thêm vào danh sách cho phép","Đóng");"ALLOW"->arrayOf("Bỏ khỏi danh sách cho phép","Chặn số này","Đóng");else->arrayOf("Chặn số này","Thêm vào danh sách cho phép","Đóng")}
                AlertDialog.Builder(this).setTitle(number).setItems(options.map(::tx).toTypedArray()){_,choice->
                    if(choice<2) requireFreshAdmin {
                        when(current){
                            "BLOCK"->when(choice){0->{store.removeNumber(number);Toast.makeText(this,tx("Đã bỏ chặn."),Toast.LENGTH_SHORT).show()};1->store.addNumber(number,item[1].ifBlank{number},"ALLOW")}
                            "ALLOW"->when(choice){0->store.removeNumber(number);1->store.addNumber(number,item[1].ifBlank{number},"BLOCK")}
                            else->when(choice){0->store.addNumber(number,item[1].ifBlank{number},"BLOCK");1->store.addNumber(number,item[1].ifBlank{number},"ALLOW")}
                        }
                        refreshStatus()
                    }
                }.show();true
            }
        }
        if(rows.isEmpty()) summary.text=tx("Chưa có dữ liệu cuộc gọi. Hãy kiểm tra quyền Nhật ký cuộc gọi.")
        AlertDialog.Builder(this).setTitle(tx(title)).setView(root).setPositiveButton(tx("Đóng"),null).show()
    }

    private fun showInbox() {
        if(ContextCompat.checkSelfPermission(this,Manifest.permission.READ_SMS)!=PackageManager.PERMISSION_GRANTED) {
            manageSmsPermissions();return
        }
        syncSms("IN",android.provider.Telephony.Sms.Inbox.CONTENT_URI)
        syncSms("OUT",android.provider.Telephony.Sms.Sent.CONTENT_URI)
        val incoming=store.savedSms("IN")
        val outgoing=store.savedSms("OUT")
        val choices=arrayOf(getString(R.string.tx_sms_inbox_choice, tx("SMS đến"), incoming.size),getString(R.string.tx_sms_inbox_choice, tx("SMS đi"), outgoing.size))
        AlertDialog.Builder(this).setTitle(tx("Hộp thư SMS (bản sao riêng)")).setItems(choices){_,which->
            showSmsArchive(if(which==0)"IN" else "OUT",if(which==0)"SMS đến" else "SMS đi")
        }.setNegativeButton(tx("Đóng"),null).show()
    }

    private fun showSmsArchive(box:String,title:String) {
        val pageSize=50
        var page=0
        var query=""
        var importantOnly=false
        val dateFormat=java.text.DateFormat.getDateTimeInstance()
        val search=EditText(this).apply{hint=tx("Tìm theo số hoặc nội dung SMS");setSingleLine(true)}
        val important=SwitchMaterial(this).apply{text=tx("Chỉ xem tin quan trọng")}
        val summary=TextView(this).apply{setTextColor(secondaryTextColor());textSize=12f;gravity=android.view.Gravity.CENTER;setPadding(dp(8),dp(8),dp(8),dp(8))}
        val list=LinearLayout(this).apply{orientation=1}
        val scroll=android.widget.ScrollView(this).apply{addView(list)}
        val controls=LinearLayout(this).apply{orientation=0;gravity=android.view.Gravity.CENTER}
        val prev=Button(this).apply{text=tx("‹ Trang trước")};val next=Button(this).apply{text=tx("Trang sau ›")}
        controls.addView(prev);controls.addView(next)
        val root=LinearLayout(this).apply{orientation=1}
        root.addView(search);root.addView(important);root.addView(summary);root.addView(scroll,LinearLayout.LayoutParams(-1,dp(390)));root.addView(controls)
        fun render(){
            val total=store.savedSmsCount(box,query,importantOnly)
            page=page.coerceIn(0,maxOf(0,(total-1)/pageSize))
            val rows=store.savedSms(box,pageSize,page*pageSize,query,importantOnly)
            summary.text=getString(R.string.tx_sms_page, page + 1, maxOf(1, (total + pageSize - 1) / pageSize), total)
            list.removeAllViews()
            if(rows.isEmpty()) list.addView(label("Không có SMS phù hợp.",14f,secondaryTextColor()).apply{setPadding(dp(12),dp(16),dp(12),dp(16))})
            rows.forEach{row->
                val id=row[0];val starred=row[4]=="1";val risk=row[5].toIntOrNull()?:0
                val dt=runCatching{dateFormat.format(java.util.Date(row[3].toLong()))}.getOrDefault("Không rõ thời gian")
                val item=TextView(this).apply{setTextColor(primaryTextColor());textSize=14f;setPadding(dp(12),dp(12),dp(12),dp(12));text=(if(starred)"★ QUAN TRỌNG • " else "")+row[1]+" • "+dt+ (if(risk>=30)"\n⚠️ Nguy cơ ${row[6]} ($risk/100)\n${row[7]}" else "")+"\n"+row[2]}
                item.setBackgroundResource(R.drawable.bg_dialog_surface)
                item.setOnClickListener{store.setSmsImportant(id,!starred);render()}
                item.setOnLongClickListener{AlertDialog.Builder(this).setTitle(tx("Quản lý SMS")).setItems(arrayOf(if(starred)"Bỏ đánh dấu quan trọng" else "Đánh dấu quan trọng","Xóa bản lưu SMS").map(::tx).toTypedArray()){_,choice->if(choice==0){store.setSmsImportant(id,!starred);render()}else{AlertDialog.Builder(this).setTitle(tx("Xóa bản lưu tin nhắn?")).setMessage(tx("Chỉ xóa bản sao trong VutaCallGuard, SMS gốc trong ứng dụng Tin nhắn không bị ảnh hưởng.")).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Xóa")){_,_->store.deleteSavedSms(id);render()}.show()}}.show();true}
                list.addView(item,LinearLayout.LayoutParams(-1,-2));list.addView(android.view.View(this).apply{setBackgroundColor(0x22334455)},LinearLayout.LayoutParams(-1,dp(1)))
            }
            prev.isEnabled=page>0;next.isEnabled=(page+1)*pageSize<total
        }
        search.addTextChangedListener(object:android.text.TextWatcher{override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int){};override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int){query=s?.toString().orEmpty();page=0;render()};override fun afterTextChanged(s:android.text.Editable?){} })
        important.setOnCheckedChangeListener{_,checked->importantOnly=checked;page=0;render()}
        prev.setOnClickListener{page=(page-1).coerceAtLeast(0);render()};next.setOnClickListener{page++;render()};render()
        AlertDialog.Builder(this).setTitle(tx(title)).setView(root).setPositiveButton(tx("Đóng"),null).setNeutralButton(tx("Xóa bản lưu SMS"),null).create().also{d->d.setOnShowListener{d.getButton(-3).setOnClickListener{d.dismiss();requireFreshAdmin{AlertDialog.Builder(this).setTitle(getString(R.string.tx_delete_saved_title, title)).setMessage(tx("Chỉ xóa bản sao trong VutaCallGuard, SMS gốc không thay đổi.")).setNegativeButton(tx("Hủy"),null).setPositiveButton(tx("Xóa bản lưu")){_,_->store.clearSavedSms();Toast.makeText(this,tx("Đã xóa kho SMS"),Toast.LENGTH_SHORT).show()}.show()}}};d.show()}
    }

    private fun clearSavedArchive() {
        requireFreshAdmin {
            val options = arrayOf("Xóa bản lưu cuộc gọi", "Xóa kho SMS", "Xóa toàn bộ bản lưu cuộc gọi & SMS")
            AlertDialog.Builder(this).setTitle(tx("Chọn dữ liệu cần xóa"))
                .setItems(options.map(::tx).toTypedArray()) { _, which ->
                    val title = options[which]
                    val detail = when (which) {
                        0 -> "Xóa riêng các bản sao cuộc gọi đã lưu trong VutaCallGuard?"
                        1 -> "Xóa riêng toàn bộ tin nhắn SMS đã lưu trong VutaCallGuard?"
                        else -> "Xóa toàn bộ bản sao cuộc gọi và SMS đã lưu trong VutaCallGuard?"
                    }
                    AlertDialog.Builder(this).setTitle(getString(R.string.tx_confirm_title, tx(title)))
                        .setMessage("${tx(detail)}\n\n${tx("Dữ liệu gốc trong ứng dụng Điện thoại/Tin nhắn không bị thay đổi. Thao tác không thể hoàn tác.")}")
                        .setNegativeButton(tx("Hủy"), null)
                        .setPositiveButton(tx("Xác nhận xóa")) { _, _ ->
                            runCatching {
                                when (which) {
                                    0 -> store.clearSavedCalls()
                                    1 -> store.clearSavedSms()
                                    else -> store.clearSavedRecords()
                                }
                            }.onSuccess {
                                Toast.makeText(this,getString(R.string.tx_generic_success, tx(title)), Toast.LENGTH_LONG).show()
                            }.onFailure {
                                Toast.makeText(this, "$title thất bại: ${it.localizedMessage ?: "Lỗi không xác định"}", Toast.LENGTH_LONG).show()
                            }
                        }.show()
                }.setNegativeButton(tx("Đóng"), null).show()
        }
    }

    private fun refreshStatus() {
        val roleManager = getSystemService(RoleManager::class.java)
        val smsRole = Build.VERSION.SDK_INT >= 29 && roleManager.isRoleHeld(RoleManager.ROLE_SMS)
        val callRole = Build.VERSION.SDK_INT >= 29 && roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        val contactsGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val prefs = getSharedPreferences(SpamPolicy.PREFS, MODE_PRIVATE)
        val protectionState = tx(if (protectionSwitch.isChecked) "Bật" else "Tắt")
        val permissionGranted = tx("Đã cấp")
        val permissionMissing = tx("Chưa cấp")
        val callMode = when (CallControlPolicy.mode(this)) {
            CallControlPolicy.ALLOW_ALL -> tx("Cho phép tất cả")
            CallControlPolicy.WARN_UNKNOWN -> tx("Cảnh báo số lạ")
            CallControlPolicy.APPROVED_ONLY -> tx("Chỉ gọi số được duyệt")
            CallControlPolicy.BLOCK_NON_CONTACTS -> tx("Chặn số ngoài danh bạ")
            else -> tx("Chặn số spam")
        }
        status.text = listOf(
            getString(R.string.status_protection, protectionState),
            getString(R.string.status_default_sms_app, if (smsRole) permissionGranted else permissionMissing),
            getString(R.string.status_call_screening, if (callRole) permissionGranted else permissionMissing),
            getString(R.string.status_contacts_permission, if (contactsGranted) permissionGranted else permissionMissing),
            getString(R.string.status_blocked_counts, store.historyCount(), store.historyCount("CUỘC GỌI"), store.historyCount("SMS")),
            getString(R.string.status_allow_block_counts, store.numbers("ALLOW").size, store.numbers("BLOCK").size),
            getString(R.string.status_smart_automation, tx(if (SmartAutomation.isConfigured(this)) "Bật" else "Tắt")),
            getString(R.string.status_security_events, store.securityEventCount()),
            getString(R.string.status_call_mode_family, callMode, tx(if (FamilyPolicy.enabled(this)) "Bật" else "Tắt")),
            getString(R.string.status_filter_settings,
                tx(if (prefs.getBoolean(SpamPolicy.BLOCK_NOT_CONTACTS, false)) "Bật" else "Tắt"),
                tx(if (prefs.getBoolean(SpamPolicy.BLOCK_UNKNOWN, false)) "Bật" else "Tắt"))
        ).joinToString("\n")
    }
    override fun onPause(){super.onPause();adminUnlocked=false}
    override fun onResume(){super.onResume();if(::status.isInitialized)refreshStatus()}
}
