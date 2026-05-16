package com.visionwild.igtracker.data.repository

import android.util.Log
import com.visionwild.igtracker.data.local.AppDatabase
import com.visionwild.igtracker.data.local.RelationshipEntity
import com.visionwild.igtracker.data.local.SnapshotEntity
import com.visionwild.igtracker.data.local.SnapshotType
import com.visionwild.igtracker.data.model.CurrentUserResponse
import com.visionwild.igtracker.data.model.FriendshipListResponse
import com.visionwild.igtracker.data.model.IgUser
import com.visionwild.igtracker.data.model.IgUserDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class InstagramRepository(private val db: AppDatabase) {

    companion object {
        // IG 帳號正常上限 ~7500 followers，200/page → 38 pages 足夠。
        // 設 100 是 hard guard，防 API 異常 / next_max_id 永不為 null 造成 OOM。
        private const val MAX_PAGES = 100

        // 每頁之間的隨機延遲：1000~2000ms 區間。
        // 固定間隔最容易被 IG 反爬蟲 ML 偵測 — jitter 模擬人工滑動節奏，
        // 同時整體流量速率仍夠快（38 頁 ≈ 1 分鐘內結束）。
        private const val PAGE_DELAY_MIN_MS = 1000L
        private const val PAGE_DELAY_MAX_MS = 2000L

        // Snapshot 保留天數 — 超過會被 pruneOldSnapshots 清掉
        const val SNAPSHOT_RETENTION_DAYS = 30

        // Rate limit 例外的訊息前綴，ViewModel 用它識別並切到 cooldown error 狀態
        const val RATE_LIMIT_MARKER = "IG_RATE_LIMIT"
        const val AUTH_EXPIRED_MARKER = "IG_AUTH_EXPIRED"
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    // Instagram Private API headers.
    // NOTE: 不要手動設 Accept-Encoding — OkHttp 會自動加 gzip 並透明解壓。手動設會關掉這個機制，
    // 導致 response.body.string() 拿到的是壓縮過的 binary 資料，JSON parser 直接爆。
    private fun buildHeaders(sessionId: String): Map<String, String> = mapOf(
        "Cookie" to "sessionid=$sessionId",
        "User-Agent" to "Instagram 275.0.0.27.98 Android (29/10; 420dpi; 1080x2220; samsung; SM-G973F; beyond1; exynos9820; zh_TW; 458127588)",
        "x-ig-app-id" to "936619743392459",
        "Accept" to "*/*",
        "Accept-Language" to "zh-TW,zh;q=0.9,en;q=0.8",
        "Connection" to "keep-alive"
    )

    // runCatching 會連 CancellationException 一起吞掉，破壞 coroutine 取消機制。
    // 用這個把取消例外重新拋出，讓上層的 launch 能正常結束。
    private fun <T> Result<T>.rethrowIfCancelled(): Result<T> = also {
        val e = exceptionOrNull()
        if (e is CancellationException) throw e
    }

    suspend fun getCurrentUser(sessionId: String): Result<IgUserDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://i.instagram.com/api/v1/accounts/current_user/?edit=true")
                .apply { buildHeaders(sessionId).forEach { (k, v) -> addHeader(k, v) } }
                .build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: throw Exception("Empty response")
                Log.d("IGRepo", "CurrentUser status: ${response.code}")

                throwIfIgBlocked(response, body)
                if (!response.isSuccessful) throw Exception("HTTP ${response.code}: ${response.message}")

                val parsed = json.decodeFromString<CurrentUserResponse>(body)
                parsed.user ?: throw Exception("User data not found in response")
            }
        }.rethrowIfCancelled()
    }

    /**
     * 偵測 IG 各種限流 / 封鎖訊號並轉成標記過的 Exception。
     *
     * IG 不會一律用 HTTP 4xx 回限流，常見模式：
     *   - HTTP 429 + "Please wait a few minutes"
     *   - HTTP 400 + body 包含 "feedback_required" 或 "spam":true
     *   - HTTP 200 + body "status":"fail" + "message":"checkpoint_required"
     *   - HTTP 200 + body 含 "login_required" → sessionid 已失效
     *
     * 標記 marker 讓 ViewModel 不用解析訊息文字，看前綴就能分類處理。
     */
    private fun throwIfIgBlocked(response: Response, body: String) {
        val lowerBody = body.lowercase()

        if (lowerBody.contains("login_required")) {
            throw Exception("$AUTH_EXPIRED_MARKER: sessionid invalidated by IG")
        }
        if (response.code == 429 ||
            lowerBody.contains("feedback_required") ||
            lowerBody.contains("\"spam\":true") ||
            lowerBody.contains("checkpoint_required") ||
            lowerBody.contains("please wait a few minutes")
        ) {
            throw Exception("$RATE_LIMIT_MARKER: IG throttled this request (HTTP ${response.code})")
        }
        // HTTP 400 without any known body keywords — IG sometimes returns this bare 400
        // after a cancelled-then-retried session, which is a soft throttle signal.
        if (response.code == 400) {
            Log.w("IGRepo", "Bare HTTP 400 body: ${body.take(500)}")
            throw Exception("$RATE_LIMIT_MARKER: IG returned HTTP 400 (possible throttle)")
        }
    }

    suspend fun fetchFollowers(sessionId: String, userId: String, onProgress: (Int) -> Unit): Result<List<IgUser>> =
        fetchPaginatedList(
            sessionId = sessionId,
            urlTemplate = "https://i.instagram.com/api/v1/friendships/$userId/followers/?count=200",
            onProgress = onProgress
        )

    suspend fun fetchFollowing(sessionId: String, userId: String, onProgress: (Int) -> Unit): Result<List<IgUser>> =
        fetchPaginatedList(
            sessionId = sessionId,
            urlTemplate = "https://i.instagram.com/api/v1/friendships/$userId/following/?count=200",
            onProgress = onProgress
        )

    private suspend fun fetchPaginatedList(
        sessionId: String,
        urlTemplate: String,
        onProgress: (Int) -> Unit
    ): Result<List<IgUser>> = withContext(Dispatchers.IO) {
        runCatching {
            val allUsers = mutableListOf<IgUser>()
            var nextMaxId: String? = null
            var page = 0

            do {
                val url = if (nextMaxId != null) "$urlTemplate&max_id=$nextMaxId" else urlTemplate

                val request = Request.Builder()
                    .url(url)
                    .apply { buildHeaders(sessionId).forEach { (k, v) -> addHeader(k, v) } }
                    .build()

                client.newCall(request).execute().use { response ->
                    val body = response.body?.string() ?: throw Exception("Empty body on page $page")
                    throwIfIgBlocked(response, body)
                    if (!response.isSuccessful) {
                        throw Exception("HTTP ${response.code}: ${response.message}")
                    }
                    val parsed = json.decodeFromString<FriendshipListResponse>(body)
                    allUsers.addAll(parsed.users)
                    nextMaxId = parsed.nextMaxId

                    // 沒新資料還繼續發 next_max_id → API 異常，立刻跳出避免無限 loop
                    if (parsed.users.isEmpty()) {
                        Log.w("IGRepo", "Empty page $page with nextMaxId=$nextMaxId — stopping pagination")
                        nextMaxId = null
                    }
                }

                page++
                onProgress(allUsers.size)

                if (page >= MAX_PAGES) {
                    Log.w("IGRepo", "Hit MAX_PAGES=$MAX_PAGES safeguard, stopping (collected ${allUsers.size})")
                    break
                }

                // 隨機 jitter — 破固定間隔模式，降低被 IG bot fingerprinting 抓到的機率
                if (nextMaxId != null) {
                    val jitter = Random.nextLong(PAGE_DELAY_MIN_MS, PAGE_DELAY_MAX_MS)
                    delay(jitter)
                }

            } while (nextMaxId != null)

            allUsers
        }.rethrowIfCancelled()
    }

    suspend fun saveTodaySnapshot(followers: List<IgUser>, following: List<IgUser>) {
        val today = LocalDate.now().format(dateFormatter)
        val followerEntities = followers.map { it.toEntity(today, SnapshotType.FOLLOWERS) }
        val followingEntities = following.map { it.toEntity(today, SnapshotType.FOLLOWING) }

        db.snapshotDao().deleteSnapshot(today, SnapshotType.FOLLOWERS.dbValue)
        db.snapshotDao().deleteSnapshot(today, SnapshotType.FOLLOWING.dbValue)
        db.snapshotDao().insertAll(followerEntities + followingEntities)
        db.snapshotDao().pruneOldSnapshots(SNAPSHOT_RETENTION_DAYS)
    }

    suspend fun getChangesSinceLastSnapshot(
        currentFollowers: List<IgUser>
    ): Pair<List<IgUser>, List<IgUser>> {
        val dates = db.snapshotDao().getLatestTwoDates()
        if (dates.size < 2) return Pair(emptyList(), emptyList())

        val previousDate = dates[1]
        val previousEntities = db.snapshotDao().getSnapshot(previousDate, SnapshotType.FOLLOWERS.dbValue)
        val previousPks = previousEntities.map { it.userPk }.toSet()
        val currentPks = currentFollowers.map { it.pk }.toSet()

        val newFollowers = currentFollowers.filter { it.pk !in previousPks }
        val lostFollowerEntities = previousEntities.filter { it.userPk !in currentPks }
        val lostFollowers = lostFollowerEntities.map { it.toIgUser() }

        return Pair(newFollowers, lostFollowers)
    }

    /**
     * 同步關係追蹤表：新出現的人記下 firstSeenAt，消失的人移除。
     * 既有的人保持原本 firstSeenAt 不變（靠 DAO 的 INSERT IGNORE）。
     */
    suspend fun syncRelationships(type: SnapshotType, users: List<IgUser>) {
        val now = System.currentTimeMillis()
        val dao = db.relationshipDao()

        val existingPks = dao.getByType(type.dbValue).map { it.userPk }.toSet()
        val currentPks = users.map { it.pk }.toSet()

        // 新出現的人
        val newRows = users
            .filter { it.pk !in existingPks }
            .map { RelationshipEntity(userPk = it.pk, type = type.dbValue, firstSeenAt = now) }
        if (newRows.isNotEmpty()) dao.insertIgnore(newRows)

        // 消失的人（取消追蹤 / 被取消）— 分批刪避免 SQLite 變數上限
        val stalePks = existingPks.filter { it !in currentPks }
        stalePks.chunked(400).forEach { dao.deleteByPks(type.dbValue, it) }
    }

    /** 回傳 userPk -> firstSeenAt(epoch ms) 的對照表 */
    suspend fun getRelationshipMap(type: SnapshotType): Map<String, Long> {
        return db.relationshipDao().getByType(type.dbValue)
            .associate { it.userPk to it.firstSeenAt }
    }

    private fun IgUser.toEntity(date: String, type: SnapshotType) = SnapshotEntity(
        date = date,
        type = type.dbValue,
        userPk = pk,
        username = username,
        fullName = fullName,
        profilePicUrl = profilePicUrl
    )

    private fun SnapshotEntity.toIgUser() = IgUser(
        pk = userPk,
        username = username,
        fullName = fullName,
        profilePicUrl = profilePicUrl
    )
}
