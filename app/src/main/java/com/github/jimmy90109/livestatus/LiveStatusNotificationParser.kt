package com.github.jimmy90109.livestatus

import java.util.Locale

object LiveStatusNotificationParser {
    private val fourDigitPin = Regex("""^\s*(\d{4})\s*$""")
    private val separatedPinDigits = Regex(
        """(?m)(?:^|\n)\s*(\d)\s*\n\s*(\d)\s*\n\s*(\d)\s*\n\s*(\d)\s*(?:\n|$)""",
    )
    private val taiwanPayRideLine = Regex("""^(.+?站)\s*(上車|下車)通知$""")
    private val taiwanTaxiPlate = Regex(
        """已替您找到車輛\s*([A-Z0-9]{2,4}-[A-Z0-9]{2,4})(?=[^\p{L}\p{N}]|$)""",
        RegexOption.IGNORE_CASE,
    )
    private val mcDonaldsReadyOrder = Regex(
        """您的訂單\s+([0-9]+)\s+已完成\s*[，,]\s*請直接至餐廳取餐(?=$|[.。!！\s])""",
    )
    private val uberEatsMeetCourierLine = Regex("""^在\S+與\s*\S+(?:\s+\S+)*\s*碰面$""")

    enum class RideEvent {
        NONE,
        ENTERED,
        EXITED,
    }

    enum class FoodpandaEvent {
        NONE,
        COURIER_ON_THE_WAY,
        COURIER_ARRIVING,
        ORDER_ENDED,
    }

    enum class McDonaldsEvent {
        NONE,
        READY_FOR_PICKUP,
    }

    enum class UberEatsEvent {
        NONE,
        ORDER_RECEIVED,
        PREPARING,
        PICKING_UP,
        ON_THE_WAY,
        ARRIVING,
        ORDER_ENDED,
    }

    enum class UberEatsLanguage {
        ENGLISH,
        TRADITIONAL_CHINESE,
    }

    enum class UberRideEvent {
        NONE,
        PICKUP_EN_ROUTE,
        PICKUP_APPROACHING,
        PICKUP_NEARBY,
        ARRIVED,
        ON_TRIP,
        TRIP_ENDED,
    }

    enum class TaiwanTaxiEvent {
        NONE,
        DRIVER_FOUND,
        VEHICLE_ARRIVED,
        TRIP_ENDED,
    }

    enum class UberRideType {
        STANDARD,
        UBER_TAXI,
    }

    enum class UberRideLanguage {
        ENGLISH,
        TRADITIONAL_CHINESE,
    }

    enum class PikminEvent {
        NONE,
        FLOWER_PLANTING,
    }

    enum class PikminLanguage {
        CHINESE,
        ENGLISH,
        JAPANESE,
    }

    data class PikminUpdate(
        val event: PikminEvent,
        val language: PikminLanguage = PikminLanguage.CHINESE,
    )

    data class UberEatsUpdate(
        val event: UberEatsEvent,
        val pin: String?,
        val language: UberEatsLanguage = UberEatsLanguage.TRADITIONAL_CHINESE,
    )

    data class TaiwanPayRideUpdate(
        val event: RideEvent,
        val stationName: String? = null,
    )

    data class TaiwanTaxiUpdate(
        val event: TaiwanTaxiEvent,
        val plate: String? = null,
    )

    data class McDonaldsUpdate(
        val event: McDonaldsEvent,
        val orderNumber: String? = null,
    )

    data class UberRideUpdate(
        val event: UberRideEvent,
        val rideType: UberRideType = UberRideType.STANDARD,
        val language: UberRideLanguage = UberRideLanguage.ENGLISH,
        val title: String? = null,
        val officialText: String? = null,
        val pickupEtaMinutes: Int? = null,
        val pickupPoint: String? = null,
        val dropoffPoint: String? = null,
        val plate: String? = null,
        val vehicle: String? = null,
        val pin: String? = null,
    )

