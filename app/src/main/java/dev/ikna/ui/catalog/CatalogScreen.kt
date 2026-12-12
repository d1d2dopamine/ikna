package dev.ikna.ui.catalog

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import dev.ikna.AppContainer
import dev.ikna.data.catalog.CATALOG_COLLECTIONS
import dev.ikna.data.catalog.CATALOG_PAGE_URL
import dev.ikna.data.catalog.COLLECTION_EVERYDAY
import dev.ikna.data.catalog.CatalogDeck
import dev.ikna.data.catalog.CatalogFetch
import dev.ikna.data.catalog.CatalogFilter
import dev.ikna.data.catalog.CatalogIndex
import dev.ikna.data.catalog.CatalogPreviewCard
import dev.ikna.data.catalog.TIER_FULL
import dev.ikna.data.catalog.catalogPackId
import dev.ikna.data.catalog.collectionDeckCount
import dev.ikna.data.catalog.decksFor
import dev.ikna.data.catalog.learnableLangs
import dev.ikna.data.catalog.levelsFor
import dev.ikna.data.catalog.normalizeCatalogFilter
import dev.ikna.data.catalog.meaningLangsFor
import dev.ikna.data.catalog.progressFractionOf
import dev.ikna.data.catalog.progressPercentOf
import dev.ikna.data.catalog.subjectsFor
import dev.ikna.data.catalog.tatoebaSentenceUrl
import dev.ikna.data.catalog.tierOf
import dev.ikna.ui.text.S
import dev.ikna.ui.theme.BarHeight
import dev.ikna.ui.theme.Edge
import dev.ikna.ui.theme.IknaChip
import dev.ikna.ui.theme.IknaBottomBar
import dev.ikna.ui.theme.IknaGlyph
import dev.ikna.ui.theme.IknaIconButton
import dev.ikna.ui.theme.IknaLatticePlaceholder
import dev.ikna.ui.theme.IknaWideButton
import dev.ikna.ui.theme.Space
import dev.ikna.ui.update.installedVersion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Decks somebody else already built, offered by language pair.
 *
 * Until this version there were exactly two ways to get a deck: the two that
 * ship inside the app, and a model asked to write one. The second is the reason
 * the prompt screen exists and it works, but what comes back is a model's idea of
 * a phrase and its meaning, checked by nobody. This screen is the other kind of
 * source: sentences written by people, and word senses written by people, taken
 * out of two open corpora that state their licence -- Tatoeba and Wiktionary,
 * through Wiktextract. docs/SOURCES.md is why those two and not AnkiWeb.
 *
 * Three things about how it works are deliberate and worth stating here, because
 * they are what keep the app's promises intact:
 *
 * - Nothing is built on the phone. The cutting, the sieving and the numbering
 *   happen once, in CI, in tools/catalog; what the phone downloads is a finished
 *   deck in the format the importer already reads, and it goes in through the
 *   same path a deck sent by a friend does.
 * - The licence is shown before the download, not after it. It is on the row that
 *   is tapped, and the line that names who is being credited travels inside the
 *   deck's own cards, so it survives an export and a phone being replaced.
 * - Nothing about the person goes out. Every request is a GET for a static file:
 *   the index, an optional bounded preview, or the deck somebody pressed. There
 *   is no account or identifier, and nothing is fetched in the background.
 *
 * How much there is for a given pair is not decided here. The pipeline measures
 * it and says "full" or "thin" in the index, and this screen repeats that, because
 * a promise about deck size made in an app is a promise about somebody else's
 * corpus.
 */
