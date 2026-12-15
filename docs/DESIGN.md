# Design

Why the app looks and behaves the way it does. The scheduler is in
[`GOVERNOR.md`](GOVERNOR.md) and [`GRADING.md`](GRADING.md); this file is the
surface.

## What it looks like

A study card carries its compact deck seal and highlighted phrase on a tinted reading
surface. Revealing inserts the answer below without moving the question. The
action row exposes reveal and the two grades for touch and keyboard use.
During a horizontal drag, broad reflected light and one label identify the selected
direction. The glow becomes stronger at the rating threshold, where the
optional haptic fires. An uncommitted drag returns to rest. The gesture that
reveals an answer cannot also grade it.
Desktop buttons show the current shortcut bindings. During an animated answer
commit, the next card first appears face-down so it can take the old card's place
without showing its prompt before the current answer is saved.
Buttons and keys use a short fade with a small lateral drift. A swipe retains
pointer tracking and carries its release velocity into the throw.

No screenshots, on purpose: a still frame is a poor description of an app whose
whole answer mechanism is a movement, and a recording of a swipe looks like a
stutter. Build it and see it; it takes one `gradlew assembleDebug`.

## Core decisions

| Decision | Value |
| --- | --- |
| Unit of learning | chunk = phrase + carrier sentence + translation + `target_span` |
| Card presentation | Classic only: full context, tap for meaning, existing side/rating controls; stored 1/2 are historical |
| Scheduler | FSRS-6 (21 parameters), local optimisation later |
| Second memory layer | component-level (lemma) state, one-directional influence |
| New-material control | `riar-manage` — a forecast-aware limit on new material |
| Debt handling | amnesty pool, 20% of each session, never a visible backlog number |
| Streaks | none. The metric is *days with a session in the last 30* |
| Daily minimum | 1 card |
| Answering | one axis: left *not known*, right *known*. Nothing else is an answer |
| Audio | the phone's own engine by default; a neural engine inside, for a model you add |
| Colour | twelve palettes, each in two lightings. Every pair passes 4.5:1, enforced by a test |
| Interface languages | Russian, English, Polish, Spanish, French, German, Brazilian Portuguese; registry: `UI_LANGUAGES` in `shared/src/jvmShared/kotlin/dev/ikna/ui/text/UiLanguages.kt` |
| Network | static release, catalogue and optional voice files only. Nothing is uploaded, ever |
| Motion | Material Shared Axis X: 14 dp over 280 ms; local feedback only, with Signal Frame as the one deliberate repeating interaction/location motion |

## Memory lattice

The visual system uses square cells, short marks and the field left around them.
It is not a pixel-art skin. The same grammar works at different scales: language
seals identify decks, segmented tracks show progress, activity cells show time and
unfinished lattices say that a chart or search does not have enough material yet.

Every deck has a deterministic mirrored 9×9 seal derived from its ID and
installation time. Top and bottom pairs echo in the inner rim, side groups form
short runs, and four brighter cells accent existing marks. The centre 5×5 field
stays clear for the monogram.

Navigation uses Material Shared Axis X at a deliberately restrained scale. A
forward destination enters from the right while the old route gives way by 14 dp;
Android system Back mirrors the axis. The NavHost is a fixed full-screen viewport.
Fade-out owns the first 90 ms and fade-in begins at that exact hand-off, so the two
interfaces never remain readable in one frame. Translation finishes in 280 ms.
There is no full-width shove, crop, scan, blur, spring or flash, and disabling
animations replaces every screen immediately.

Settings is a pinned header over a lazy list of nine stable section items. Entry
composes only the visible controls instead of measuring the complete settings
document. The active label follows the reading line 24% down the viewport and
selects the final section at the bottom. Section tracking lives in a small
recomposition scope, and the pinned strip never starts horizontal centring
during a vertical fling.
The jump strip navigates by item index; its own label-centering motion
remains separate. It recentres after the active label is remeasured (including
language/font changes), using the measured horizontal scroll extent, and waits
until vertical scrolling settles. Desktop Settings caps the jump strip, rule
and section list at the same 1040dp measure; Browse caps its header and cards at
640dp, and Search caps its input and result columns at 840dp. Apply these width
limits before fill modifiers so the cap is effective
on wide windows. Speech-engine warm-up
waits until the speech section is actually visible.