    @JvmStatic
    fun parse(notificationText: String?): RideEvent {
        if (notificationText == null) return RideEvent.NONE

        val normalized = notificationText.lowercase(Locale.ROOT)
        if (!normalized.contains("乘車碼交易")) return RideEvent.NONE
        if (normalized.contains("出站交易已完成")) return RideEvent.EXITED
        if (normalized.contains("尚未出站")) return RideEvent.ENTERED
        return RideEvent.NONE
    }

    @JvmStatic
    fun parseTaiwanPay(vararg notificationTexts: String?): TaiwanPayRideUpdate {
        val matches = notificationTexts
            .asSequence()
            .filterNotNull()
            .flatMap { text -> text.lineSequence() }
            .map { line -> line.trim() }
            .filter { line -> line.isNotEmpty() }
            .mapNotNull { line -> taiwanPayRideLine.matchEntire(line) }
            .toList()

        val match = matches.firstOrNull { it.groupValues[2] == "下車" }
            ?: matches.firstOrNull { it.groupValues[2] == "上車" }
            ?: return TaiwanPayRideUpdate(RideEvent.NONE)
        return TaiwanPayRideUpdate(
            event = if (match.groupValues[2] == "下車") RideEvent.EXITED else RideEvent.ENTERED,
            stationName = match.groupValues[1].trim(),
        )
    }

    @JvmStatic
    fun parseTaiwanTaxi(
        notificationTitle: String?,
        notificationContentText: String?,
        notificationText: String?,
    ): TaiwanTaxiUpdate {
        val titleLines = notificationTitle.cleanLines().ifEmpty {
            notificationText.cleanLines()
        }
        val event = when {
            TAIWAN_TAXI_TRIP_ENDED_TITLE in titleLines -> TaiwanTaxiEvent.TRIP_ENDED
            TAIWAN_TAXI_VEHICLE_ARRIVED_TITLE in titleLines -> TaiwanTaxiEvent.VEHICLE_ARRIVED
            TAIWAN_TAXI_DRIVER_FOUND_TITLE in titleLines -> TaiwanTaxiEvent.DRIVER_FOUND
            else -> TaiwanTaxiEvent.NONE
        }
        if (event == TaiwanTaxiEvent.TRIP_ENDED || event == TaiwanTaxiEvent.NONE) {
            return TaiwanTaxiUpdate(event)
        }

        val plate = sequenceOf(notificationContentText, notificationText)
            .filterNotNull()
            .mapNotNull { text -> taiwanTaxiPlate.find(text)?.groupValues?.getOrNull(1) }
            .firstOrNull()
            ?.uppercase(Locale.ROOT)
        return TaiwanTaxiUpdate(event = event, plate = plate)
    }

    @JvmStatic
    fun parseFoodpanda(notificationText: String?): FoodpandaEvent {
        if (notificationText == null) return FoodpandaEvent.NONE

        val normalized = notificationText.lowercase(Locale.ROOT)
        return when {
            normalized.contains("外送夥伴即將抵達") -> FoodpandaEvent.COURIER_ARRIVING
            normalized.contains("外送夥伴在路上") -> FoodpandaEvent.COURIER_ON_THE_WAY
            normalized.contains("已送達") ||
                normalized.contains("訂單完成") ||
                normalized.contains("已取消") ||
                normalized.contains("訂單取消") -> FoodpandaEvent.ORDER_ENDED
            else -> FoodpandaEvent.NONE
        }
    }

    @JvmStatic
    fun parseMcDonalds(
        notificationTitle: String?,
        notificationContentText: String?,
        notificationText: String? = null,
    ): McDonaldsUpdate {
        val titleMatches = sequenceOf(notificationTitle, notificationText)
            .filterNotNull()
            .flatMap { it.lineSequence() }
            .map { it.normalizeMcDonaldsText() }
            .any { it == MCDONALDS_READY_TITLE }
        if (!titleMatches) return McDonaldsUpdate(McDonaldsEvent.NONE)

        val orderNumber = sequenceOf(notificationContentText, notificationText)
            .filterNotNull()
            .map { it.normalizeMcDonaldsText() }
            .mapNotNull { text -> mcDonaldsReadyOrder.find(text)?.groupValues?.getOrNull(1) }
            .firstOrNull()
            ?: return McDonaldsUpdate(McDonaldsEvent.NONE)
        return McDonaldsUpdate(
            event = McDonaldsEvent.READY_FOR_PICKUP,
            orderNumber = orderNumber,
        )
    }

