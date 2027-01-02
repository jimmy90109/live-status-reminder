package com.github.jimmy90109.livestatus.ui.home

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import kotlinx.serialization.Serializable

internal enum class DebugTarget(val appName: String) {
    TAIWAN_PAY("台灣 Pay"),
    YOU_BIKE("YouBike"),
    TAIWAN_TAXI("55688"),
    UBER("Uber"),
    BOLT("Bolt"),
    LINE("LINE"),
    CITYMAPPER("Citymapper"),
    FOODPANDA("foodpanda"),
    MCDONALDS("McDonald's"),
    UBER_EATS("Uber Eats"),
    YPT("YPT - Yeolpumta"),
    HEVY("Hevy"),
    PIKMIN_BLOOM("Pikmin Bloom"),
    STRAVA("Strava"),
    DISCORD("Discord"),
    TEAMS("Microsoft Teams"),
    GOOGLE_RECORDER("Google Recorder"),
}

@Serializable
internal sealed interface HomeRoute : NavKey {
    @Serializable
    data object Home : HomeRoute

    @Serializable
    data object Settings : HomeRoute
}

internal object HomeNavTransitions {
    fun forward(): ContentTransform =
        slideInHorizontally { it } togetherWith slideOutHorizontally { -it / 4 }

    fun pop(): ContentTransform =
        slideInHorizontally { -it / 4 } togetherWith slideOutHorizontally { it }
}

internal class TwoPaneSettingsScene(
    override val key: Any,
    override val previousEntries: List<NavEntry<NavKey>>,
    val homeEntry: NavEntry<NavKey>,
    val settingsEntry: NavEntry<NavKey>,
    private val host: @Composable (settingsContent: @Composable () -> Unit) -> Unit,
) : Scene<NavKey> {
    override val entries: List<NavEntry<NavKey>> = listOf(homeEntry, settingsEntry)
    override val content: @Composable () -> Unit = {
        host {
            settingsEntry.Content()
        }
    }

    object HomeMetadataKey : NavMetadataKey<Boolean>
    object SettingsMetadataKey : NavMetadataKey<Boolean>

    companion object {
        fun homeMetadata() = metadata { put(HomeMetadataKey, true) }
        fun settingsMetadata() = metadata { put(SettingsMetadataKey, true) }
    }
}

internal class TwoPaneSettingsSceneStrategy(
    private val twoPane: Boolean,
    private val host: @Composable (settingsContent: @Composable () -> Unit) -> Unit,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(
        entries: List<NavEntry<NavKey>>,
    ): Scene<NavKey>? {
        if (!twoPane || entries.size < 2) return null
        val homeEntry = entries[entries.lastIndex - 1]
        val settingsEntry = entries.last()
        if (
            !homeEntry.metadata.contains(TwoPaneSettingsScene.HomeMetadataKey) ||
            !settingsEntry.metadata.contains(TwoPaneSettingsScene.SettingsMetadataKey)
        ) {
            return null
        }
        return TwoPaneSettingsScene(
            key = homeEntry.contentKey,
            previousEntries = entries.dropLast(1),
            homeEntry = homeEntry,
            settingsEntry = settingsEntry,
            host = host,
        )
    }
}
