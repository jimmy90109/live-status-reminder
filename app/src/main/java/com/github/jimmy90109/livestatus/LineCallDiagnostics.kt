package com.github.jimmy90109.livestatus

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class LineCallTextShape(
    val present: Boolean,
    val length: Int,
    val lineCount: Int,
    val hasDigits: Boolean,
    val hasTimePattern: Boolean,
    val knownPhrase: String,
) {
    fun toCompactString(): String =
        if (!present) {
            "empty"
        } else {
            buildString {
                append("len=").append(length)
                append(",lines=").append(lineCount)
                append(",digits=").append(hasDigits)
                append(",time=").append(hasTimePattern)
                if (knownPhrase != "NONE") append(",phrase=").append(knownPhrase)
            }
        }
}

internal data class LineCallActionSummary(
    val index: Int,
    val knownLabel: String,
    val semanticAction: Int,
    val hasIntent: Boolean,
    val matchesHangUpIntent: Boolean,
    val hasRemoteInput: Boolean,
    val isAuthenticationRequired: Boolean,
    val isContextual: Boolean,
) {
    fun toCompactString(): String =
        "#$index label=$knownLabel sem=$semanticAction intent=$hasIntent " +
            "hangUp=$matchesHangUpIntent remoteInput=$hasRemoteInput " +
            "authReq=$isAuthenticationRequired ctx=$isContextual"
}

internal data class LineCallEnvironmentSnapshot(
    val capturedAt: String,
    val appVersionName: String,
    val appVersionCode: Long,
    val buildType: String,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val device: String,
    val product: String,
    val androidRelease: String,
    val sdkInt: Int,
    val systemDisplay: String,
    val buildId: String,
    val buildIncremental: String,
    val securityPatch: String,
    val hardware: String,
    val socModel: String,
    val lineInstalled: Boolean,
    val lineVersionName: String,
    val lineVersionCode: Long?,
    val notificationAccessEnabled: Boolean,
    val listenerConnected: Boolean,
    val appNotificationsEnabled: Boolean,
    val canPostPromotedNotifications: Boolean,
    val lineCallChannelExists: Boolean,
    val lineCallChannelImportance: Int?,
    val lineCallSwitchEnabled: Boolean,
    val lineCallDeviceSupported: Boolean,
    val lineCallShouldMirror: Boolean,
    val hyperIslandShouldRender: Boolean,
    val ownActiveLineNotificationPresent: Boolean,
    val ownActiveLineNotificationPromoted: Boolean?,
    val ownActiveLineNotificationHasFocusParam: Boolean?,
) {
    fun toReportSection(): String = buildString {
        appendLine("[environment]")
        appendLine("capturedAt=$capturedAt")
        appendLine("appVersion=$appVersionName ($appVersionCode) buildType=$buildType")
        appendLine("manufacturer=$manufacturer brand=$brand model=$model device=$device product=$product")
        appendLine("android=$androidRelease sdk=$sdkInt display=$systemDisplay id=$buildId inc=$buildIncremental")
        appendLine("securityPatch=$securityPatch hardware=$hardware soc=$socModel")
        appendLine("lineInstalled=$lineInstalled lineVersion=$lineVersionName (${lineVersionCode ?: -1})")
        appendLine("notificationAccessEnabled=$notificationAccessEnabled listenerConnected=$listenerConnected")
        appendLine("appNotificationsEnabled=$appNotificationsEnabled canPostPromoted=$canPostPromotedNotifications")
        appendLine("lineCallChannelExists=$lineCallChannelExists importance=${lineCallChannelImportance ?: -1}")
        appendLine("lineCallSwitchEnabled=$lineCallSwitchEnabled deviceSupported=$lineCallDeviceSupported shouldMirror=$lineCallShouldMirror")
        appendLine("hyperIslandShouldRender=$hyperIslandShouldRender")
        appendLine(
            "ownActiveLineNotification=$ownActiveLineNotificationPresent " +
                "promoted=${ownActiveLineNotificationPromoted ?: "n/a"} " +
                "hasFocusParam=${ownActiveLineNotificationHasFocusParam ?: "n/a"}",
        )
    }
}

