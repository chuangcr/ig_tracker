package com.visionwild.igtracker.data.model

import androidx.annotation.StringRes
import com.visionwild.igtracker.R
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class IgUser(
    val pk: String,
    val username: String,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("profile_pic_url") val profilePicUrl: String = "",
    @SerialName("is_private") val isPrivate: Boolean = false,
    @SerialName("is_verified") val isVerified: Boolean = false
)

@Serializable
data class FriendshipListResponse(
    val users: List<IgUser> = emptyList(),
    @SerialName("next_max_id") val nextMaxId: String? = null,
    @SerialName("big_list") val bigList: Boolean = false,
    val status: String = ""
)

@Serializable
data class CurrentUserResponse(
    val user: IgUserDetail? = null,
    val status: String = ""
)

@Serializable
data class IgUserDetail(
    val pk: String,
    val username: String,
    @SerialName("full_name") val fullName: String = "",
    @SerialName("profile_pic_url") val profilePicUrl: String = "",
    @SerialName("follower_count") val followerCount: Int = 0,
    @SerialName("following_count") val followingCount: Int = 0,
    @SerialName("media_count") val mediaCount: Int = 0
)

enum class FollowListType(@StringRes val labelResId: Int, val route: String) {
    NOT_FOLLOWING_BACK(R.string.list_type_not_following_back, "not_following_back"),
    NOT_FOLLOWED_BACK(R.string.list_type_not_followed_back, "not_followed_back"),
    MUTUAL(R.string.list_type_mutual, "mutual"),
    NEW_FOLLOWERS(R.string.list_type_new_followers, "new_followers"),
    LOST_FOLLOWERS(R.string.list_type_lost_followers, "lost_followers"),
    FOLLOWERS(R.string.list_type_followers, "followers"),
    FOLLOWING(R.string.list_type_following, "following")
}
