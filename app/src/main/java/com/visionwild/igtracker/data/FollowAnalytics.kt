package com.visionwild.igtracker.data

import com.visionwild.igtracker.data.model.IgUser

/**
 * 純函式式的 follower/following 關係計算。
 * 從 MainViewModel 抽出 — 讓 ViewModel 只負責 state holding，計算邏輯獨立可測。
 */
data class FollowDerivedLists(
    val notFollowingBack: List<IgUser>,
    val notFollowedBack: List<IgUser>,
    val mutual: List<IgUser>
)

object FollowAnalytics {

    fun derive(followers: List<IgUser>, following: List<IgUser>): FollowDerivedLists {
        val followerPks = followers.map { it.pk }.toSet()
        val followingPks = following.map { it.pk }.toSet()

        return FollowDerivedLists(
            notFollowingBack = following.filter { it.pk !in followerPks },
            notFollowedBack = followers.filter { it.pk !in followingPks },
            mutual = followers.filter { it.pk in followingPks }
        )
    }
}