Home data and its LazyColumn state belong to the navigation graph rather than one
composition of the Home destination. Back therefore starts from the same populated
list and scroll position. The NavHost is a painted, clipped viewport; Settings owns
an opaque background; and Home's tonal backdrop exists only while Home is the
foreground route, so route layers cannot visually leak into each other.

Control motion is deliberately local: 160 ms for switches, chips and enabled
states, 200 ms for conditional settings height, and 260 ms for segmented progress.
The deliberate repeating exception is the **Signal Frame**. Hover uses it for
pointer discoverability and the current desktop navigation destination may keep a
quieter frame moving as location feedback. Every visible frame reads one shared
phase clock, so moving quickly between controls never restarts the motion. Nested
interactive regions have one owner: the smallest hovered target suppresses its
interactive parent until the pointer leaves it. Keyboard focus shows the same frame
without requiring pointer motion on the borderless controls; a bordered control
thickens its own boundary instead, because the overlay that lets outer frames
escape scroll clipping must not carry a focus ring over unrelated text. Pressing
freezes an already visible frame's phase, and disabling animations makes it fully
static. A touch press alone does not activate a frame. Controls keep their existing
pressed fills; borderless controls use a restrained local press wash. Keyboard
focus, pointer hover and selected navigation remain distinct from that feedback.

Hover arbitration belongs to attached pointer modifiers. It checks the current
root-space pointer against clipped input bounds, clears on cancellation/detach,
and recovers on pointer movement. Palette repainting does not recreate the
shared clock; a stale interaction notification cannot suppress an unrelated
control outside its bounds.

The dash rhythm scales with the target. Small toggles and icon buttons use shorter
marks and gaps than a whole deck row, so the affordance stays legible without
thickening the one-pixel stroke. The shared clock sleeps whenever no hover or
selected navigation frame needs motion.

Signal Frame placement follows the control's own geometry rather than forcing one
edge treatment everywhere. Borderless hit targets such as icon/text actions and
the Today block keep the frame just inside their bounds, where it defines the
interactive area. Controls with their own visible boundary place the same frame
2 dp outside that boundary so the moving signal never competes with the control's
static border. Deck rows in the current source use the outside placement too
because their 52 dp mark reaches the row edge. OUTER frames are painted by the
theme-level overlay
from each control's full root-space bounds, rather than inside the control's own
DrawScope: scroll viewports, animated pane clips and tight rows must never cut off
one side of the signal. INNER frames remain local. Motion, stroke, dash rhythm and
shared phase are the same in both placements.

Home offers the default pixel field, a gradient, a solid background, a soft
glow and a grid. Appearance previews them in the active app palette.
The classic field is the default and stays inside the deck list.
Window chrome and secondary action bars use solid surfaces. The navigation dock is a compact, raised
shelf or a full-width bar with centered icons and a tint for the active
destination. On wide desktop windows the full-width bottom bar spans both panes.
The upper placement puts the dock below Today and above the deck list, and moves
the deck heading, wordmark and cat to the bottom. Native window controls stay in the window frame. The reading cat
keeps its 48 dp slot beside the title. Its transparent artwork maps contours to ink, the book to accent and light
interiors to the current background; it has no hit target or accessibility label.
Keep the selected 1254 px artwork intact. Its small slot uses mipmap-aware Medium
filtering on desktop and the native mipmap hint plus filtered painting on Android;
the renderer may honour the Android hint differently by device. Do not replace
the drawing or enlarge the slot to work around downsampling artefacts.
It never overlaps the title or Today block. Empty search, catalogue and
statistics states retain a compact unfinished structure instead of looking
unloaded, and texture is never painted on the learning card.

Use drawn icons for interface actions and statuses. Emoji and Unicode symbols
from text fonts must not be used as icons. Localized content, learner text and
the names of physical keyboard keys remain text. Support & Social uses a
horizontal row of dedicated icon links that respect the app's shape variant.

## A session

In a wide desktop window, the panel button toggles the deck list without leaving
the current session. The reading surface fills the available width when the
deck list is collapsed.

When a session finishes, the shared finish screen checks whether the voluntary
review action can add any real cards. When none are available, one of 24 local
messages describes the context using the current time, next due date and plan
state. The check refreshes while the finish screen is visible.

