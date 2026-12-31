package com.example.ui.state

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CouponRepository
import com.example.data.ReminderPreferences
import com.example.data.ReminderSettings
import com.example.model.Coupon
import com.example.model.CouponCategory
import com.example.model.CouponDraft
import com.example.model.CouponStatus
import com.example.model.CouponUrgency
import com.example.model.FilterTab
import com.example.model.SortOption
import com.example.reminder.ReminderScheduler
import com.example.util.DateUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class WalletSummary(
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val expiringWithin3Count: Int = 0,
    val expiringSoonCount: Int = 0,
    val expiredCount: Int = 0,
    val usedCount: Int = 0,
    val usedValueTotal: Double = 0.0,
    val expiredValueTotal: Double = 0.0,
    val monthUsedCount: Int = 0,
    val monthUsedValue: Double = 0.0,
    val expiringList: List<Pair<String, Long>> = emptyList(),
    val typeDistribution: List<Pair<String, Int>> = emptyList()
)

data class WalletFilterState(
    val searchQuery: String = "",
    val activeTab: FilterTab = FilterTab.ACTIVE,
    val sortOption: SortOption = SortOption.EXPIRY_ASC
)

data class ReminderTimelineGroups(
    val today: List<Coupon> = emptyList(),
    val within3Days: List<Coupon> = emptyList(),
    val within7Days: List<Coupon> = emptyList(),
    val within30Days: List<Coupon> = emptyList(),
    val laterCount: Int = 0
)