    private fun String.normalizeMcDonaldsText(): String = buildString {
        var pendingSpace = false
        this@normalizeMcDonaldsText.codePoints().forEach { codePoint ->
            when {
                Character.getType(codePoint) == Character.FORMAT.toInt() -> Unit
                Character.isWhitespace(codePoint) || Character.isSpaceChar(codePoint) -> {
                    if (isNotEmpty()) pendingSpace = true
                }
                else -> {
                    if (pendingSpace) append(' ')
                    appendCodePoint(codePoint)
                    pendingSpace = false
                }
            }
        }
    }

    @JvmStatic
    fun parseUberEats(
        notificationText: String?,
        shortCriticalText: String?,
    ): UberEatsUpdate {
        val normalized = notificationText?.lowercase(Locale.ROOT).orEmpty()
        val lines = normalized.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        val (event, language) = when {
            normalized.contains("訂單已送達") ||
                normalized.contains("已送達") ||
                normalized.contains("訂單已取消") ||
                normalized.contains("已取消") ||
                normalized.contains("訂單取消") ->
                UberEatsEvent.ORDER_ENDED to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any { it == "order delivered" || it.startsWith("order delivered at ") } ->
                UberEatsEvent.ORDER_ENDED to UberEatsLanguage.ENGLISH
            normalized.contains("快到了") ||
                normalized.contains("即將抵達") ||
                lines.any { uberEatsMeetCourierLine.matches(it) } ->
                UberEatsEvent.ARRIVING to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any {
                it == "almost here!" || it.endsWith(" will drop off your order soon")
            } ->
                UberEatsEvent.ARRIVING to UberEatsLanguage.ENGLISH
            normalized.contains("正前往您所在位置") ||
                normalized.contains("正在前往您所在位置") ->
                UberEatsEvent.ON_THE_WAY to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any { it == "heading your way" || it == "on the way" } ->
                UberEatsEvent.ON_THE_WAY to UberEatsLanguage.ENGLISH
            lines.any { it == "正在途中" } ->
                UberEatsEvent.ON_THE_WAY to UberEatsLanguage.TRADITIONAL_CHINESE
            normalized.contains("正在取餐") ||
                lines.any { it == "正前往領取訂單" || it.endsWith("正在領取您的訂單") } ->
                UberEatsEvent.PICKING_UP to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any {
                it == "picking up your order" || it.endsWith(" is picking up your order")
            } ->
                UberEatsEvent.PICKING_UP to UberEatsLanguage.ENGLISH
            normalized.contains("正在準備訂單") ||
                normalized.contains("準備訂單") ->
                UberEatsEvent.PREPARING to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any { it == "preparing your order" } ->
                UberEatsEvent.PREPARING to UberEatsLanguage.ENGLISH
            normalized.contains("訂單已收到") ||
                normalized.contains("已收到您的訂單") ->
                UberEatsEvent.ORDER_RECEIVED to UberEatsLanguage.TRADITIONAL_CHINESE
            lines.any { it == "order received" } ->
                UberEatsEvent.ORDER_RECEIVED to UberEatsLanguage.ENGLISH
            else -> UberEatsEvent.NONE to UberEatsLanguage.TRADITIONAL_CHINESE
        }

        return UberEatsUpdate(
            event = event,
            pin = exactPin(shortCriticalText) ?: separatedPin(notificationText),
            language = language,
        )
    }