internal data class LineCallDiagnosticEntry(
    val id: Long,
    val capturedAt: String,
    val lifecycle: String,
    val isCallCandidate: Boolean,
    val summary: String,
    val fields: Map<String, String>,
) {
    fun toReportBlock(index: Int): String = buildString {
        appendLine("--- event ${index + 1} [$lifecycle]${if (isCallCandidate) " [CALL_CANDIDATE]" else ""} ---")
        appendLine("capturedAt=$capturedAt")
        appendLine("summary=$summary")
        fields.forEach { (key, value) ->
            append(key).append('=').appendLine(value.replace("\r", "\\r").replace("\n", "\\n"))
        }
    }
}

internal object LineCallDiagnosticsSanitizer {
    private val longHexOrToken = Regex("""(?i)\b[ucr]?[0-9a-f]{16,}\b""")
    private val longDigits = Regex("""\d{10,}""")
    private val timePattern = Regex("""\b\d{1,2}:\d{2}(:\d{2})?\b""")
    private val interestingExtraKeyPattern = Regex(
        """(?i)(miui|xiaomi|hyper|focus|island|call|voip|line|promoted|live|ongoing|chrono|template|progress|badge|style|person)""",
    )

    fun shortHash(value: String?): String {
        if (value.isNullOrBlank()) return "empty"
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        val hex = digest.take(4).joinToString("") { "%02x".format(Locale.ROOT, it) }
        return "h:$hex"
    }

    fun sanitizeChannelId(channelId: String?): String {
        if (channelId.isNullOrBlank()) return ""
        return channelId
            .replace(longHexOrToken, "<redacted>")
            .replace(longDigits, "<redacted>")
    }

    fun describeTextShape(text: CharSequence?): LineCallTextShape {
        val raw = text?.toString()
        if (raw.isNullOrEmpty()) {
            return LineCallTextShape(
                present = false,
                length = 0,
                lineCount = 0,
                hasDigits = false,
                hasTimePattern = false,
                knownPhrase = "NONE",
            )
        }
        val normalized = raw.replace(Regex("""\s+"""), " ").trim()
        return LineCallTextShape(
            present = normalized.isNotEmpty(),
            length = normalized.length,
            lineCount = raw.lines().size,
            hasDigits = normalized.any(Char::isDigit),
            hasTimePattern = timePattern.containsMatchIn(normalized),
            knownPhrase = detectKnownCallPhrase(normalized),
        )
    }

    internal fun detectKnownCallPhrase(normalized: String): String {
        if (normalized.isEmpty()) return "NONE"
        val lower = normalized.lowercase(Locale.ROOT)
        return when {
            lower == "line通話中" || lower == "line 通話中" || lower == "通話中" ||
                lower == "ongoing call" || lower == "in a call" || lower == "on a call" ||
                lower == "通話しています" || lower == "통화 중" -> "LINE_CALL_ONGOING"
            lower.contains("群組通話") || lower.contains("group call") ||
                lower.contains("グループ通話") || lower.contains("그룹 통화") -> "GROUP_CALL"
            lower.contains("視訊通話") || lower.contains("视频通话") ||
                lower.contains("video call") || lower.contains("ビデオ通話") -> "VIDEO_CALL"
            lower.contains("語音通話") || lower.contains("语音通话") ||
                lower.contains("voice call") || lower.contains("音声通話") -> "VOICE_CALL"
            lower.contains("來電") || lower.contains("来电") ||
                lower.contains("incoming call") || lower.contains("着信") -> "INCOMING_CALL"
            lower.contains("未接來電") || lower.contains("missed call") -> "MISSED_CALL"
            lower.contains("通話結束") || lower.contains("已結束通話") ||
                lower.contains("call ended") -> "CALL_ENDED"
            else -> "NONE"
        }
    }