class CouponViewModel(
    private val repository: CouponRepository,
    private val reminderPreferences: ReminderPreferences,
    private val appContext: Context
) : ViewModel() {

    private val _filterState = MutableStateFlow(WalletFilterState())
    val filterState: StateFlow<WalletFilterState> = _filterState.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val reminderSettings: StateFlow<ReminderSettings> = reminderPreferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ReminderSettings()
        )

    val couponsState: StateFlow<UiState<List<Coupon>>> = repository.observeCoupons()
        .onEach { coupons ->
            reminderPreferences.cacheUpcomingReminders(coupons)
        }
        .map<List<Coupon>, UiState<List<Coupon>>> { UiState.Success(it) }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local coupons", error)
            emit(UiState.Error(error.localizedMessage ?: "读取本地卡券数据失败"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val summary: StateFlow<WalletSummary> = couponsState
        .map { state ->
            val list = (state as? UiState.Success)?.data ?: return@map WalletSummary()
            val today = DateUtils.todayEpochDay()
            var activeCount = 0
            var expiringWithin3Count = 0
            var expiringSoonCount = 0
            var expiredCount = 0
            var usedCount = 0
            var usedValue = 0.0
            var expiredValue = 0.0
            var monthUsedCount = 0
            var monthUsedValue = 0.0
            val cal = java.util.Calendar.getInstance()
            val curYear = cal.get(java.util.Calendar.YEAR)
            val curMonth = cal.get(java.util.Calendar.MONTH)

            list.forEach { coupon ->
                when (coupon.urgency(today)) {
                    CouponUrgency.USED -> {
                        usedCount++
                        usedValue += coupon.estimatedValue
                        if (coupon.usedAtEpochMillis > 0L) {
                            val usedCal = java.util.Calendar.getInstance()
                            usedCal.timeInMillis = coupon.usedAtEpochMillis
                            if (usedCal.get(java.util.Calendar.YEAR) == curYear &&
                                usedCal.get(java.util.Calendar.MONTH) == curMonth
                            ) {
                                monthUsedCount++
                                monthUsedValue += coupon.estimatedValue
                            }
                        }
                    }
                    CouponUrgency.EXPIRED -> {
                        expiredCount++
                        expiredValue += coupon.estimatedValue
                    }
                    CouponUrgency.TODAY, CouponUrgency.URGENT -> {
                        activeCount++
                        expiringWithin3Count++
                        expiringSoonCount++
                    }
                    CouponUrgency.SOON -> {
                        // 4-7 days: not in the unified 3-day caliber.
                        activeCount++
                    }
                    CouponUrgency.HEALTHY -> {
                        activeCount++
                    }
                }
            }
            WalletSummary(
                totalCount = list.size,
                activeCount = activeCount,
                expiringWithin3Count = expiringWithin3Count,
                expiringSoonCount = expiringSoonCount,
                expiredCount = expiredCount,
                usedCount = usedCount,
                usedValueTotal = usedValue,
                expiredValueTotal = expiredValue,
                monthUsedCount = monthUsedCount,
                monthUsedValue = monthUsedValue,
                expiringList = list
                    .filter { it.isExpiringWithin(3L, today) }
                    .sortedBy { it.daysRemaining(today) }
                    .map { it.merchant to it.daysRemaining(today) },
                typeDistribution = if (list.size >= 10) {
                    list.groupingBy { it.parsedType?.label ?: "未分类" }
                        .eachCount().entries
                        .sortedByDescending { it.value }
                        .map { it.key to it.value }
                } else emptyList()
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = WalletSummary()
        )

    val filteredCoupons: StateFlow<List<Coupon>> = combine(couponsState, _filterState) { state, filter ->
        val all = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val today = DateUtils.todayEpochDay()
        val query = filter.searchQuery.trim().lowercase()

        val byTab = all.filter { coupon ->
            when (filter.activeTab) {
                FilterTab.ACTIVE -> coupon.parsedStatus == CouponStatus.ACTIVE && !coupon.isExpired(today)
                // 3-day caliber, unified with summary + orange countdown.
                FilterTab.EXPIRING_SOON -> coupon.isExpiringWithin(3L, today)
                FilterTab.EXPIRED -> coupon.isExpired(today)
                FilterTab.USED -> coupon.parsedStatus == CouponStatus.USED
            }
        }

        val byQuery = if (query.isEmpty()) {
            byTab
        } else {
            byTab.filter { c ->
                c.merchant.lowercase().contains(query) ||
                    c.title.lowercase().contains(query) ||
                    c.source.lowercase().contains(query) ||
                    c.valueText.lowercase().contains(query)
            }
        }

        when (filter.sortOption) {
            SortOption.EXPIRY_ASC -> byQuery.sortedWith(
                compareBy<Coupon> { it.expiryEpochDay }
                    .thenByDescending { it.estimatedValue }
            )
            SortOption.VALUE_DESC -> byQuery.sortedWith(
                compareByDescending<Coupon> { it.estimatedValue }
                    .thenBy { it.expiryEpochDay }
            )
            SortOption.CREATED_DESC -> byQuery.sortedByDescending { it.createdAtEpochMillis }
        }
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val reminderTimeline: StateFlow<ReminderTimelineGroups> = couponsState
        .map { state ->
            val all = (state as? UiState.Success)?.data ?: return@map ReminderTimelineGroups()
            val today = DateUtils.todayEpochDay()
            val active = all.filter { it.parsedStatus == CouponStatus.ACTIVE && !it.isExpired(today) }
                .sortedBy { it.expiryEpochDay }

            ReminderTimelineGroups(
                today = active.filter { it.daysRemaining(today) == 0L },
                within3Days = active.filter { it.daysRemaining(today) in 1L..3L },
                within7Days = active.filter { it.daysRemaining(today) in 4L..7L },
                within30Days = active.filter { it.daysRemaining(today) in 8L..30L },
                laterCount = active.count { it.daysRemaining(today) > 30L }
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ReminderTimelineGroups()
        )

    init {
        viewModelScope.launch {
            reminderPreferences.settingsFlow.collect { settings ->
                ReminderScheduler.scheduleDailyReminder(appContext, settings)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun onTabSelected(tab: FilterTab) {
        _filterState.value = _filterState.value.copy(activeTab = tab)
    }

    fun onSortSelected(sortOption: SortOption) {
        _filterState.value = _filterState.value.copy(sortOption = sortOption)
    }

    fun saveCoupon(draft: CouponDraft, onDone: (Boolean) -> Unit) {
        val merchant = draft.merchant.trim()
        val title = draft.title.trim()
        val valueText = draft.valueText.trim()
        if (merchant.isEmpty()) {
            _events.tryEmit("请填写商户名称")
            onDone(false)
            return
        }
        val expiryEpochDay = draft.expiryEpochDay
        if (expiryEpochDay == null) {
            _events.tryEmit("请选择到期日")
            onDone(false)
            return
        }
        val estimatedValue = draft.estimatedValueText.trim()
            .replace("¥", "")
            .replace(",", "")
            .toDoubleOrNull()
            ?: inferValueFromText(valueText)

        // No category UI anymore: editing keeps the stored value,
        // new coupons fall back to OTHER (DB field kept for compat
        // with old exports/imports).
        val preservedCategory = draft.existingId
            ?.let { id ->
                (couponsState.value as? UiState.Success)?.data
                    ?.firstOrNull { it.id == id }?.category
            }
            ?: CouponCategory.OTHER.name

        val model = Coupon(
            id = draft.existingId.orEmpty(),
            merchant = merchant,
            title = title,
            valueText = valueText,
            estimatedValue = estimatedValue.coerceIn(0.0, 1_000_000.0),
            minSpendText = draft.minSpendText.trim(),
            voucherType = draft.voucherType?.name ?: "",
            category = preservedCategory,
            source = draft.source.trim(),
            code = draft.code.trim(),
            notes = draft.notes.trim(),
            status = draft.status.name,
            expiryEpochDay = expiryEpochDay,
            reminderEnabled = draft.reminderEnabled,
            reminderLeadDays = com.example.model.normalizeLeadDays(draft.reminderLeadDays).toLong(),
            usedAtEpochMillis = if (draft.status == CouponStatus.USED) System.currentTimeMillis() else 0L
        )

        viewModelScope.launch {
            _isSaving.value = true
            val result = if (draft.existingId.isNullOrBlank()) {
                repository.addCoupon(model)
            } else {
                repository.updateCoupon(model).map { draft.existingId }
            }
            _isSaving.value = false
            result.onSuccess {
                _events.tryEmit(if (draft.existingId == null) "已添加到卡券夹" else "已保存修改")
                rescheduleReminderIfNeeded()
                onDone(true)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "保存失败，请重试")
                onDone(false)
            }
        }
    }

    fun toggleCouponStatus(coupon: Coupon) {
        val next = if (coupon.parsedStatus == CouponStatus.ACTIVE) {
            CouponStatus.USED
        } else {
            CouponStatus.ACTIVE
        }
        viewModelScope.launch {
            repository.setCouponStatus(coupon.id, next)
                .onSuccess { /* MainActivity shows undo snackbar. */ }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "状态更新失败")
                }
        }
    }

    fun updateCouponReminder(coupon: Coupon, enabled: Boolean, leadDays: Long) {
        viewModelScope.launch {
            repository.setCouponReminder(coupon.id, enabled, com.example.model.normalizeLeadDays(leadDays.toInt()).toLong())
                .onSuccess {
                    _events.tryEmit(
                        if (enabled) "已开启提前${com.example.model.normalizeLeadDays(leadDays.toInt())}天提醒" else "已关闭此卡券提醒"
                    )
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "提醒设置失败")
                }
        }
    }

    fun deleteCoupon(coupon: Coupon, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCoupon(coupon.id)
                .onSuccess {
                    _events.tryEmit("已删除「${coupon.merchant}」卡券")
                    onDeleted()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "删除失败")
                }
        }
    }

    fun clearAllCoupons() {
        val list = (couponsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            var failed = false
            for (c in list) { repository.deleteCoupon(c.id).onFailure { failed = true } }
            _events.tryEmit(if (failed) "清空失败，请重试" else "已清空全部卡券")
        }
    }

    fun updateReminderSettings(newSettings: ReminderSettings) {
        viewModelScope.launch {
            reminderPreferences.updateSettings(newSettings)
            ReminderScheduler.scheduleDailyReminder(appContext, newSettings)
            _events.tryEmit(
                if (newSettings.dailyEnabled) {
                    "已设定每天 ${DateUtils.formatTime(newSettings.reminderHour, newSettings.reminderMinute)} 提醒"
                } else {
                    "已暂停每日到期提醒"
                }
            )
        }
    }

    fun sendTestNotification(): Boolean {
        val sent = ReminderScheduler.showExpiringNotification(appContext, isTest = true)
        _events.tryEmit(
            if (sent) "测试通知已发送，请查看系统通知栏"
            else "未获得通知权限，请在系统设置中开启通知"
        )
        return sent
    }

    /** Serializes every coupon (all fields) for backup / package migration. */
    fun exportCouponsJson(): String {
        val list = (couponsState.value as? UiState.Success)?.data ?: emptyList()
        val array = JSONArray()
        list.forEach { c ->
            array.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("merchant", c.merchant)
                    put("title", c.title)
                    put("valueText", c.valueText)
                    put("estimatedValue", c.estimatedValue)
                    put("minSpendText", c.minSpendText)
                    put("voucherType", c.voucherType)
                    put("category", c.category)
                    put("source", c.source)
                    put("code", c.code)
                    put("notes", c.notes)
                    put("status", c.status)
                    put("expiryEpochDay", c.expiryEpochDay)
                    put("reminderEnabled", c.reminderEnabled)
                    put("reminderLeadDays", c.reminderLeadDays)
                    put("usedAtEpochMillis", c.usedAtEpochMillis)
                    put("createdAtEpochMillis", c.createdAtEpochMillis)
                    put("updatedAtEpochMillis", c.updatedAtEpochMillis)
                }
            )
        }
        return JSONObject().apply {
            put("app", "coupon-assistant")
            put("formatVersion", 1)
            put("exportedAtEpochMillis", System.currentTimeMillis())
            put("coupons", array)
        }.toString(2)
    }

    /** Parses an export file; returns coupons or null when the file is invalid. */
    fun parseImportJson(text: String): List<Coupon>? {
        return try {
            val root = JSONObject(text)
            val array = root.optJSONArray("coupons") ?: return null
            buildList {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val merchant = o.optString("merchant").trim()
                    if (merchant.isEmpty()) continue
                    add(
                        Coupon(
                            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            merchant = merchant,
                            title = o.optString("title"),
                            valueText = o.optString("valueText"),
                            estimatedValue = o.optDouble("estimatedValue", 0.0),
                            minSpendText = o.optString("minSpendText"),
                            voucherType = o.optString("voucherType", ""),
                            category = o.optString("category", "OTHER"),
                            source = o.optString("source"),
                            code = o.optString("code"),
                            notes = o.optString("notes"),
                            status = o.optString("status", "ACTIVE"),
                            expiryEpochDay = o.optLong("expiryEpochDay", 0L),
                            reminderEnabled = o.optBoolean("reminderEnabled", true),
                            reminderLeadDays = com.example.model.normalizeLeadDays(o.optLong("reminderLeadDays", 3L).toInt()).toLong(),
                            usedAtEpochMillis = o.optLong("usedAtEpochMillis", 0L),
                            createdAtEpochMillis = o.optLong("createdAtEpochMillis", System.currentTimeMillis()),
                            updatedAtEpochMillis = o.optLong("updatedAtEpochMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun importCoupons(coupons: List<Coupon>) {
        viewModelScope.launch {
            repository.importCoupons(coupons)
                .onSuccess { count ->
                    _events.tryEmit("已导入 $count 张卡券")
                    rescheduleReminderIfNeeded()
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "导入失败，请检查文件")
                }
        }
    }

    private fun rescheduleReminderIfNeeded() {
        val settings = reminderSettings.value
        if (settings.dailyEnabled) {
            ReminderScheduler.scheduleDailyReminder(appContext, settings)
        }
    }

    private fun inferValueFromText(raw: String): Double {
        val match = Regex("""\d+(\.\d+)?""").find(raw) ?: return 0.0
        val number = match.value.toDoubleOrNull() ?: return 0.0
        return if (raw.contains("折")) 0.0 else number
    }

    private companion object {
        const val TAG = "CouponViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