@Composable
fun CatalogScreen(
	container: AppContainer,
	onBack: () -> Unit
) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()

	var index by remember { mutableStateOf<CatalogIndex?>(null) }
	var loading by remember { mutableStateOf(true) }
	var filter by remember { mutableStateOf(CatalogFilter(collection = COLLECTION_EVERYDAY)) }

	// Which row is open, which row is downloading, and how far it has got. One
	// at a time on purpose: two decks arriving at once share a progress band
	// nobody can read, and the database would be written by both.
	var openId by remember { mutableStateOf<String?>(null) }
	var busyId by remember { mutableStateOf<String?>(null) }
	var importing by remember { mutableStateOf(false) }
	var readBytes by remember { mutableStateOf(0L) }
	var totalBytes by remember { mutableStateOf(0L) }
	val notes = remember { mutableStateMapOf<String, String>() }
	val planRefreshFailures = remember { mutableStateMapOf<String, Boolean>() }
	var installed by remember { mutableStateOf(emptySet<String>()) }
	var previewId by remember { mutableStateOf<String?>(null) }
	var previewLoading by remember { mutableStateOf(false) }
	var previewFailed by remember { mutableStateOf(false) }
	var previewCards by remember { mutableStateOf<List<CatalogPreviewCard>>(emptyList()) }
	var previewToken by remember { mutableStateOf(0) }

	// Which of these decks the phone already has. Read from the deck table
	// each time this screen opens rather than remembered inside it: a deck
	// deleted on the decks screen has to become downloadable again, and a
	// deck installed here has to stop being offered the moment it lands.
	suspend fun refreshInstalled() {
		installed = withContext(Dispatchers.IO) {
			try {
				container.deckRepository.decks().map { it.id }.toSet()
			} catch (cancelled: CancellationException) {
				throw cancelled
			} catch (_: Exception) {
				installed
			}
		}
	}

	suspend fun load() {
		loading = true
		val fetched = CatalogFetch(installedVersion(context)).index()
		index = fetched
		loading = false
		if (fetched == null) return
		// The meanings default to the language the app itself is in, because
		// somebody reading this screen in Polish is not learning from Russian
		// glosses. The language being learned is never guessed: it is the one
		// question only the person can answer.
		val meanings = meaningLangsFor(fetched, "", filter.collection)
		filter = normalizeCatalogFilter(fetched, filter.copy(
			meaningLang = if (meanings.contains(S.lang)) S.lang else ""
		))
	}

	LaunchedEffect(Unit) {
		refreshInstalled()
		load()
	}

	suspend fun refreshStudyPlan(deckId: String) {
		planRefreshFailures[deckId] = !dev.ikna.data.catalog.refreshCatalogStudyPlan {
			container.learningRepository.invalidatePlan()
		}
	}

	fun install(deck: CatalogDeck) {
		if (busyId != null || previewLoading) return
		scope.launch {
			busyId = deck.id
			importing = false
			notes.remove(deck.id)
			readBytes = 0L
			totalBytes = deck.sizeBytes
			try {
				val text = CatalogFetch(installedVersion(context)).deck(deck) { read, total ->
					readBytes = read
					if (total > 0L) totalBytes = total
				}
				currentCoroutineContext().ensureActive()
				if (text == null) {
					notes[deck.id] = S.t("cat.020")
					return@launch
				}
				importing = true
				val result = try {
					container.importCatalogDeck(
						packId = catalogPackId(deck.id),
						title = deck.title,
						lang = deck.lang,
						text = text,
						expectedTargets = deck.chunkCount
					)
				} catch (cancelled: CancellationException) {
					throw cancelled
				} catch (_: Exception) {
					null
				}
				currentCoroutineContext().ensureActive()
				// A deck added now is wanted now: rebuild the day's plan.
				if (result != null && result.installed > 0) {
					installed = installed + catalogPackId(deck.id)
					refreshStudyPlan(deck.id)
				}
				refreshInstalled()
				currentCoroutineContext().ensureActive()
				notes[deck.id] = if (result == null || result.installed == 0) {
					S.t("cat.021")
				} else {
					S.t("cat.022") + result.installed
				}
			} finally {
				importing = false
				busyId = null
			}
		}
	}

	fun preview(deck: CatalogDeck) {
		if (busyId != null || (previewLoading && previewId == deck.id)) return
		val token = previewToken + 1
		previewToken = token
		previewId = deck.id
		previewLoading = true
		previewFailed = false
		previewCards = emptyList()
		scope.launch {
			val cards = CatalogFetch(installedVersion(context)).preview(deck)
			// A slow answer for a row that has since been closed must not appear
			// under the next row the person opened.
			if (previewToken != token || previewId != deck.id) return@launch
			previewCards = cards.orEmpty()
			previewFailed = cards == null
			previewLoading = false
		}
	}

	val ink = MaterialTheme.colorScheme.onBackground
	val muted = MaterialTheme.colorScheme.onSurfaceVariant
	val listState = rememberLazyListState()

	Box(modifier = Modifier.fillMaxSize()) {
		dev.ikna.ui.theme.IknaBrandPatternBackdrop(intensity = 0.65f)
		Column(modifier = Modifier.fillMaxSize().padding(bottom = BarHeight)) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.height(BarHeight)
					.padding(horizontal = Space.sm),
				verticalAlignment = Alignment.CenterVertically
			) {
				Text(
					text = S.t("cat.001"),
					style = MaterialTheme.typography.titleMedium,
					fontWeight = FontWeight.SemiBold,
					modifier = Modifier.padding(start = Space.xs)
				)
			}

			val list = index
			val activeCollection = filter.collection.ifEmpty { COLLECTION_EVERYDAY }
			val collectionCounts = remember(list) {
				if (list == null) emptyMap()
				else CATALOG_COLLECTIONS.associateWith { collectionDeckCount(list, it) }
			}
			val filteredDecks = remember(list, filter) {
				if (list == null) emptyList() else decksFor(list, filter)
			}

			// Keep work/state above the lazy viewport: scrolling a row out never cancels its download.
			LazyColumn(
				state = listState,
				modifier = Modifier
					.weight(1f)
					.fillMaxWidth()
					.padding(horizontal = Edge)
			) {
				item(key = "catalog-intro") {
					Column(Modifier.fillMaxWidth()) {
						Spacer(Modifier.height(Space.md))
						Text(
							text = S.t("cat.002"),
							style = MaterialTheme.typography.bodyMedium
						)
					}
				}
				if (loading) {
					item(key = "catalog-loading") {
						Column(Modifier.fillMaxWidth()) {
							Spacer(Modifier.height(Space.lg))
							Text(
								text = S.t("cat.003"),
								style = MaterialTheme.typography.labelLarge,
								color = ink
							)
						}
					}
				} else if (list == null) {
					item(key = "catalog-error") {
						Column(Modifier.fillMaxWidth()) {
							// A list that did not arrive is not an error to be explained away:
							// the same page can be read in a browser, and the deck that ships
							// with the app is still there.
							Spacer(Modifier.height(Space.lg))
							Text(
								text = S.t("cat.004"),
								style = MaterialTheme.typography.bodyMedium,
								color = muted
							)
							Spacer(Modifier.height(Space.md))
							IknaWideButton(
								label = S.t("cat.006"),
								filled = true,
								onClick = { scope.launch { load() } }
							)
							Spacer(Modifier.height(Space.sm))
							IknaWideButton(
								label = S.t("cat.005"),
								onClick = { openPage(context) }
							)
						}
					}
				} else {
					val collectionHasDecks = (collectionCounts[activeCollection] ?: 0) > 0
					item(key = "catalog-filters") {
						Column(Modifier.fillMaxWidth()) {
							Spacer(Modifier.height(Space.md))
							IknaCatalogCollectionTabs(
								selectedCollection = activeCollection,
								counts = collectionCounts,
								onSelect = { picked ->
									filter = normalizeCatalogFilter(list, filter.copy(collection = picked))
									openId = null
								}
							)

							if (collectionHasDecks) {
								val learnableOptions = remember(list, activeCollection) {
									learnableLangs(list, activeCollection)
								}
								val meaningOptions = remember(list, filter.lang, activeCollection) {
									meaningLangsFor(list, filter.lang, activeCollection)
								}
								val subjects = remember(list, filter) {
									subjectsFor(list, filter)
								}
								val levels = remember(list, filter) {
									levelsFor(list, filter)
								}
								val tier = remember(list, filter.lang, filter.meaningLang, activeCollection) {
									tierOf(list, filter.lang, filter.meaningLang, activeCollection)
								}
								Spacer(Modifier.height(Space.lg))

								Text(
									text = S.t("cat.007"),
									style = MaterialTheme.typography.labelMedium,
									color = muted
								)
								Spacer(Modifier.height(Space.sm))
								CodeChips(
									options = learnableOptions,
									current = filter.lang,
									onPick = { picked ->
										// Keep only dependent answers offered for this language.
										filter = normalizeCatalogFilter(list, filter.copy(lang = picked))
										openId = null
									}
								)

								Spacer(Modifier.height(Space.md))
								Text(
									text = S.t("cat.008"),
									style = MaterialTheme.typography.labelMedium,
									color = muted
								)
								Spacer(Modifier.height(Space.sm))
								CodeChips(
									options = meaningOptions,
									current = filter.meaningLang,
									onPick = { picked ->
										filter = normalizeCatalogFilter(list, filter.copy(meaningLang = picked))
										openId = null
									}
								)

								if (subjects.isNotEmpty()) {
									Spacer(Modifier.height(Space.md))
									Text(
										text = S.t("cat.009"),
										style = MaterialTheme.typography.labelMedium,
										color = muted
									)
									Spacer(Modifier.height(Space.sm))
									PickChips(
										options = subjects,
										label = { it },
										current = filter.subject,
										onPick = { picked -> filter = normalizeCatalogFilter(list, filter.copy(subject = picked)) }
									)
								}

								if (levels.isNotEmpty()) {
									Spacer(Modifier.height(Space.md))
									Text(
										text = S.t("cat.010"),
										style = MaterialTheme.typography.labelMedium,
										color = muted
									)
									Spacer(Modifier.height(Space.sm))
									PickChips(
										options = levels,
										label = { levelLabel(it) },
										current = filter.level,
										onPick = { picked -> filter = normalizeCatalogFilter(list, filter.copy(level = picked)) }
									)
								}

								// What the pipeline measured for this pair, said before the list
								// rather than discovered by scrolling it.
								if (filter.lang.isNotEmpty() && filter.meaningLang.isNotEmpty()) {
									Spacer(Modifier.height(Space.md))
									Text(
										text = when (tier) {
											TIER_FULL -> S.t("cat.012")
											null -> S.t("cat.014")
											else -> S.t("cat.013")
										},
										style = MaterialTheme.typography.bodySmall,
										color = muted
									)
								}

								dev.ikna.ui.theme.IknaEditorialBracket(
									direction = dev.ikna.ui.theme.IknaBracketDirection.DOWN,
									verticalPadding = Space.xs
								)
							} else {
								Spacer(Modifier.height(Space.md))
							}
						}
					}
					val decks = filteredDecks
					if (decks.isEmpty()) {
						item(key = "catalog-empty") {
							if (!collectionHasDecks) {
								IknaCatalogCollectionEmptyState(
									collection = activeCollection,
									onOpenEveryday = {
										filter = normalizeCatalogFilter(list, filter.copy(collection = COLLECTION_EVERYDAY))
										openId = null
									}
								)
							} else {
								Column(Modifier.fillMaxWidth()) {
									Text(
										text = S.t("cat.030"),
										style = MaterialTheme.typography.bodyMedium,
										color = muted
									)
									Spacer(Modifier.height(Space.lg))
									IknaLatticePlaceholder()
								}
							}
						}
					} else {
						itemsIndexed(decks, key = { _, deck -> "deck:${deck.id}" }, contentType = { _, _ -> "deck" }) { idx, deck ->
							Column(Modifier.fillMaxWidth()) {
								val packId = remember(deck.id) { catalogPackId(deck.id) }
								// Only the downloading row should observe byte updates.
								val busy = busyId == deck.id
								IknaCatalogDeckRow(
									deck = deck,
									resultNote = notes[deck.id],
									planRefreshFailed = planRefreshFailures[deck.id] == true,
									onRetryPlan = { scope.launch { refreshStudyPlan(deck.id) } },
									open = openId == deck.id,
									installed = packId in installed,
									busy = busy,
									blocked = (busyId != null && !busy) || previewLoading,
									importing = busy && importing,
									fraction = if (busy) progressFractionOf(readBytes, totalBytes) else 0f,
									percent = if (busy) progressPercentOf(readBytes, totalBytes) else 0,
									previewLoading = previewLoading && previewId == deck.id,
									previewFailed = previewFailed && previewId == deck.id,
									previewCards = if (previewId == deck.id) previewCards else emptyList(),
									onOpen = {
										val next = if (openId == deck.id) null else deck.id
										openId = next
										if (next != previewId) {
											previewToken++
											previewId = null
											previewLoading = false
											previewFailed = false
											previewCards = emptyList()
										}
									},
									onPreview = { preview(deck) },
									onSource = { id -> openTatoeba(context, id) },
									onInstall = { install(deck) }
								)
								if (idx < decks.lastIndex) {
									dev.ikna.ui.theme.IknaListDivider(verticalPadding = Space.sm)
								} else {
									Spacer(Modifier.height(Space.md))
								}
							}
						}
					}
					item(key = "catalog-footer") {
						Column(Modifier.fillMaxWidth()) {
							if (list.builtAt.isNotEmpty()) {
								Spacer(Modifier.height(Space.sm))
								Text(
									text = S.t("cat.026") + list.builtAt,
									style = MaterialTheme.typography.labelMedium,
									color = muted
								)
							}
						}
					}
				}
				item(key = "catalog-bottom-space") { Spacer(Modifier.height(Space.xxl)) }
			}
		}
		dev.ikna.ui.theme.IknaScrollToTopButton(
			listState = listState,
			modifier = Modifier
				.align(Alignment.BottomEnd)
				.padding(end = Edge, bottom = BarHeight + Space.md)
		)
		IknaBottomBar(modifier = Modifier.align(Alignment.BottomCenter)) {
			IknaIconButton(glyph = IknaGlyph.BACK, onClick = onBack, label = S.t("a11y.001"))
		}
	}
}

