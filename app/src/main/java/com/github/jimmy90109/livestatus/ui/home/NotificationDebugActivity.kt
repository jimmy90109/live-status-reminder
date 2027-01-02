package com.github.jimmy90109.livestatus.ui.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.jimmy90109.livestatus.NotificationDebugPayloadStore
import com.github.jimmy90109.livestatus.ui.theme.LiveStatusTheme
import com.github.jimmy90109.livestatus.ui.theme.LocalAppColors

class NotificationDebugActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val targetName = intent.getStringExtra(EXTRA_TARGET)
        val target = DebugTarget.entries.firstOrNull { it.name == targetName }
        if (target == null) {
            finish()
            return
        }
        enableEdgeToEdge()
        setContent {
            LiveStatusTheme {
                val colors = LocalAppColors.current
                val safeDrawingInsets = WindowInsets.safeDrawing
                val padding = safeDrawingInsets.asPaddingValues()
                val topPadding = maxOf(padding.calculateTopPadding(), 20.dp)
                val bottomPadding = maxOf(padding.calculateBottomPadding(), 20.dp)
                Box(Modifier.fillMaxSize()) {
                    NotificationDebugPage(
                        appName = target.appName,
                        payloadsFlow = when (target) {
                            DebugTarget.TAIWAN_PAY ->
                                NotificationDebugPayloadStore.taiwanPayPayloads
                            DebugTarget.YOU_BIKE ->
                                NotificationDebugPayloadStore.youBikePayloads
                            DebugTarget.TAIWAN_TAXI ->
                                NotificationDebugPayloadStore.taiwanTaxiPayloads
                            DebugTarget.UBER ->
                                NotificationDebugPayloadStore.uberPayloads
                            DebugTarget.BOLT ->
                                NotificationDebugPayloadStore.boltPayloads
                            DebugTarget.LINE ->
                                NotificationDebugPayloadStore.linePayloads
                            DebugTarget.CITYMAPPER ->
                                NotificationDebugPayloadStore.citymapperPayloads
                            DebugTarget.FOODPANDA ->
                                NotificationDebugPayloadStore.foodpandaPayloads
                            DebugTarget.MCDONALDS ->
                                NotificationDebugPayloadStore.mcDonaldsPayloads
                            DebugTarget.UBER_EATS ->
                                NotificationDebugPayloadStore.uberEatsPayloads
                            DebugTarget.YPT ->
                                NotificationDebugPayloadStore.yptPayloads
                            DebugTarget.HEVY ->
                                NotificationDebugPayloadStore.hevyPayloads
                            DebugTarget.PIKMIN_BLOOM ->
                                NotificationDebugPayloadStore.pikminBloomPayloads
                            DebugTarget.STRAVA ->
                                NotificationDebugPayloadStore.stravaPayloads
                            DebugTarget.DISCORD ->
                                NotificationDebugPayloadStore.discordPayloads
                            DebugTarget.TEAMS ->
                                NotificationDebugPayloadStore.teamsPayloads
                            DebugTarget.GOOGLE_RECORDER ->
                                NotificationDebugPayloadStore.googleRecorderPayloads
                        },
                        cardColor = when (target) {
                            DebugTarget.TAIWAN_PAY -> colors.taiwanPayContainer
                            DebugTarget.YOU_BIKE -> colors.youBikeContainer
                            DebugTarget.TAIWAN_TAXI -> colors.taiwanTaxiContainer
                            DebugTarget.UBER -> colors.commonContainer
                            DebugTarget.BOLT -> colors.boltContainer
                            DebugTarget.LINE -> colors.boltContainer
                            DebugTarget.CITYMAPPER -> colors.citymapperContainer
                            DebugTarget.FOODPANDA -> colors.foodpandaContainer
                            DebugTarget.MCDONALDS -> colors.mcDonaldsContainer
                            DebugTarget.UBER_EATS -> colors.uberEatsContainer
                            DebugTarget.YPT -> colors.yptContainer
                            DebugTarget.HEVY -> colors.commonContainer
                            DebugTarget.PIKMIN_BLOOM -> colors.pikminContainer
                            DebugTarget.STRAVA -> colors.stravaContainer
                            DebugTarget.DISCORD -> colors.discordContainer
                            DebugTarget.TEAMS -> colors.teamsContainer
                            DebugTarget.GOOGLE_RECORDER -> colors.recorderContainer
                        },
                        actionColor = when (target) {
                            DebugTarget.TAIWAN_PAY -> colors.taiwanPayPrimary
                            DebugTarget.YOU_BIKE -> colors.youBikeText
                            DebugTarget.TAIWAN_TAXI -> colors.taiwanTaxiText
                            DebugTarget.UBER -> colors.onSurface
                            DebugTarget.BOLT -> colors.boltText
                            DebugTarget.LINE -> colors.boltText
                            DebugTarget.CITYMAPPER -> colors.citymapperText
                            DebugTarget.FOODPANDA -> colors.foodpandaText
                            DebugTarget.MCDONALDS -> colors.mcDonaldsText
                            DebugTarget.UBER_EATS -> colors.uberEatsText
                            DebugTarget.YPT -> colors.yptText
                            DebugTarget.HEVY -> colors.onSurface
                            DebugTarget.PIKMIN_BLOOM -> colors.pikminPrimary
                            DebugTarget.STRAVA -> colors.stravaText
                            DebugTarget.DISCORD -> colors.discordText
                            DebugTarget.TEAMS -> colors.teamsPrimary
                            DebugTarget.GOOGLE_RECORDER -> colors.recorderText
                        },
                        showPinDetails = target == DebugTarget.UBER ||
                            target == DebugTarget.UBER_EATS,
                        topPadding = topPadding,
                        bottomPadding = bottomPadding,
                        onBack = { finish() },
                        onClear = {
                            when (target) {
                                DebugTarget.TAIWAN_PAY ->
                                    NotificationDebugPayloadStore.clearTaiwanPay()
                                DebugTarget.YOU_BIKE ->
                                    NotificationDebugPayloadStore.clearYouBike()
                                DebugTarget.TAIWAN_TAXI ->
                                    NotificationDebugPayloadStore.clearTaiwanTaxi()
                                DebugTarget.UBER ->
                                    NotificationDebugPayloadStore.clearUber()
                                DebugTarget.BOLT ->
                                    NotificationDebugPayloadStore.clearBolt()
                                DebugTarget.LINE ->
                                    NotificationDebugPayloadStore.clearLine()
                                DebugTarget.CITYMAPPER ->
                                    NotificationDebugPayloadStore.clearCitymapper()
                                DebugTarget.FOODPANDA ->
                                    NotificationDebugPayloadStore.clearFoodpanda()
                                DebugTarget.MCDONALDS ->
                                    NotificationDebugPayloadStore.clearMcDonalds()
                                DebugTarget.UBER_EATS ->
                                    NotificationDebugPayloadStore.clearUberEats()
                                DebugTarget.YPT ->
                                    NotificationDebugPayloadStore.clearYpt()
                                DebugTarget.HEVY ->
                                    NotificationDebugPayloadStore.clearHevy()
                                DebugTarget.PIKMIN_BLOOM ->
                                    NotificationDebugPayloadStore.clearPikminBloom()
                                DebugTarget.STRAVA ->
                                    NotificationDebugPayloadStore.clearStrava()
                                DebugTarget.DISCORD ->
                                    NotificationDebugPayloadStore.clearDiscord()
                                DebugTarget.TEAMS ->
                                    NotificationDebugPayloadStore.clearTeams()
                                DebugTarget.GOOGLE_RECORDER ->
                                    NotificationDebugPayloadStore.clearGoogleRecorder()
                            }
                        },
                    )
                    StatusBarProtection(safeDrawingInsets)
                }
            }
        }
    }

    companion object {
        private const val EXTRA_TARGET = "extra_debug_target"

        internal fun createIntent(context: Context, target: DebugTarget): Intent =
            Intent(context, NotificationDebugActivity::class.java)
                .putExtra(EXTRA_TARGET, target.name)
    }
}