    @JvmStatic
    fun parseUberRide(
        notificationText: String?,
        shortCriticalText: String?,
        notificationTitle: String? = null,
        notificationContentText: String? = null,
    ): UberRideUpdate {
        val lines = notificationText.cleanLines()
        val normalized = lines.joinToString("\n").lowercase(Locale.ROOT)
        val taxiTitle = notificationTitle.cleanText()
            ?: lines.firstOrNull { it in UBER_TAXI_TITLES }
        val taxiContent = notificationContentText.cleanText()
            ?: lines.firstOrNull { line ->
                UBER_TAXI_CONTENT_MARKERS.any(line::contains)
            }

        if (taxiTitle == UBER_TAXI_TRIP_ENDED_TITLE) {
            return UberRideUpdate(
                event = UberRideEvent.TRIP_ENDED,
                rideType = UberRideType.UBER_TAXI,
                language = UberRideLanguage.TRADITIONAL_CHINESE,
                title = taxiTitle,
                officialText = notificationContentText.cleanText(),
            )
        }

        if (normalized.contains("rate your trip")) {
            return UberRideUpdate(event = UberRideEvent.TRIP_ENDED)
        }

        parseUberTaxi(taxiTitle, taxiContent, shortCriticalText, notificationText)?.let {
            return it
        }

        val title = lines.firstOrNull { line ->
            line.contains(Regex("""(?i)\bpick up in \d+\s*min\b""")) ||
                UBER_RIDE_ZH_PICKUP_ETA.containsMatchIn(line) ||
                line.contains(Regex("""(?i)\bdropoff at \d{1,2}:\d{2}\s*(?:AM|PM)?\b""")) ||
                UBER_RIDE_ZH_DROPOFF_TITLE.containsMatchIn(line) ||
                line.contains(Regex("""(?i)\barrived\b""")) ||
                UBER_RIDE_ZH_PICKUP_NEARBY.containsMatchIn(line) ||
                UBER_RIDE_ZH_ARRIVED.containsMatchIn(line)
        }
        val pickupPoint = lines.firstLineStartingWith("Meet at ")
            ?: lines.firstNotNullOfOrNull { line ->
                UBER_RIDE_ZH_PICKUP_POINT.matchEntire(line)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        val dropoffPoint = lines.firstTextAfter("Heading to ")
            ?: lines.firstNotNullOfOrNull { line ->
                UBER_RIDE_ZH_DROPOFF_POINT.matchEntire(line)
                    ?.groupValues
                    ?.getOrNull(1)
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            }
        val vehicleDetails = parseVehicleDetails(lines)
        val pin = exactPin(shortCriticalText) ?: separatedPin(notificationText)
        val hasPickupEta = title?.let {
            it.contains(Regex("""(?i)\bpick up in \d+\s*min\b""")) ||
                UBER_RIDE_ZH_PICKUP_ETA.containsMatchIn(it)
        } == true
        val pickupMinutes = title.pickupMinutes()
        val language = if (
            lines.any { line ->
                UBER_RIDE_ZH_PICKUP_ETA.containsMatchIn(line) ||
                    UBER_RIDE_ZH_PICKUP_NEARBY.containsMatchIn(line) ||
                    UBER_RIDE_ZH_ARRIVED.containsMatchIn(line) ||
                    UBER_RIDE_ZH_DROPOFF_TITLE.containsMatchIn(line) ||
                    UBER_RIDE_ZH_DROPOFF_POINT.containsMatchIn(line)
            }
        ) {
            UberRideLanguage.TRADITIONAL_CHINESE
        } else {
            UberRideLanguage.ENGLISH
        }

        val event = when {
            title?.contains(Regex("""(?i)\bdropoff at\b""")) == true ||
                title?.let(UBER_RIDE_ZH_DROPOFF_TITLE::containsMatchIn) == true ||
                dropoffPoint != null -> UberRideEvent.ON_TRIP
            title?.contains(Regex("""(?i)\barrived\b""")) == true ||
                title?.let(UBER_RIDE_ZH_ARRIVED::containsMatchIn) == true ->
                UberRideEvent.ARRIVED
            title?.let(UBER_RIDE_ZH_PICKUP_NEARBY::containsMatchIn) == true ->
                UberRideEvent.PICKUP_NEARBY
            hasPickupEta &&
                pickupMinutes != null &&
                pickupMinutes <= UBER_RIDE_NEARBY_MINUTES &&
                (vehicleDetails != null || pin != null) -> UberRideEvent.PICKUP_NEARBY
            hasPickupEta && pickupPoint != null -> UberRideEvent.PICKUP_EN_ROUTE
            else -> UberRideEvent.NONE
        }

        return UberRideUpdate(
            event = event,
            language = language,
            title = title,
            pickupEtaMinutes = pickupMinutes,
            pickupPoint = pickupPoint,
            dropoffPoint = dropoffPoint,
            plate = vehicleDetails?.first,
            vehicle = vehicleDetails?.second,
            pin = pin,
        )
    }

    private fun parseUberTaxi(
        title: String?,
        contentText: String?,
        shortCriticalText: String?,
        notificationText: String?,
    ): UberRideUpdate? {
        val event = when {
            title == UBER_TAXI_PICKUP_NEARBY_TITLE -> UberRideEvent.PICKUP_NEARBY
            title == UBER_TAXI_PICKUP_APPROACHING_TITLE &&
                contentText?.contains(UBER_TAXI_MEETING_TEXT) == true ->
                UberRideEvent.PICKUP_APPROACHING
            title == UBER_TAXI_PICKUP_EN_ROUTE_TITLE &&
                UBER_TAXI_ETA.find(contentText.orEmpty()) != null ->
                UberRideEvent.PICKUP_EN_ROUTE
            else -> return null
        }
        val etaMinutes = UBER_TAXI_ETA.find(contentText.orEmpty())
            ?.groupValues
            ?.getOrNull(1)
            ?.toIntOrNull()
        val vehicleDetails = UBER_TAXI_VEHICLE.find(contentText.orEmpty())?.let { match ->
            match.groupValues[2] to match.groupValues[1].trim()
        }

        return UberRideUpdate(
            event = event,
            rideType = UberRideType.UBER_TAXI,
            language = UberRideLanguage.TRADITIONAL_CHINESE,
            title = title,
            officialText = contentText,
            pickupEtaMinutes = etaMinutes,
            plate = vehicleDetails?.first,
            vehicle = vehicleDetails?.second,
            pin = exactPin(shortCriticalText) ?: separatedPin(notificationText),
        )
    }

    @JvmStatic
    fun parsePikminBloom(notificationText: String?): PikminUpdate {
        if (notificationText == null) return PikminUpdate(PikminEvent.NONE)

        val normalized = notificationText.lowercase(Locale.ROOT)
        return when {
            normalized.contains("花植えが終了しました") ->
                PikminUpdate(PikminEvent.NONE, PikminLanguage.JAPANESE)
            normalized.contains("バックグラウンドで花を植えています") ->
                PikminUpdate(PikminEvent.FLOWER_PLANTING, PikminLanguage.JAPANESE)
            normalized.contains("正在背景執行時種花") ||
                normalized.contains("正在背景执行时种花") ->
                PikminUpdate(PikminEvent.FLOWER_PLANTING)
            normalized.contains("planting flowers in the background") ->
                PikminUpdate(PikminEvent.FLOWER_PLANTING, PikminLanguage.ENGLISH)
            else -> PikminUpdate(PikminEvent.NONE)
        }
    }

    private fun exactPin(value: String?): String? =
        value?.let { fourDigitPin.matchEntire(it)?.groupValues?.get(1) }

    private fun separatedPin(value: String?): String? =
        value?.let { text ->
            separatedPinDigits.find(text)?.destructured?.let { (first, second, third, fourth) ->
                first + second + third + fourth
            }
        }

    private fun String?.cleanLines(): List<String> =
        orEmpty()
            .lineSequence()
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.isNotEmpty() }
            .toList()