/**
 * One deck, folded.
 *
 * The title and how much is in it on the row; the licence, who is credited and
 * where it came from under it, before there is anything to press. That order is
 * the point: a licence shown after a download is a licence nobody read.
 */




/** Language codes, four to a row, the way the deck languages are already asked. */
@Composable
private fun CodeChips(
	options: List<String>,
	current: String,
	onPick: (String) -> Unit
) {
	PickChips(
		options = options,
		label = { it.uppercase() },
		current = current,
		onPick = onPick
	)
}

/**
 * A row of answers with "any" first.
 *
 * Tapping the selected one clears it, so a filter can always be undone by
 * pressing the thing that set it -- there is no reset button anywhere in this app
 * and this screen is not the place to invent one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickChips(
	options: List<String>,
	label: (String) -> String,
	current: String,
	onPick: (String) -> Unit
) {
	val all = listOf("") + options
	// Four chips to a row was a guess about how wide a word is, and the guess
	// was wrong in Russian: «продвинутый» is wider than a quarter of the screen, so
	// the last chip in the row had its final letters cut off inside its own
	// border. Now the row wraps when the next chip does not fit, which makes
	// the layout a question for the text and the screen rather than for a
	// number typed here -- and it holds in all three languages of the app.
	FlowRow(
		modifier = Modifier.fillMaxWidth(),
		horizontalArrangement = Arrangement.spacedBy(Space.sm),
		verticalArrangement = Arrangement.spacedBy(Space.sm)
	) {
		all.forEach { option ->
			IknaChip(
				label = if (option.isEmpty()) S.t("cat.011") else label(option),
				selected = current == option,
				onClick = { onPick(if (current == option) "" else option) }
			)
		}
	}
}

private fun levelLabel(level: String): String = when (level) {
	"beginner" -> S.t("cat.027")
	"middle" -> S.t("cat.028")
	"advanced" -> S.t("cat.029")
	else -> level
}

/** The same list in a browser, for when the app could not fetch it. */
private fun openPage(context: Context) {
	runCatching {
		context.startActivity(
			Intent(Intent.ACTION_VIEW, Uri.parse(CATALOG_PAGE_URL))
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		)
	}
}

private fun openTatoeba(context: Context, id: String) {
	val url = tatoebaSentenceUrl(id) ?: return
	runCatching {
		context.startActivity(
			Intent(Intent.ACTION_VIEW, Uri.parse(url))
				.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		)
	}
}
