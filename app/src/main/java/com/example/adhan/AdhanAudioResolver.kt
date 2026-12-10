package com.example.adhan

import android.content.Context
import com.example.R
import java.util.Locale

object AdhanAudioResolver {
  fun isFajrPrayer(prayerId: String, prayerName: String): Boolean {
    val normalizedId = prayerId.trim().lowercase(Locale.ROOT)
    val normalizedName = prayerName.trim().lowercase(Locale.ROOT)
    val tokens = "$normalizedId $normalizedName"
    return tokens.contains("fajr") || tokens.contains("fajar") || tokens.contains("subh")
  }

  fun resolveRawResId(prayerId: String, prayerName: String): Int {
    return if (isFajrPrayer(prayerId, prayerName)) {
      R.raw.adhan_fajr
    } else {
      R.raw.adhan_demo
    }
  }

  fun resolveRawResId(context: Context, prayerId: String, prayerName: String): Int {
    return resolveRawResId(prayerId, prayerName)
  }
}
