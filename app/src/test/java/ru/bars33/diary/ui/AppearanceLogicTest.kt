package ru.bars33.diary.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceLogicTest {

    @Test
    fun parseDockTabs_keepsOrderAndDropsDuplicates() {
        assertEquals(
            listOf(MainTab.PROFILE, MainTab.DIARY, MainTab.HOMEWORK),
            parseDockTabs("PROFILE,DIARY,UNKNOWN,PROFILE,HOMEWORK")
        )
    }

    @Test
    fun parseDockTabs_fallsBackToAllTabsWhenTooFew() {
        assertEquals(MainTab.entries, parseDockTabs(""))
        assertEquals(MainTab.entries, parseDockTabs("PROGRESS"))
    }

    @Test
    fun diaryBlock_fromListRestoresMissingBlocksInDefaultOrder() {
        val parsed = DiaryBlock.fromList("days,chips")
        assertEquals(
            listOf(
                DiaryBlock.DAYS, DiaryBlock.CHIPS, DiaryBlock.WEEK,
                DiaryBlock.OVERVIEW, DiaryBlock.SUMMARY, DiaryBlock.RECENT
            ),
            parsed
        )
    }

    @Test
    fun diaryBlock_encodeRoundTrips() {
        val order = listOf(
            DiaryBlock.SUMMARY, DiaryBlock.RECENT, DiaryBlock.WEEK,
            DiaryBlock.DAYS, DiaryBlock.OVERVIEW, DiaryBlock.CHIPS
        )
        assertEquals(order, DiaryBlock.fromList(DiaryBlock.encode(order)))
    }

    @Test
    fun appearance_privacyFlagsRequireEnabledAndWallpaperTranslucency() {
        val off = AppearanceSettings(privacyHideName = true, privacyHideMarks = true)
        assertFalse(off.hideName)
        assertFalse(off.hideMarks)

        val on = AppearanceSettings(
            privacyEnabled = true,
            privacyHideName = true,
            privacyHideSchool = false,
            privacyHideMarks = true
        )
        assertTrue(on.hideName)
        assertTrue(on.hideMarks)
        assertFalse(on.hideSchool)

        val glass = AppearanceSettings(
            wallpaperPath = "wallpaper.jpg",
            cardOpacity = 0.7f
        )
        assertTrue(glass.hasWallpaper)
        assertTrue(glass.translucentCards)
        assertFalse(AppearanceSettings().translucentCards)
    }

    @Test
    fun enums_fromUnknownValuesFallBackToSafeDefaults() {
        assertEquals(AnimationSpeed.NORMAL, AnimationSpeed.from("nope"))
        assertEquals(DockStyle.SEGMENTS, DockStyle.from("nope"))
        assertEquals(DockAction.SETTINGS, DockAction.from("nope"))
        assertEquals(SnowSetting.OFF, SnowSetting.from("nope"))
        assertEquals(PrivacyPreset.OFF, PrivacyPreset.from("nope"))
    }
}
