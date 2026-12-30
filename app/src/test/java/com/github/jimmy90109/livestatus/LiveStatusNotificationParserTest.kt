package com.github.jimmy90109.livestatus

import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.FoodpandaEvent
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.PikminEvent
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.PikminLanguage
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.RideEvent
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.UberEatsEvent
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.UberEatsLanguage
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.UberRideEvent
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.UberRideLanguage
import com.github.jimmy90109.livestatus.LiveStatusNotificationParser.UberRideType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveStatusNotificationParserTest {
    @Test
    fun entryNotificationStartsReminder() {
        assertEquals(
            RideEvent.ENTERED,
            LiveStatusNotificationParser.parse(
                "乘車碼交易\nNT$0\n商店名稱：臺北捷運\n中山國中2026-05-15 14:54:08 > [尚未出站]\n進站交易已完成",
            ),
        )
    }

    @Test
    fun exitNotificationClearsReminder() {
        assertEquals(
            RideEvent.EXITED,
            LiveStatusNotificationParser.parse(
                "乘車碼交易\nNT$25\n商店名稱：臺北捷運\n中山國中 > 西湖\n出站交易已完成，謝謝您使用iPASS MONEY。",
            ),
        )
    }

    @Test
    fun unrelatedNotificationsAreIgnored() {
        assertEquals(RideEvent.NONE, LiveStatusNotificationParser.parse("付款完成"))
        assertEquals(RideEvent.NONE, LiveStatusNotificationParser.parse("乘車碼交易"))
        assertEquals(RideEvent.NONE, LiveStatusNotificationParser.parse("尚未出站"))
        assertEquals(RideEvent.NONE, LiveStatusNotificationParser.parse(null))
    }

    @Test
    fun taiwanPayBoardingNotificationStartsReminderAndReadsStation() {
        val update = LiveStatusNotificationParser.parseTaiwanPay(
            "中山國中站 上車通知",
            "中山國中站 上車通知",
            "中山國中站 上車通知\n中山國中站 上車通知",
        )

        assertEquals(RideEvent.ENTERED, update.event)
        assertEquals("中山國中站", update.stationName)
    }

    @Test
    fun taiwanPayAlightingNotificationClearsReminderAndReadsStation() {
        val update = LiveStatusNotificationParser.parseTaiwanPay(
            "北門站 下車通知",
            "北門站 下車通知",
        )

        assertEquals(RideEvent.EXITED, update.event)
        assertEquals("北門站", update.stationName)
    }

    @Test
    fun taiwanPayAlightingTakesPriorityWhenPayloadContainsBothStates() {
        val update = LiveStatusNotificationParser.parseTaiwanPay(
            "中山國中站 上車通知\n北門站 下車通知",
        )

        assertEquals(RideEvent.EXITED, update.event)
        assertEquals("北門站", update.stationName)
    }

    @Test
    fun unrelatedTaiwanPayNotificationsAreIgnored() {
        listOf(
            null,
            "",
            "交易成功\n台北捷運\nTWD 20",
            "中山國中站",
            "上車通知",
            "中山國中站 上車通知已取消",
            "公車即將到站通知",
        ).forEach { text ->
            assertEquals(
                LiveStatusNotificationParser.TaiwanPayRideUpdate(RideEvent.NONE),
                LiveStatusNotificationParser.parseTaiwanPay(text),
            )
        }
    }

    @Test
    fun foodpandaCourierOnTheWayUpdatesReminder() {
        assertEquals(
            FoodpandaEvent.COURIER_ON_THE_WAY,
            LiveStatusNotificationParser.parseFoodpanda(
                "foodpanda\n外送夥伴在路上囉🚴，請隨時留意手機來電或訊息！",
            ),
        )
    }

    @Test
    fun foodpandaCourierArrivingUpdatesReminder() {
        assertEquals(
            FoodpandaEvent.COURIER_ARRIVING,
            LiveStatusNotificationParser.parseFoodpanda("foodpanda\n我們的外送夥伴即將抵達💪！"),
        )
    }

    @Test
    fun foodpandaEndedNotificationsClearReminder() {
        listOf(
            "foodpanda\n您的訂單已送達",
            "foodpanda\n訂單完成，祝您用餐愉快！",
            "foodpanda\n您的訂單已取消",
            "foodpanda\n訂單取消",
        ).forEach {
            assertEquals(
                FoodpandaEvent.ORDER_ENDED,
                LiveStatusNotificationParser.parseFoodpanda(it),
            )
        }
    }

    @Test
    fun unrelatedFoodpandaNotificationsAreIgnored() {
        assertEquals(
            FoodpandaEvent.NONE,
            LiveStatusNotificationParser.parseFoodpanda("foodpanda\n優惠快訊"),
        )
    }

    @Test
    fun mcDonaldsReadyNotificationReadsOrderNumber() {
        assertEquals(
            LiveStatusNotificationParser.McDonaldsUpdate(
                event = LiveStatusNotificationParser.McDonaldsEvent.READY_FOR_PICKUP,
                orderNumber = "97877",
            ),
            LiveStatusNotificationParser.parseMcDonalds(
                notificationTitle = "訂單準備就緒",
                notificationContentText = "您的訂單 97877 已完成，請直接至餐廳取餐",
            ),
        )
    }

    @Test
    fun mcDonaldsReadyNotificationAllowsWhitespaceAndEnglishComma() {
        assertEquals(
            LiveStatusNotificationParser.McDonaldsUpdate(
                event = LiveStatusNotificationParser.McDonaldsEvent.READY_FOR_PICKUP,
                orderNumber = "12345",
            ),
            LiveStatusNotificationParser.parseMcDonalds(
                notificationTitle = "  訂單準備就緒  ",
                notificationContentText = "  您的訂單\n12345 已完成,\n請直接至餐廳取餐。  ",
            ),
        )
    }

    @Test
    fun mcDonaldsReadyNotificationFallsBackToCombinedText() {
        assertEquals(
            LiveStatusNotificationParser.McDonaldsUpdate(
                event = LiveStatusNotificationParser.McDonaldsEvent.READY_FOR_PICKUP,
                orderNumber = "97167",
            ),
            LiveStatusNotificationParser.parseMcDonalds(
                notificationTitle = null,
                notificationContentText = null,
                notificationText = "McDonald's\n訂單準備就緒\n您的訂單 97167 已完成，請直接至餐廳取餐",
            ),
        )
    }

    @Test
    fun mcDonaldsReadyNotificationNormalizesUnicodeWhitespaceAndFormatCharacters() {
        listOf(
            "您的訂單\u00a097877 已完成，請直接至餐廳取餐",
            "您的訂單\u202f97877\u3000已完成，請直接至餐廳取餐",
            "您的訂單 97877 已完成，請直接至餐廳取餐\u200b",
            "您的訂單\n97877 已完成，請直接至餐廳取餐\ufeff",
        ).forEach { contentText ->
            assertEquals(
                contentText,
                LiveStatusNotificationParser.McDonaldsUpdate(
                    event = LiveStatusNotificationParser.McDonaldsEvent.READY_FOR_PICKUP,
                    orderNumber = "97877",
                ),
                LiveStatusNotificationParser.parseMcDonalds(
                    notificationTitle = "訂單\u200b準備就緒",
                    notificationContentText = contentText,
                ),
            )
        }
    }

    @Test
    fun unrelatedMcDonaldsNotificationsAreIgnored() {
        listOf(
            Triple<String?, String?, String?>(null, null, null),
            Triple("", "", ""),
            Triple("訂單準備就緒", "您的訂單已完成，請直接至餐廳取餐", null),
            Triple("訂單準備就緒", "您的訂單 ABCDE 已完成，請直接至餐廳取餐", null),
            Triple("訂單準備就緒", "您的訂單 97167 已完成", null),
            Triple("訂單準備就緒", "您的訂單 97167 已完成，請直接至餐廳取餐優惠", null),
            Triple("訂單已完成", "您的訂單 97167 已完成，請直接至餐廳取餐", null),
            Triple("優惠快訊", "訂單完成即送麥當勞點數", null),
        ).forEach { (title, content, text) ->
            assertEquals(
                LiveStatusNotificationParser.McDonaldsUpdate(
                    LiveStatusNotificationParser.McDonaldsEvent.NONE,
                ),
                LiveStatusNotificationParser.parseMcDonalds(title, content, text),
            )
        }
    }

    @Test
    fun uberEatsParsesAllFiveProgressStages() {
        mapOf(
            UberEatsEvent.ORDER_RECEIVED to listOf("訂單已收到", "已收到您的訂單"),
            UberEatsEvent.PREPARING to listOf("正在準備訂單", "準備訂單"),
            UberEatsEvent.PICKING_UP to listOf("正在取餐", "正前往領取訂單"),
            UberEatsEvent.ON_THE_WAY to listOf(
                "正前往您所在位置",
                "正在前往您所在位置",
                "正在途中",
            ),
            UberEatsEvent.ARRIVING to listOf(
                "快到了",
                "即將抵達",
                "在外面與 小明 碰面",
            ),
        ).forEach { (event, alternatives) ->
            alternatives.forEach { alternative ->
                assertUberEatsEvent(event, "Uber Eats\n$alternative")
            }
        }
    }

    @Test
    fun uberEatsParsesAllEnglishProgressStagesFromObservedPersistentPayloads() {
        mapOf(
            UberEatsEvent.ORDER_RECEIVED to
                "Order received\n0\n1\n5\n2\nArrives 12:39-1:12 PM",
            UberEatsEvent.PREPARING to
                "Preparing your order\n0\n1\n5\n2\nArrives 12:33-1:06 PM",
            UberEatsEvent.PICKING_UP to
                "Picking up your order\n0\n1\n5\n2\n" +
                "Courier · NJS-7055 • Arrives 12:33-12:42 PM\n" +
                "Courier · NJS-7055\nCrimson Uber Motorbike",
            UberEatsEvent.ON_THE_WAY to
                "Heading your way\n0\n1\n5\n2\nOn-time • Arrives at 12:37 PM\n" +
                "Courier · NJS-7055\nCrimson Uber Motorbike",
            UberEatsEvent.ARRIVING to
                "Almost here!\n0\n1\n5\n2\nOn-time • Arriving now\n" +
                "Courier · NJS-7055\nCrimson Uber Motorbike",
        ).forEach { (event, text) ->
            val update = LiveStatusNotificationParser.parseUberEats(text, "")

            assertEquals(event, update.event)
            assertEquals(UberEatsLanguage.ENGLISH, update.language)
            assertEquals("0152", update.pin)
        }
    }

    @Test
    fun uberEatsParsesEnglishCourierPickupWithoutTreatingPlateAsPin() {
        listOf(
            "紀毓 is picking up your order\n" +
                "紀毓 · EPU-8996 • Arrives 6:26-6:50 PM\n" +
                "紀毓 · EPU-8996\nBlack Gogoro S1\n",
            "  Courier Name IS PICKING UP YOUR ORDER  \n\nArrives 6:26-6:50 PM",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, "")

            assertEquals(UberEatsEvent.PICKING_UP, update.event)
            assertEquals(UberEatsLanguage.ENGLISH, update.language)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsCourierPickupDoesNotOverrideEndedOrder() {
        listOf("Order delivered", "Order delivered at 6:50 PM", "訂單已取消").forEach { ended ->
            val update = LiveStatusNotificationParser.parseUberEats(
                "Courier is picking up your order\n$ended",
                null,
            )

            assertEquals(UberEatsEvent.ORDER_ENDED, update.event)
        }
    }

    @Test
    fun uberEatsRejectsIncompleteOrUnrelatedEnglishCourierPickupText() {
        listOf(
            null,
            "   \n",
            "is picking up your order",
            "Courier is not picking up your order",
            "Courier is picking up your order tomorrow for a promotion",
            "Learn about picking up your order",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.NONE, update.event)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsParsesObservedEnglishOnTheWayWithoutTreatingPlateAsPin() {
        listOf(
            "On the way\n紀毓 · EPU-8996 • Arrives 6:22-6:30 PM\n" +
                "紀毓 · EPU-8996\nBlack Gogoro S1\n",
            "  ON THE WAY  \n\nArrives 6:22-6:30 PM",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, "")

            assertEquals(UberEatsEvent.ON_THE_WAY, update.event)
            assertEquals(UberEatsLanguage.ENGLISH, update.language)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsOnTheWayDoesNotOverrideEndedOrder() {
        listOf("Order delivered", "Order delivered at 6:30 PM", "訂單已取消").forEach { ended ->
            val update = LiveStatusNotificationParser.parseUberEats("On the way\n$ended", null)

            assertEquals(UberEatsEvent.ORDER_ENDED, update.event)
        }
    }

    @Test
    fun uberEatsDoesNotMatchOnTheWayInsideUnrelatedSentence() {
        listOf("Savings on the way", "On the way to more rewards", "Not on the way").forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.NONE, update.event)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsParsesObservedEnglishCourierArrivingWithoutTreatingPlateAsPin() {
        listOf(
            "紀毓 will drop off your order soon\nOn-time • Arriving now\n" +
                "紀毓 · EPU-8996\nBlack Gogoro S1\n",
            "  Courier Name WILL DROP OFF YOUR ORDER SOON  \n\nOn-time • Arriving now",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, "")

            assertEquals(UberEatsEvent.ARRIVING, update.event)
            assertEquals(UberEatsLanguage.ENGLISH, update.language)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsCourierArrivingDoesNotOverrideEndedOrder() {
        listOf("Order delivered", "Order delivered at 6:30 PM", "訂單已取消").forEach { ended ->
            val update = LiveStatusNotificationParser.parseUberEats(
                "Courier will drop off your order soon\n$ended",
                null,
            )

            assertEquals(UberEatsEvent.ORDER_ENDED, update.event)
        }
    }

    @Test
    fun uberEatsRejectsIncompleteOrUnrelatedEnglishCourierArrivingText() {
        listOf(
            "will drop off your order soon",
            "Courier will not drop off your order soon",
            "Courier will drop off your order soon after you place it",
            "Learn when your courier will drop off your order",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.NONE, update.event)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsParsesEnglishDeliveredBeforeOtherProgressText() {
        listOf(
            "Order delivered\nOrder delivered at 12:39 PM",
            "  ORDER DELIVERED AT 12:39 PM  \nHeading your way",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.ORDER_ENDED, update.event)
            assertEquals(UberEatsLanguage.ENGLISH, update.language)
        }
    }

    @Test
    fun uberEatsDoesNotMatchEnglishStatusInsideUnrelatedSentence() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Learn what happens after your order is received",
            null,
        )

        assertEquals(UberEatsEvent.NONE, update.event)
    }

    @Test
    fun uberEatsEndedNotificationsEndTheJourney() {
        listOf(
            "訂單已送達",
            "已送達",
            "訂單已取消",
            "已取消",
            "訂單取消",
        ).forEach { alternative ->
            assertUberEatsEvent(UberEatsEvent.ORDER_ENDED, "Uber Eats\n$alternative")
        }
    }

    @Test
    fun uberEatsReadsExactShortCriticalPin() {
        val update = LiveStatusNotificationParser.parseUberEats("Uber Eats\n快到了！", "7616")
        assertEquals("7616", update.pin)
    }

    @Test
    fun uberEatsReadsPinDigitsSplitAcrossNotificationViewText() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats · 現在\n正在取餐\n家承 · MCU-6563 · 抵達時間：1:47-2:10 PM\n0\n1\n5\n2",
            null,
        )
        assertEquals(UberEatsEvent.PICKING_UP, update.event)
        assertEquals("0152", update.pin)
    }

    @Test
    fun uberEatsIgnoresPinLikeTextOutsideShortCriticalText() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats\n正前往您所在位置\n取餐碼：7616",
            null,
        )
        assertNull(update.pin)
    }

    @Test
    fun uberEatsIgnoresNonExactShortCriticalPin() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats\n快到了！",
            "PIN 7616",
        )
        assertNull(update.pin)
    }

    @Test
    fun uberEatsReadsOfficialEstimatedArrivalRange() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats\n訂單已收到\n抵達時間：1:58-2:08 PM",
            "7616",
        )
        assertEquals(UberEatsEvent.ORDER_RECEIVED, update.event)
        assertEquals("7616", update.pin)
    }

    @Test
    fun uberEatsParsesOfficialCourierTextWithExactArrivalTime() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats · 現在\n正前往您所在位置\n健宇 · PAR-2688 · 抵達時間為 1:56 PM",
            "7616",
        )
        assertEquals(UberEatsEvent.ON_THE_WAY, update.event)
        assertEquals("7616", update.pin)
    }

    @Test
    fun uberEatsParsesOfficialCourierTextWhenArrivingSoon() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats · 現在\n快到了！\n健宇 · PAR-2688 · 即將抵達",
            "7616",
        )
        assertEquals(UberEatsEvent.ARRIVING, update.event)
        assertEquals("7616", update.pin)
    }

    @Test
    fun uberEatsParsesObservedChineseCourierPickupText() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "誠遠 正在領取您的訂單\n" +
                "誠遠 · ERH-8615 • 抵達時間：2:07-2:16 PM\n" +
                "誠遠 · ERH-8615\n" +
                "Dimgray Gogoro S1",
            "",
        )

        assertEquals(UberEatsEvent.PICKING_UP, update.event)
        assertEquals(UberEatsLanguage.TRADITIONAL_CHINESE, update.language)
        assertNull(update.pin)
    }

    @Test
    fun uberEatsParsesObservedChineseCourierOnTheWayText() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "正在途中\n" +
                "誠遠 · ERH-8615 • 抵達時間為 2:10 PM\n" +
                "誠遠 · ERH-8615\n" +
                "Dimgray Gogoro S1",
            "",
        )

        assertEquals(UberEatsEvent.ON_THE_WAY, update.event)
        assertEquals(UberEatsLanguage.TRADITIONAL_CHINESE, update.language)
        assertNull(update.pin)
    }

    @Test
    fun uberEatsParsesObservedChineseHeadingToPickupPayload() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "正前往領取訂單\n" +
                "1\n2\n3\n4\n" +
                "小明 · ABC-5678 • 抵達時間：12:50-1:02 PM 測試路一段1號\n" +
                "小明 · ABC-5678\n" +
                "Dimgray Uber Motorbike\n",
            "",
        )

        assertEquals(UberEatsEvent.PICKING_UP, update.event)
        assertEquals(UberEatsLanguage.TRADITIONAL_CHINESE, update.language)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberEatsParsesObservedChineseMeetOutsideArrivingPayload() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "在外面與 小明 碰面\n" +
                "1\n2\n3\n4\n" +
                "早到 • 即將抵達\n" +
                "小明 · ABC-5678\n" +
                "Dimgray Uber Motorbike\n",
            "",
        )

        assertEquals(UberEatsEvent.ARRIVING, update.event)
        assertEquals(UberEatsLanguage.TRADITIONAL_CHINESE, update.language)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberEatsChinesePickupAndMeetOutsideDoNotOverrideEndedOrder() {
        listOf(
            "正前往領取訂單\n訂單已取消",
            "在外面與 小明 碰面\n早到 • 即將抵達\n訂單已送達",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.ORDER_ENDED, update.event)
        }
    }

    @Test
    fun uberEatsRejectsUnrelatedChinesePickupOrMeetText() {
        listOf(
            "在外面與 碰面",
            "請在外面與親友碰面領取優惠",
            "了解外送員正前往領取訂單的流程",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parseUberEats(text, null)

            assertEquals(UberEatsEvent.NONE, update.event)
            assertNull(update.pin)
        }
    }

    @Test
    fun uberEatsDoesNotTreatTimesYearsOrOrderNumbersAsPin() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "抵達時間 1:58 PM\n2026-07-09\n訂單 #7616\nPAR-2688",
            null,
        )
        assertNull(update.pin)
    }

    @Test
    fun uberEatsRejectsAmbiguousContextualPins() {
        val update = LiveStatusNotificationParser.parseUberEats("PIN 7616\n交付碼 4821", null)
        assertNull(update.pin)
    }

    @Test
    fun uberEatsKeepsUpdatingWithoutPin() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "Uber Eats\n正在取餐\n抵達時間 1:58 PM",
            null,
        )
        assertEquals(UberEatsEvent.PICKING_UP, update.event)
        assertNull(update.pin)
    }

    @Test
    fun uberEatsReadsPinFromJoinedTextWhenShortCriticalTextIsEmpty() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "正前往您所在位置\n0\n1\n5\n2\n秋發 · PAQ-8928 · 抵達時間：1:58-2:11 PM\n秋發 · PAQ-8928\nMidnightblue Uber Motorbike",
            "",
        )

        assertEquals(UberEatsEvent.ON_THE_WAY, update.event)
        assertEquals("0152", update.pin)
    }

    @Test
    fun uberEatsDoesNotReadPlateSuffixAsPinWhenJoinedTextHasNoSplitDigits() {
        val update = LiveStatusNotificationParser.parseUberEats(
            "正前往您所在位置\n秋發 · PAQ-8928 · 抵達時間：1:58-2:11 PM\n秋發 · PAQ-8928\nMidnightblue Uber Motorbike",
            "",
        )

        assertEquals(UberEatsEvent.ON_THE_WAY, update.event)
        assertNull(update.pin)
    }

    @Test
    fun uberRideParsesPickupNotification() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Uber\nPick up in 14 min\nMeet at Demo Transit Center",
            null,
        )

        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
        assertEquals("Pick up in 14 min", update.title)
        assertEquals("Meet at Demo Transit Center", update.pickupPoint)
    }

    @Test
    fun uberRideParsesTraditionalChinesePickupPayload() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "2 分鐘內上車\n立即出發與志明碰面\n2 分鐘內上車\n" +
                    "在示範路 100 號碰面\nABC1234\n藍色 Toyota Prius\n" +
                    "2\n4\n6\n8\n在示範路 100 號碰面\nABC1234\n藍色 Toyota Prius",
            shortCriticalText = null,
            notificationTitle = "2 分鐘內上車",
            notificationContentText = "立即出發與志明碰面",
        )

        assertEquals(UberRideLanguage.TRADITIONAL_CHINESE, update.language)
        assertEquals(UberRideEvent.PICKUP_NEARBY, update.event)
        assertEquals("2 分鐘內上車", update.title)
        assertEquals(2, update.pickupEtaMinutes)
        assertEquals("示範路 100 號", update.pickupPoint)
        assertEquals("ABC1234", update.plate)
        assertEquals("藍色 Toyota Prius", update.vehicle)
        assertEquals("2468", update.pin)
    }

    @Test
    fun uberRideChinesePickupOverTwoMinutesStaysEnRoute() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "8 分鐘內上車\n在示範轉運站碰面\nABC1234 · 藍色 Toyota Prius",
            null,
        )

        assertEquals(UberRideLanguage.TRADITIONAL_CHINESE, update.language)
        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
        assertEquals(8, update.pickupEtaMinutes)
        assertEquals("示範轉運站", update.pickupPoint)
    }

    @Test
    fun uberRideParsesTraditionalChineseNearbyAndArrivedTitles() {
        val nearby = LiveStatusNotificationParser.parseUberRide(
            "志明即將抵達\n立即出發與志明碰面\nABC1234 · 藍色 Toyota Prius",
            null,
        )
        val arrived = LiveStatusNotificationParser.parseUberRide(
            "志明 已抵達\nABC1234 · 藍色 Toyota Prius\n2\n4\n6\n8",
            null,
        )

        assertEquals(UberRideLanguage.TRADITIONAL_CHINESE, nearby.language)
        assertEquals(UberRideEvent.PICKUP_NEARBY, nearby.event)
        assertEquals("志明即將抵達", nearby.title)
        assertEquals(UberRideLanguage.TRADITIONAL_CHINESE, arrived.language)
        assertEquals(UberRideEvent.ARRIVED, arrived.event)
        assertEquals("志明 已抵達", arrived.title)
        assertEquals("2468", arrived.pin)
    }

    @Test
    fun uberRideParsesTraditionalChineseDropoffWithoutTreatingPlateAsPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "下車地點： 8:11 PM\n正在前往：示範路 200 號\n" +
                    "下車地點： 8:11 PM\n正在前往：示範路 200 號\n" +
                    "ABC6397\n藍色 Toyota Prius",
            shortCriticalText = null,
            notificationTitle = "下車地點： 8:11 PM",
            notificationContentText = "正在前往：示範路 200 號",
        )

        assertEquals(UberRideLanguage.TRADITIONAL_CHINESE, update.language)
        assertEquals(UberRideEvent.ON_TRIP, update.event)
        assertEquals("下車地點： 8:11 PM", update.title)
        assertEquals("示範路 200 號", update.dropoffPoint)
        assertEquals("ABC6397", update.plate)
        assertEquals("藍色 Toyota Prius", update.vehicle)
        assertNull(update.pin)
    }

    @Test
    fun uberRideIgnoresEmptySummaryAndUnrelatedChineseText() {
        val emptySummary = LiveStatusNotificationParser.parseUberRide("\n", null)
        val unrelated = LiveStatusNotificationParser.parseUberRide(
            "Uber 優惠\n2026 年夏季乘車回饋\n訂單編號 2468",
            null,
        )

        assertEquals(UberRideEvent.NONE, emptySummary.event)
        assertEquals(UberRideEvent.NONE, unrelated.event)
        assertNull(unrelated.pin)
    }

    @Test
    fun uberTaxiParsesProfessionalDriverEnRouteWithEta() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "職業駕駛正在途中\n盛船（4.96 顆星評分）將在 4 分鐘內抵達。\n" +
                    "職業駕駛正在途中\n盛船（4.96 顆星評分）將在 4 分鐘內抵達。",
            shortCriticalText = null,
            notificationTitle = "職業駕駛正在途中",
            notificationContentText = "盛船（4.96 顆星評分）將在 4 分鐘內抵達。",
        )

        assertEquals(UberRideType.UBER_TAXI, update.rideType)
        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
        assertEquals(4, update.pickupEtaMinutes)
        assertEquals("盛船（4.96 顆星評分）將在 4 分鐘內抵達。", update.officialText)
        assertNull(update.pin)
    }

    @Test
    fun uberTaxiParsesProfessionalDriverApproaching() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "職業駕駛在幾分鐘後就會抵達\n職業駕駛在幾分鐘後就會抵達\n" +
                    "請準備好與職業駕駛碰面\n請準備好與職業駕駛碰面",
            shortCriticalText = null,
        )

        assertEquals(UberRideType.UBER_TAXI, update.rideType)
        assertEquals(UberRideEvent.PICKUP_APPROACHING, update.event)
    }

    @Test
    fun uberTaxiParsesNearbyVehicleWithoutTreatingPlateAsPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "職業駕駛即將抵達\n" +
                    "盛船 即將抵達，駕駛車款為 Toyota Corolla Cross Hybrid (TDX7597)。\n" +
                    "ApplicationInfo{d3996d8 com.ubercab}",
            shortCriticalText = null,
            notificationTitle = "職業駕駛即將抵達",
            notificationContentText =
                "盛船 即將抵達，駕駛車款為 Toyota Corolla Cross Hybrid (TDX7597)。",
        )

        assertEquals(UberRideType.UBER_TAXI, update.rideType)
        assertEquals(UberRideEvent.PICKUP_NEARBY, update.event)
        assertEquals("Toyota Corolla Cross Hybrid", update.vehicle)
        assertEquals("TDX7597", update.plate)
        assertNull(update.pin)
    }

    @Test
    fun uberTaxiRatingNotificationEndsTripBeforeOlderJoinedText() {
        val update = LiveStatusNotificationParser.parseUberRide(
            notificationText =
                "職業駕駛即將抵達\n為您的行程評分\n感謝您選擇 Uber，請為盛船之行程評分。",
            shortCriticalText = null,
            notificationTitle = "為您的行程評分",
            notificationContentText = "感謝您選擇 Uber，請為盛船之行程評分。您也可以給駕駛小費。",
        )

        assertEquals(UberRideType.UBER_TAXI, update.rideType)
        assertEquals(UberRideEvent.TRIP_ENDED, update.event)
    }

    @Test
    fun uberTaxiRequiresCompleteKnownStatusText() {
        val enRouteWithoutEta = LiveStatusNotificationParser.parseUberRide(
            "職業駕駛正在途中",
            null,
            "職業駕駛正在途中",
            "歡迎使用 Uber",
        )
        val approachingWithoutMeetingText = LiveStatusNotificationParser.parseUberRide(
            "職業駕駛在幾分鐘後就會抵達",
            null,
            "職業駕駛在幾分鐘後就會抵達",
            "請查看其他行程資訊",
        )
        val unrelated = LiveStatusNotificationParser.parseUberRide(
            "職業駕駛招募資訊",
            null,
            "職業駕駛招募資訊",
            null,
        )

        assertEquals(UberRideEvent.NONE, enRouteWithoutEta.event)
        assertEquals(UberRideEvent.NONE, approachingWithoutMeetingText.event)
        assertEquals(UberRideEvent.NONE, unrelated.event)
    }

    @Test
    fun uberRideMeetAtTextDoesNotStartPickupStageWithoutEta() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Uber\nMeet at Demo Transit Center",
            null,
        )

        assertEquals(UberRideEvent.NONE, update.event)
        assertEquals("Meet at Demo Transit Center", update.pickupPoint)
    }

    @Test
    fun uberRidePatternKeywordsAreCaseInsensitiveWhereAdvertised() {
        assertEquals(
            UberRideEvent.PICKUP_EN_ROUTE,
            LiveStatusNotificationParser.parseUberRide(
                "PICK UP IN 8 MIN\nMeet at Demo Transit Center",
                null,
            ).event,
        )
        assertEquals(
            UberRideEvent.ARRIVED,
            LiveStatusNotificationParser.parseUberRide("DRIVER ARRIVED", null).event,
        )
        assertEquals(
            UberRideEvent.ON_TRIP,
            LiveStatusNotificationParser.parseUberRide("DROPOFF AT 4:30 pm", null).event,
        )
        assertEquals(
            UberRideEvent.TRIP_ENDED,
            LiveStatusNotificationParser.parseUberRide("RATE YOUR TRIP", null).event,
        )
    }

    @Test
    fun uberRideKeepsLongPickupEtaInPickupStageEvenWithVehicleAndPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 14 min\nMeet at Demo Transit Center\nABC1234 · Blue Toyota Prius\n1\n2\n3\n4",
            null,
        )

        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
        assertEquals("Meet at Demo Transit Center", update.pickupPoint)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberRideRequiresPickupEtaAndMeetingPointForPickupStage() {
        val onlyPickupEta = LiveStatusNotificationParser.parseUberRide(
            "Uber\nPick up in 14 min",
            null,
        )
        val onlyMeetingPoint = LiveStatusNotificationParser.parseUberRide(
            "Uber\nMeet at Demo Transit Center",
            null,
        )

        assertEquals(UberRideEvent.NONE, onlyPickupEta.event)
        assertEquals(UberRideEvent.NONE, onlyMeetingPoint.event)
    }

    @Test
    fun uberRideParsesNearbyVehicleAndSplitPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 2 min\nABC1234 · Blue Toyota Prius\n1\n2\n3\n4",
            null,
        )

        assertEquals(UberRideEvent.PICKUP_NEARBY, update.event)
        assertEquals("Pick up in 2 min", update.title)
        assertEquals("ABC1234", update.plate)
        assertEquals("Blue Toyota Prius", update.vehicle)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberRidePickupEtaOverTwoMinutesWithVehicleDetailsStaysPickupStage() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 12 min\nMeet at Demo Transit Center\nABC1234 · Blue Toyota Prius",
            null,
        )

        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
    }

    @Test
    fun uberRidePickupEtaWithinTwoMinutesWithValidPinIsNearby() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 2 min",
            "1234",
        )

        assertEquals(UberRideEvent.PICKUP_NEARBY, update.event)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberRidePickupEtaWithoutMeetingPointNeedsVehicleDetailsOrValidPin() {
        val withoutDetails = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 3 min",
            null,
        )
        val invalidPin = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 3 min",
            "PIN 1234",
        )

        assertEquals(UberRideEvent.NONE, withoutDetails.event)
        assertEquals(UberRideEvent.NONE, invalidPin.event)
        assertNull(invalidPin.pin)
    }

    @Test
    fun uberRidePickupEtaWithinTwoMinutesOverridesMeetingPointWhenVehicleDetailsOrPinExist() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 2 min\nMeet at Demo Transit Center\nABC1234 · Blue Toyota Prius\n1\n2\n3\n4",
            null,
        )

        assertEquals(UberRideEvent.PICKUP_NEARBY, update.event)
        assertEquals("Meet at Demo Transit Center", update.pickupPoint)
        assertEquals("ABC1234", update.plate)
        assertEquals("Blue Toyota Prius", update.vehicle)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberRidePickupEtaOverTwoMinutesAndMeetingPointStayPickupStageEvenWithVehicleDetailsAndPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Pick up in 4 min\nMeet at Demo Transit Center\nABC1234 · Blue Toyota Prius",
            "1234",
        )

        assertEquals(UberRideEvent.PICKUP_EN_ROUTE, update.event)
    }

    @Test
    fun uberRideParsesArrivedVehicleAndShortCriticalPin() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Driver arrived\nABC1234 · Blue Toyota Prius",
            "1234",
        )

        assertEquals(UberRideEvent.ARRIVED, update.event)
        assertEquals("Driver arrived", update.title)
        assertEquals("ABC1234", update.plate)
        assertEquals("Blue Toyota Prius", update.vehicle)
        assertEquals("1234", update.pin)
    }

    @Test
    fun uberRideParsesDropoffNotification() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Uber\nDropoff at 4:30 PM\nHeading to Demo Office Tower",
            null,
        )

        assertEquals(UberRideEvent.ON_TRIP, update.event)
        assertEquals("Dropoff at 4:30 PM", update.title)
        assertEquals("Demo Office Tower", update.dropoffPoint)
    }

    @Test
    fun uberRideHeadingToTextStartsOnTripStageWithoutDropoffTime() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Uber\nHeading to Demo Office Tower",
            null,
        )

        assertEquals(UberRideEvent.ON_TRIP, update.event)
        assertEquals("Demo Office Tower", update.dropoffPoint)
    }

    @Test
    fun uberRideRateYourTripEndsTrip() {
        val update = LiveStatusNotificationParser.parseUberRide(
            "Uber\nRate your trip\nThanks for riding with Driver. Please rate your trip.",
            null,
        )

        assertEquals(UberRideEvent.TRIP_ENDED, update.event)
    }

    @Test
    fun pikminBloomFlowerPlantingNotificationStartsReminder() {
        assertEquals(
            PikminEvent.FLOWER_PLANTING,
            LiveStatusNotificationParser.parsePikminBloom(
                "Pikmin Bloom\n正在背景執行時種花。。 · 1m",
            ).event,
        )
    }

    @Test
    fun pikminBloomSimplifiedChineseFlowerPlantingNotificationStartsReminder() {
        assertEquals(
            PikminEvent.FLOWER_PLANTING,
            LiveStatusNotificationParser.parsePikminBloom(
                "Pikmin Bloom\n正在背景执行时种花。。 · 1m",
            ).event,
        )
    }

    @Test
    fun pikminBloomEnglishFlowerPlantingNotificationStartsReminder() {
        val update = LiveStatusNotificationParser.parsePikminBloom(
            "Pikmin Bloom\nPlanting flowers in the background... · now",
        )

        assertEquals(PikminEvent.FLOWER_PLANTING, update.event)
        assertEquals(PikminLanguage.ENGLISH, update.language)
    }

    // Official Android notification wording: https://community.pikminbloom.com/t/android/9746
    @Test
    fun japanesePikminBloomNotificationStartsReminder() {
        val update = LiveStatusNotificationParser.parsePikminBloom(
            "  Pikmin Bloom\nバックグラウンドで花を植えています  ",
        )
        assertEquals(PikminEvent.FLOWER_PLANTING, update.event)
        assertEquals(PikminLanguage.JAPANESE, update.language)
    }

    @Test
    fun japanesePikminBloomFinishedNotificationClearsReminderBeforeActiveText() {
        listOf(
            "Pikmin Bloom\n花植えが終了しました",
            "花植えが終了しました\nバックグラウンドで花を植えています",
        ).forEach { text ->
            val update = LiveStatusNotificationParser.parsePikminBloom(text)
            assertEquals(PikminEvent.NONE, update.event)
            assertEquals(PikminLanguage.JAPANESE, update.language)
        }
    }

    @Test
    fun emptyAndUnrelatedJapanesePikminBloomNotificationsAreIgnored() {
        listOf(null, "", "  \n ", "花植えを始めましょう", "おつかいが完了しました", "花植え中").forEach {
            assertEquals(PikminEvent.NONE, LiveStatusNotificationParser.parsePikminBloom(it).event)
        }
    }

    @Test
    fun englishPikminBloomMatchingIgnoresCaseAndOuterWhitespace() {
        val update = LiveStatusNotificationParser.parsePikminBloom(
            "  PIKMIN BLOOM\nPLANTING FLOWERS IN THE BACKGROUND  ",
        )
        assertEquals(PikminEvent.FLOWER_PLANTING, update.event)
        assertEquals(PikminLanguage.ENGLISH, update.language)
    }

    @Test
    fun similarEnglishPikminBloomNotificationIsIgnored() {
        assertEquals(
            PikminEvent.NONE,
            LiveStatusNotificationParser.parsePikminBloom(
                "Pikmin Bloom\nPlanting flowers around your neighborhood",
            ).event,
        )
    }

    @Test
    fun unrelatedPikminBloomNotificationsAreIgnored() {
        assertEquals(
            PikminEvent.NONE,
            LiveStatusNotificationParser.parsePikminBloom("Pikmin Bloom\n探險完成了！").event,
        )
    }

    private fun assertUberEatsEvent(expected: UberEatsEvent, text: String) {
        assertEquals(expected, LiveStatusNotificationParser.parseUberEats(text, null).event)
    }
}