    fun classifyActionLabel(title: CharSequence?): String {
        val raw = title?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) return "empty"
        val lower = raw.lowercase(Locale.ROOT)
        return when {
            lower in setOf("hang up", "end call", "end", "掛斷", "挂断", "結束通話", "结束通话", "通話終了", "終了") -> "hang_up"
            lower in setOf("mute", "靜音", "静音", "ミュート") -> "mute"
            lower in setOf("unmute", "取消靜音", "取消静音") -> "unmute"
            lower in setOf("speaker", "擴音", "免提", "スピーカー") -> "speaker"
            lower in setOf("answer", "accept", "接聽", "接听", "応答") -> "answer"
            lower in setOf("decline", "reject", "拒接", "拒絕", "拒绝", "拒否") -> "decline"
            lower in setOf("video", "視訊", "视频") -> "video"
            lower in setOf("reply", "回覆", "回复", "返信") -> "reply"
            lower in setOf("mark as read", "標示為已讀", "标为已读", "既読") -> "mark_read"
            else -> "other(len=${raw.length})"
        }
    }

    fun isCallCandidate(
        channelId: String?,
        category: String?,
        template: String?,
        callType: Int?,
        callIsVideo: Boolean?,
        isOngoing: Boolean,
        isForegroundService: Boolean,
        isNoClear: Boolean,
        hasFullScreenIntent: Boolean,
        hasHangUpIntent: Boolean,
        hasAnswerIntent: Boolean,
        showsChronometer: Boolean,
        titleShape: LineCallTextShape,
        textShape: LineCallTextShape,
    ): Boolean {
        val lowerChannel = channelId?.lowercase(Locale.ROOT).orEmpty()
        return lowerChannel.contains("voip") ||
            lowerChannel.contains("call") ||
            lowerChannel.contains("ring") ||
            category == Notification.CATEGORY_CALL ||
            template?.contains("CallStyle", ignoreCase = true) == true ||
            callType != null ||
            callIsVideo != null ||
            isOngoing ||
            isForegroundService ||
            isNoClear ||
            hasFullScreenIntent ||
            hasHangUpIntent ||
            hasAnswerIntent ||
            showsChronometer ||
            titleShape.knownPhrase != "NONE" ||
            textShape.knownPhrase != "NONE"
    }

    fun summarizeExtraValue(key: String, value: Any?, nowEpochMillis: Long): String {
        if (value == null) return "null"
        if (key == Notification.EXTRA_TEMPLATE) return value.toString()
        if (key == "android.callType" || key == "android.callIsVideo" ||
            key == Notification.EXTRA_SHOW_CHRONOMETER ||
            key == Notification.EXTRA_CHRONOMETER_COUNT_DOWN ||
            key == Notification.EXTRA_SHOW_WHEN ||
            key == Notification.EXTRA_COLORIZED ||
            key == Notification.EXTRA_PROGRESS ||
            key == Notification.EXTRA_PROGRESS_MAX ||
            key == Notification.EXTRA_PROGRESS_INDETERMINATE ||
            key == Notification.EXTRA_IS_GROUP_CONVERSATION ||
            key == "android.requestPromotedOngoing"
        ) {
            return value.toString()
        }
        if (key == "android.callPerson" && value is Person) {
            return "Person(hasKey=${!value.key.isNullOrEmpty()},bot=${value.isBot},important=${value.isImportant})"
        }
        if (key == Notification.EXTRA_MESSAGES && value is Array<*>) {
            return "Array(count=${value.size})"
        }
        if (key == XiaomiHyperIslandRenderer.FOCUS_PARAM_EXTRA && value is CharSequence) {
            val topKeys = runCatching {
                JSONObject(value.toString()).keys().asSequence().toList().sorted().joinToString(",")
            }.getOrNull()
            return if (topKeys != null) {
                "Json(len=${value.length},keys=[$topKeys])"
            } else {
                "CharSeq(len=${value.length})"
            }
        }
        return when (value) {
            is Boolean -> value.toString()
            is Int -> value.toString()
            is Long -> if (value > 1_000_000_000_000L) {
                "epochDeltaMs=${nowEpochMillis - value}"
            } else {
                value.toString()
            }
            is Float, is Double -> value.toString()
            is CharSequence -> "CharSeq(len=${value.length})"
            is PendingIntent -> "PendingIntent(present)"
            is Bundle -> "Bundle(keys=[${value.keySet().sorted().joinToString(",")}])"
            is Array<*> -> "Array(count=${value.size})"
            else -> value.javaClass.simpleName
        }
    }

    fun isInterestingExtraKey(key: String): Boolean = interestingExtraKeyPattern.containsMatchIn(key)
}

internal object LineCallDiagnosticsStore {
    private const val MAX_ITEMS = 40
    private val timeFormatter = SimpleDateFormat("MM/dd HH:mm:ss.SSS", Locale.TAIWAN)
    private var nextEntryId = 1L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected

    private val _entries = MutableStateFlow<List<LineCallDiagnosticEntry>>(emptyList())
    val entries: StateFlow<List<LineCallDiagnosticEntry>> = _entries

    @Volatile
    private var activeNotificationsProvider: (() -> Array<out StatusBarNotification>?)? = null