Today offers one primary action to start or resume the shared plan. The home
count and widget count unique scheduled questions. A duration appears when
the app has measured enough answers, and review-only queues explain the reason
when riar-manage recorded it.

The deck list shows the mark, name and daily status. Selecting a deck opens its
details, with study, Browse, the active switch and long-term progress together.

The day's plan is decided once and persisted. It can only shrink as you answer, and
it grows only when you ask for more — the counter at the top is not allowed to go up
while you work, because watching the finish line move away is how a session ends
early.

Undo is an inserted row, not an edit: the log is append-only, and taking an answer
back is recorded as a retraction of it.

## Browse is reading, not a session

Browse is a vertical reading feed, not a second card-review interaction. Each item
shows the source-language context and target, pronunciation when available, its
meaning, and public provenance together. The next item is reached by ordinary
vertical scrolling; Browse has no reveal step, horizontal swipe, rating rail or
keyboard command that imitates grading.

An exposure is recorded only after a meaningful part of that item is actually in
the viewport. Lazy-list composition or prefetch outside the visible area is not an
exposure, and Browse still never becomes FSRS retrieval evidence.

## When a day starts

Not at midnight. `dayStartHour = 4` in `governor.json`, and every day key, daily
counter, activity mark and "nothing new tonight" rule is measured from there.

Delayed sleep phase comes with the territory. The session at 01:00 is the *evening*
session; with a midnight boundary it was filed under a day that had not begun yet,
so the activity map grew a hole for a day that was actually worked, the measured
norm dropped, and the governor throttled new material because of a break that never
happened. Four in the morning is late enough to catch almost every real night
session and early enough that nobody works through it by accident.

## Appearance

Flat surfaces and hand-drawn marks use Ikna's own controls in both appearance
variants. The angular variant keeps right angles; the rounded variant takes
radii from the shared shape system. Material controls must not introduce their
own geometry. The transient Signal Frame has rounded segment ends and follows
its host radius so it reads as a signal around the object.

Since the rounded-variant work there are two appearance variants served by the
same component tree: **angular** (variant 1, every corner a right angle) and
**rounded** (variant 2, chosen in Settings → appearance). In the rounded variant
every corner-owning surface — chips, buttons, fields, the toggle pill, cards,
panels, tiles, notices, window hover fills, deck marks — takes a corner radius
from the shape system. Progress cells become pills and glyph strokes/marks round
in variant 2; a deck seal's outer surface rounds while its internal pixel cells
stay square. The memory lattice and wordmark keep their square signatures, and
the session card keeps its borderless silent field. The Signal Frame's radius
follows its host control.

Colour is two choices, not one. **Which palette:**

| Palette | | Character |
| --- | --- | --- |
| Чернила | *ink* | navy and coral. The default since 0.9.0 |
| Библиотека | *library* | dark green and brass |
| Уголь | *ember* | warm near-black and ember. The default up to 0.8.0 |
| Слива | *plum* | aubergine and mint |
| Роза | *rose* | wine, and a rose that reads as a highlighter |
| Иней | *frost* | the one with nothing warm in it anywhere |
| Фосфор | *phosphor* | a phosphor tube: the ink itself is the colour, not just the accent |
| Ноль | *zero* | pure black and white, nothing else |
| Нейтральная | *neutral* | grey that gets out of the way |
| Ультрафиолет | *ultraviolet* | saturated purple with pale violet ink |
| Лагуна | *lagoon* | deep teal and clean mint |
| Мох | *cobalt* | olive-black with a soft moss-green accent |

**And how it is lit:** dark, grey, as the phone is set, or four colours picked by
hand (background, ink, muted, accent). There is no light theme: the second
lighting is grey.

Palette and lighting changes ease the four core colours over 320 ms and apply
immediately with animations disabled. The repeating emblem uses stronger ink and
accent mixes on near-black backgrounds so its cells remain visible.

Palette preview tiles use the selected lighting mode, including the system
fallback; both authored lightings have dark-background luminance. Brightness
classification is reserved for contrast/system bars and the custom-scheme
preview fallback. Android and desktop use the same palette grid, with selected
semantics on both the tile and its caption. Only those explicit targets respond
to a click; empty space beside a short caption stays inactive. The bordered tile
has an outer frame and the borderless caption its own inner frame, with separate
interaction sources so pressing one cannot light both targets.

