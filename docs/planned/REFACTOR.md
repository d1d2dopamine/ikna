# Two files that are too big, and the split that does not break them

Status: the LearningRepository extractions cover the statistics digest, daily-plan
persistence and assembly, daily review statistics, post-answer progression,
answer recording, undo, manual plan extensions, and wrong-card plan
reconciliation, session inspection, regular queue assembly, and remaining
queue counts, Browse availability, and governor signal collection. Remaining
LearningRepository and SettingsScreen splits are planned.

The first extraction moves the statistics digest calculation and its thresholds
into the existing `LearningStatsService`. `LearningRepository.statsDigest`
still selects the same 30-day review window using the active history cutoff
before handing off the calculation. Query order and the returned fields are
preserved. The preparatory
[build and test run](https://github.com/d1d2dopamine/ikna/actions/runs/46422660012)
established a passing CI baseline after repairing desktop test fixtures and
source assertions. The same workflow verifies subsequent extractions.

The daily-plan stage extracts loading, classic-key normalization, and creation
of the stored plan into `DailyPlanStore`. Both lookups in `ensureDailyPlanLocked`
use the same normalization. The repository still holds the write lock, checks
for a stored plan again inside the transaction, and delegates plan assembly.
The upsert of a new plan still precedes pruning older plans.

Daily-plan assembly steps:

- [x] Move governor decision logging out of plan orchestration while preserving
  the logged fields and the order of database operations.
- [x] Group the existing budget calculations with governor decision logging.
- [x] Move candidate selection and introduction accounting out of the repository.

`DailyPlanGovernor` reads the first ruling and today's introductions before
recording the new decision. `ChunkIntroductionService` selects the cards,
removes unused introductions, and counts only the introductions kept.
`DailyPlanService` applies the active review-history cutoff before saving
the plan. All of these steps still run in the existing plan transaction.

Daily review statistics steps:

- [x] Move the daily-stat increment for a recorded answer into `DailyReviewStats`.
- [x] Move the undo adjustment into the same class.
- [x] Move the plan-completion check and historical optional-review counts alongside the updates.

`DailyReviewStats` now owns the derived daily counts and completion checks.
Answer and undo still use the original transaction boundaries, rating,
duration, and historical-outcome formulas. Answer recording still controls the order of the derived writes.

- [x] Separate post-answer introduction and plan progression in `earnNewIfDue`.

`DailyPlanProgression` runs after the daily-stat update for ordinary answers,
inside the existing answer transaction. It retains the admission rules and
adds earned cards to the extra portion of the plan.

- [x] Move answer recording into `AnswerService`.

`LearningRepository.answer` still checks history writability and caller
cancellation, owns the shared write lock, and wraps the service call in the same
Room transaction. `AnswerService` records the card and review, updates derived
statistics, and advances the plan in that order.

- [x] Separate undo recording and replay coordination into `UndoService`.

`LearningRepository.undoLast` holds the shared write lock and checks caller
cancellation at the existing commit boundary. `UndoService` preserves both the
local snapshot path and the active-history journal replay path.

- [x] Move daily-plan assembly into `DailyPlanService`.

`LearningRepository` keeps the shared write lock, reads settings before the
write transaction, and rechecks the stored plan inside it. `DailyPlanService`
assembles the plan in that transaction after the measured target is refreshed.

- [x] Move manual plan extensions into `DailyPlanExtension`.

The repository keeps the shared write lock and checks history writability before
adding reviews. The extension reuses plan assembly under that same lock and uses
one candidate selector for both the read-only availability probe and the write.

- [x] Separate wrong-card suppression and plan reconciliation.

The repository keeps the write lock and persists suppression before opening the
Room transaction. `WrongCardPlanReconciliation` adjusts the required and extra
portions of the plan, recalculates completion after the plan write, and returns
today's introduction credit under the existing conditions.

- [x] Move read-only session inspection into `SessionReader`.

The repository still owns the lock, transaction and originating caller's
cancellation checks. The reader keeps the stored plan in the observation and
uses a classic-only view for the pending queue. The regular session builder and
inspection still share the same membership and exhaustion checks.

- [x] Move regular session queue assembly into `SessionReader`.

The repository still creates or loads the daily plan before building the queue.
The reader applies the active history cutoff, suppression, deck membership and
developer extras in the original order. The final goal-count read still enters
its original transaction through the repository.

- [x] Move the Home/widget summary and per-deck remaining counts into `SessionReader`.

The repository still creates or loads the daily plan before the reader applies
the active history cutoff and suppression. The global summary counts each
scheduled key once. A target shared across decks contributes to every deck
that contains it.

- [x] Move Browse availability and candidate selection into `BrowseReader`.

The repository still creates the plan at the existing boundary, holds the
shared lock for opening Browse and recording an exposure, and writes an exposure
only through the visibility entry point. The reader keeps the allowance,
credit settlement, developer blockers, and candidate reads in the same order.

- [x] Move governor signal collection into `GovernorSignalReader`.

The repository still reads load settings at the existing boundary, owns the
plan transaction, and delegates standalone signal reads without adding a lock.
The reader keeps the active-history cutoff, target override, per-day standalone
forecast, and the combined forecast for a valid window in the plan transaction.

- [x] Move the governor's historical day-window reads into `GovernorSignalReader`.

Clean days, the return gap, the first study day, and overheating share the same
lazily captured day boundary with introduction accounting. The reader keeps
the order and limits of the existing statistics queries.

- [x] Move the night guard into `DailyPlanGovernor`.

Plan assembly applies the guard before recording its ruling. Developer
diagnostics uses the same guard for its preview. Both keep the first-run
exception, the existing day boundary, and any ruling that already allows no
new material.

- [x] Move developer diagnostics assembly into `DeveloperDiagnosticsReader`.

The repository still holds the shared lock and resolves the preview target from
settings at the original point in the read sequence. The reader reuses the
standalone governor signal path, reports the stored plan separately, and
performs no writes.

- [x] Move the read-only required-plan completion check into `SessionReader`.

The repository keeps the shared lock, Room transaction, and cancellation
checks. The reader checks the classic required prefix against active ordinary
answers. A missing plan stays incomplete, and an existing empty required
prefix stays complete.

- [x] Move the minimum-goal read into `DailyReviewStats`.

The repository keeps the shared lock and Room transaction for the standalone
read. Session inspection uses the factual total it already read. Both paths
exclude optional answers using the active journal.

- [x] Move the statistics digest's 30-day answer selection into `LearningStatsService`.

The digest uses the active review cutoff for recent repeat answers and keeps
its lifetime totals. The repository still initializes the statistics service
after the digest's journal read, so the activity map captures its day boundary
at the same point.

Next block: compare the work done by remaining reply-time and statistics
reads. Keep exported history, exact sample windows, and ordering intact.

The two files:

| file | lines | what makes it hard |
| --- | --- | --- |
| `data/repo/LearningRepository.kt` | ~1,290 | holds the single write lock; every invariant about the day's plan lives inside it |
| `ui/settings/SettingsScreen.kt` | ~1,710 | one composable per setting, in one function, with the explanations that make the settings honest |

Neither is disorganised. Both are what happens when a file keeps being the right
place to add the next thing.

## LearningRepository

What it does today, in three groups that barely touch each other:

1. **The day's plan.** `ensureDailyPlan`, `collectSignals`, `withNightRule`,
   `introduce`, `addExtra`, the governor call, the plan row.
2. **Answering.** `answer`, undo, the card write, the review row, the day's
   counters.
3. **Reading.** Stats, the governor log, the digest, everything the widget and
   the stats screen ask for.

The split: `DailyPlanService`, `AnswerService`, `StatsService`, with
`LearningRepository` kept as the facade so no caller changes in the same commit
as the move.

The rules that a split must not quietly break:

- **One mutex, one owner.** `writeLock` exists because the plan may be decided
  once per day and a plan decided twice is the counter bug that `daily_plan` was
  introduced to fix. If it becomes two locks, that bug comes back in a form that
  only appears under a race. `DailyPlanService` and `AnswerService` must take the
  *same* lock instance, injected, not created.
- **`StatsService` takes no lock at all.** Reads must not be able to block an
  answer. If a read needs the lock to be correct, the read is wrong.
- **The plan only shrinks.** Nothing outside `DailyPlanService` may write
  `daily_plan`.
- **`reviews` is append-only.** Undo stays an inserted retraction row with
  `undoOf`, never an edit or a delete. `AnswerService` records live answers and
  `UndoService` records live retractions.
- **Move first, change nothing.** Two commits: one that moves code and passes
  the existing tests untouched, one that changes behaviour. A refactor that
  fixes something on the way is a refactor nobody can review.

## SettingsScreen

One file, one function, and the prose that makes each switch understandable. The
prose is the reason it is long and it is also the reason it is worth keeping.

The split is by section, not by widget: language, theme and font, the day, the
load, voice, decks and packs, export and restore, updates, diagnostics. Each
becomes its own file with its own explanations; `SettingsScreen` becomes the
list of sections and the scroll container.

What must not change on the way:

- Every existing string key. `Strings*.kt` are 878 lines each across six
  languages, and a renamed key is a missing translation in five of them.
- The order of the sections. It is the order the user has already learned.
- The explanations. Moving them is fine, shortening them is a different
  decision that has nothing to do with file length.

While in there, three keys are worth renaming from `set.013`, `set.047`,
`set.138` to something readable — but as a separate commit, across all six
language files at once, with `StringsCatalogTest` as the check that nothing was
lost.

## Why this is written down instead of done

A move of this size touches every file that talks to either of these two, and
the only honest way to verify it is to compile it and run the test suite. That
belongs on a machine with the Android toolchain, in two reviewable commits, not
bundled with feature work.
