#!/usr/bin/env python3
"""Standard-library structural and real-SQLite checks for schema 7 migrations, live DAO and CI wiring.

These complement, not replace, Kotlin/JUnit and Android execution in grading.yml.
"""
from pathlib import Path
import json
import re
import sqlite3
import sys
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))
from check_grading import schema, identity_hash, create_database, seed_old_reviews, migration_sql, current_schema_version

SHARED = ROOT / "shared/src/jvmShared/kotlin/dev/ikna"
FIELDS = {"inputRating": "INTEGER", "gradingVersion": "INTEGER", "gradingReason": "TEXT",
          "presentationLength": "INTEGER", "inputMethod": "TEXT", "peekSemantics": "TEXT"}


def new_sql():
    source = (SHARED / "data/db/Migrations.kt").read_text()
    body = source.split("private val MIGRATION_6_7 =", 1)[1].split("private val MIGRATION_7_8", 1)[0].split("val ALL:", 1)[0]
    return re.findall(r'connection\.execSQL\("([^"]+)"\)', body)


class FullGradingChecks(unittest.TestCase):
    def test_schema_seven_identity_and_additive_shape(self):
        old, new = schema(6), schema(7)
        self.assertEqual(7, new["version"])
        self.assertEqual(identity_hash(new), new["identityHash"])
        self.assertIn(new["identityHash"], new["setupQueries"][1])
        self.assertEqual(new_sql(), [f"ALTER TABLE reviews ADD COLUMN {name} {kind}" for name, kind in FIELDS.items()])
        for before, after in zip(old["entities"], new["entities"], strict=True):
            if before["tableName"] != "reviews":
                self.assertEqual(before, after)
            else:
                self.assertEqual(before["fields"], after["fields"][:-6])
                for (name, kind), field in zip(FIELDS.items(), after["fields"][-6:], strict=True):
                    self.assertEqual(dict(fieldPath=name, columnName=name, affinity=kind, notNull=False), field)
                self.assertEqual(before["indices"], after["indices"])

    def test_both_previous_versions_migrate_to_identical_fresh_schema(self):
        fresh = create_database(7)
        for version in (5, 6):
            db = create_database(version)
            seed_old_reviews(db)
            if version == 6:
                db.execute("UPDATE reviews SET latencyMs=900,swipeVelocityX=-1250.5,peeked=1,timingDiscardReason='focus_lost' WHERE id=41")
            columns = [r[1] for r in db.execute("PRAGMA table_info(reviews)")]
            old_columns = ','.join('"' + c + '"' for c in columns)
            old = db.execute(f"SELECT {old_columns} FROM reviews ORDER BY id").fetchall()
            if version == 5:
                for sql in migration_sql(): db.execute(sql)
            for sql in new_sql(): db.execute(sql)
            self.assertEqual(old, db.execute(f"SELECT {old_columns} FROM reviews ORDER BY id").fetchall())
            for entity in schema(7)["entities"]:
                for pragma in ("table_info", "index_list", "foreign_key_list"):
                    query = f'PRAGMA {pragma}("{entity["tableName"]}")'
                    self.assertEqual(fresh.execute(query).fetchall(), db.execute(query).fetchall())
            self.assertEqual([(None,) * 6] * 2, db.execute("SELECT " + ','.join(FIELDS) + " FROM reviews").fetchall())
            self.assertEqual(("ok",), db.execute("PRAGMA integrity_check").fetchone())
            db.close()
        fresh.close()

    def test_context_export_mappings_are_complete(self):
        record = (SHARED / "data/export/ReviewRecord.kt").read_text()
        for name in FIELDS:
            self.assertIn(f"{name} = {name}", record)
            self.assertIn(f"{name} = r.{name}", record)
        restore = (SHARED / "data/repo/RestoreRepository.kt").read_text()
        self.assertIn("rec == null || rec.synthetic", restore)
        self.assertLess(restore.index("Unsupported derived grading version"), restore.index("insertRecords(answers"))
        self.assertIn("if (records.isEmpty()) return RestoreResult", restore)

    def test_persisted_window_filters_undo_future_manual_and_discarded_rows(self):
        # Execute the actual DAO SQL assembled from its Kotlin string literals.
        source = (SHARED / "data/db/Daos.kt").read_text()
        window = source.split("private const val RECENT_GRADING_TIMINGS =", 1)[1].split("\n\n", 1)[0]
        not_retracted = re.search(r'NOT_RETRACTED\s*=\s*("[^"]*")', source).group(1)

        def timing_query(name):
            method = source.index(f"suspend fun {name}(")
            start = source.rfind("@Query(", 0, method)
            expression = source[start:method].replace("RECENT_GRADING_TIMINGS", window)
            fragments = re.findall(r'"([^"\n]*)"', expression.replace("NOT_RETRACTED", not_retracted))
            return "".join(fragments)

        def timing_rows(**parameters):
            rows = db.execute(timing_query("recentGradingTimings"), parameters).fetchall()
            cursor = db.execute(timing_query("recentGradingTimingRows"), parameters)
            columns = ("latencyMs", "level", "presentationLength", "swipeVelocityX", "undoOf", "rating")
            self.assertEqual(columns, tuple(column[0] for column in cursor.description))
            self.assertEqual([tuple(row[column] for column in columns) for row in rows],
                             [tuple(row) for row in cursor])
            return rows

        db = create_database(current_schema_version())
        for i in range(1, 221):
            db.execute("""INSERT INTO reviews (id,chunkId,level,ts,rating,elapsedDays,stabilityBefore,
                stabilityAfter,difficultyBefore,difficultyAfter,durationMs,wasAmnesty,inputRating,
                inputMethod,peekSemantics,peeked,latencyMs,swipeVelocityX,presentationLength)
                VALUES (?, 'one', 0, ?, 3, 0, 1, 1, 5, 5, 3000, 0, 3, 'swipe', 'required_reveal_verified_v2', 1, ?, 900, 25)""", (i, i, i + 1000))
        db.execute("UPDATE reviews SET timingDiscardReason='focus_lost' WHERE id=219")
        db.execute("UPDATE reviews SET inputMethod='keyboard' WHERE id=218")
        db.execute("UPDATE reviews SET swipeVelocityX=NULL WHERE id=217")
        db.execute("""INSERT INTO reviews (id,chunkId,level,ts,rating,elapsedDays,stabilityBefore,
            stabilityAfter,difficultyBefore,difficultyAfter,durationMs,wasAmnesty,undoOf)
            VALUES (500,'one',0,221,0,0,0,0,0,0,0,0,216)""")
        db.row_factory = sqlite3.Row
        rows = timing_rows(inputMethod='swipe', peekSemantics='required_reveal_verified_v2', limit=200, beforeTs=219)
        ids = [row['id'] for row in rows]
        self.assertEqual(200, len(ids))
        self.assertEqual(215, ids[0])
        self.assertEqual(16, ids[-1])
        self.assertFalse(set(ids) & {216, 217, 218, 219, 220, 500})

        for i in range(60):
            db.execute("""INSERT INTO reviews (id,chunkId,level,ts,rating,elapsedDays,stabilityBefore,
                stabilityAfter,difficultyBefore,difficultyAfter,durationMs,wasAmnesty,inputRating,
                inputMethod,peekSemantics,peeked,latencyMs,swipeVelocityX,presentationLength)
                VALUES (?, 'keys', 0, ?, 3, 0, 1, 1, 5, 5, 3000, 0, 3, 'keyboard', 'required_reveal_verified_v2', 1, ?, NULL, 25)""",
                (600 + i, 300 + i, 2000 + i))
        keyboard_rows = timing_rows(
            inputMethod='keyboard', peekSemantics='required_reveal_verified_v2', limit=200, beforeTs=1000
        )
        self.assertEqual(60, len(keyboard_rows))
        self.assertTrue(all(row['inputMethod'] == 'keyboard' and row['swipeVelocityX'] is None
                            for row in keyboard_rows))
        # Equal timestamps use portable identity, with a deterministic legacy
        # local-ID fallback; deliberately oppose insertion/local-ID order.
        for row_id, event_id in ((700, "z-event"), (701, "a-event"), (702, None)):
            db.execute("""INSERT INTO reviews (id,chunkId,level,ts,rating,elapsedDays,stabilityBefore,
                stabilityAfter,difficultyBefore,difficultyAfter,durationMs,wasAmnesty,inputRating,
                inputMethod,peekSemantics,peeked,latencyMs,swipeVelocityX,presentationLength,eventId)
                VALUES (?, 'keys', 0, 1000, 3, 0, 1, 1, 5, 5, 3000, 0, 3, 'keyboard',
                'required_reveal_verified_v2', 1, ?, NULL, 25, ?)""", (row_id, 2000 + row_id, event_id))
        tied = timing_rows(inputMethod='keyboard', peekSemantics='required_reveal_verified_v2',
                           limit=3, beforeTs=1000)
        self.assertEqual([700, 701, 702], [row['id'] for row in tied])
        db.close()

    def assert_normalized_input_accounting(self, source):
        answer = source.split("suspend fun recordAnswer(", 1)[1].split("bumpDailyStat(", 1)
        self.assertIn("val recordedDurationMs = ReviewDuration.normalize(durationMs)", answer[0])
        self.assertIn("durationMs = recordedDurationMs", answer[0])
        self.assertTrue(answer[1].startswith("now, rating, recordedDurationMs)"))

    def test_input_accounting_guard_rejects_raw_duration_and_derived_rating(self):
        source = (SHARED / "data/repo/AnswerService.kt").read_text()
        self.assert_normalized_input_accounting(source)
        for old, new in (
            ("ReviewDuration.normalize(durationMs)", "durationMs"),
            ("durationMs = recordedDurationMs", "durationMs = durationMs"),
            ("bumpDailyStat(now, rating, recordedDurationMs)", "bumpDailyStat(now, rating, durationMs)"),
            ("bumpDailyStat(now, rating, recordedDurationMs)", "bumpDailyStat(now, decision.rating, recordedDurationMs)"),
        ):
            with self.subTest(mutation=old):
                self.assertIn(old, source)
                with self.assertRaises(AssertionError):
                    self.assert_normalized_input_accounting(source.replace(old, new, 1))

    def test_live_restore_and_undo_use_input_outcome_not_derived_hard_as_failure(self):
        signals = (SHARED / "data/repo/GovernorSignalReader.kt").read_text()
        answer = (SHARED / "data/repo/AnswerService.kt").read_text()
        undo = (SHARED / "data/repo/UndoService.kt").read_text()
        daily_stats = (SHARED / "data/repo/DailyReviewStats.kt").read_text()
        daos = (SHARED / "data/db/Daos.kt").read_text()
        recent = daos.split("suspend fun recentAfter(", 1)[1].split("suspend fun recentOutcomeCounts(", 1)[0]
        self.assertIn("recentOutcomeCounts(cutoff, config.recentWindowSize, DERIVED_GRADING_VERSION)", signals)
        self.assertIn("WHEN gradingVersion = :derivedVersion THEN COALESCE(inputRating, rating) ELSE rating END", recent)
        self.assertIn("COUNT(CASE WHEN outcome >= 3 THEN 1 END)", recent)
        self.assertIn("RECENT_ACTIVE_REVIEW_WINDOW", recent)
        self.assertIn("dailyReviewStats.unbumpDailyStat(last)", undo)
        self.assertIn("if (review.outcomeRating >= 3)", daily_stats)
        self.assertIn("components.recordAnswer(sessionCard.chunk.id, rating.value, now)", answer)
        self.assert_normalized_input_accounting(answer)
        for name in ("JournalReplayEngine", "ComponentRepository"):
            self.assertIn("if (r.outcomeRating >= 3)", (SHARED / f"data/repo/{name}.kt").read_text())
        restore = (SHARED / "data/repo/RestoreRepository.kt").read_text()
        self.assertIn("val replayScheduler = if (sync) Scheduler(dayStartHour = config.dayStartHour) else scheduler", restore)
        self.assertIn("JournalReplayEngine.replayFullHistory(", restore)
        migration = (SHARED / "data/repo/SchedulerMigration.kt").read_text()
        self.assertIn("JournalReplayEngine.replayExistingCards(", migration)
        engine = (SHARED / "data/repo/JournalReplayEngine.kt").read_text()
        self.assertIn("scheduler.applyRecordedReview(card, r)", engine)
        self.assertIn("scheduler.applyRecordedReview(card, answer)", engine)

    def test_legacy_preference_cannot_override_automatic_policy(self):
        settings = (SHARED / "data/prefs/SettingsStore.kt").read_text()
        self.assertIn("val derivedGrading: Boolean = false", settings)
        self.assertIn("derivedGrading = p[Keys.derivedGrading] ?: false", settings)
        self.assertIn("store.setDerivedGrading(false)", (SHARED / "data/export/SettingsBackup.kt").read_text())
        for path in ("app/src/main/java/dev/ikna/AppContainer.kt", "desktop/src/main/kotlin/dev/ikna/desktop/DesktopContainer.kt"):
            self.assertIn("derivedGradingEnabled = { dev.ikna.domain.optimizer.AutomaticLearningPolicy.DERIVED_WHEN_READY }", (ROOT / path).read_text())

    def test_ci_runs_production_kotlin_and_real_android_migrations(self):
        workflow = (ROOT / ".github/workflows/grading.yml").read_text()
        for token in (":desktop:test", ":app:testReleaseUnitTest", ":desktop:gradingLab", "script: bash tools/ci/run-android-tests.sh", "-Pikna.abi=emulator", "check_reports.py"):
            self.assertIn(token, workflow)
        wrapper = (ROOT / "tools/ci/run-android-tests.sh").read_text()
        for token in (":app:connectedDebugAndroidTest", "-Pikna.abi=emulator",
                      "--kill-after=30s 900s bash tools/ci/run-gradle.sh", 'exit "$code"'):
            self.assertIn(token, wrapper)
        for file in ("build.yml", "release.yml"):
            text = (ROOT / ".github/workflows" / file).read_text()
            self.assertIn("uses: ./.github/workflows/grading.yml", text)
            self.assertIn("needs: grading", text)

    def test_synthetic_fixtures_are_explicit_and_do_not_ship_as_app_assets(self):
        for path in (ROOT / "tools/grading/fixtures").glob("*.jsonl"):
            records = [json.loads(line) for line in path.read_text().splitlines()]
            self.assertTrue(all(r.get("synthetic") is True for r in records))
            self.assertTrue(all(r["chunkId"].startswith("SYNTHETIC-ONLY-") for r in records))
        for build in (ROOT / "app/build.gradle.kts", ROOT / "desktop/build.gradle.kts"):
            self.assertNotIn('from(rootProject.file("tools/grading/fixtures"))', build.read_text())


if __name__ == "__main__":
    unittest.main(verbosity=2)