The default is only half a decision. Three surfaces are read as one thing — the
launcher icon, the system splash and the first frame of the app — and only the
third of them comes from the palette. The other two are Android colour
resources, painted before any app code runs, so nothing in Compose can keep them
honest. When the default moved to Чернила in 0.9.0 they stayed behind, and a warm
near-black tile flashed in front of a navy app on every cold start — the same
fault 0.6.1 fixed, running the other way. They are pinned to the default by test
now, stated as literal hexes on both sides, because a test that read the same
resource the app reads would pass while both were wrong together.

A palette is not a theme: the same one exists in both lightings and keeps its hue in
both, so the grey version is the same room poured in concrete — greys carrying a
whisper of the palette's hue, a recognisable coloured accent, and whites as rare
as they are in the dark lighting. Grey changes the lighting, not the accent's
identity: coloured accents retain their dark counterpart's hue (within 8°) and
at least 25% HSV saturation; Zero remains neutral. This supersedes the former
monochrome-accent choice, which made palette changes nearly invisible in grey. The twelve are chosen from tiles painted in themselves rather than from a list of
names. Every pair of colours in every palette — including the warning red, which
each lighting defines for itself and which steps aside entirely when the palette's
accent is already a warm red — is held to 4.5:1 by a unit test, and the hand-picked
scheme gets the same check live, refusing combinations that cannot be read.

Typography has a product default now instead of inheriting the platform sans. **Geologica**
is the main interface face, using deliberately middle weights (400/500/600) so small
copy is not hairline-thin and large titles do not become heavy blocks. **IBM Plex Mono**
is the service/data face for labels, counters, percentages, times and focal statistics;
its fixed-width figures keep changing values from visually jumping.

The main face can be Geologica or a picked `.ttf`/`.otf`. The retired platform-font
mode migrates to Geologica when old settings or backups are read.
A picked file changes prose/content roles while Ikna's service and numeric face remains
Plex Mono, keeping the information hierarchy stable. User files are validated before
use so a broken font cannot leave the app unreadable.

The wordmark is the real artwork, tinted at runtime: Android keeps one in its
bottom bar, while desktop keeps one in the top-left window title bar. The letters
take the ink of the current palette and the square dot over the `i` takes its
accent. The letterforms are never redrawn in code or duplicated on one screen.

## What is deliberately not customisable

A background of your own was designed and then dropped, and the reason is worth
keeping written down: **the app feeds you, you do not feed the app.**

Every hour spent choosing a wallpaper, a mascot or a badge is an hour that feels
like studying and is not. Apps that let you decorate them end up being decorated,
and the decoration becomes the thing the user comes back for. So the palette
chooses the whole screen at once, and each deck gets a stable decorative seal
seeded by its id and the local pack installation time. It looks personal without
becoming another thing to arrange.

What is adjustable is what makes the text readable or the day workable: the
palette, four colours of your own, the font, the size of the day, the hour of the
reminder, which hand the controls sit under. Nothing that turns the app into a
project.

## Getting to a card

- **The widget.** One number on the home screen and a tap that opens the cards
  directly.
- **The reminder.** One notification a day, at your hour, and only if the day's
  minimum is still unmet. It never mentions a streak, a queue size or a number of
  missed days.

Both skip the deck list on purpose: tapping either one is already an answer to
"shall I study now", and asking again is where the intention is lost.

## The way out is at the bottom

Every screen that can be left puts that control in the same bar at the bottom
left. It is the most-used control in the app and a phone is held from below; a
top-left arrow is a reach across the whole screen, and worse, it is a reach that
changes place from screen to screen. Progress bars follow the figure printed
beside them: under one percent they draw nothing, because a hair of colour next
to “0%” says the opposite of what the number says.

## Accessibility

Every mark in this app is drawn on a canvas, and a drawn shape has no text for a
screen reader to find — so each one is given a name, in all seven interface languages, and the
switches are real toggles that announce their state. The system's per-app language
picker (Android 13+) lists the six locales declared in `res/xml/locales_config.xml`; Brazilian Portuguese remains available in ikna's own language selector and through the system locale.

## Your answers are the only backup that matters

Once a week, and on demand, two files are written to `Documents/ikna/`:

| File | What it holds |
| --- | --- |
| `ikna-reviews-YYYY-MM-DD.jsonl` | the append-only review log |
| `ikna-settings-YYYY-MM-DD.json` | theme, colours, font, language, reminder |

