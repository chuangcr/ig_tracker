package com.visionwild.igtracker.viewmodel

import android.app.Application
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.visionwild.igtracker.data.FollowAnalytics
import com.visionwild.igtracker.data.local.AppDatabase
import com.visionwild.igtracker.data.local.SnapshotType
import com.visionwild.igtracker.data.model.FollowListType
import com.visionwild.igtracker.data.model.IgUser
import com.visionwild.igtracker.data.model.IgUserDetail
import com.visionwild.igtracker.data.repository.InstagramRepository
import com.visionwild.igtracker.data.repository.InstagramRepository.Companion.AUTH_EXPIRED_MARKER
import com.visionwild.igtracker.data.repository.InstagramRepository.Companion.RATE_LIMIT_MARKER
import com.visionwild.igtracker.util.AppLanguage
import com.visionwild.igtracker.util.DataStoreManager
import com.visionwild.igtracker.util.SettingsManager
import com.visionwild.igtracker.util.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class UiState {
    object CheckingSession : UiState()
    object NeedLogin : UiState()
    object Home : UiState()
    data class Error(val message: String) : UiState()
}

sealed class FetchState {
    object Idle : FetchState()
    data class Fetching(val message: String, val progress: Int = 0) : FetchState()
    object Done : FetchState()
    data class Error(val message: String) : FetchState()
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "VW_MainVM"

        // 兩次完整 fetch 之間最少間隔 — 防 pull-to-refresh 連點觸發過量 API
        private const val MIN_REFRESH_INTERVAL_MS = 5 * 60 * 1000L  // 5 分鐘

