package com.github.jimmy90109.livestatus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineCallDiagnosticsTest {
    @Test
    fun shortHashIsDeterministicAndNeverLeaksSourceString() {
        val sensitiveKey = "0|jp.naver.line.android|123|u0123456789abcdef0123456789abcdef|10123"
        val hashed1 = LineCallDiagnosticsSanitizer.shortHash(sensitiveKey)
        val hashed2 = LineCallDiagnosticsSanitizer.shortHash(sensitiveKey)
        assertEquals(hashed1, hashed2)
        assertTrue(hashed1.startsWith("h:"))
        assertEquals(10, hashed1.length)
        assertFalse(hashed1.contains("u0123456789"))
        assertEquals("empty", LineCallDiagnosticsSanitizer.shortHash(null))
        assertEquals("empty", LineCallDiagnosticsSanitizer.shortHash("   "))
    }

    @Test
    fun sanitizeChannelIdPreservesStaticChannelAndRedactsLongTokens() {
        assertEquals(
            "jp.naver.line.android.notification.VoIP.02.Ongoing",
            LineCallDiagnosticsSanitizer.sanitizeChannelId(
                "jp.naver.line.android.notification.VoIP.02.Ongoing",
            ),
        )
        val dynamicChannel = "line.chat.u0123456789abcdef0123456789abcdef.room.123456789012"
        val sanitized = LineCallDiagnosticsSanitizer.sanitizeChannelId(dynamicChannel)
        assertFalse(sanitized.contains("u0123456789abcdef"))
        assertFalse(sanitized.contains("123456789012"))
        assertTrue(sanitized.contains("<redacted>"))
    }

    @Test
    fun describeTextShapeCapturesOnlyShapeAndKnownCallPhrasesWithoutLeakingText() {
        val ongoingShape = LineCallDiagnosticsSanitizer.describeTextShape("LINE通話中")
        assertTrue(ongoingShape.present)
        assertEquals(7, ongoingShape.length)
        assertEquals("LINE_CALL_ONGOING", ongoingShape.knownPhrase)
        assertFalse(ongoingShape.toCompactString().contains("LINE通話中"))

        val privateChat = LineCallDiagnosticsSanitizer.describeTextShape("王小明：明天 14:30 見面，電話 0912345678")
        assertTrue(privateChat.present)
        assertTrue(privateChat.hasDigits)
        assertTrue(privateChat.hasTimePattern)
        assertEquals("NONE", privateChat.knownPhrase)
        val compact = privateChat.toCompactString()
        assertFalse(compact.contains("王小明"))
        assertFalse(compact.contains("0912345678"))
        assertFalse(compact.contains("明天"))
    }

    @Test
    fun classifyActionLabelUsesAllowlistAndHidesUnknownText() {
        assertEquals("hang_up", LineCallDiagnosticsSanitizer.classifyActionLabel("掛斷"))
        assertEquals("hang_up", LineCallDiagnosticsSanitizer.classifyActionLabel("Hang up"))
        assertEquals("mute", LineCallDiagnosticsSanitizer.classifyActionLabel("靜音"))
        assertEquals("answer", LineCallDiagnosticsSanitizer.classifyActionLabel("接聽"))
        assertEquals("reply", LineCallDiagnosticsSanitizer.classifyActionLabel("回覆"))
        val custom = LineCallDiagnosticsSanitizer.classifyActionLabel("回撥給王小明")
        assertEquals("other(len=6)", custom)
        assertFalse(custom.contains("王小明"))
    }

    @Test
    fun diagnoseReportsAllFailingConditionsNotJustFirst() {
        val nonCallSignals = LineCallSignals(
            packageName = LineCallNotificationParser.PACKAGE_NAME,
            sourceKey = "k1",
            channelId = "jp.naver.line.android.notification.VoIP.Other",
            category = "msg",
            template = null,
            callType = null,
            isVideo = null,
            isOngoing = true,
            isForegroundService = false,
            isNoClear = false,
            isPromoted = true,
            sourceTitle = "哥",
            sourceContentText = "LINE通話中",
            postedAtEpochMillis = 1000L,
        )
        val diagnosis = LineCallNotificationParser.diagnose(nonCallSignals)
        assertEquals(null, diagnosis.update)
        assertTrue(diagnosis.rejectReasons.contains("channelId"))
        assertTrue(diagnosis.rejectReasons.contains("category"))
        assertTrue(diagnosis.rejectReasons.contains("template"))
        assertTrue(diagnosis.rejectReasons.contains("callType"))
        assertTrue(diagnosis.rejectReasons.contains("isVideo"))
        assertTrue(diagnosis.rejectReasons.contains("isForegroundService=false"))
        assertTrue(diagnosis.rejectReasons.contains("isNoClear=false"))
        assertTrue(diagnosis.rejectReasons.contains("isPromoted=true"))
        assertFalse(diagnosis.rejectReasons.contains("isOngoing=false"))
    }

    @Test
    fun summarizeExtraValueNeverLeaksArbitraryStrings() {
        assertEquals(
            "CharSeq(len=9)",
            LineCallDiagnosticsSanitizer.summarizeExtraValue(
                "miui.custom.label",
                "王小明秘密對話內容",
                nowEpochMillis = 2_000_000_000_000L,
            ),
        )
        assertEquals(
            "android.app.Notification\$CallStyle",
            LineCallDiagnosticsSanitizer.summarizeExtraValue(
                "android.template",
                "android.app.Notification\$CallStyle",
                nowEpochMillis = 2_000_000_000_000L,
            ),
        )
        assertEquals(
            "2",
            LineCallDiagnosticsSanitizer.summarizeExtraValue(
                "android.callType",
                2,
                nowEpochMillis = 2_000_000_000_000L,
            ),
        )
        assertNotEquals(
            "王小明秘密對話內容",
            LineCallDiagnosticsSanitizer.summarizeExtraValue(
                "line.custom.extra",
                "王小明秘密對話內容",
                nowEpochMillis = 2_000_000_000_000L,
            ),
        )
    }

    @Test
    fun isCallCandidateDetectsBroadCallSignalsIncludingKnownPhrases() {
        val textShape = LineCallDiagnosticsSanitizer.describeTextShape("LINE通話中")
        val titleShape = LineCallDiagnosticsSanitizer.describeTextShape("哥")
        assertTrue(
            LineCallDiagnosticsSanitizer.isCallCandidate(
                channelId = "unknown_channel",
                category = null,
                template = null,
                callType = null,
                callIsVideo = null,
                isOngoing = false,
                isForegroundService = false,
                isNoClear = false,
                hasFullScreenIntent = false,
                hasHangUpIntent = false,
                hasAnswerIntent = false,
                showsChronometer = false,
                titleShape = titleShape,
                textShape = textShape,
            ),
        )
    }
}
