#!/usr/bin/env python3
"""Offline source contracts; not a Kotlin compiler or a screenshot test."""
import os
from pathlib import Path
import json
import re
import sqlite3
import unittest

ROOT = Path(__file__).resolve().parents[1]
SHARED = ROOT / 'shared/src/jvmShared/kotlin/dev/ikna'
ANDROID = ROOT / 'app/src/main/java/dev/ikna'
DESKTOP = ROOT / 'desktop/src/main/kotlin/dev/ikna/desktop'


def read(base, name):
    return (base / name).read_text(encoding='utf-8')


def interface_locale_suffixes():
    text_dir = SHARED / 'ui/text'
    return sorted(path.stem.removeprefix('Strings') for path in text_dir.glob('Strings??.kt'))


class DesignContracts(unittest.TestCase):
    def test_interface_icons_are_drawn_instead_of_rendered_as_characters(self):
        graphical = re.compile(r'[\u2190-\u21ff\u2300-\u23ff\u25a0-\u27bf\ufe0f\U0001f000-\U0001faff]')
        literal = re.compile(r'"(?:\\.|[^"\\])*"')
        violations = []
        for directory in (SHARED / 'ui', ANDROID / 'ui', DESKTOP):
            for path in directory.rglob('*.kt'):
                for number, line in enumerate(path.read_text(encoding='utf-8').splitlines(), 1):
                    if line.lstrip().startswith(('//', '*')):
                        continue
                    for value in literal.findall(line):
                        value = re.sub(r'\\u([0-9a-fA-F]{4})', lambda match: chr(int(match[1], 16)), value)
                        # These values spell physical keyboard keys in shortcut text.
                        if path.name == 'HotkeyInput.kt' or '"pc.002" to' in line:
                            value = value.translate(str.maketrans('', '', '←→↑↓'))
                        if graphical.search(value):
                            violations.append(f'{path.relative_to(ROOT)}:{number}: {value}')
        self.assertEqual([], violations)

    def test_windows_title_bar_is_themed_and_other_frames_stay_native(self):
        main = read(DESKTOP, 'Main.kt')
        bar = read(DESKTOP, 'WindowTitleBar.kt')
        shell = read(DESKTOP, 'Shell.kt')
        for text in ['WindowDecoration.Undecorated(', 'WindowDecoration.SystemDefault',
                     'IknaWindowResizeOverlay(windowState)', 'resizable = true',
                     'windowState.placement != WindowPlacement.Fullscreen',
                     'IknaWindowTitleBar(', 'toggleMaximize',
                     'onCloseRequest = closeWindow', 'geometryMemory.floatingSize',
                     'geometryMemory.floatingPosition', 'placementMemory.persisted(current)',
                     'LaunchedEffect(windowState.placement)', 'geometryMemory.requestRestore()',
                     'geometryMemory.restoreAfterNativeResize(window, windowState)',
                     'window.removeComponentListener(listener)']:
            self.assertIn(text, main)
        self.assertNotIn('LaunchedEffect(windowState.placement, windowState.size, windowState.position)', main)
        self.assertNotIn('resizable = !customTitleBar || windowState.placement', main)
        for text in ['if (state.placement == WindowPlacement.Floating)',
                     'WindowDraggableArea(modifier = titleModifier)',
                     'Box(modifier = titleModifier) { titleContent() }',
                     'state.isMinimized = true', 'WindowPlacement.Maximized',
                     'WindowPlacement.Floating', 'PointerEventPass.Initial',
                     'LocalWindowInfo', 'Role.Button', 'IknaWordmark(',
                     'palette.background', 'collectIsFocusedAsState']:
            self.assertIn(text, bar)
        self.assertNotIn('.consume(', bar)
        self.assertIn('titleBar(palette, ready && settings.onboardingDone && !firstRunVisible && !deckHeadingVisible)', shell)
        self.assertLess(shell.index('IknaTheme('), shell.index('titleBar(palette, ready && settings.onboardingDone && !firstRunVisible && !deckHeadingVisible)'))
        self.assertLess(main.index('runBlocking {\n        runCatching { container.install()'),
                        main.index('    application {'))

    def test_window_controls_are_named_in_all_locales(self):
        for language in interface_locale_suffixes():
            source = read(SHARED, 'ui/text/Strings' + language + '.kt')
            for number in range(17, 21):
                self.assertIn('"pc.%03d" to ' % number, source)

    def test_model_controls_are_not_exposed(self):
        for base, name in [(ANDROID, 'ui/settings/SettingsScreen.kt'), (DESKTOP, 'SettingsPane.kt')]:
            source = read(base, name)
            for forbidden in ['LocalOptimizerPanel', 'grading.001', 'grading.002', 'setDerivedGrading', 'applyCandidate', 'setEnabled']:
                self.assertNotIn(forbidden, source)
        self.assertFalse((SHARED / 'ui/settings/LocalOptimizerPanel.kt').exists())

    def test_automatic_policy_starts_in_both_containers(self):
        for base, name in [(ANDROID, 'AppContainer.kt'), (DESKTOP, 'DesktopContainer.kt')]:
            source = read(base, name)
            for required in ['AutomaticLearningPolicy.DERIVED_WHEN_READY', 'optimizer.initialize()', 'optimizer.startAutomatic', 'observeOptimizerChanges()']:
                self.assertIn(required, source)
            self.assertNotIn('derivedGradingEnabled = { settings.current()', source)

    def test_automatic_worker_has_quiet_period_and_backoff(self):
        source = read(SHARED, 'data/repo/LocalOptimizer.kt')
        for required in ['Channel.CONFLATED', 'withTimeoutOrNull(20_000L)', 'delay(3_600_000L)', 'automaticRetryNotBefore', 'job.join()', 'fresh != before.latest', 'applyCandidateAt(generation)']:
            self.assertIn(required, source)
        self.assertIn('86_400_000L', read(SHARED, 'domain/optimizer/AutomaticLearningPolicy.kt'))

    def test_generation_and_fingerprint_guards_remain(self):
        source = read(SHARED, 'data/repo/LocalOptimizer.kt')
        self.assertIn('candidate.sourceFingerprint == input().fingerprint', source)
        self.assertIn('job.isCancelled || generation != epoch.get()', source)
        self.assertIn('epoch.incrementAndGet(); active.set(defaults)', source)
        self.assertIn('source.fingerprint != input().fingerprint', source)

    def test_same_stats_renderer_and_empty_states(self):
        for base, name in [(ANDROID, 'ui/stats/StatsScreen.kt'), (DESKTOP, 'StatsPane.kt')]:
            platform = read(base, name)
            self.assertIn('IknaStudyStatsContent(', platform)
            self.assertIn('IknaStatsLoadFailure', platform)
            self.assertIn('catch (cancelled: CancellationException)', platform)
            # Statistics describes evidence; today's governor load already lives
            # on the deck screen and must never come back as a quota here.
            for forbidden in ['currentDailyTarget()', 'normIsMeasured()', 'knownWordCount()', 'answeredToday()']:
                self.assertNotIn(forbidden, platform)
        source = read(SHARED, 'ui/stats/StudyStatsContent.kt')
        for required in ['StudyMetric(', 'StudyTargetGroup(', 'firstRecordedTargets',
                         'repeatAnswers', 'unclassifiedAnswers', 'study.020', 'study.021']:
            self.assertIn(required, source)
        for retired in ['ActivityMap(', 'HourBars(', 'ForecastBars(', 'Minutes(', 'retention']:
            self.assertNotIn(retired, source)

    def test_stats_history_uses_global_targets_and_best_hour_waits_for_evidence(self):
        dao = read(SHARED, 'data/db/Daos.kt')
        repo = read(SHARED, 'data/repo/LearningRepository.kt')
        stats = read(SHARED, 'data/repo/LearningStatsService.kt')
        self.assertIn('COUNT(DISTINCT chunkId)', dao)
        self.assertIn('LearningStatsService.readDigestReviews(reviewDao, now, activeHistoryCutoff())', repo)
        self.assertIn('sinceAfter(now - STATS_WINDOW_DAYS * DAY_MS, cutoff)', stats)
        self.assertIn('it.prevIsNew == false', stats)
        self.assertIn('return statsService.statsDigest(reviews)', repo)
        self.assertIn('targetsWithHistory = reviewDao.distinctTargetCount()', stats)
        self.assertIn('totalAnswers = reviewDao.total()', stats)
        self.assertIn('HOUR_MIN_BUCKETS = 3', stats)
        self.assertIn('confidentHours.size >= HOUR_MIN_BUCKETS', stats)

    def test_settings_navigation_and_section_order(self):
        mobile = read(ANDROID, 'ui/settings/SettingsScreen.kt')
        desktop = read(DESKTOP, 'SettingsPane.kt')
        for source in [mobile, desktop]:
            self.assertIn('IknaSettingsCategoryTabs(', source)
            self.assertIn('IknaSettingsGroup(', source)
            self.assertIn('IknaSettingsSection(', source)
            self.assertIn('when (selectedSection)', source)
        self.assertIn('IknaSettingsSidebar(', desktop)
        actual = re.findall(r'\b(ID_\w+) -> \{', mobile)
        declared = re.findall(r'^    (ID_\w+) to "set\.', mobile, re.M)
        self.assertEqual(actual, declared)
        self.assertEqual(len(actual), 9)
        self.assertLess(desktop.index('"update" -> {'), desktop.index('"data" -> {'))
        self.assertIn('verticalScrolling', read(SHARED, 'ui/settings/SettingsChrome.kt'))
        self.assertNotIn('setShowWordmark(', mobile + desktop)
        shell = read(DESKTOP, 'Shell.kt')
        mobile_decks = read(ANDROID, 'ui/decks/DecksScreen.kt')
        self.assertNotIn('settings.showWordmark', shell + mobile_decks)
        # Shell keeps one temporary loading wordmark; the desktop home footer has none.
        self.assertEqual(1, shell.count('IknaWordmark('))
        home_chrome = read(SHARED, 'ui/decks/HomeChrome.kt')
        self.assertIn('IknaWordmark(modifier = Modifier.alignBy { it.measuredHeight }, height = 16.dp)', home_chrome)
        self.assertIn('Modifier.alignByBaseline()', home_chrome)
        self.assertIn('dockAtTop = settings.homeDockAtTop', shell + mobile_decks)

    def test_desktop_hotkeys_are_captured_not_typed(self):
        settings = read(DESKTOP, 'SettingsPane.kt')
        editor = read(DESKTOP, 'HotkeySettings.kt')
        key_input = read(DESKTOP, 'HotkeyInput.kt')
        store = read(SHARED, 'data/prefs/SettingsStore.kt')
        backup = read(SHARED, 'data/export/SettingsBackup.kt')
        hotkeys = read(SHARED, 'data/prefs/Hotkeys.kt')
        self.assertIn('"keys" -> {', settings)
        self.assertIn('PRIMARY_HOTKEY_ACTIONS = listOf(HotkeyAction.MISS, HotkeyAction.KNOW)', editor)
        for required in ['onPreviewKeyEvent', 'animateDpAsState(', 'AnimatedVisibility(',
                         'HotkeyBindings.conflictingAction', 'keys.014', 'keys.021']:
            self.assertIn(required, editor)
        self.assertNotIn('BasicTextField', editor)
        for required in ['tokens.size > 3', 'isReservedGlobalHotkey', 'Key.DirectionLeft',
                         'Key.DirectionRight', 'Key.One, Key.NumPad1',
                         'HotkeyCaptureProblem.UNSUITABLE_KEY',
                         'token.startsWith("CHAR_")']:
            self.assertIn(required, key_input)
        self.assertIn('stringPreferencesKey("hotkeysV1")', store)
        self.assertIn('"miss=A;know=D;reveal=SPACE;undo=Z"', hotkeys)
        self.assertIn('UNSUITABLE_HOTKEY_MAIN_TOKENS', hotkeys)
        self.assertIn('store.setHotkeys(snapshot.hotkeys)', backup)
        for forbidden in ['HotkeyAction.AGAIN', 'HotkeyAction.HARD',
                          'HotkeyAction.GOOD', 'HotkeyAction.EASY']:
            self.assertNotIn(forbidden, editor)

    def test_deck_marks_and_phonetics_are_real(self):
        for base, name in [(ANDROID, 'ui/decks/DeckScreen.kt'), (DESKTOP, 'DeckPane.kt')]:
            source = read(base, name)
            for required in ['IknaDeckAppearance(', 'Phonetics.sample(', 'current.hasPhonetics', 'deck.language_unknown']:
                self.assertIn(required, source)
        self.assertIn('FlowRow(', read(SHARED, 'ui/decks/PromptControls.kt'))
        mark = read(SHARED, 'ui/decks/DeckMark.kt')
        repo = read(SHARED, 'data/repo/DeckRepository.kt')
        for required in ['fun deckSealCells(deckId: String, installedAt: Long)',
                         'fun deckSealHighlights(deckId: String, installedAt: Long)']:
            self.assertIn(required, mark)
        self.assertNotIn('languageSealCells', mark)
        self.assertIn('installedAt = pack.installedAt', repo)
        renderer = read(SHARED, 'ui/decks/DeckList.kt')
        self.assertIn('deckSealCells(deck.id, deck.installedAt)', renderer)
        self.assertIn('deckSealHighlights(deck.id, deck.installedAt)', renderer)
        android_home = read(ANDROID, 'ui/decks/DecksScreen.kt')
        self.assertIn('IknaDeckRow(', android_home)
        self.assertNotIn('private fun DeckMark(', android_home)

    def test_session_uses_shared_quiet_chrome(self):
        for base, name in [(ANDROID, 'ui/session/SessionScreen.kt'), (DESKTOP, 'SessionPane.kt')]:
            source = read(base, name)
            for required in ['IknaSessionTopBar(', 'IknaSessionEmptyState(', 'IknaSessionUndoBar(', 'catalogCardReport', 'tatoebaSentenceUrl', 'IknaDialog(']:
                self.assertIn(required, source)
        source = read(DESKTOP, 'SessionPane.kt')
        self.assertIn('if (result.isSuccess)', source)
        self.assertIn('!loading && !saving', source)
        self.assertIn('HotkeyAction.UNDO', source)
        self.assertIn('if (revealed) requestKeyboardSwipe(Rating.AGAIN)', source)
        self.assertIn('if (revealed) requestKeyboardSwipe(Rating.GOOD)', source)
        self.assertIn('LaunchedEffect(revealed, current?.card?.key)', source)
        self.assertIn('if (revealed) runCatching { focus.requestFocus() }', source)
        card = read(SHARED, 'ui/session/CardStack.kt')
        self.assertIn('snapshotFlow { flying.value }.first { active -> !active }', card)
        self.assertIn('if (revealedNow.value && !savingNow.value && currentKey.value == key)', card)
        self.assertNotIn('revealNow.value(INPUT_KEYBOARD)', card)
        self.assertIn('HotkeyBindings.decode(settings.hotkeys)', source)
        self.assertIn('ProgrammaticSwipe', source)
        self.assertIn('requestKeyboardSwipe(Rating.AGAIN)', source)
        self.assertIn('requestKeyboardSwipe(Rating.GOOD)', source)
        self.assertIn('cardWidthPx * 0.08f', source)
        self.assertIn('.coerceIn(40f, 112f)', source)

    def test_source_aware_search_and_catalog_are_shared(self):
        for base, name in [(ANDROID, 'ui/search/DeckSearchScreen.kt'), (DESKTOP, 'SearchPane.kt')]:
            self.assertIn('IknaSearchResult(', read(base, name))
        for base, name in [(ANDROID, 'ui/catalog/CatalogScreen.kt'), (DESKTOP, 'CatalogPane.kt')]:
            self.assertIn('IknaCatalogDeckRow(', read(base, name))
        self.assertIn('if (token != request)', read(DESKTOP, 'SearchPane.kt'))
        self.assertIn('request == previewToken', read(DESKTOP, 'CatalogPane.kt'))

    def test_model_path_and_paste_cost_are_bounded(self):
        source = read(DESKTOP, 'AddDeckPane.kt')
        for required in ['if (modelWay)', 'ClasspathAssets.open', 'fillSubjectPrompt(', 'fillPrompt(', 'lineSequence().take(40)', '1_600_000', 'clipboard.getText()', 'inferLanguage = !(modelWay && subject)']:
            self.assertIn(required, source)
        self.assertIn('firstProblem', read(SHARED, 'ui/decks/ImportDescription.kt'))
        self.assertIn('firstWarning', read(SHARED, 'ui/decks/ImportDescription.kt'))
        self.assertIn('showConfirmDialog', source)

    def test_desktop_geometry_is_not_a_phone_window(self):
        source = read(DESKTOP, 'Shell.kt')
        for required in ['maxWidth >= 900.dp', '380.dp', '340.dp', '300.dp', 'deckListState', '.clipToBounds()']:
            self.assertIn(required, source)
        for name in ['StatsPane', 'SettingsPane', 'DeckPane', 'SearchPane', 'CatalogPane', 'AddDeckPane', 'AnkiPane', 'BackupPane']:
            self.assertRegex(read(DESKTOP, name + '.kt'), r'Desktop(?:ScrollablePane|LazyPane|PaneFrame)\(')
        self.assertIn('readingWidth: Dp = 760.dp', read(DESKTOP, 'PaneChrome.kt'))
        self.assertIn('IknaBottomBar', read(DESKTOP, 'PaneChrome.kt'))

    def test_button_appearance_has_one_implementation(self):
        source = read(DESKTOP, 'Widgets.kt')
        button = source[source.index('fun IknaButton('):source.index('fun RailButton(')]
        self.assertIn('IknaWideButton(', button)
        self.assertIn('height = 38.dp, fillWidth = false', button)
        self.assertNotIn('.border(', button)
        self.assertIn('fillWidth: Boolean = true', read(SHARED, 'ui/theme/Flat.kt'))

    def test_shared_ui_has_no_android_or_desktop_host_dependency(self):
        names = ['stats/StatsContent.kt', 'settings/SettingsChrome.kt', 'catalog/CatalogRows.kt', 'search/SearchResult.kt', 'session/SessionChrome.kt', 'session/SessionUiState.kt', 'decks/DeckAppearance.kt', 'decks/DeckLangs.kt', 'decks/DeckPrompt.kt', 'decks/PromptControls.kt', 'decks/ImportDescription.kt']
        for name in names:
            source = read(SHARED, 'ui/' + name)
            self.assertNotRegex(source, r'^import (?:android\.|dev\.ikna\.(?:desktop\.|AppContainer))', name)
            self.assertNotIn('LocalContext', source)

    def test_all_locales_have_overwrite_confirmation(self):
        for language in interface_locale_suffixes():
            self.assertIn('"file.001" to ', read(SHARED, 'ui/text/Strings' + language + '.kt'))

    def test_interface_language_registry_drives_both_targets(self):
        registry = read(SHARED, 'ui/text/UiLanguages.kt')
        self.assertEqual(registry.count('UiLanguage(LANG_'), 7)
        for required in ['LANG_PT, "PORTUGUÊS (BR)"', 'STRINGS_PT',
                         'QuantityRule.SLAVIC', 'QuantityRule.ONE_OTHER']:
            self.assertIn(required, registry)
        strings = read(SHARED, 'ui/text/Strings.kt')
        self.assertIn('uiLanguage(raw)?.code ?: LANG_EN', strings)
        self.assertIn('uiLanguage(lang)?.strings ?: STRINGS_EN', strings)
        quantity = read(SHARED, 'ui/text/QuantityText.kt')
        self.assertIn('uiLanguage(S.lang)?.quantityRule', quantity)
        for base, name in [(ANDROID, 'ui/settings/SettingsScreen.kt'), (DESKTOP, 'SettingsPane.kt')]:
            source = read(base, name)
            self.assertIn('UI_LANGUAGES.map { it.code }', source)
            self.assertIn('uiLanguageLabel(code)', source)

    def test_browse_control_stays_visible_and_explains_why(self):
        flat = read(SHARED, 'ui/theme/Flat.kt')
        for required in ['IknaGlyph.BROWSE ->', 's * 0.78f', 's * 0.61f',
                         's * 0.44f', 'val x = s * 0.11f']:
            self.assertIn(required, flat)
        self.assertNotIn('IknaGlyph.STACK', flat)
        self.assertNotIn('crossed: Boolean', flat)
        source = read(SHARED, 'ui/decks/DeckList.kt')
        actions = source.split('fun IknaDeckActions(', 1)[1].split('fun IknaDeckProgress(', 1)[0]
        self.assertIn('IknaWideButton(label = S.t("a11y.012"), onClick = onBrowse', actions)
        for base, name in [(ANDROID, 'ui/decks/DeckScreen.kt'), (DESKTOP, 'DeckPane.kt')]:
            source = read(base, name)
            self.assertIn('IknaDeckActions(', source)
            self.assertIn('BrowseUnavailableReason.CHECK_FAILED', source)
            self.assertIn('browseUnavailableText(latest)', source)
            self.assertIn('if (latest.available)', source)
            self.assertNotIn('LOAD_GUARD', source)
        transient = read(SHARED, 'ui/theme/TransientNotice.kt')
        self.assertIn('NOTICE_MILLIS = 5_000L', transient)
        self.assertIn('widthIn(max = 560.dp)', transient)

    def test_browse_is_vertical_feed_not_a_swipe_session(self):
        android = read(ANDROID, 'ui/session/BrowseScreen.kt')
        desktop = read(DESKTOP, 'BrowsePane.kt')
        card = read(SHARED, 'ui/session/BrowseCard.kt')
        visibility = read(SHARED, 'ui/session/BrowseVisibility.kt')
        repository = read(SHARED, 'data/repo/LearningRepository.kt')
        reader = read(SHARED, 'data/repo/BrowseReader.kt')
        for source in [android, desktop]:
            for required in ['LazyColumn(', 'BrowseFeedCard(', 'browseMeaningfullyVisibleIndices(']:
                self.assertIn(required, source)
            for forbidden in ['BrowseableCard(', 'DirectionRight', 'SWIPE_THRESHOLD']:
                self.assertNotIn(forbidden, source)
        for required in ['browseMarked(card.prompt', 'text = card.answer',
                         'if (!transcription.isNullOrBlank())', 'sourceLabel']:
            self.assertIn(required, card)
        self.assertNotIn('detectDragGestures', card)
        self.assertNotIn('pointerInput', card)
        self.assertIn('visible * 2 >= reference', visibility)
        self.assertIn('val cards = browseCandidates(', reader)
        self.assertNotIn('insertBrowseExposure(first', repository + reader)

    def test_browse_credit_is_cumulative_global_and_honest(self):
        policy = read(SHARED, 'domain/session/BrowsePolicy.kt')
        repository = read(SHARED, 'data/repo/LearningRepository.kt')
        reader = read(SHARED, 'data/repo/BrowseReader.kt')
        settings = read(SHARED, 'data/prefs/SettingsStore.kt')
        daos = read(SHARED, 'data/db/Daos.kt')
        notice = read(SHARED, 'ui/session/BrowseNotice.kt')
        for required in ['POINTS_PER_BROWSE = 3', 'MAX_BANK_POINTS =',
                         'fun settleCredits(', 'day > previous',
                         'GovernorReason.FIRST_RUN,', 'MIN_SUCCESSFUL_REVIEW_DAYS = 3']:
            self.assertIn(required, policy)
        for forbidden in ['PLAN_TOO_SMALL', 'LOAD_GUARD', 'MIN_STABILITY_DAYS',
                          'fun quota(']:
            self.assertNotIn(forbidden, policy + repository + reader)
        for required in ['settleBrowseCreditPoints', 'clearBrowseCredits']:
            self.assertIn(required, repository)
        for required in ['browseDao.countAll()', 'BrowsePolicy.cardsForCredits(creditPoints)',
                         'BrowseAvailability.blocked(blockers)',
                         'successfulReviewTimesForChunks']:
            self.assertIn(required, reader)
        for required in ['browseEarnedPointsV1', 'browseExposureBaselineV1',
                         'browseLastExposureCountV1', 'browseCreditedDayV1',
                         'suspend fun settleBrowseCredits(',
                         'suspend fun clearBrowseCredits()']:
            self.assertIn(required, settings)
        self.assertIn('AND rating >= 3 AND', daos)
        self.assertIn('SELECT COUNT(*) FROM browse_exposures', daos)
        self.assertIn('availability.blockers', notice)
        self.assertIn('joinToString(separator = "\\n")', notice)
        for base, name in [(ANDROID, 'AppContainer.kt'), (DESKTOP, 'DesktopContainer.kt')]:
            container = read(base, name)
            self.assertIn('learningRepository.settleBrowseCreditPoints', container)
            self.assertIn('settings.settleBrowseCredits(', container)
            self.assertIn('learningRepository.clearBrowseCredits', container)

    def test_desktop_wipe_clears_the_whole_database_and_returns_to_first_run(self):
        android = read(ANDROID, 'AppContainer.kt')
        desktop = read(DESKTOP, 'DesktopContainer.kt')
        settings = read(DESKTOP, 'SettingsPane.kt')
        database = read(SHARED, 'data/db/IknaDatabase.kt')
        factory = read(SHARED, 'data/db/IknaDatabaseFactory.kt')
        daos = read(SHARED, 'data/db/Daos.kt')
        self.assertIn('suspend fun wipeDatabase()', android)
        self.assertIn('db.wipeAllData()', android)
        for required in ['suspend fun wipeAllData()', 'db.wipeAllData()',
                         'settings.clearAll()']:
            self.assertIn(required, desktop)
        self.assertIn('abstract fun wipeDao(): WipeDao', database)
        for required in ['suspend fun IknaDatabase.wipeAllData()',
                         'inTransaction {', 'val wipe = wipeDao()']:
            self.assertIn(required, factory)
        wipe_dao = daos.split('interface WipeDao {', 1)[1]
        wiped_tables = set(re.findall(r'@Query\("DELETE FROM ([a-z_]+)"\)', wipe_dao))
        schema = read(ROOT, 'app/schemas/dev.ikna.data.db.IknaDatabase/14.json')
        schema_tables = set(re.findall(r'"tableName"\s*:\s*"([a-z_]+)"', schema))
        self.assertEqual(schema_tables - {"profile_origin"}, wiped_tables)
        self.assertIn("profile_origin", schema_tables)
        self.assertNotIn("DELETE FROM profile_origin", daos)
        self.assertIn("wipe.clearProfileSyncOperations()", factory)
        self.assertEqual(17, len(wiped_tables))
        self.assertTrue({"journal_stream", "journal_event_index", "journal_checkpoint"} <= wiped_tables)
        self.assertNotIn('clearAllTables', android + desktop)
        self.assertIn('withContext(Dispatchers.IO)', settings)
        self.assertIn('container.wipeAllData()', settings)
        self.assertIn('onWiped()', settings)
        self.assertNotIn('container.deckRepository.delete(deck.id)', settings)

    def test_wipe_queries_clear_mutable_tables_and_preserve_slot_origin(self):
        schema_path = ROOT / 'app/schemas/dev.ikna.data.db.IknaDatabase/14.json'
        entities = json.loads(schema_path.read_text(encoding='utf-8'))['database']['entities']
        database = sqlite3.connect(':memory:')
        tables = []
        for entity in entities:
            table = entity['tableName']
            tables.append(table)
            database.execute(entity['createSql'].replace('${TABLE_NAME}', table))
            columns = database.execute(f'PRAGMA table_info("{table}")').fetchall()
            names = [f'"{column[1]}"' for column in columns]
            values = []
            for column in columns:
                affinity = (column[2] or 'TEXT').upper()
                if 'INT' in affinity:
                    values.append(1)
                elif any(kind in affinity for kind in ('REAL', 'FLOA', 'DOUB')):
                    values.append(1.0)
                elif 'BLOB' in affinity:
                    values.append(b'x')
                else:
                    values.append('x')
            marks = ','.join('?' for _ in values)
            database.execute(
                f'INSERT INTO "{table}" ({",".join(names)}) VALUES ({marks})',
                values
            )
        database.commit()
        self.assertTrue(all(database.execute(
            f'SELECT COUNT(*) FROM "{table}"'
        ).fetchone()[0] == 1 for table in tables))

        daos = read(SHARED, 'data/db/Daos.kt')
        wipe_dao = daos.split('interface WipeDao {', 1)[1]
        queries = re.findall(r'@Query\("(DELETE FROM [a-z_]+)"\)', wipe_dao)
        self.assertEqual(17, len(queries))
        database.execute('BEGIN')
        for query in queries:
            database.execute(query)
        database.commit()
        self.assertTrue(all(database.execute(
            f'SELECT COUNT(*) FROM "{table}"'
        ).fetchone()[0] == (1 if table == "profile_origin" else 0) for table in tables))
        self.assertEqual(('ok',), database.execute('PRAGMA integrity_check').fetchone())
        database.close()

    def test_desktop_first_launch_uses_the_mobile_onboarding_contract(self):
        shell = read(DESKTOP, 'Shell.kt')
        onboarding = read(DESKTOP, 'OnboardingPane.kt')
        android_onboarding = read(ANDROID, 'ui/onboarding/OnboardingScreen.kt')
        container = read(DESKTOP, 'DesktopContainer.kt')
        russian = read(SHARED, 'ui/text/StringsRu.kt')
        english = read(SHARED, 'ui/text/StringsEn.kt')
        for required in ['storedSettings == null', '!settings.onboardingDone',
                         'DesktopOnboardingPane(container)', 'resetForFirstRun()']:
            self.assertIn(required, shell)
        for required in ['"onb.001"', '"onb.003"', '"onb.005"', '"onb.011"',
                         'IknaOnboardingTitle(', 'branded = step == 0', 'IknaBrandPatternBackdrop(', 'container.completeOnboarding()',
                         'DesktopOnboardingSlide("onb.005", "onb.006")',
                         'DesktopOnboardingSlide("onb.011", "onb.012")',
                         'S.t("a11y.001")']:
            self.assertIn(required, onboarding)
        self.assertNotIn('GestureDemo(', onboarding)
        self.assertNotIn('GestureDemo(', android_onboarding)
        self.assertIn('Slide("onb.005", "onb.006")', android_onboarding)
        self.assertIn('Slide("onb.011", "onb.012")', android_onboarding)
        self.assertIn('IknaBrandPatternBackdrop(', android_onboarding)
        self.assertIn('S.t("a11y.001")', android_onboarding)
        for required in [
            '"onb.001" to "Это"',
            'современный рынок SRS-приложений',
            '"onb.003" to "Каждый день приложение собирает конечный план."',
            'План закончен - на сегодня всё.',
            '"onb.005" to "Сначала попробуй приложение и определи, нужно ли оно тебе."',
            'Ошибка здесь не наказывает тебя - она помогает приложению',
            '"onb.011" to "Прогресс хранится на устройстве."',
            'Я готов к критике и поддержу твои идеи, если они будут полезны.'
        ]:
            self.assertIn(required, russian)
        for line in russian.splitlines():
            if any(f'"{key}"' in line for key in
                   ('onb.001', 'onb.002', 'onb.003', 'onb.004',
                    'onb.005', 'onb.006', 'onb.011', 'onb.012')):
                self.assertNotIn('—', line)
        self.assertIn('"onb.001" to "This is"', english)
        branded_title = read(SHARED, 'ui/onboarding/OnboardingTitle.kt')
        self.assertIn('IknaWordmark(height = 22.dp', branded_title)
        self.assertIn('IknaWordmark(height = 44.dp', branded_title)
        self.assertEqual(2, branded_title.count('IknaWordmark('))
        self.assertIn('if (showWordmark)', read(DESKTOP, 'WindowTitleBar.kt'))
        for required in ['suspend fun completeOnboarding()',
                         'packLoader.installBundledPacks()',
                         'learningRepository.ensureDailyPlan()',
                         'settings.setOnboardingDone(true)']:
            self.assertIn(required, container)

    def test_undo_feedback_has_no_expiring_ui_timer(self):
        android = read(ANDROID, 'ui/session/SessionViewModel.kt')
        desktop = read(DESKTOP, 'SessionPane.kt')
        for source in (android, desktop):
            self.assertNotIn('UNDO_WINDOW_MS', source)
            self.assertNotIn('undoToken', source)
            self.assertNotIn('delay(6_000L)', source)
            self.assertIn('undoVisible = true', source)
            self.assertIn('undoVisible = false', source)
        self.assertIn('fun dismissUndo()', android)
        self.assertIn('onDismiss = { undoVisible = false }', desktop)

    def test_progress_counts_session_and_deck_and_preserves_subpercent(self):
        session = read(SHARED, 'ui/session/SessionChrome.kt')
        # The word "today" is gone from the session header by owner decision;
        # the counter stands alone and the trailing slot carries whatever joins
        # it (the desktop keyboard hint).
        for required in ['fun IknaTodayProgress(', 'text = "$done / $total"',
                         'trailing: (@Composable RowScope.() -> Unit)? = null']:
            self.assertIn(required, session)
        for base, name in [(ANDROID, 'ui/session/SessionScreen.kt'), (DESKTOP, 'SessionPane.kt')]:
            self.assertIn('IknaTodayProgress(', read(base, name))
        deck = read(SHARED, 'ui/decks/DeckList.kt')
        for required in ['fun IknaDeckProgress(', 'S.t("progress.002")',
                         'return if (percent == 0L) "<1%"']:
            self.assertIn(required, deck)
        self.assertIn('IknaDeckRow(', read(ANDROID, 'ui/decks/DecksScreen.kt'))
        for base, name in [(ANDROID, 'ui/decks/DeckScreen.kt'),
                           (DESKTOP, 'DeckPane.kt')]:
            self.assertIn('IknaDeckProgress(', read(base, name))

    def test_desktop_pane_titles_share_one_style(self):
        # Every desktop pane title reads in the same style: the wrappers own
        # the default and no pane overrides it, so a drifted size or weight is
        # a failing test rather than a surprise.
        chrome = read(DESKTOP, 'PaneChrome.kt')
        assert chrome.count('titleStyle: TextStyle = MaterialTheme.typography.headlineSmall') == 3
        for dp, _, fns in os.walk(ROOT / 'desktop' / 'src' / 'main' / 'kotlin'):
            for fn in fns:
                if not fn.endswith('.kt'):
                    continue
                text = (Path(dp) / fn).read_text(encoding='utf-8')
                assert 'titleStyle = MaterialTheme.typography.' not in text, \
                    os.path.relpath(Path(dp) / fn, ROOT)

    def test_compose_typography_references_have_imports(self):
        # Imported Android UI bodies can keep FontWeight.Medium while losing
        # their file-level imports. Check all three production source roots;
        # this guard supplements, and does not replace, the Kotlin compiler.
        symbols = {
            'FontWeight': 'androidx.compose.ui.text.font.FontWeight',
            'FontStyle': 'androidx.compose.ui.text.font.FontStyle',
            'TextAlign': 'androidx.compose.ui.text.style.TextAlign',
            'TextOverflow': 'androidx.compose.ui.text.style.TextOverflow',
            'TextDecoration': 'androidx.compose.ui.text.style.TextDecoration',
        }
        for base in [ANDROID, DESKTOP, SHARED]:
            for path in sorted(base.rglob('*.kt')):
                source = path.read_text(encoding='utf-8')
                imports = set(re.findall(r'^import ([\w.*]+)\s*$', source, re.M))
                body = re.sub(r'^import .*$|^package .*$', '', source, flags=re.M)
                body = re.sub(r'/\*.*?\*/|//[^\n]*|""".*?"""|"(?:\\.|[^"\\])*"',
                              '', body, flags=re.S)
                for symbol, qualified in symbols.items():
                    if not re.search(r'(?<![\w.])' + symbol + r'\b', body):
                        continue
                    package_wildcard = qualified.rsplit('.', 1)[0] + '.*'
                    with self.subTest(path=path.relative_to(ROOT), symbol=symbol):
                        self.assertTrue(qualified in imports or package_wildcard in imports,
                                        f'{path.relative_to(ROOT)} uses {symbol} without importing {qualified}')

    def test_junit_settings_contracts_use_the_same_executable_preflight(self):
        helper_path = 'app/src/test/java/dev/ikna/ui/SettingsSourceContracts.java'
        helper = read(ROOT, helper_path)
        cases = {
            'settings/SettingsLazyLayoutTest.kt': [
                'offscreenSettingsAreNotComposedEagerly',
                'jumpStripTargetsLazyItemsWithoutGlobalSectionMeasurement',
                'speechEngineWaitsUntilItsSectionIsVisible'],
            'theme/MotionPolishTest.kt': [
                'fastSettingsFlingDoesNotStartACompetingJumpAnimation',
                'autoLoadModeShowsNoMeasuredNorm',
                'microMotionIsShortLocalAndObeysTheExistingSwitch'],
        }
        for name, methods in cases.items():
            wrapper = read(ROOT, 'app/src/test/java/dev/ikna/ui/' + name)
            self.assertEqual(wrapper.count('@Test'), 3)
            self.assertNotIn('@Ignore', wrapper)
            for method in methods:
                self.assertIn('contracts.' + method + '()', wrapper)
                self.assertIn('public void ' + method + '()', helper)
        self.assertIn('ui/settings/SettingsChrome.kt', helper)
        self.assertIn('throw new AssertionError', helper)
        ci = read(ROOT, '.github/workflows/grading.yml')
        self.assertIn('javac --release 8 -encoding UTF-8', ci)
        self.assertIn(helper_path, ci)
        self.assertIn('java -cp "$classes" dev.ikna.ui.SettingsSourceContracts', ci)
        self.assertIn('new String(Files.readAllBytes(', helper)
        for incompatible in ['Files.readString(', '.results()', 'android.lines()']:
            self.assertNotIn(incompatible, helper)
        self.assertIn('jvm-build.log --continue :shared:desktopTest :shared:testDebugUnitTest :desktop:test :app:testReleaseUnitTest :app:assembleDebug', ci)
        self.assertIn('shared/build/reports/tests/', ci)
        self.assertIn('python3 tools/catalog/test_meta_info.py', ci)

    def test_ci_keeps_real_build_and_migration_gates(self):
        source = read(ROOT, '.github/workflows/grading.yml')
        for required in ['tools/check_localization.py', 'tools/check_design_parity.py', ':desktop:test', ':app:testReleaseUnitTest', ':app:assembleDebugAndroidTest', 'script: bash tools/ci/run-android-tests.sh']:
            self.assertIn(required, source)
        wrapper = read(ROOT, 'tools/ci/run-android-tests.sh')
        for required in [':app:connectedDebugAndroidTest', '-Pikna.abi=emulator', 'timeout --signal=TERM --kill-after=30s 900s', 'exit "$code"']:
            self.assertIn(required, wrapper)
        source = read(ROOT, 'app/src/test/java/dev/ikna/domain/optimizer/LocalOptimizerTest.kt')
        for test in ['automaticPolicyAppliesOnlyAcceptedResultsAndHonoursMonthlyLimit', 'automaticEligibilityIsQuietAndInsufficientHistoryKeepsDefaults', 'automaticActivationCannotReviveAProfileAfterReset', 'automaticFailuresBackOffInsteadOfFittingAfterEveryAnswer']:
            self.assertIn(test, source)


    def test_mobile_add_deck_is_clean_and_deck_rows_keep_proportions(self):
        add = read(ANDROID, 'ui/decks/AddDeckScreen.kt')
        android_rows = read(ANDROID, 'ui/decks/DecksScreen.kt')
        shared_rows = read(SHARED, 'ui/decks/DeckList.kt')

        self.assertNotIn('S.t("add.002")', add)
        self.assertNotIn('S.t("anki.025")', add)
        order = [add.index(token) for token in [
            'S.t("cat.031")', 'S.t("cat.033")', 'S.t("cat.032")',
            'S.t("add.072")', 'S.t("add.016")', 'S.t("add.015")',
            'S.t("anki.001")', 'S.t("anki.026")'
        ]]
        self.assertEqual(order, sorted(order))

        self.assertIn('IknaDeckRow(', android_rows)
        self.assertNotIn('private fun DeckRow(', android_rows)
        self.assertNotIn('private fun DeckMark(', android_rows)
        self.assertIn('private val DECK_MARK_SIZE = 52.dp', shared_rows)
        self.assertIn('.size(DECK_MARK_SIZE)', shared_rows)
        row = shared_rows.split('fun IknaDeckRow(', 1)[1].split('fun IknaDeckActions(', 1)[0]
        for required in ['IknaDeckMark(', 'text = deck.title', 'verticalAlignment = Alignment.Top',
                         '.hoverable(interaction)', 'SignalFramePlacement.Outer',
                         'onClickLabel = S.t("today.start"), onClick = onOpen']:
            self.assertIn(required, row)
        for moved in ['IknaToggle(', 'IknaDeckProgress(']:
            self.assertNotIn(moved, row)
        self.assertIn('onManage', row)
        for device, name in [(ANDROID, 'ui/decks/DeckScreen.kt'), (DESKTOP, 'DeckPane.kt')]:
            details = read(device, name)
            self.assertIn('IknaDeckActions(', details)
            self.assertIn('IknaDeckProgress(', details)

    def test_reading_cat_header_and_desktop_inspector(self):
        lattice = read(SHARED, 'ui/theme/MemoryLattice.kt')
        inspector = read(SHARED, 'ui/theme/ElementInspector.kt')
        controls = read(SHARED, 'ui/theme/Flat.kt')
        deck_rows = read(SHARED, 'ui/decks/DeckList.kt')
        prefs = read(SHARED, 'data/prefs/SettingsStore.kt')
        android_home = read(ANDROID, 'ui/decks/DecksScreen.kt')
        desktop_shell = read(DESKTOP, 'Shell.kt')
        desktop_settings = read(DESKTOP, 'SettingsPane.kt')

        self.assertNotIn('fun IknaDeckHeaderPaint(', lattice)
        self.assertIn('IknaReadingCat(', read(SHARED, 'ui/decks/DeckList.kt'))
        for home in (android_home, desktop_shell):
            self.assertIn('IknaHomeChrome(', home)
            self.assertNotIn('IknaDeckHeaderPaint', home)
        self.assertIn('Brush.verticalGradient(', lattice)
        self.assertIn('DeckBackground.CLASSIC', lattice)
        self.assertIn('DeckBackground.SOLID', lattice)
        for home in (android_home, desktop_shell):
            self.assertIn('IknaHomeBackdrop(settings.deckBackground)', home)
        self.assertNotIn('IknaMemoryAmbientStrip', controls + read(DESKTOP, 'WindowTitleBar.kt'))
        cat = read(SHARED, 'ui/theme/ReadingCat.kt')
        self.assertIn('contentDescription = null', cat)
        self.assertIn('remember(ink, accent, paper)', cat)
        self.assertIn('modifier = modifier.size(size)', cat)
        import struct
        android_asset = ROOT / 'shared/src/androidMain/res/drawable-nodpi/ikna_reading_cat.png'
        desktop_asset = ROOT / 'shared/src/desktopMain/resources/drawable/ikna_reading_cat.png'
        data = android_asset.read_bytes()
        self.assertEqual(data, desktop_asset.read_bytes())
        self.assertEqual(data[:8], b'\x89PNG\r\n\x1a\n')
        width, height, depth, colour = struct.unpack('>IIBB', data[16:26])
        self.assertEqual(width, height)
        self.assertGreaterEqual(width, 256)
        self.assertEqual((depth, colour), (8, 6), 'Cat must retain an RGBA channel')


        self.assertIn('val elementInspector: Boolean = false', prefs)
        self.assertIn('booleanPreferencesKey("elementInspector")', prefs)
        self.assertIn('suspend fun setElementInspector(', prefs)
        self.assertIn('S.t("inspector.001")', desktop_settings)
        self.assertIn('settings.elementInspector', desktop_settings)
        self.assertIn('IknaElementInspector(enabled = settings.elementInspector)', desktop_shell)
        self.assertIn('.iknaInspect("IknaDesktopApp")', desktop_shell)
        self.assertIn('Alignment.BottomEnd', inspector)
        self.assertIn('collectIsHoveredAsState()', inspector)
        self.assertIn('.hoverable(interactionSource = interaction)', inspector)
        self.assertNotIn('onPointerEvent', inspector)
        self.assertIn('Stroke(width = 1.dp.toPx())', inspector)
        settings_chrome = read(SHARED, 'ui/settings/SettingsChrome.kt')
        self.assertIn('Modifier.animateContentSize(', settings_chrome)
        self.assertIn('IknaIconButton[', controls)
        self.assertIn('IknaDeckRow[', deck_rows)

    def test_signal_frame_uses_shared_clock_and_nested_ownership(self):
        frame = read(SHARED, 'ui/theme/SignalFrame.kt')
        geometry = read(SHARED, 'ui/theme/SignalFrameGeometry.kt')
        theme = read(SHARED, 'ui/theme/Theme.kt')
        controls = read(SHARED, 'ui/theme/Flat.kt')
        decks = read(SHARED, 'ui/decks/DeckList.kt')
        browse = read(SHARED, 'ui/session/BrowseCard.kt')
        palettes = read(SHARED, 'ui/settings/PaletteTiles.kt')
        metrics = read(SHARED, 'ui/theme/Metrics.kt')
        desktop_shell = read(DESKTOP, 'Shell.kt')

        for required in [
            'class SignalFrameCoordinator',
            'PointerInputModifierNode',
            'GlobalPositionAwareModifierNode',
            'override fun onCancelPointerInput()',
            'override fun onDetach()',
            'coordinates.boundsInRoot()',
            'coordinator.movePointer(frameId, layout.localToRoot(position))',
            'activeHoverOwner',
            'movingCount',
            'rememberSignalFrameCoordinator(',
            'collectIsHoveredAsState()',
            'collectIsFocusedAsState()',
            'collectIsPressedAsState()',
            'val feedback = signalFrameFeedback(',
            'val active = feedback.frameVisible',
            'val moving = feedback.frameMoving',
            'if (feedback.pressVisible)',
            'drawWithCache',
            'StrokeCap.Round',
            'cornerRadius = CornerRadius(',
            'LocalIknaMotionEnabled.current',
            'SignalFrameOverlay(',
            'registerOuter(',
            'positionInRoot()',
            'coordinates.size.width',
            'coordinates.size.height'
        ]:
            self.assertIn(required, frame)
        feedback = read(SHARED, 'ui/theme/SignalFrameFeedback.kt')
        self.assertIn('frameVisible = enabled && inner && focused', feedback)
        self.assertIn('pressVisible = enabled && pressed && pressFeedback', feedback)
        self.assertNotIn('hoverOwner || pressed', feedback)
        self.assertNotIn('LaunchedEffect(moving)', frame)
        self.assertNotIn('rememberInfiniteTransition', frame)
        self.assertNotIn('coordinator.setHovered(frameId, enabled && hovered)', frame)
        self.assertIn('LocalSignalFrameCoordinator provides signalFrameCoordinator', theme)
        self.assertIn('SignalFrameOverlay(signalFrameCoordinator)', theme)
        self.assertLess(theme.index('content()'), theme.index('SignalFrameOverlay(signalFrameCoordinator)'))
        self.assertIn('signalFrameIntervalsDp(', geometry)
        self.assertIn('class SignalFrameHoverState', geometry)
        self.assertIn('bounds[it]?.contains(pointerX, pointerY) == true', geometry)
        self.assertIn('shortest <= 34f || longest <= 64f', geometry)
        self.assertIn('signalFrameCycleDurationMillis = 2800', metrics)
        self.assertIn('signalFrameFadeInDurationMillis = 80', metrics)
        self.assertIn('signalFrameFadeOutDurationMillis = 55', metrics)
        self.assertGreaterEqual(controls.count('.iknaSignalFrame('), 7)
        self.assertIn('.iknaSignalFrame(', decks)
        self.assertIn('IknaWideButton(', decks)
        # Outer controls answer the overlay only with pointer presence; keyboard
        # focus on them lives in their own boundary.
        self.assertGreaterEqual(controls.count('if (focused) 2.dp else 1.dp'), 2)
        self.assertIn('tileFocused', palettes)
        self.assertIn('if (sourceFocused)', browse)
        self.assertIn('enum class SignalFramePlacement', frame)
        self.assertIn('Inner,', frame)
        self.assertIn('Outer', frame)
        self.assertIn('placement: SignalFramePlacement = SignalFramePlacement.Inner', frame)
        self.assertIn('SIGNAL_FRAME_OUTER_GAP = 2.dp', frame)
        self.assertIn('if (placement == SignalFramePlacement.Outer)', frame)
        self.assertIn('outerEntry.boundsInRoot = Rect(', frame)
        self.assertIn('onDrawWithContent { drawContent() }', frame)
        self.assertEqual(controls.count('placement = SignalFramePlacement.Outer'), 5)
        self.assertIn('cornerRadius = iknaFrameRadius(rounded = 10.dp, angular = 8.dp)', decks)
        self.assertIn('placement = SignalFramePlacement.Outer', browse)
        self.assertIn('cornerRadius = iknaFrameRadius(rounded = 12.dp, angular = 8.dp)', palettes)
        self.assertIn('.hoverable(tileInteraction)', palettes)
        self.assertIn('selected: Boolean = false', controls)
        self.assertEqual(2, desktop_shell.count('selected = ui.pane.homeDestination()'))
        self.assertIn('selected = active', read(SHARED, 'ui/decks/HomeChrome.kt'))

    def test_palette_grid_shares_lighting_and_accessible_selection_on_both_platforms(self):
        android = read(ANDROID, 'ui/settings/SettingsScreen.kt')
        desktop = read(DESKTOP, 'SettingsPane.kt')
        palettes = read(SHARED, 'ui/settings/PaletteTiles.kt')
        for host in (android, desktop):
            self.assertIn('IknaPaletteTiles(', host)
            self.assertIn('grey = palettePreviewUsesGrey(settings, systemDark =', host)
            self.assertNotIn('light = isLight(', host)
        self.assertNotIn('private fun PaletteTiles(', android)
        self.assertIn('modifier.selectableGroup()', palettes)
        self.assertIn('.semantics { this.selected = selected }', palettes)
        self.assertIn('role = Role.RadioButton', palettes)
        self.assertIn('iknaTileShape()', palettes)

    def test_rounded_variant_is_a_first_class_variant(self):
        theme = read(SHARED, "ui/theme/Theme.kt")
        prefs = read(SHARED, "data/prefs/SettingsStore.kt")
        controls = read(SHARED, "ui/theme/Flat.kt")
        desktop_settings = read(DESKTOP, "SettingsPane.kt")
        android_settings = read(ROOT, "app/src/main/java/dev/ikna/ui/settings/SettingsScreen.kt")
        self.assertIn("enum class IknaAppearanceVariant { ANGULAR, ROUNDED }", prefs)
        self.assertIn("shapesFor(appearanceVariant)", theme)
        self.assertIn("LocalIknaAppearanceVariant provides appearanceVariant", theme)
        self.assertIn("iknaControlShape()", controls)
        self.assertIn("iknaFrameRadius(rounded = 10.dp, angular = 7.dp)", controls)
        self.assertIn("IknaAppearanceVariant.ROUNDED", desktop_settings)
        self.assertIn("setAppearanceVariant(", desktop_settings)
        self.assertIn("IknaAppearanceVariant.ROUNDED", android_settings)
        self.assertIn("setAppearanceVariant(", android_settings)
        self.assertIn('"set.153" to', read(SHARED, "ui/text/StringsRu.kt"))
        self.assertIn('"set.151" to', read(SHARED, "ui/text/StringsEn.kt"))

    def test_developer_mode_uses_shared_optional_product_override(self):
        mode = read(SHARED, 'data/dev/DeveloperMode.kt')
        reader = read(SHARED, 'data/repo/BrowseReader.kt')
        prefs = read(SHARED, 'data/prefs/SettingsStore.kt')
        android_container = read(ROOT, 'app/src/main/java/dev/ikna/AppContainer.kt')
        desktop_container = read(DESKTOP, 'DesktopContainer.kt')
        android_settings = read(ROOT, 'app/src/main/java/dev/ikna/ui/settings/SettingsScreen.kt')
        desktop_settings = read(DESKTOP, 'SettingsPane.kt')

        self.assertIn('fun forProfile(profile: IknaDataProfile, applyProductLimits: Boolean = false)', mode)
        self.assertIn('profile == IknaDataProfile.DEVELOPER && !applyProductLimits', mode)
        self.assertIn('DeveloperAccess.forProfile(dataProfile, settings.current().developerApplyProductLimits)', android_container)
        self.assertIn('DeveloperAccess.forProfile(dataProfile, settings.current().developerApplyProductLimits)', desktop_container)
        self.assertIn('val forced = access.active && unique.isNotEmpty() &&', reader)
        self.assertIn('BrowsePolicy.developerOverrideAllowed(unique)', reader)
        for source in [mode, prefs, android_container, desktop_container, android_settings, desktop_settings]:
            self.assertNotIn('developerIgnoreRestrictions', source)

    def test_desktop_developer_restart_callback_reaches_settings_pane(self):
        shell = read(DESKTOP, 'Shell.kt')
        self.assertIn('onRestartRequested: () -> Unit', shell)
        for source in [shell, read(DESKTOP, 'SettingsPane.kt')]:
            self.assertNotIn('onRestartRequested: () -> Unit = {}', source)
        self.assertIn('DesktopShell(container, settings, palette, ui, onRestartRequested)', shell)
        self.assertIn('wide = true, onRestartRequested = onRestartRequested', shell)
        self.assertIn('wide = false, onRestartRequested = onRestartRequested', shell)
        pane = shell[shell.index('private fun PaneContent('):shell.index('@Composable\nprivate fun ShortcutsOverlay(')]
        self.assertIn('onRestartRequested: () -> Unit', pane)
        self.assertIn('onRestartRequested = onRestartRequested', pane)

    def test_developer_profile_changes_require_confirmation_and_a_new_process(self):
        controls = read(SHARED, 'ui/dev/DeveloperProfileControls.kt')
        self.assertEqual(controls.count('IknaDialog('), 2)
        self.assertLess(controls.index('onConfirm ='), controls.index('try { onSwitch('))
        self.assertIn('onDismiss = { asking = false }', controls)
        self.assertIn('onDismiss = { asking = null }', controls)
        for base, name in [(ANDROID, 'ui/settings/SettingsScreen.kt'), (DESKTOP, 'SettingsPane.kt')]:
            source = read(base, name)
            self.assertIn('var advancedOpen by remember { mutableStateOf(false) }', source)
            self.assertNotIn('developerArmed', source)
            self.assertNotIn('.seed(', source)
            rare = source[source.index('IknaSettingsSection(S.t("set.063")'):]
            self.assertLess(rare.index('DeveloperProfileControls('), rare.index('if (advancedOpen)'))
            self.assertIn('container.requestDeveloperScenario(scenario)', rare)
            self.assertIn('container.cancelDeveloperScenarioRequest()', rare)
            self.assertIn('container.requestDataProfile(container.dataProfile)', source)
        main = read(DESKTOP, 'Main.kt').split('fun main(args: Array<String>) {', 1)[1]
        self.assertLess(main.index('awaitPreviousProcess(args)'), main.index('DesktopContainer('))
        restart = main[main.index('onRestartRequested = {'):]
        self.assertLess(restart.index('arrangeDesktopRestart(home)'), restart.index('closeWindow()'))
        manifest = read(ROOT, 'app/src/main/AndroidManifest.xml')
        self.assertRegex(manifest, r'<activity\s+android:name="\.ProfileRestartActivity"[^>]*android:exported="false"[^>]*android:process=":profileRestart"')
        self.assertIn('Application.getProcessName() == packageName + ":profileRestart"', read(ANDROID, 'IknaApp.kt'))
        helper = read(ANDROID, 'ProfileRestartActivity.kt')
        self.assertLess(helper.index('Process.killProcess(pid)'), helper.index('startActivity(Intent(this, MainActivity::class.java)'))
        self.assertIn('manager.runningAppProcesses?.any { it.pid == pid }', helper)
        self.assertNotIn('exitProcess(', read(ANDROID, 'ui/settings/SettingsScreen.kt'))

    def test_developer_reseed_is_startup_only_and_empty_stays_empty(self):
        for base, name in [(ANDROID, 'AppContainer.kt'), (DESKTOP, 'DesktopContainer.kt')]:
            source = read(base, name)
            queued = source[source.index('val requested = scenarioRequests.current()'):]
            self.assertLess(queued.index('.seed(requested)'), queued.index('scenarioRequests.clear()'))
            self.assertLess(queued.index('scenarioRequests.clear()'), queued.index('optimizer.initialize()'))
        seeder = read(SHARED, 'data/dev/DeveloperSandboxSeeder.kt')
        self.assertIn('if (scenario == DeveloperScenario.EMPTY) emptyList() else installSyntheticContent(now)', seeder)
        desktop = read(DESKTOP, 'DesktopContainer.kt')
        self.assertIn('if (!isDeveloperMode || settings.current().developerScenario != DeveloperScenario.EMPTY.id)', desktop)
        panel = read(SHARED, 'ui/dev/DeveloperToolsPanel.kt')
        self.assertIn('if (!enabled || busy) return', panel)
        self.assertIn('enabled = enabled && !busy', panel)

    def test_reading_cat_keeps_the_selected_artwork_and_uses_downscale_filtering(self):
        import hashlib
        for path in ['shared/src/androidMain/res/drawable-nodpi/ikna_reading_cat.png',
                     'shared/src/desktopMain/resources/drawable/ikna_reading_cat.png']:
            self.assertEqual(hashlib.sha256((ROOT / path).read_bytes()).hexdigest(),
                             '80ac42002e3ec5692cf417c83d07bc8f463001b0cab54e3f26cf6fcbef300131')
        for path in ['shared/src/androidMain/kotlin/dev/ikna/ui/theme/PlatformTheme.android.kt',
                     'shared/src/desktopMain/kotlin/dev/ikna/ui/theme/PlatformTheme.desktop.kt']:
            self.assertIn('filterQuality = FilterQuality.Medium', read(ROOT, path))
        self.assertIn('setHasMipMap(true)', read(ROOT, 'shared/src/androidMain/kotlin/dev/ikna/ui/theme/PlatformTheme.android.kt'))

    def test_developer_tools_use_actual_routes_and_read_only_inspection(self):
        panel = read(SHARED, 'ui/dev/DeveloperToolsPanel.kt')
        repo = read(SHARED, 'data/repo/LearningRepository.kt')
        android = read(ROOT, 'app/src/main/java/dev/ikna/ui/nav/IknaNavHost.kt')
        desktop = read(DESKTOP, 'Shell.kt')
        for source in [read(ROOT, 'app/src/main/java/dev/ikna/ui/settings/SettingsScreen.kt'),
                       read(DESKTOP, 'SettingsPane.kt')]:
            self.assertIn('DeveloperToolsPanel(', source)
            self.assertIn('onOpen = onOpenDeveloper', source)
        for destination in ['SESSION', 'BROWSE', 'STATS', 'CATALOG', 'SEARCH']:
            for source in [panel, android, desktop]:
                self.assertIn('DeveloperDestination.' + destination, source)
        self.assertIn('if (container.isDeveloperMode)', android)
        self.assertIn('if (container.isDeveloperMode)', desktop)
        entrypoint = repo.split('suspend fun developerDiagnostics(', 1)[1].split('// ---- maintenance', 1)[0]
        inspection = read(SHARED, 'data/repo/DeveloperDiagnosticsReader.kt')
        self.assertIn(
            'DeveloperDiagnostics = writeLock.withLock {\n        developerDiagnosticsReader.read(now)',
            entrypoint,
        )
        for source in [entrypoint, inspection]:
            for forbidden in ['ensureDailyPlan(', 'upsert(', 'insert(', 'settleBrowseCreditPoints', 'countIntroduced(']:
                self.assertNotIn(forbidden, source)
        self.assertIn('tools.checkBrowse(deck)', panel)
        self.assertIn('browseUnavailableText(availability)', panel)
        self.assertIn('throw cancelled', panel)

    def test_today_count_is_unique_and_first_batch_does_not_multiply(self):
        repo = read(SHARED, 'data/repo/LearningRepository.kt')
        reader = read(SHARED, 'data/repo/SessionReader.kt')
        signals = read(SHARED, 'data/repo/GovernorSignalReader.kt')
        governor = read(SHARED, 'domain/governor/RiarManage.kt')
        dao = read(SHARED, 'data/db/Daos.kt')
        android_home = read(ANDROID, 'ui/decks/DecksScreen.kt')
        worker = read(ANDROID, 'work/DailyPlanWorker.kt')
        desktop = read(DESKTOP, 'Shell.kt')

        self.assertIn('suspend fun remainingTodayCount(', repo)
        summary = reader.split('suspend fun todayStudySummary(', 1)[1].split('suspend fun remainingByDeck(', 1)[0]
        self.assertIn('.map { it.key }', summary)
        self.assertIn('.distinct()', summary)
        self.assertIn('if (inPlanTransaction) cardDao.plannedScheduleSignals(now) else null', signals)
        self.assertIn('hasScheduledCards = scheduled?.hasScheduledCards ?: cardDao.hasAny()', signals)
        self.assertIn('suspend fun hasAny(): Boolean', dao)
        self.assertIn('EXISTS(SELECT 1 FROM cards WHERE level = 0) AS hasScheduledCards', dao)
        self.assertIn('allowedNew = if (s.hasScheduledCards) 0 else config.maxNewPerDay', governor)

        self.assertIn('container.learningRepository.todayStudySummary()', android_home)
        self.assertNotIn('today.values.sum()', android_home)
        self.assertIn('container.learningRepository.remainingTodayCount()', worker)
        self.assertNotIn('remainingByDeck().values.sum()', worker)
        self.assertIn('container.learningRepository.todayStudySummary()', desktop)
        self.assertNotIn('remaining.values.sum()', desktop)



if __name__ == '__main__':
    unittest.main(verbosity=2)