        // 偵測到 IG 限流訊號後的冷卻時間 — 比一般 cooldown 長很多，避免火上加油
        private const val RATE_LIMIT_COOLDOWN_MS = 30 * 60 * 1000L  // 30 分鐘
    }

    private val dataStore = DataStoreManager(application)
    private val settings = SettingsManager(application)
    private val db = AppDatabase.getInstance(application)
    private val repository = InstagramRepository(db)
    // 主題 / 語言偏好
    private val _themeMode = MutableStateFlow(settings.themeMode)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _appLanguage = MutableStateFlow(settings.appLanguage)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        settings.themeMode = mode
        _themeMode.value = mode
    }

    /** 切換語言。回傳 true 表示語言真的有變、呼叫端應 recreate Activity 套用。 */
    fun setAppLanguage(language: AppLanguage): Boolean {
        if (settings.appLanguage == language) return false
        settings.appLanguage = language
        _appLanguage.value = language
        return true
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.CheckingSession)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _fetchState = MutableStateFlow<FetchState>(FetchState.Idle)
    val fetchState: StateFlow<FetchState> = _fetchState.asStateFlow()

    private val _currentUser = MutableStateFlow<IgUserDetail?>(null)
    val currentUser: StateFlow<IgUserDetail?> = _currentUser.asStateFlow()

    private val _followers = MutableStateFlow<List<IgUser>>(emptyList())
    val followers: StateFlow<List<IgUser>> = _followers.asStateFlow()

    private val _following = MutableStateFlow<List<IgUser>>(emptyList())
    val following: StateFlow<List<IgUser>> = _following.asStateFlow()

    private val _notFollowingBack = MutableStateFlow<List<IgUser>>(emptyList())
    val notFollowingBack: StateFlow<List<IgUser>> = _notFollowingBack.asStateFlow()

    private val _notFollowedBack = MutableStateFlow<List<IgUser>>(emptyList())
    val notFollowedBack: StateFlow<List<IgUser>> = _notFollowedBack.asStateFlow()

    private val _mutual = MutableStateFlow<List<IgUser>>(emptyList())
    val mutual: StateFlow<List<IgUser>> = _mutual.asStateFlow()

    private val _newFollowers = MutableStateFlow<List<IgUser>>(emptyList())
    val newFollowers: StateFlow<List<IgUser>> = _newFollowers.asStateFlow()

    private val _lostFollowers = MutableStateFlow<List<IgUser>>(emptyList())
    val lostFollowers: StateFlow<List<IgUser>> = _lostFollowers.asStateFlow()

    // 最近一次成功拉資料的時間戳（epoch ms）。0 = 從未抓過。Splash 啟動時從 DataStore 載入。
    private val _lastFetchedAt = MutableStateFlow(0L)
    val lastFetchedAt: StateFlow<Long> = _lastFetchedAt.asStateFlow()

    // 偵測到 IG 限流後的解禁時間（epoch ms）。0 = 未被限流。UI 用它顯示倒數。
    private val _rateLimitedUntil = MutableStateFlow(0L)
    val rateLimitedUntil: StateFlow<Long> = _rateLimitedUntil.asStateFlow()

    // userPk -> firstSeenAt(epoch ms)。功能1「追蹤多久」用。
    private val _followerSince = MutableStateFlow<Map<String, Long>>(emptyMap())
    val followerSince: StateFlow<Map<String, Long>> = _followerSince.asStateFlow()

    private val _followingSince = MutableStateFlow<Map<String, Long>>(emptyMap())
    val followingSince: StateFlow<Map<String, Long>> = _followingSince.asStateFlow()

    init {
        Log.d(TAG, "init: MainViewModel created")
        viewModelScope.launch {
            _lastFetchedAt.value = dataStore.getLastFetchedAt()
        }
        checkSessionAndAdGate()
    }

    fun checkSessionAndAdGate() {
        viewModelScope.launch {
            Log.d(TAG, "checkSessionAndAdGate: start, setting uiState=CheckingSession")
            _uiState.value = UiState.CheckingSession

            val loggedIn = dataStore.isLoggedIn()
            Log.d(TAG, "checkSessionAndAdGate: isLoggedIn=$loggedIn")
            if (!loggedIn) {
                Log.d(TAG, "checkSessionAndAdGate: -> NeedLogin")
                _uiState.value = UiState.NeedLogin
                return@launch
            }

            Log.d(TAG, "checkSessionAndAdGate: -> Home")
            _uiState.value = UiState.Home
            fetchData()
        }
    }

    fun onLoginSuccess(sessionId: String) {
        viewModelScope.launch {
            Log.d(TAG, "onLoginSuccess: received sessionId")
            _fetchState.value = FetchState.Fetching("正在驗證帳號…")

            repository.getCurrentUser(sessionId).fold(
                onSuccess = { userDetail ->
                    Log.d(TAG, "onLoginSuccess: getCurrentUser OK, user=@${userDetail.username} pk=${userDetail.pk}")
                    dataStore.saveSession(sessionId, userDetail.pk, userDetail.username)
                    _currentUser.value = userDetail
                    _fetchState.value = FetchState.Idle
                    checkSessionAndAdGate()
                },
                onFailure = { err ->
                    Log.e(TAG, "onLoginSuccess: getCurrentUser FAIL: ${err.message}", err)
                    _fetchState.value = FetchState.Error("登入驗證失敗: ${err.message}")
                    _uiState.value = UiState.NeedLogin
                }
            )
        }
    }

    // 目前進行中的 fetch coroutine，供「中止同步」使用
    private var fetchJob: Job? = null

    private fun fetchData() {
        fetchJob = viewModelScope.launch {
            Log.d(TAG, "fetchData: start")
            val sessionId = dataStore.getSessionId()
            val userPk = dataStore.getUserPk()
            Log.d(TAG, "fetchData: hasSession=${sessionId.isNotEmpty()} hasPk=${userPk.isNotEmpty()}")

            if (sessionId.isEmpty() || userPk.isEmpty()) {
                Log.w(TAG, "fetchData: missing session/pk -> NeedLogin")
                _uiState.value = UiState.NeedLogin
                return@launch
            }

            _fetchState.value = FetchState.Fetching("正在載入追蹤者…", 0)
            val followerList = repository.fetchFollowers(sessionId, userPk) { count ->
                _fetchState.value = FetchState.Fetching("正在載入追蹤者… ($count 人)", count)
            }.getOrElse { err ->
                Log.e(TAG, "fetchData: followers FAIL: ${err.message}", err)
                handleFetchFailure(err, "載入追蹤者失敗")
                return@launch
            }

            _fetchState.value = FetchState.Fetching("正在載入追蹤中…", 0)
            val followingList = repository.fetchFollowing(sessionId, userPk) { count ->
                _fetchState.value = FetchState.Fetching("正在載入追蹤中… ($count 人)", count)
            }.getOrElse { err ->
                Log.e(TAG, "fetchData: following FAIL: ${err.message}", err)
                handleFetchFailure(err, "載入追蹤中失敗")
                return@launch
            }

            // 兩份資料都成功才一次性 commit —— 中途被使用者中止 (cancelSync) 時，
            // CancellationException 會在這行之前拋出，舊資料完全不受影響。
            Log.d(TAG, "fetchData: both OK, committing (followers=${followerList.size} following=${followingList.size})")
            _followers.value = followerList
            _following.value = followingList
            applyDerivedLists(followerList, followingList)
            saveSnapshotAndChanges(followerList, followingList)
            syncRelationshipTracking(followerList, followingList)
            val now = System.currentTimeMillis()
            dataStore.saveLastFetchedAt(now)
            _lastFetchedAt.value = now
            _fetchState.value = FetchState.Done
        }
    }

    /** 功能2：使用者中止同步。捨棄半成品資料，畫面維持同步前的內容。 */
    fun cancelSync() {
        if (_fetchState.value !is FetchState.Fetching) return
        Log.d(TAG, "cancelSync: user aborted sync")
        fetchJob?.cancel()
        fetchJob = null
        _fetchState.value = FetchState.Idle
    }

    private suspend fun handleFetchFailure(err: Throwable, fallbackPrefix: String) {
        val msg = err.message.orEmpty()
        when {
            // sessionid 被 IG 廢掉（不論是 401/403 還是 200 + login_required）
            msg.contains(AUTH_EXPIRED_MARKER) ||
                msg.contains("401") || msg.contains("403") -> {
                Log.w(TAG, "fetchData: session expired -> NeedLogin")
                dataStore.clearSession()
                _uiState.value = UiState.NeedLogin
                _fetchState.value = FetchState.Error("登入已過期，請重新登入")
            }
            // IG 主動限流 — 設長 cooldown 並擋下後續 refresh
            msg.contains(RATE_LIMIT_MARKER) -> {
                val until = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
                _rateLimitedUntil.value = until
                Log.w(TAG, "fetchData: IG rate-limited, cooldown until $until")
                _fetchState.value = FetchState.Error(
                    "Instagram 偵測到頻繁操作，請 30 分鐘後再試"
                )
            }
            else -> {
                _fetchState.value = FetchState.Error("$fallbackPrefix: $msg")
            }
        }
    }

    private fun applyDerivedLists(followers: List<IgUser>, following: List<IgUser>) {
        val derived = FollowAnalytics.derive(followers, following)
        _notFollowingBack.value = derived.notFollowingBack
        _notFollowedBack.value = derived.notFollowedBack
        _mutual.value = derived.mutual
    }

    private suspend fun saveSnapshotAndChanges(followers: List<IgUser>, following: List<IgUser>) {
        val (newF, lostF) = repository.getChangesSinceLastSnapshot(followers)
        _newFollowers.value = newF
        _lostFollowers.value = lostF
        repository.saveTodaySnapshot(followers, following)
    }

    /** 功能1：更新關係追蹤表，並把 firstSeenAt 對照表載入 StateFlow 供 UI 顯示「追蹤多久」 */
    private suspend fun syncRelationshipTracking(followers: List<IgUser>, following: List<IgUser>) {
        repository.syncRelationships(SnapshotType.FOLLOWERS, followers)
        repository.syncRelationships(SnapshotType.FOLLOWING, following)
        _followerSince.value = repository.getRelationshipMap(SnapshotType.FOLLOWERS)
        _followingSince.value = repository.getRelationshipMap(SnapshotType.FOLLOWING)
    }

    fun getListByType(type: FollowListType): List<IgUser> = when (type) {
        FollowListType.NOT_FOLLOWING_BACK -> _notFollowingBack.value
        FollowListType.NOT_FOLLOWED_BACK -> _notFollowedBack.value
        FollowListType.MUTUAL -> _mutual.value
        FollowListType.NEW_FOLLOWERS -> _newFollowers.value
        FollowListType.LOST_FOLLOWERS -> _lostFollowers.value
        FollowListType.FOLLOWERS -> _followers.value
        FollowListType.FOLLOWING -> _following.value
    }

    fun getFlowByType(type: FollowListType): StateFlow<List<IgUser>> = when (type) {
        FollowListType.NOT_FOLLOWING_BACK -> _notFollowingBack
        FollowListType.NOT_FOLLOWED_BACK -> _notFollowedBack
        FollowListType.MUTUAL -> _mutual
        FollowListType.NEW_FOLLOWERS -> _newFollowers
        FollowListType.LOST_FOLLOWERS -> _lostFollowers
        FollowListType.FOLLOWERS -> _followers
        FollowListType.FOLLOWING -> _following
    }

    fun refresh() {
        val now = System.currentTimeMillis()

        // 1) 已在抓取中時不重複觸發
        if (_fetchState.value is FetchState.Fetching) {
            Log.d(TAG, "refresh: skipped (already fetching)")
            return
        }

        // 2) 被 IG 限流中，硬擋
        if (now < _rateLimitedUntil.value) {
            val remainSec = (_rateLimitedUntil.value - now) / 1000
            Log.w(TAG, "refresh: rate-limit cooldown active ($remainSec s left)")
            _fetchState.value = FetchState.Error(
                "Instagram 限流中，請於 ${remainSec / 60} 分 ${remainSec % 60} 秒後再試"
            )
            return
        }

        // 3) 一般冷卻 — 兩次 fetch 之間至少 5 分鐘
        val sinceLast = now - _lastFetchedAt.value
        if (_lastFetchedAt.value > 0 && sinceLast < MIN_REFRESH_INTERVAL_MS) {
            val remainSec = (MIN_REFRESH_INTERVAL_MS - sinceLast) / 1000
            Log.d(TAG, "refresh: skipped (min interval, $remainSec s left)")
            _fetchState.value = FetchState.Error(
                "資料剛更新過，請 ${remainSec / 60} 分 ${remainSec % 60} 秒後再試"
            )
            return
        }

        fetchData()
    }

    fun logout() {
        viewModelScope.launch {
            dataStore.clearSession()
            clearWebViewSession()
            _currentUser.value = null
            _followers.value = emptyList()
            _following.value = emptyList()
            _notFollowingBack.value = emptyList()
            _notFollowedBack.value = emptyList()
            _mutual.value = emptyList()
            _newFollowers.value = emptyList()
            _lostFollowers.value = emptyList()
            _lastFetchedAt.value = 0L
            _rateLimitedUntil.value = 0L
            _followerSince.value = emptyMap()
            _followingSince.value = emptyMap()
            _uiState.value = UiState.NeedLogin
        }
    }

    /**
     * 清掉 WebView 自己存的 cookies + DOM/local storage + HTTP auth/form data，
     * 這樣下次打開 WebView 不會 auto-login 上一個帳號。
     */
    fun clearWebViewSession() {
        try {
            CookieManager.getInstance().apply {
                removeAllCookies(null)
                flush()
            }
            WebStorage.getInstance().deleteAllData()
            WebViewDatabase.getInstance(getApplication()).apply {
                clearFormData()
                clearHttpAuthUsernamePassword()
            }
            Log.d(TAG, "clearWebViewSession: WebView cookies & storage cleared")
        } catch (e: Exception) {
            Log.w(TAG, "clearWebViewSession failed: ${e.message}", e)
        }
    }
}
