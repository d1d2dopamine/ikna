package dev.ikna.ui.decks

import dev.ikna.ui.text.S
import dev.ikna.ui.text.quantityWord

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.ikna.AppContainer
import dev.ikna.data.prefs.IknaSettings
import dev.ikna.data.prefs.lookFor
import dev.ikna.data.repo.DeckSummary
import dev.ikna.ui.theme.Edge
import dev.ikna.ui.theme.IknaHomeBackdrop
import dev.ikna.ui.theme.IknaWideButton
import dev.ikna.ui.theme.Space
import dev.ikna.data.repo.TodayStudySummary
import dev.ikna.widget.TodayWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Data that belongs to the Home back-stack entry, not to one composition of it.
 *
 * Navigation removes a destination from composition after its exit transition.
 * Keeping this state in [IknaNavHost] means Back can draw the last complete deck
 * list immediately, then refresh it without an empty frame in between.
 */
@Stable
class DecksHomeState {
    var decks by mutableStateOf<List<DeckSummary>>(emptyList())
        private set

    var today by mutableStateOf<Map<String, Int>>(emptyMap())
        private set

    var todaySummary by mutableStateOf(TodayStudySummary())
        private set

    suspend fun reload(container: AppContainer) {
        val nextDecks = container.deckRepository.decks()
        val (nextToday, nextTodaySummary) = readHomeToday(
            overview = { container.learningRepository.todayOverview() },
            byDeck = { container.learningRepository.remainingByDeck() },
            summary = { container.learningRepository.todayStudySummary() }
        )
        currentCoroutineContext().ensureActive()
        decks = nextDecks
        today = nextToday
        todaySummary = nextTodaySummary
    }
}

/** A successful refresh uses one plan. A failed membership query must not hide Today. */
internal suspend inline fun readHomeToday(
    overview: () -> Pair<Map<String, Int>, TodayStudySummary>,
    byDeck: () -> Map<String, Int>,
    summary: () -> TodayStudySummary
): Pair<Map<String, Int>, TodayStudySummary> {
    readCounter(overview)?.let { return it }
    // Keep the two original fallbacks independent, in their original order.
    val counts = readCounter(byDeck).orEmpty()
    val total = readCounter(summary) ?: TodayStudySummary()
    return counts to total
}

private suspend inline fun <T> readCounter(read: () -> T): T? {
    currentCoroutineContext().ensureActive()
    return try {
        read()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }
}

/**
 * The first screen: decks, and how much each of them owes today.
 *
 * This used to be a side tab behind an edge-swipe drawer, while the app opened
 * straight into a session. That made sense when there was one deck. It stops
 * making sense the moment two languages are being learned in parallel, because
 * then "start" is a question with more than one answer and the app was answering
 * it silently.
 *
 * The counts come from one plan for the whole day, filtered per deck — not from
 * a plan per deck. Two decks are two pools drawn from the same budget, never
 * twice the work.
 *
 * Switching a deck off stops new chunks from it and nothing else: started cards
 * keep their schedule. Nothing on this screen destroys anything, which is why it
 * is safe to poke at.
 */
@Composable
fun DecksScreen(
    container: AppContainer,
    settings: IknaSettings,
    state: DecksHomeState,
    listState: LazyListState,
    onOpenSession: (String?) -> Unit,
    onOpenDeck: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onAddDeck: () -> Unit,
    onOpenSupport: () -> Unit
) {
    val context = LocalContext.current
    val decks = state.decks
    val today = state.today
    val todayTotal = state.todaySummary.remaining

    // Re-runs whenever this screen comes back to the front, so the counts are
    // right after a session instead of a minute stale. Coming back from the
    // add-deck screen lands here too, which is how a deck imported a moment ago
    // is already in the list and already counted.
    LaunchedEffect(Unit) { state.reload(container) }


    // The number on the home screen widget comes from here. A widget cannot read
    // the database from the launcher's process, so the app hands it the finished
    // text every time this screen knows a new value - and this screen is the one
    // a session returns to, so it always does.
    LaunchedEffect(todayTotal, S.lang, S.pseudo) {
        TodayWidget.publish(
            context = context,
            count = todayTotal,
            title = S.t("deck.007"),
            label = cardWord(todayTotal)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        IknaHomeBackdrop(settings.deckBackground)

        IknaHomeChrome(
            dockAtTop = settings.homeDockAtTop,
            leftHanded = settings.leftHanded,
            fullWidthDock = settings.homeDockFullWidth,
            today = {
                Column(modifier = Modifier.padding(horizontal = Edge)) {
                    Spacer(Modifier.height(Space.md))
                    IknaTodayBlock(
                        summary = state.todaySummary,
                        perCardMs = settings.answerMs.takeIf { it > 0 }?.toLong(),
                        onClick = { onOpenSession(null) }
                    )
                    Spacer(Modifier.height(if (settings.homeDockAtTop) Space.xs else Space.xl))
                }
            },
            onNavigate = { destination ->
                when (destination) {
                    HomeDestination.STATS -> onOpenStats()
                    HomeDestination.SETTINGS -> onOpenSettings()
                    HomeDestination.SEARCH -> onOpenSearch()
                    HomeDestination.ADD -> onAddDeck()
                    HomeDestination.SUPPORT -> onOpenSupport()
                }
            }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Edge),
                verticalArrangement = Arrangement.spacedBy(Space.md)
            ) {
                items(decks, key = { it.id }) { deck ->
                    IknaDeckRow(
                        deck = deck,
                        look = settings.lookFor(deck.id),
                        dueToday = today[deck.id] ?: 0,
                        onOpen = { onOpenSession(deck.id) },
                        onManage = { onOpenDeck(deck.id) }
                    )
                }
                if (decks.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(Space.md)) {
                            Text(
                                text = S.t("deck.005"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted
                            )
                            IknaWideButton(
                                label = S.t("a11y.004"),
                                onClick = onAddDeck,
                                filled = true,
                                height = 48.dp
                            )
                        }
                    }
                }
            }

        }
    }
}

/** Android and Desktop deliberately render [IknaDeckRow] from the shared module. */
private fun cardWord(count: Int): String {
    return quantityWord(count.toLong(), "deck.014", "deck.015", "deck.016", "deck.017")
}