Deliberately outside the app sandbox, so they survive an uninstall, a factory reset
and a new phone. *Restore* takes either file and works out which one it is from its
contents.

Restoring the log does not copy a database over the app — it **replays the
history**. Every answer is fed back through the same scheduler, and the cards, the
word layer and every statistic are recomputed from it. That is why the log may only
ever gain rows: given the answers, everything else is derivable, including by a
future version with a different algorithm.

## Preparation and recoverable failures

A failed card or Browse load has its own retry state. It must not display the
ordinary empty-day or finished-session message, expose an old card for grading,
or mark the introduction complete. Introduction completion follows successful
bundled-content preparation and daily-plan preparation. Intentionally omitted
optional source-build packs remain optional; actual parse/storage errors propagate.

Erasing data first finishes the promised export. Android saves the review log
when nonempty and the settings; desktop saves deck texts and still asks the user
to export review history separately. An export failure blocks deletion and leaves
a retryable explanation. Desktop attempts use separate folders so retries and
identically named decks cannot overwrite an earlier text copy.

## Catalogue outcomes and Undo timing

Catalogue results belong to their deck row and remain visible through another
installation. Installed content and metadata commit together. A failed plan
refresh after that commit is a separate, retryable outcome; it must not relabel
a saved deck as a failed install or repeat the import. Dependent filters retain
valid selections and clear only unavailable choices, leaving typed search intact.

Undo has no automatic reading deadline. Its existing close action and replacement
by a later action remain; it is not an indefinitely retained multi-step history.

## Reading space and minimum targets

Onboarding and study-state reading content keeps its ordinary spacing when it
fits and scrolls when it does not. Horizontal grading must not capture vertical
reading scrolls. Deck rows may grow; fixed artwork dimensions do not cap text or
hit targets. The title and 52 dp deck mark share a top edge at every font scale. Ordinary icon/text/wide controls have minimum 48dp targets, and
labels may wrap rather than being cut off. Toggle artwork stays compact within
its larger hit area. Device checks at large text remain required.

Canvas charts expose concise text equivalents of existing observations, not new
scores or inferred ability. Missing data, observed zero and insufficient samples
remain distinct. Preserve the repository's qualified-hour verdict.

## First study choice

The four authored introduction slides stay intact. The last slide names the
starter precisely: beginner English with Russian meanings, only if included in
this build. It offers the existing Catalogue for another language pair without
promising that pair is available or adding a questionnaire. Both choices retain
successful preparation before completion; an intentionally absent optional pack
can still produce a valid empty plan. START opens the whole-day session on both
platforms. Android keeps Home below that first destination for Back; ordinary
launch and return navigation are unchanged. A failed preparation retains the
selected destination for Retry.

Source/locale/design checks cover this contract; new platform routing and optional
pack preparation fixtures require the normal Kotlin test suites. Real Android and
Windows checks, including large text and a missing optional starter, remain open.

## Catalogue viewport and brief notices

Catalogue rows are lazy and keyed by their stable catalogue identity. One bounded
viewport holds filters and rows; jobs and outcomes belong to the screen rather
than recycled rows. Scrolling must not start or cancel a download.

Brief informational notices respect the platform's recommended accessibility
reading time and expose a polite live region. An error requiring a decision or
retry is persistent; a short informational notice does not replace that state.

## Statistics content: retained journal facts (Round 44)

The active statistics screen uses three small 7/30-day counts: distinct answered
global targets, first retained answers and known repeat answers. Context and
concrete material are optional disclosures. Recorded recovery needs at least two
subsequent known recalls after a known repeat miss, without a later retained miss;
this is not permanent learning. Repeated difficulties describe answers, not the
learner. Unknown snapshots, undo and incomplete/imported history remain explicit.
Tied timestamps follow the journal's shared event order, not the order in which
each device stored them. Old answers without a portable ID keep their local order.

Do not restore attendance pressure, best-hour prescriptions, a percentage of
language knowledge or an obligation forecast to the primary view. Do not label
per-answer timing as session duration. Loading errors must not become zeroes.
Windows are local calendar study days through the read time, with the current
zone and configured day boundary available in the explanation. Changing this
presentation never changes Scheduler/Governor or review history.
