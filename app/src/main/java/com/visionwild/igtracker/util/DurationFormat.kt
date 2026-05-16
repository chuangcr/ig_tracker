package com.visionwild.igtracker.util

import android.content.Context
import com.visionwild.igtracker.R

/**
 * 把 firstSeenAt 時間戳轉成「追蹤多久」標籤（語言跟隨 Context）。
 * 回傳 null 表示沒有追蹤時長資料（例如剛退追的人）。
 */
fun formatTrackedDuration(
    firstSeenAt: Long?,
    context: Context,
    now: Long = System.currentTimeMillis()
): String? {
    if (firstSeenAt == null || firstSeenAt <= 0L) return null
    val days = (now - firstSeenAt) / (24 * 60 * 60 * 1000L)
    return when {
        days < 1 -> context.getString(R.string.duration_today)
        days < 30 -> context.getString(R.string.duration_days, days)
        days < 365 -> context.getString(R.string.duration_months, days / 30)
        else -> {
            val years = days / 365
            val months = (days % 365) / 30
            if (months > 0L)
                context.getString(R.string.duration_years_months, years, months)
            else
                context.getString(R.string.duration_years, years)
        }
    }
}