    private fun String?.cleanText(): String? =
        this?.replace(Regex("""\s+"""), " ")?.trim()?.takeIf { it.isNotEmpty() }

    private fun List<String>.firstTextAfter(prefix: String): String? =
        firstNotNullOfOrNull { line ->
            line.substringAfter(prefix, missingDelimiterValue = "")
                .trim()
                .takeIf { it.isNotEmpty() }
        }

    private fun List<String>.firstLineStartingWith(prefix: String): String? =
        firstOrNull { line ->
            line.startsWith(prefix) && line.length > prefix.length
        }

    private fun parseVehicleDetails(line: String): Pair<String, String>? {
        val parts = line.split("·").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 2) return null
        val plate = parts.first()
        val vehicle = parts.drop(1).joinToString(" · ")
        val looksLikePlate = plate.any { it.isLetter() } && plate.any { it.isDigit() }
        return if (looksLikePlate && vehicle.any { it.isLetter() }) plate to vehicle else null
    }

    private fun parseVehicleDetails(lines: List<String>): Pair<String, String>? =
        lines.firstNotNullOfOrNull(::parseVehicleDetails)
            ?: lines.zipWithNext().firstNotNullOfOrNull { (plate, vehicle) ->
                val looksLikePlate = plate.matches(Regex("""[\p{L}\p{N}-]{4,10}""")) &&
                    plate.any { it.isLetter() } &&
                    plate.any { it.isDigit() }
                if (looksLikePlate && vehicle.any { it.isLetter() }) {
                    plate to vehicle
                } else {
                    null
                }
            }

    private fun String?.pickupMinutes(): Int? =
        this?.let {
            (
                Regex("""(?i)\bpick up in (\d+)\s*min\b""").find(it)
                    ?: UBER_RIDE_ZH_PICKUP_ETA.find(it)
                )
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
        }

    private const val UBER_RIDE_NEARBY_MINUTES = 2
    private const val TAIWAN_TAXI_DRIVER_FOUND_TITLE = "已找到司機"
    private const val TAIWAN_TAXI_VEHICLE_ARRIVED_TITLE = "車輛已抵達"
    private const val TAIWAN_TAXI_TRIP_ENDED_TITLE = "行程已完成"
    private const val MCDONALDS_READY_TITLE = "訂單準備就緒"
    private val UBER_RIDE_ZH_PICKUP_ETA = Regex("""(\d+)\s*分鐘內上車""")
    private val UBER_RIDE_ZH_PICKUP_POINT = Regex("""^在\s*(.+?)\s*碰面$""")
    private val UBER_RIDE_ZH_PICKUP_NEARBY = Regex("""\S+\s*即將抵達$""")
    private val UBER_RIDE_ZH_ARRIVED = Regex("""\S+\s*已抵達$""")
    private val UBER_RIDE_ZH_DROPOFF_TITLE =
        Regex("""^下車地點\s*[:：]\s*\d{1,2}:\d{2}\s*(?:AM|PM)?$""", RegexOption.IGNORE_CASE)
    private val UBER_RIDE_ZH_DROPOFF_POINT = Regex("""^正在前往\s*[:：]\s*(.+)$""")
    private const val UBER_TAXI_PICKUP_EN_ROUTE_TITLE = "職業駕駛正在途中"
    private const val UBER_TAXI_PICKUP_APPROACHING_TITLE = "職業駕駛在幾分鐘後就會抵達"
    private const val UBER_TAXI_PICKUP_NEARBY_TITLE = "職業駕駛即將抵達"
    private const val UBER_TAXI_TRIP_ENDED_TITLE = "為您的行程評分"
    private const val UBER_TAXI_MEETING_TEXT = "請準備好與職業駕駛碰面"
    private val UBER_TAXI_TITLES = setOf(
        UBER_TAXI_PICKUP_EN_ROUTE_TITLE,
        UBER_TAXI_PICKUP_APPROACHING_TITLE,
        UBER_TAXI_PICKUP_NEARBY_TITLE,
        UBER_TAXI_TRIP_ENDED_TITLE,
    )
    private val UBER_TAXI_CONTENT_MARKERS = listOf(
        "分鐘內抵達",
        UBER_TAXI_MEETING_TEXT,
        "駕駛車款為",
    )
    private val UBER_TAXI_ETA = Regex("""將在\s*(\d+)\s*分鐘內抵達""")
    private val UBER_TAXI_VEHICLE = Regex(
        """駕駛車款為\s*(.+?)\s*[（(]\s*([\p{L}\p{N}-]+)\s*[）)]""",
    )
}