    fun setRecording(enabled: Boolean) {
        _isRecording.value = enabled
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
        if (!connected) {
            activeNotificationsProvider = null
        }
    }

    fun registerActiveNotificationsProvider(provider: (() -> Array<out StatusBarNotification>?)?) {
        activeNotificationsProvider = provider
    }

    fun clear() {
        _entries.value = emptyList()
    }

    fun captureEnvironment(context: Context): LineCallEnvironmentSnapshot {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val packageManager = context.packageManager
        val linePackageInfo = runCatching {
            packageManager.getPackageInfo(LineCallNotificationParser.PACKAGE_NAME, 0)
        }.getOrNull()
        val ownPackageInfo = runCatching {
            packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val lineChannel = runCatching {
            notificationManager.getNotificationChannel(LiveStatusReminder.LINE_CALL_CHANNEL_ID)
        }.getOrNull()
        val ownActiveLine = runCatching {
            notificationManager.activeNotifications.firstOrNull {
                it.id == LiveStatusReminder.LINE_CALL_NOTIFICATION_ID
            }
        }.getOrNull()
        val lineInstalled = linePackageInfo != null
        val lineSwitchEnabled = AppReminderPreferences.App.LINE_CALL.isEnabled(context, lineInstalled)
        val deviceSupported = LineCallPolicy.supportsDevice(
            Build.MANUFACTURER,
            Build.BRAND,
            BuildConfig.DEBUG,
        )
        val shouldMirror = LineCallPolicy.shouldMirror(
            Build.MANUFACTURER,
            Build.BRAND,
            lineSwitchEnabled,
            BuildConfig.DEBUG,
        )
        return LineCallEnvironmentSnapshot(
            capturedAt = formatNow(),
            appVersionName = ownPackageInfo?.versionName.orEmpty(),
            appVersionCode = ownPackageInfo?.longVersionCode ?: 0L,
            buildType = BuildConfig.BUILD_TYPE,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            model = Build.MODEL.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            product = Build.PRODUCT.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            systemDisplay = Build.DISPLAY.orEmpty(),
            buildId = Build.ID.orEmpty(),
            buildIncremental = Build.VERSION.INCREMENTAL.orEmpty(),
            securityPatch = Build.VERSION.SECURITY_PATCH.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            socModel = Build.SOC_MODEL.orEmpty(),
            lineInstalled = lineInstalled,
            lineVersionName = linePackageInfo?.versionName.orEmpty(),
            lineVersionCode = linePackageInfo?.longVersionCode,
            notificationAccessEnabled = isNotificationListenerEnabled(context),
            listenerConnected = _listenerConnected.value,
            appNotificationsEnabled = runCatching {
                notificationManager.areNotificationsEnabled()
            }.getOrDefault(false),
            canPostPromotedNotifications = runCatching {
                notificationManager.canPostPromotedNotifications()
            }.getOrDefault(false),
            lineCallChannelExists = lineChannel != null,
            lineCallChannelImportance = lineChannel?.importance,
            lineCallSwitchEnabled = lineSwitchEnabled,
            lineCallDeviceSupported = deviceSupported,
            lineCallShouldMirror = shouldMirror,
            hyperIslandShouldRender = XiaomiHyperIslandRenderer.shouldRender(
                Build.MANUFACTURER,
                Build.BRAND,
            ),
            ownActiveLineNotificationPresent = ownActiveLine != null,
            ownActiveLineNotificationPromoted = ownActiveLine?.notification?.let {
                (it.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
            },
            ownActiveLineNotificationHasFocusParam = ownActiveLine?.notification?.extras?.containsKey(
                XiaomiHyperIslandRenderer.FOCUS_PARAM_EXTRA,
            ),
        )
    }

    fun captureActiveLineSnapshot(context: Context): Int {
        val provider = activeNotificationsProvider ?: return -1
        val active = runCatching { provider.invoke() }.getOrNull() ?: return -1
        val lineNotifications = active.filter {
            it.packageName == LineCallNotificationParser.PACKAGE_NAME
        }
        if (lineNotifications.isEmpty()) {
            appendEntry(
                LineCallDiagnosticEntry(
                    id = nextEntryId++,
                    capturedAt = formatNow(),
                    lifecycle = "ACTIVE_SNAPSHOT",
                    isCallCandidate = false,
                    summary = "activeLineNotifications=0 (totalActive=${active.size})",
                    fields = linkedMapOf(
                        "activeLineNotifications" to "0",
                        "totalActiveNotifications" to active.size.toString(),
                    ),
                ),
            )
            return 0
        }
        lineNotifications.forEach { sbn ->
            recordLineNotification(
                context = context,
                sbn = sbn,
                lifecycle = "ACTIVE_SNAPSHOT",
                forceRecord = true,
            )
        }
        return lineNotifications.size
    }

    @Suppress("DEPRECATION")
    fun recordLineNotification(
        context: Context,
        sbn: StatusBarNotification,
        lifecycle: String,
        removalReason: Int? = null,
        trackerDecision: String? = null,
        forceRecord: Boolean = false,
    ) {
        if (!forceRecord && !_isRecording.value) return
        val now = System.currentTimeMillis()
        val notification = sbn.notification
        val extras = notification.extras
        val flags = notification.flags
        val signals = LineCallNotificationExtractor.extractSignals(sbn)
        val diagnosis = LineCallNotificationParser.diagnose(signals)

        val titleShape = LineCallDiagnosticsSanitizer.describeTextShape(
            extras.getCharSequence(Notification.EXTRA_TITLE),
        )
        val textShape = LineCallDiagnosticsSanitizer.describeTextShape(
            extras.getCharSequence(Notification.EXTRA_TEXT),
        )
        val subTextShape = LineCallDiagnosticsSanitizer.describeTextShape(
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT),
        )
        val bigTextShape = LineCallDiagnosticsSanitizer.describeTextShape(
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
        )
        val shortCriticalShape = LineCallDiagnosticsSanitizer.describeTextShape(
            notification.shortCriticalText,
        )
        val tickerShape = LineCallDiagnosticsSanitizer.describeTextShape(notification.tickerText)

        val hangUpIntent = extras.getParcelable("android.hangUpIntent", PendingIntent::class.java)
        val hasAnswerIntent = extras.containsKey("android.answerIntent")
        val hasDeclineIntent = extras.containsKey("android.declineIntent")
        val hasHangUpIntent = hangUpIntent != null || extras.containsKey("android.hangUpIntent")
        val showsChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val chronometerCountDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)

        val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isForegroundService = (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val isNoClear = (flags and Notification.FLAG_NO_CLEAR) != 0
        val isAutoCancel = (flags and Notification.FLAG_AUTO_CANCEL) != 0
        val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isPromotedOngoing = (flags and Notification.FLAG_PROMOTED_ONGOING) != 0
        val isLocalOnly = (flags and Notification.FLAG_LOCAL_ONLY) != 0
        val isBubble = (flags and Notification.FLAG_BUBBLE) != 0
        val isInsistent = (flags and Notification.FLAG_INSISTENT) != 0
        val isOnlyAlertOnce = (flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0

        val isCallCandidate = LineCallDiagnosticsSanitizer.isCallCandidate(
            channelId = notification.channelId,
            category = notification.category,
            template = signals.template,
            callType = signals.callType,
            callIsVideo = signals.isVideo,
            isOngoing = isOngoing,
            isForegroundService = isForegroundService,
            isNoClear = isNoClear,
            hasFullScreenIntent = notification.fullScreenIntent != null,
            hasHangUpIntent = hasHangUpIntent,
            hasAnswerIntent = hasAnswerIntent,
            showsChronometer = showsChronometer,
            titleShape = titleShape,
            textShape = textShape,
        )

        val actions = notification.actions.orEmpty().mapIndexed { index, action ->
            LineCallActionSummary(
                index = index,
                knownLabel = LineCallDiagnosticsSanitizer.classifyActionLabel(action.title),
                semanticAction = action.semanticAction,
                hasIntent = action.actionIntent != null,
                matchesHangUpIntent = hangUpIntent != null && action.actionIntent == hangUpIntent,
                hasRemoteInput = !action.remoteInputs.isNullOrEmpty(),
                isAuthenticationRequired = action.isAuthenticationRequired,
                isContextual = action.isContextual,
            )
        }

        val sortedExtraKeys = extras.keySet().sorted()
        val extraKeyTypes = sortedExtraKeys.joinToString(", ") { key ->
            val typeName = extras.get(key)?.javaClass?.simpleName ?: "null"
            "$key:$typeName"
        }
        val interestingExtras = sortedExtraKeys
            .filter(LineCallDiagnosticsSanitizer::isInterestingExtraKey)
            .joinToString("; ") { key ->
                "$key=${LineCallDiagnosticsSanitizer.summarizeExtraValue(key, extras.get(key), now)}"
            }

        val recoveredStyle = runCatching {
            val packageContext = context.createPackageContext(sbn.packageName, 0)
            Notification.Builder.recoverBuilder(packageContext, notification).style?.javaClass?.name
        }.getOrNull().orEmpty()

        val whenMillis = notification.`when`
        val whenDeltaMs = if (whenMillis > 0L) sbn.postTime - whenMillis else null
        val lineSwitchEnabled = AppReminderPreferences.App.LINE_CALL.isEnabled(context)
        val shouldMirror = LineCallPolicy.shouldMirror(
            Build.MANUFACTURER,
            Build.BRAND,
            lineSwitchEnabled,
            BuildConfig.DEBUG,
        )

        val fields = linkedMapOf(
            "lifecycle" to lifecycle,
            "removalReason" to (removalReason?.toString() ?: ""),
            "isCallCandidate" to isCallCandidate.toString(),
            "id" to sbn.id.toString(),
            "keyHash" to LineCallDiagnosticsSanitizer.shortHash(sbn.key),
            "tagHash" to LineCallDiagnosticsSanitizer.shortHash(sbn.tag),
            "groupHash" to LineCallDiagnosticsSanitizer.shortHash(notification.group),
            "shortcutIdHash" to LineCallDiagnosticsSanitizer.shortHash(notification.shortcutId),
            "hasSortKey" to (!notification.sortKey.isNullOrEmpty()).toString(),
            "hasLocusId" to (notification.locusId != null).toString(),
            "hasOverrideGroupKey" to (!sbn.overrideGroupKey.isNullOrEmpty()).toString(),
            "channelId" to LineCallDiagnosticsSanitizer.sanitizeChannelId(notification.channelId),
            "category" to notification.category.orEmpty(),
            "visibility" to notification.visibility.toString(),
            "colorHex" to "0x${Integer.toHexString(notification.color)}",
            "colorized" to extras.getBoolean(Notification.EXTRA_COLORIZED, false).toString(),
            "flagsHex" to "0x${Integer.toHexString(flags)}",
            "flagsDetail" to "ongoing=$isOngoing fgSvc=$isForegroundService noClear=$isNoClear " +
                "autoCancel=$isAutoCancel groupSummary=$isGroupSummary promoted=$isPromotedOngoing " +
                "localOnly=$isLocalOnly bubble=$isBubble insistent=$isInsistent onlyAlertOnce=$isOnlyAlertOnce",
            "whenPresent" to (whenMillis > 0L).toString(),
            "whenDeltaFromPostMs" to (whenDeltaMs?.toString() ?: "n/a"),
            "showWhen" to extras.getBoolean(Notification.EXTRA_SHOW_WHEN, false).toString(),
            "showsChronometer" to showsChronometer.toString(),
            "chronometerCountDown" to chronometerCountDown.toString(),
            "template" to signals.template.orEmpty(),
            "recoveredStyle" to recoveredStyle,
            "callType" to (signals.callType?.toString() ?: "null"),
            "callIsVideo" to (signals.isVideo?.toString() ?: "null"),
            "callIntents" to "hangUp=$hasHangUpIntent answer=$hasAnswerIntent decline=$hasDeclineIntent",
            "hasCallPerson" to extras.containsKey("android.callPerson").toString(),
            "isGroupConversation" to extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false).toString(),
            "customViews" to "content=${notification.contentView != null} " +
                "big=${notification.bigContentView != null} " +
                "headsUp=${notification.headsUpContentView != null} " +
                "publicVer=${notification.publicVersion != null}",
            "intents" to "content=${notification.contentIntent != null} " +
                "delete=${notification.deleteIntent != null} " +
                "fullScreen=${notification.fullScreenIntent != null}",
            "icons" to "small=${notification.smallIcon != null} large=${notification.getLargeIcon() != null}",
            "number" to notification.number.toString(),
            "titleShape" to titleShape.toCompactString(),
            "textShape" to textShape.toCompactString(),
            "subTextShape" to subTextShape.toCompactString(),
            "bigTextShape" to bigTextShape.toCompactString(),
            "shortCriticalTextShape" to shortCriticalShape.toCompactString(),
            "tickerShape" to tickerShape.toCompactString(),
            "actionsCount" to actions.size.toString(),
            "actions" to actions.joinToString(" | ") { it.toCompactString() },
            "interestingExtras" to interestingExtras,
            "extraKeys" to extraKeyTypes,
            "shouldMirror" to shouldMirror.toString(),
            "parserMatched" to (diagnosis.update != null).toString(),
            "parserRejectReasons" to diagnosis.rejectReasons.joinToString(","),
            "trackerDecision" to trackerDecision.orEmpty(),
        )

        val summary = buildString {
            append(if (diagnosis.update != null) "MATCHED" else "REJECTED(${diagnosis.rejectReasons.joinToString(",")})")
            append(" | ch=").append(LineCallDiagnosticsSanitizer.sanitizeChannelId(notification.channelId).ifEmpty { "-" })
            append(" | cat=").append(notification.category ?: "-")
            if (textShape.knownPhrase != "NONE") append(" | ").append(textShape.knownPhrase)
        }

        appendEntry(
            LineCallDiagnosticEntry(
                id = nextEntryId++,
                capturedAt = formatNow(),
                lifecycle = lifecycle,
                isCallCandidate = isCallCandidate,
                summary = summary,
                fields = fields,
            ),
        )
    }

    fun recordMirrorAttempt(
        shouldMirror: Boolean,
        notified: Boolean,
        hasFocusParam: Boolean?,
        hasChronometer: Boolean?,
        hasHangUpAction: Boolean?,
        ownActivePresentAfterNotify: Boolean?,
        ownActivePromotedAfterNotify: Boolean?,
        errorClassName: String? = null,
    ) {
        if (!_isRecording.value) return
        val fields = linkedMapOf(
            "shouldMirror" to shouldMirror.toString(),
            "notified" to notified.toString(),
            "hasFocusParam" to (hasFocusParam?.toString() ?: "n/a"),
            "hasChronometer" to (hasChronometer?.toString() ?: "n/a"),
            "hasHangUpAction" to (hasHangUpAction?.toString() ?: "n/a"),
            "ownActivePresentAfterNotify" to (ownActivePresentAfterNotify?.toString() ?: "n/a"),
            "ownActivePromotedAfterNotify" to (ownActivePromotedAfterNotify?.toString() ?: "n/a"),
            "errorClassName" to errorClassName.orEmpty(),
        )
        val summary = when {
            errorClassName != null -> "MIRROR_ERROR($errorClassName)"
            !shouldMirror -> "MIRROR_SKIPPED(policy=false)"
            notified -> "MIRROR_NOTIFIED(focusParam=$hasFocusParam, active=$ownActivePresentAfterNotify)"
            else -> "MIRROR_NOT_SENT"
        }
        appendEntry(
            LineCallDiagnosticEntry(
                id = nextEntryId++,
                capturedAt = formatNow(),
                lifecycle = "MIRROR_RESULT",
                isCallCandidate = true,
                summary = summary,
                fields = fields,
            ),
        )
    }

    fun formatFullReport(
        environment: LineCallEnvironmentSnapshot,
        entries: List<LineCallDiagnosticEntry>,
    ): String = buildString {
        appendLine("=== LiveStatus LINE Call Diagnostics (De-identified) ===")
        append(environment.toReportSection())
        appendLine()
        appendLine("[events count=${entries.size}]")
        if (entries.isEmpty()) {
            appendLine("(no events captured)")
        } else {
            entries.forEachIndexed { index, entry ->
                append(entry.toReportBlock(index))
                if (index != entries.lastIndex) appendLine()
            }
        }
    }

    private fun appendEntry(entry: LineCallDiagnosticEntry) {
        _entries.update { current -> (listOf(entry) + current).take(MAX_ITEMS) }
    }

    private fun formatNow(): String = synchronized(timeFormatter) {
        timeFormatter.format(Date())
    }

    private fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabledListeners = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        val expected = ComponentName(
            context,
            LiveStatusNotificationListenerService::class.java,
        ).flattenToString()
        return enabledListeners.split(':').any { entry ->
            entry.equals(expected, ignoreCase = true) ||
                ComponentName.unflattenFromString(entry) == ComponentName(
                    context,
                    LiveStatusNotificationListenerService::class.java,
                )
        }
    }
}
