package com.example

import com.example.adhan.AdhanAudioResolver
import com.example.adhan.data.AdhanTimeParser
import com.example.adhan.data.PrayerEntity
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AdhanTimeParserTest {

  @Test
  fun parseTimeFormatsCorrectly() {
    val fajr = AdhanTimeParser.parse("05:15 AM")
    assertNotNull(fajr)
    assertEquals(5, fajr!!.hour24)
    assertEquals(15, fajr.minute)

    val asr = AdhanTimeParser.parse("04:45 PM")
    assertNotNull(asr)
    assertEquals(16, asr!!.hour24)
    assertEquals(45, asr.minute)

    val isha24 = AdhanTimeParser.parse("20:10")
    assertNotNull(isha24)
    assertEquals(20, isha24!!.hour24)
    assertEquals(10, isha24.minute)

    val narrowSpace = AdhanTimeParser.parse("05:15\u202FAM")
    assertNotNull(narrowSpace)
    assertEquals(5, narrowSpace!!.hour24)
    assertEquals(15, narrowSpace.minute)

    val dotSeparated = AdhanTimeParser.parse("5.15 p.m.")
    assertNotNull(dotSeparated)
    assertEquals(17, dotSeparated!!.hour24)
    assertEquals(15, dotSeparated.minute)

    assertNull(AdhanTimeParser.parse("--:--"))
    assertNull(AdhanTimeParser.parse(""))
  }

  @Test
  fun parseForPrayerInfersPmWhenMeridiemOmittedForAfternoonAndEveningPrayers() {
    val fajr = AdhanTimeParser.parseForPrayer("05:15", "fajr", "Fajr")
    assertEquals(5, fajr?.hour24)
    assertEquals(15, fajr?.minute)

    val dhuhr = AdhanTimeParser.parseForPrayer("01:30", "dhuhr", "Dhuhr")
    assertEquals(13, dhuhr?.hour24)
    assertEquals(30, dhuhr?.minute)

    val asr = AdhanTimeParser.parseForPrayer("04:45", "asr", "Asr")
    assertEquals(16, asr?.hour24)
    assertEquals(45, asr?.minute)

    val maghrib = AdhanTimeParser.parseForPrayer("06:20", "maghrib", "Maghrib")
    assertEquals(18, maghrib?.hour24)
    assertEquals(20, maghrib?.minute)

    val isha = AdhanTimeParser.parseForPrayer("08:05", "isha", "Isha")
    assertEquals(20, isha?.hour24)
    assertEquals(5, isha?.minute)
  }

  @Test
  fun dailyAndJummahNextTriggerCalculation() {
    val thursdayMorning =
      Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 3, 10, 0, 0)
        set(Calendar.MILLISECOND, 0)
      }

    val dhuhr =
      PrayerEntity(
        id = "dhuhr",
        name = "Dhuhr",
        arabicLabel = "",
        category = "daily",
        adhanTime = "01:15 PM",
        sortOrder = 2,
        updatedAtMillis = 0L,
      )
    val dhuhrTrigger = AdhanTimeParser.nextTriggerMillis(dhuhr, thursdayMorning.timeInMillis)
    assertNotNull(dhuhrTrigger)
    val dhuhrCal = Calendar.getInstance().apply { timeInMillis = dhuhrTrigger!! }
    assertEquals(Calendar.THURSDAY, dhuhrCal.get(Calendar.DAY_OF_WEEK))
    assertEquals(13, dhuhrCal.get(Calendar.HOUR_OF_DAY))
    assertEquals(15, dhuhrCal.get(Calendar.MINUTE))

    val jummah =
      PrayerEntity(
        id = "jummah",
        name = "Jummah",
        arabicLabel = "",
        category = "jummah",
        adhanTime = "01:30 PM",
        sortOrder = 6,
        updatedAtMillis = 0L,
      )
    val jummahTrigger = AdhanTimeParser.nextTriggerMillis(jummah, thursdayMorning.timeInMillis)
    assertNotNull(jummahTrigger)
    val jummahCal = Calendar.getInstance().apply { timeInMillis = jummahTrigger!! }
    assertEquals(Calendar.FRIDAY, jummahCal.get(Calendar.DAY_OF_WEEK))
  }

  @Test
  fun resolvesFajrAudioOnlyForFajrAndDemoForFourOtherPrayers() {
    assertEquals(R.raw.adhan_fajr, AdhanAudioResolver.resolveRawResId("fajr", "Fajr"))
    assertEquals(R.raw.adhan_fajr, AdhanAudioResolver.resolveRawResId("custom_id", "Fajr Adhan"))
    assertEquals(R.raw.adhan_fajr, AdhanAudioResolver.resolveRawResId("fajar", "Fajar"))

    assertEquals(R.raw.adhan_demo, AdhanAudioResolver.resolveRawResId("dhuhr", "Dhuhr"))
    assertEquals(R.raw.adhan_demo, AdhanAudioResolver.resolveRawResId("asr", "Asr"))
    assertEquals(R.raw.adhan_demo, AdhanAudioResolver.resolveRawResId("maghrib", "Maghrib"))
    assertEquals(R.raw.adhan_demo, AdhanAudioResolver.resolveRawResId("isha", "Isha"))
    assertEquals(R.raw.adhan_demo, AdhanAudioResolver.resolveRawResId("jummah", "Jummah"))
  }

  @Test
  fun reschedulingAfterFiredPrayerDoesNotSkipAdjacentMinutePrayer() {
    val fajrCal =
      Calendar.getInstance().apply {
        set(2026, Calendar.DECEMBER, 10, 5, 15, 0)
        set(Calendar.MILLISECOND, 0)
      }
    val fajrTriggerMillis = fajrCal.timeInMillis

    val fajr = PrayerEntity("fajr", "Fajr", "", "daily", "05:15 AM", sortOrder = 1, updatedAtMillis = 0L)
    val dhuhr = PrayerEntity("dhuhr", "Dhuhr", "", "daily", "05:16 AM", sortOrder = 2, updatedAtMillis = 0L)

    val nextFajr =
      AdhanTimeParser.nextTriggerMillis(
        prayer = fajr,
        nowMillis = fajrTriggerMillis + 500L,
        firedPrayerId = "fajr",
        firedTriggerMillis = fajrTriggerMillis,
      )
    val nextDhuhr =
      AdhanTimeParser.nextTriggerMillis(
        prayer = dhuhr,
        nowMillis = fajrTriggerMillis + 500L,
        firedPrayerId = "fajr",
        firedTriggerMillis = fajrTriggerMillis,
      )

    assertEquals(fajrTriggerMillis + 24 * 60 * 60 * 1000L, nextFajr)
    assertEquals(fajrTriggerMillis + 60_000L, nextDhuhr)
  }
}
