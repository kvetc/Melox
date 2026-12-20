package com.melox.player

import com.melox.player.data.lyrics.LyricsParser
import com.melox.player.model.AppSettings
import com.melox.player.model.LyricsDocument
import com.melox.player.model.LyricsFormat
import com.melox.player.model.LyricsSource
import com.melox.player.model.hasDetailedWordTiming
import com.melox.player.model.LyricAnimationMode
import com.melox.player.model.LyricLine
import com.melox.player.model.LyricWord
import com.melox.player.model.resolveLyricAnimationMode
import com.melox.player.ui.screen.playback.lyricRevealFloatOffset
import com.melox.player.ui.screen.playback.lyricViewportPlaybackFrame
import com.melox.player.ui.screen.playback.lyricWordEffects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricAnimationModeTest {
    @Test
    fun mixedDocumentAppliesTheSelectedScopeToEveryOriginalLine() {
        val timedLines = listOf(true, false, true, false)
        val expectations = mapOf(
            LyricAnimationMode.CURRENT_LINE to listOf(true, false, true, false),
            LyricAnimationMode.EXTEND_TO_ALL to listOf(true, true, true, true),
            LyricAnimationMode.ALWAYS to listOf(true, true, true, true),
            LyricAnimationMode.NEVER to listOf(false, false, false, false),
        )
        expectations.forEach { (mode, expected) ->
            assertEquals(expected, timedLines.map { mode.usesWordAnimation(it, timedLines.any { it }) })
        }
    }

    @Test
    fun plainDocumentOnlyAnimatesWordsInAlwaysMode() {
        for (mode in LyricAnimationMode.entries) {
            assertEquals(mode == LyricAnimationMode.ALWAYS, mode.usesWordAnimation(false, false))
        }
    }

    @Test
    fun neverDisablesNativeTimedWordAnimationToo() {
        for (mode in LyricAnimationMode.entries) {
            assertEquals(mode != LyricAnimationMode.NEVER, mode.usesWordAnimation(true, true))
        }
    }

    @Test
    fun lrcRequiresMoreThanTwoWordsForDetailedAnimation() {
        fun words(count: Int): List<LyricWord> = List(count) {
            LyricWord(it * 100L, it * 100L + 50L, "x", false)
        }
        val lrc = LyricsDocument(emptyList(), LyricsFormat.LRC, LyricsSource.SIDECAR)
        val ttml = lrc.copy(format = LyricsFormat.TTML)
        val one = LyricLine("main", 0L, 100L, null, words(1), null)
        val two = one.copy(words = words(2))
        val three = one.copy(words = words(3))

        assertFalse(lrc.hasDetailedWordTiming(one, LyricAnimationMode.CURRENT_LINE))
        assertFalse(lrc.hasDetailedWordTiming(two, LyricAnimationMode.CURRENT_LINE))
        assertTrue(lrc.hasDetailedWordTiming(three, LyricAnimationMode.CURRENT_LINE))
        assertTrue(ttml.hasDetailedWordTiming(one, LyricAnimationMode.CURRENT_LINE))
    }

    @Test
    fun alwaysModeRestoresSparseLrcWordAnimation() {
        val document = LyricsDocument(emptyList(), LyricsFormat.LRC, LyricsSource.SIDECAR)
        val line = LyricLine("main", 0L, 100L, null, listOf(
            LyricWord(0L, 100L, "whole line", false),
        ), null)

        assertTrue(document.hasDetailedWordTiming(line, LyricAnimationMode.ALWAYS))
        assertFalse(document.hasDetailedWordTiming(line, LyricAnimationMode.CURRENT_LINE))
        assertFalse(document.hasDetailedWordTiming(line, LyricAnimationMode.EXTEND_TO_ALL))
        assertFalse(document.hasDetailedWordTiming(line, LyricAnimationMode.NEVER))
    }

    @Test
    fun extendToAllUsesAnyDetailedLrcLineToUnfilterTheWholeDocument() {
        fun words(count: Int): List<LyricWord> = List(count) {
            LyricWord(it * 100L, it * 100L + 50L, "x", false)
        }
        val sparse = LyricLine("main", 0L, 100L, null, words(1), null)
        val twoWords = sparse.copy(words = words(2))
        val detailed = sparse.copy(words = words(3))
        val sparseDocument = LyricsDocument(
            listOf(sparse, twoWords), LyricsFormat.LRC, LyricsSource.SIDECAR,
        )
        val detailedDocument = sparseDocument.copy(lines = listOf(sparse, twoWords, detailed))

        assertTrue(sparseDocument.lines.all {
            !sparseDocument.hasDetailedWordTiming(it, LyricAnimationMode.EXTEND_TO_ALL)
        })
        assertTrue(detailedDocument.lines.all {
            detailedDocument.hasDetailedWordTiming(it, LyricAnimationMode.EXTEND_TO_ALL)
        })
        assertFalse(detailedDocument.hasDetailedWordTiming(sparse, LyricAnimationMode.CURRENT_LINE))
        assertFalse(detailedDocument.hasDetailedWordTiming(twoWords, LyricAnimationMode.CURRENT_LINE))
        assertTrue(detailedDocument.hasDetailedWordTiming(detailed, LyricAnimationMode.CURRENT_LINE))
        assertTrue(detailedDocument.hasDetailedWordTiming(sparse, LyricAnimationMode.ALWAYS))
    }

    @Test
    fun lrcWithOnlyLineStartAndEndTimestampsUsesPlainLineRendering() {
        val document = LyricsParser.parse(
            "[00:13.205]<00:13.205>まじで見たくないお前のSNS<00:19.892>\n" +
                "[00:19.892]<00:19.892>病みツイしないでそれじゃないとまじ決別<00:26.658>",
            LyricsSource.SIDECAR,
        )!!

        assertEquals(listOf(1, 1), document.lines.map { it.words.size })
        assertTrue(document.lines.all { !document.hasDetailedWordTiming(it, LyricAnimationMode.CURRENT_LINE) })
        assertTrue(document.lines.all { it.endTimeMs > it.startTimeMs })
    }

    @Test
    fun longLrcInterludeStartsWaitingAfterTheHighlightGracePeriod() {
        val document = LyricsDocument(
            listOf(
                LyricLine("main", 1_000L, 2_000L, "First", emptyList(), null),
                LyricLine("main", 8_000L, 9_000L, "Second", emptyList(), null),
            ),
            LyricsFormat.LRC,
            LyricsSource.SIDECAR,
        )

        assertEquals(null, document.visibleInterludeAt(2_499L))
        assertEquals(listOf(0), document.lyricViewportPlaybackFrame(2_499L, false, null).activeLineIndices)
        val waiting = document.visibleInterludeAt(2_500L)
        assertEquals(2_500L, waiting?.startMs)
        assertEquals(8_000L, waiting?.endMs)
        assertEquals(emptyList<Int>(), document.lyricViewportPlaybackFrame(2_500L, false, null).activeLineIndices)
    }

    @Test
    fun migrationPreservesBothLegacyStatesAndTheOriginalDefault() {
        assertEquals(LyricAnimationMode.CURRENT_LINE, AppSettings().lyricAnimationMode)
        assertEquals(LyricAnimationMode.CURRENT_LINE, resolveLyricAnimationMode(null, null))
        assertEquals(LyricAnimationMode.CURRENT_LINE, resolveLyricAnimationMode(null, false))
        assertEquals(LyricAnimationMode.ALWAYS, resolveLyricAnimationMode(null, true))
    }

    @Test
    fun storedModesOverrideLegacyValuesAndUnknownModesFallBackSafely() {
        for (mode in LyricAnimationMode.entries) {
            for (legacy in listOf(null, false, true)) {
                assertEquals(mode, resolveLyricAnimationMode(mode.name, legacy))
            }
        }
        assertEquals(LyricAnimationMode.CURRENT_LINE, resolveLyricAnimationMode("UNKNOWN", true))
    }

    @Test
    fun syntheticSpanPreservesTextAndTheWholeLineIntervalWithoutMutatingSource() {
        for ((start, end) in listOf(1_000L to 5_000L, 1_000L to 1_000L)) {
            for (text in listOf("These petals float", "Swimming\nthrough a holy soil", "中文歌词", "e\u0301 😀", "")) {
                val line = LyricLine("", start, end, text, emptyList(), "translation")
                assertEquals(listOf(LyricWord(start, end, text, false)), line.animationWords())
                assertTrue(line.words.isEmpty())
                assertEquals(text, line.displayText)
                assertEquals("translation", line.translation)
            }
        }
    }

    @Test
    fun nativeWordTimestampsAndSpacingAreKeptExactly() {
        val words = listOf(
            LyricWord(1_200L, 2_000L, "Swimming", true),
            LyricWord(2_100L, 4_500L, "through", false),
        )
        val line = LyricLine("", 1_000L, 5_000L, null, words, null)
        assertSame(words, line.animationWords())
    }

    @Test
    fun identicalAnimationSpansKeepNativeAndGeneratedEffectsDistinct() {
        for (text in listOf("中文", "日本語", "한글", "مرحبا", "hello")) {
            val generated = LyricLine("", 1_000L, 5_000L, text, emptyList(), null)
            val native = generated.copy(words = generated.animationWords())
            assertEquals(native.animationWords(), generated.animationWords())
            assertNotEquals(native, generated)
            for (mode in listOf(LyricAnimationMode.EXTEND_TO_ALL, LyricAnimationMode.ALWAYS)) {
                assertTrue(mode.usesWordAnimation(generated.words.isNotEmpty(), true))
                val generatedEffects = lyricWordEffects(text, 4_000L, generated.words.isNotEmpty())
                assertFalse(text, generatedEffects.scale)
                assertFalse(text, generatedEffects.glow)
                val nativeEffects = lyricWordEffects(text, 4_000L, native.words.isNotEmpty())
                assertTrue(text, nativeEffects.scale)
                assertTrue(text, nativeEffects.glow)
            }
            assertTrue(lyricRevealFloatOffset(0.5f) < 0f)
            assertTrue(generated.words.isEmpty())
        }
    }
}
