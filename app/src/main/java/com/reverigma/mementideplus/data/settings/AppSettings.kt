package com.reverigma.mementideplus.data.settings

import android.content.Context
import androidx.core.content.edit
import com.reverigma.mementideplus.util.PinCrypto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 应用设置（纯本地，SharedPreferences）。
 * - 应用锁：默认关闭（appLockEnabled=false），未设 PIN（hasPin=false）。
 * - 外观主题：themeMode=0 跟随系统 / 1 浅色 / 2 深色，默认跟随系统。
 *
 * PIN 的盐与哈希存放在独立的 [PIN_PREFS_NAME] 文件里，
 * 并通过 fullBackupContent/dataExtractionRules 从系统备份中排除——
 * 避免 4 位 PIN 的哈希随备份流出被离线爆破。
 */
@Singleton
class AppSettings @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val pinPrefs = context.getSharedPreferences(PIN_PREFS_NAME, Context.MODE_PRIVATE)

    private val _appLockEnabled = MutableStateFlow(prefs.getBoolean(KEY_LOCK, false))
    val appLockEnabled: StateFlow<Boolean> = _appLockEnabled.asStateFlow()

    private val _hasPin = MutableStateFlow(false)
    val hasPinState: StateFlow<Boolean> = _hasPin.asStateFlow()
    val hasPin: Boolean get() = _hasPin.value

    private val _themeMode = MutableStateFlow(prefs.getInt(KEY_THEME, 0))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    private val _reminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_REMINDER_ENABLED, false))
    val reminderEnabled: StateFlow<Boolean> = _reminderEnabled.asStateFlow()

    /** 每日提醒时间 "HH:mm"，默认 21:00 */
    private val _reminderTime = MutableStateFlow(prefs.getString(KEY_REMINDER_TIME, "21:00") ?: "21:00")
    val reminderTime: StateFlow<String> = _reminderTime.asStateFlow()

    /** 高级模式：开启后卡片显示补录/编辑/删除等进阶操作，默认关闭保持界面简洁。 */
    private val _advancedMode = MutableStateFlow(prefs.getBoolean(KEY_ADVANCED, false))
    val advancedMode: StateFlow<Boolean> = _advancedMode.asStateFlow()

    /**
     * 契约模式：默认开。关掉后只保留「打卡 + 记录」的原版形态——
     * 不再新建契约、不显示阵与仪式特效；已有契约的入口仍保留，避免借关开关逃掉押金。
     */
    private val _contractMode = MutableStateFlow(prefs.getBoolean(KEY_CONTRACT_MODE, true))
    val contractMode: StateFlow<Boolean> = _contractMode.asStateFlow()

    /** 统计页：是否显示月度日历（默认开） */
    private val _statsMonthCalendar = MutableStateFlow(prefs.getBoolean(KEY_STATS_MONTH, true))
    val statsMonthCalendar: StateFlow<Boolean> = _statsMonthCalendar.asStateFlow()

    /** 统计页：是否显示近 18 周打卡密度热力图（默认关，与月历去重） */
    private val _statsHeatmap = MutableStateFlow(prefs.getBoolean(KEY_STATS_HEATMAP, false))
    val statsHeatmap: StateFlow<Boolean> = _statsHeatmap.asStateFlow()

    /** 统计页视图顺序："month,heatmap" 或 "heatmap,month"，默认月历在前 */
    private val _statsViewOrder = MutableStateFlow(prefs.getString(KEY_STATS_ORDER, "month,heatmap") ?: "month,heatmap")
    val statsViewOrder: StateFlow<String> = _statsViewOrder.asStateFlow()

    /** 点击卡片 emoji 弹出海报预览（默认开） */
    private val _posterTap = MutableStateFlow(prefs.getBoolean(KEY_POSTER_TAP, true))
    val posterTap: StateFlow<Boolean> = _posterTap.asStateFlow()

    /** 卡片显示明细：每周目标、契约剩余天数等（默认关，卡片只留名字和连续天数） */
    private val _cardDetail = MutableStateFlow(prefs.getBoolean(KEY_CARD_DETAIL, false))
    val cardDetail: StateFlow<Boolean> = _cardDetail.asStateFlow()

    /** 更新源："gitee" 或 "github"，默认 gitee（中国境内访问更快） */
    private val _updateSource = MutableStateFlow(prefs.getString(KEY_UPDATE_SOURCE, "gitee") ?: "gitee")
    val updateSource: StateFlow<String> = _updateSource.asStateFlow()

    /** 自定义软件背景图（应用私有目录的绝对路径，空=用主题纯色背景） */
    private val _appBackgroundImage = MutableStateFlow(prefs.getString(KEY_APP_BACKGROUND, "") ?: "")
    val appBackgroundImage: StateFlow<String> = _appBackgroundImage.asStateFlow()

    /** 今日页功能引导是否已看过；默认 false，首次进入时展示一次。 */
    private val _guideSeen = MutableStateFlow(prefs.getBoolean(KEY_GUIDE_SEEN, false))
    val guideSeen: StateFlow<Boolean> = _guideSeen.asStateFlow()

    init {
        // 迁移旧版 PIN 存储（v0.5.39 及更早存在主设置文件）到独立 pin prefs，
        // 以便系统备份可以单独排除 PIN 哈希，不影响其余设置。
        // 注意：androidx.core.content.edit {} 内部已自动提交（返回 Unit），无需再 .apply()
        if (pinPrefs.getString(KEY_PIN_HASH, "").isNullOrEmpty()) {
            val oldHash = prefs.getString(KEY_PIN_HASH, "")
            if (!oldHash.isNullOrEmpty()) {
                pinPrefs.edit {
                    putString(KEY_PIN_HASH, oldHash)
                    putString(KEY_SALT, prefs.getString(KEY_SALT, ""))
                }
            }
        }
        if (!pinPrefs.getString(KEY_PIN_HASH, "").isNullOrEmpty()) {
            prefs.edit {
                remove(KEY_PIN_HASH)
                remove(KEY_SALT)
            }
        }
        _hasPin.value = !pinPrefs.getString(KEY_PIN_HASH, "").isNullOrEmpty()
    }

    fun setAdvancedMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ADVANCED, enabled) }
        _advancedMode.value = enabled
    }

    fun setContractMode(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_CONTRACT_MODE, enabled) }
        _contractMode.value = enabled
    }

    fun setPosterTap(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_POSTER_TAP, enabled) }
        _posterTap.value = enabled
    }

    fun setCardDetail(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_CARD_DETAIL, enabled) }
        _cardDetail.value = enabled
    }

    fun setStatsMonthCalendar(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_STATS_MONTH, enabled) }
        _statsMonthCalendar.value = enabled
    }

    fun setStatsHeatmap(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_STATS_HEATMAP, enabled) }
        _statsHeatmap.value = enabled
    }

    fun setStatsViewOrder(order: String) {
        prefs.edit { putString(KEY_STATS_ORDER, order) }
        _statsViewOrder.value = order
    }

    fun setUpdateSource(source: String) {
        prefs.edit { putString(KEY_UPDATE_SOURCE, source) }
        _updateSource.value = source
    }

    fun setAppBackgroundImage(path: String) {
        prefs.edit { putString(KEY_APP_BACKGROUND, path) }
        _appBackgroundImage.value = path
    }

    fun markGuideSeen() {
        prefs.edit { putBoolean(KEY_GUIDE_SEEN, true) }
        _guideSeen.value = true
    }

    /** 设置页「重看」：清掉标记，回到今日页时会再次展示。 */
    fun resetGuide() {
        prefs.edit { putBoolean(KEY_GUIDE_SEEN, false) }
        _guideSeen.value = false
    }

    fun setReminderEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REMINDER_ENABLED, enabled) }
        _reminderEnabled.value = enabled
    }

    fun setReminderTime(time: String) {
        prefs.edit { putString(KEY_REMINDER_TIME, time) }
        _reminderTime.value = time
    }

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_LOCK, enabled) }
        _appLockEnabled.value = enabled
    }

    /** 设置/重设 PIN（覆盖旧的盐与哈希）。 */
    fun setPin(pin: String) {
        val salt = PinCrypto.generateSalt()
        val hash = PinCrypto.hashPin(pin, salt)
        pinPrefs.edit {
            putString(KEY_SALT, salt)
            putString(KEY_PIN_HASH, hash)
        }
        _hasPin.value = true
    }

    fun verifyPin(pin: String): Boolean {
        val salt = pinPrefs.getString(KEY_SALT, "") ?: ""
        val hash = pinPrefs.getString(KEY_PIN_HASH, "") ?: ""
        if (hash.isEmpty()) return false
        return PinCrypto.hashPin(pin, salt) == hash
    }

    /** 移除 PIN 并顺手关闭应用锁。 */
    fun clearPin() {
        pinPrefs.edit {
            remove(KEY_PIN_HASH)
            remove(KEY_SALT)
        }
        prefs.edit { putBoolean(KEY_LOCK, false) }
        _hasPin.value = false
        _appLockEnabled.value = false
    }

    fun setThemeMode(mode: Int) {
        prefs.edit { putInt(KEY_THEME, mode) }
        _themeMode.value = mode
    }

    companion object {
        private const val PREFS_NAME = "mementide_settings"
        private const val PIN_PREFS_NAME = "mementide_pin"
        private const val KEY_LOCK = "app_lock_enabled"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_TIME = "reminder_time"
        private const val KEY_ADVANCED = "advanced_mode"
        private const val KEY_CONTRACT_MODE = "contract_mode"
        private const val KEY_STATS_MONTH = "stats_month_calendar"
        private const val KEY_STATS_HEATMAP = "stats_heatmap"
        private const val KEY_STATS_ORDER = "stats_view_order"
        private const val KEY_POSTER_TAP = "poster_tap"
        private const val KEY_CARD_DETAIL = "card_detail"
        private const val KEY_UPDATE_SOURCE = "update_source"
        private const val KEY_APP_BACKGROUND = "app_background"
        private const val KEY_GUIDE_SEEN = "guide_seen"
    }
}
