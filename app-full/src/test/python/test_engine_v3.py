"""Offline unit tests for the v3.0 exam, review, insights and formula modules."""

from __future__ import annotations

import json
import os
import sys
import unittest
from datetime import datetime, timedelta, timezone

_HERE = os.path.dirname(os.path.abspath(__file__))
_PY_ROOT = os.path.abspath(os.path.join(_HERE, "..", "..", "main", "python"))
if _PY_ROOT not in sys.path:
    sys.path.insert(0, _PY_ROOT)

import engine  # noqa: E402
import engine_bridge as bridge  # noqa: E402
from engine.exam import EXAM_MODES, build_exam_paper, summarize_exam  # noqa: E402
from engine.formulas import FORMULA_SHEET, get_formula_sheet  # noqa: E402
from engine.insights import XP_PER_LEVEL, build_insights  # noqa: E402
from engine.models import AnswerKind, Difficulty, Technique  # noqa: E402
from engine.review import build_autopsy, build_review_plan  # noqa: E402
from engine.strategy import grade_strategy_answer  # noqa: E402


class ExamPaperTest(unittest.TestCase):
    def test_modes_exist_and_configured(self) -> None:
        for mode in ("bac_blanc", "daily", "weakness"):
            self.assertIn(mode, EXAM_MODES)
            cfg = EXAM_MODES[mode]
            self.assertGreater(cfg["question_count"], 0)
            self.assertGreater(cfg["duration_sec"], 0)
            self.assertAlmostEqual(cfg["points_total"], 20.0)

    def test_bac_blanc_is_deterministic_and_verified(self) -> None:
        p1 = build_exam_paper(mode="bac_blanc", chapter="limits", token="ABC12345")
        p2 = build_exam_paper(mode="bac_blanc", chapter="limits", token="ABC12345")
        self.assertEqual(p1["exam_id"], p2["exam_id"])
        self.assertEqual([i["seed"] for i in p1["items"]], [i["seed"] for i in p2["items"]])
        p3 = build_exam_paper(mode="bac_blanc", chapter="limits", token="ZZZ99999")
        self.assertNotEqual(p1["exam_id"], p3["exam_id"])

        self.assertEqual(len(p1["items"]), 10)
        self.assertEqual(len(p1["exercises"]), 10)
        self.assertAlmostEqual(sum(i["points"] for i in p1["items"]), 20.0, places=3)
        seen_techs = {i["technique"] for i in p1["items"]}
        self.assertEqual(seen_techs, {t.value for t in engine.CHAPTER_CURRICULUM[engine.Chapter.LIMITS]})
        diffs = {i["difficulty"] for i in p1["items"]}
        self.assertEqual(diffs, {1, 2, 3})
        for item, ex in zip(p1["items"], p1["exercises"]):
            self.assertEqual(item["seed"], ex.seed)
            self.assertIsNotNone(ex.strategy)
            g = grade_strategy_answer(ex.strategy["canonical_order"], ex.strategy)
            self.assertTrue(g["is_correct"] and g["status"] == "exact")

    def test_daily_is_shared_for_the_same_day(self) -> None:
        d1 = build_exam_paper(mode="daily", chapter="limits", date_str="2026-12-24")
        d2 = build_exam_paper(mode="daily", chapter="limits", date_str="2026-12-24")
        d3 = build_exam_paper(mode="daily", chapter="limits", date_str="2026-12-25")
        self.assertEqual(d1["exam_id"], d2["exam_id"])
        self.assertEqual([i["seed"] for i in d1["items"]], [i["seed"] for i in d2["items"]])
        self.assertNotEqual(d1["exam_id"], d3["exam_id"])
        self.assertEqual(len(d1["items"]), 5)
        self.assertEqual(d1["date"], "2026-12-24")

    def test_sequences_exam_uses_only_sequence_techniques(self) -> None:
        p = build_exam_paper(mode="bac_blanc", chapter="sequences", token="SEQ00001")
        valid = {t.value for t in engine.CHAPTER_CURRICULUM[engine.Chapter.SEQUENCES]}
        self.assertTrue(all(i["technique"] in valid for i in p["items"]))
        self.assertEqual({i["technique"] for i in p["items"]}, valid)

    def test_weakness_drill_targets_weakest_techniques(self) -> None:
        now_iso = datetime.now(timezone.utc).isoformat()
        mastery = {
            "poly_factor": {"mastery": 0.30, "attempts": 5, "last_practiced_at": now_iso},
            "sqrt_conjugate": {"mastery": 0.35, "attempts": 4, "last_practiced_at": now_iso},
            "trig": {"mastery": 0.90, "attempts": 9, "last_practiced_at": now_iso},
            "nth_root": {"mastery": 0.42, "attempts": 3, "last_practiced_at": now_iso},
            "ln_limits": {"mastery": 0.85, "attempts": 8, "last_practiced_at": now_iso},
        }
        p = build_exam_paper(mode="weakness", chapter="limits", token="WEAK0001", mastery_rows=mastery)
        chosen = [i["technique"] for i in p["items"]]
        self.assertEqual(set(chosen), {"poly_factor", "sqrt_conjugate", "nth_root"})
        # Never hand a challenge-level trap to the weakest skills.
        for item, ex in zip(p["items"], p["exercises"]):
            if item["technique"] in ("poly_factor", "sqrt_conjugate") and ex.difficulty == Difficulty.CHALLENGE:
                self.fail("Weak skill received a CHALLENGE exercise")

    def test_summarize_exam_scores(self) -> None:
        paper = build_exam_paper(mode="bac_blanc", chapter="limits", token="GRADE001")
        items = paper["items"]
        full = [{"index": i["index"], "is_correct": True, "elapsed_sec": 9.0} for i in items]
        s_full = summarize_exam(chapter="limits", items=items, results=full, exam_id=paper["exam_id"])
        self.assertEqual(s_full["score_out_of_20"], 20.0)
        self.assertEqual(s_full["grade_code"], "excellent")
        self.assertTrue(s_full["passed"])
        self.assertEqual(s_full["correct_count"], 10)
        self.assertEqual(s_full["mistakes"], [])

        half = [{"index": i["index"], "is_correct": i["index"] % 2 == 0, "elapsed_sec": 12.0} for i in items]
        s_half = summarize_exam(chapter="limits", items=items, results=half)
        self.assertAlmostEqual(s_half["score_out_of_20"], 10.0, places=2)
        self.assertTrue(s_half["passed"])
        self.assertEqual(s_half["correct_count"], 5)
        self.assertEqual(len(s_half["per_technique"]), len({i["technique"] for i in items}))
        self.assertTrue(s_half["mistakes"])
        self.assertTrue(s_half["verdict_ar"])

        none = [{"index": i["index"], "is_correct": False, "elapsed_sec": 5.0} for i in items]
        s_none = summarize_exam(chapter="limits", items=items, results=none)
        self.assertEqual(s_none["score_out_of_20"], 0.0)
        self.assertFalse(s_none["passed"])
        self.assertEqual(s_none["grade_code"], "insufficient")

        # Solution viewed never counts as correct.
        viewed = [{"index": i["index"], "is_correct": True, "solution_viewed": True, "elapsed_sec": 5.0} for i in items]
        self.assertEqual(summarize_exam(chapter="limits", items=items, results=viewed)["score_out_of_20"], 0.0)


class ReviewPlanTest(unittest.TestCase):
    def test_due_reviews_are_prioritized(self) -> None:
        now = datetime(2026, 12, 24, 12, 0, tzinfo=timezone.utc)
        past = (now - timedelta(hours=20)).isoformat()
        future = (now + timedelta(hours=5)).isoformat()
        sub_rows = [
            {"technique": "poly_factor", "sub_pattern": "poly_double_root", "attempts": 3, "mastery": 0.25,
             "next_review_at": past},
            {"technique": "sqrt_conjugate", "sub_pattern": "sqrt_inf_linear", "attempts": 2, "mastery": 0.70,
             "next_review_at": past},
            {"technique": "trig", "sub_pattern": "trig_basic_sin_lin", "attempts": 2, "mastery": 0.80,
             "next_review_at": future},
        ]
        mastery = {
            "poly_factor": {"mastery": 0.30, "attempts": 3, "last_practiced_at": past},
            "sqrt_conjugate": {"mastery": 0.55, "attempts": 2, "last_practiced_at": past},
            "trig": {"mastery": 0.85, "attempts": 4, "last_practiced_at": past},
        }
        plan = build_review_plan(chapter="limits", mastery_rows=mastery, sub_pattern_rows=sub_rows,
                                 history_rows=[], now=now)
        self.assertEqual(plan["due_count"], 2)
        self.assertEqual(plan["items"][0]["sub_pattern"], "poly_double_root")
        self.assertEqual(plan["items"][0]["reason_code"], "overdue_weak")
        self.assertEqual(plan["items"][1]["sub_pattern"], "sqrt_inf_linear")
        self.assertEqual(plan["weakest_technique"], "poly_factor")
        self.assertAlmostEqual(plan["next_review_in_hours"], 5.0, places=1)
        self.assertIn("2 spaced-repetition", plan["summary_ar"])

    def test_empty_plan_is_calm(self) -> None:
        plan = build_review_plan(chapter="sequences", mastery_rows={}, sub_pattern_rows=[], history_rows=[])
        self.assertEqual(plan["due_count"], 0)
        self.assertEqual(plan["items"], [])
        self.assertEqual(plan["weakest_technique"], None)
        self.assertIsNone(plan["next_review_in_hours"])

    def test_sequence_reviews_ignore_limit_rows(self) -> None:
        now = datetime(2026, 12, 24, 12, 0, tzinfo=timezone.utc)
        past = (now - timedelta(hours=10)).isoformat()
        sub_rows = [
            {"technique": "poly_factor", "sub_pattern": "poly_double_root", "attempts": 3, "mastery": 0.2, "next_review_at": past},
            {"technique": "seq_limits", "sub_pattern": "seq_lim_squeeze", "attempts": 2, "mastery": 0.4, "next_review_at": past},
        ]
        plan = build_review_plan(chapter="sequences", mastery_rows={}, sub_pattern_rows=sub_rows,
                                 history_rows=[], now=now)
        self.assertEqual([i["technique"] for i in plan["items"]], ["seq_limits"])


class AutopsyAndInsightsTest(unittest.TestCase):
    def test_autopsy_finds_repeated_mistakes(self) -> None:
        history = [
            {"technique": "sqrt_conjugate", "sub_pattern": "sqrt_inf_linear", "is_correct": False, "solution_viewed": False},
            {"technique": "sqrt_conjugate", "sub_pattern": "sqrt_inf_linear", "is_correct": True, "solution_viewed": False},
            {"technique": "sqrt_conjugate", "sub_pattern": "sqrt_inf_linear", "is_correct": False, "solution_viewed": False},
            {"technique": "poly_factor", "sub_pattern": "poly_inf_inf", "is_correct": True, "solution_viewed": False},
        ]
        tool_conf = [{"expected_tool": "conj_2", "chosen_tool": "factor", "hits": 4}]
        order_conf = [{"first_tool": "common_denom", "second_tool": "conj_2", "hits": 2}]
        res = build_autopsy(chapter="limits", history_rows=history, tool_confusions=tool_conf, order_confusions=order_conf)
        self.assertEqual(res["top_mistakes"][0]["sub_pattern"], "sqrt_inf_linear")
        self.assertEqual(res["top_mistakes"][0]["missed"], 2)
        self.assertEqual(res["tool_confusions"][0]["expected_tool"], "conj_2")
        self.assertEqual(res["order_confusions"][0]["first_tool"], "common_denom")
        self.assertIn("sqrt_inf_linear", res["headline_ar"])

    def test_insights_level_and_achievements(self) -> None:
        base = build_insights(mastery_rows={}, total_solved=0, total_attempted=0)
        self.assertEqual(base["level"], 1)
        self.assertEqual(base["xp"], 0)
        self.assertEqual(base["achievements_unlocked"], 0)
        self.assertEqual(base["achievements_total"], len(base["achievements"]))
        self.assertTrue(base["prescription"])

        mastery = {
            "poly_factor": {"mastery": 0.7, "attempts": 6},
            "sqrt_conjugate": {"mastery": 0.65, "attempts": 5},
            "trig": {"mastery": 0.62, "attempts": 4},
            "nth_root": {"mastery": 0.61, "attempts": 3},
        }
        rich = build_insights(
            mastery_rows=mastery,
            total_solved=50,
            total_attempted=60,
            best_streak=7,
            daily_done_count=7,
            daily_streak=7,
            readiness_limits={"verdict_code": "ready", "trap_attempts": 5, "trap_immunity_pct": 80},
            readiness_sequences={"verdict_code": "ready"},
        )
        self.assertGreater(rich["xp"], base["xp"])
        self.assertGreater(rich["level"], base["level"])
        self.assertGreater(rich["achievements_unlocked"], 8)
        self.assertEqual(rich["xp_per_level"], XP_PER_LEVEL)
        self.assertEqual(rich["level_progress_pct"], round((rich["xp"] % XP_PER_LEVEL) / XP_PER_LEVEL * 100))
        unlocked_ids = {a["id"] for a in rich["achievements"] if a["unlocked"]}
        for expected in ("first_steps", "fifty_solved", "streak_7", "trap_hunter", "master_mind", "daily_7", "bac_ready", "phase_two"):
            self.assertIn(expected, unlocked_ids)
        for a in rich["achievements"]:
            self.assertLessEqual(a["current"], a["target"])
            self.assertGreaterEqual(a["progress_pct"], 0)
            self.assertLessEqual(a["progress_pct"], 100)


class FormulaSheetTest(unittest.TestCase):
    def test_formula_sheet_complete(self) -> None:
        data = get_formula_sheet()
        self.assertEqual(data["status"], "ok")
        self.assertEqual(data["count"], len(FORMULA_SHEET))
        ids = [f["id"] for f in data["formulas"]]
        self.assertEqual(len(ids), len(set(ids)))
        self.assertGreaterEqual(data["counts"]["limits"], 20)
        self.assertGreaterEqual(data["counts"]["sequences"], 8)
        for f in data["formulas"]:
            self.assertIn(f["chapter"], ("limits", "sequences"))
            self.assertTrue(f["latex"].strip())
            self.assertTrue(f["title"].strip())
            self.assertTrue(f["category"].strip())


class BridgeV3Test(unittest.TestCase):
    def test_bridge_exam_review_insights_formulas(self) -> None:
        gen = json.loads(bridge.generate_exam_json("bac_blanc", "limits", "BRIDGE001"))
        self.assertEqual(gen["status"], "ok", gen.get("error"))
        paper = gen["paper"]
        self.assertEqual(len(paper["exercises"]), 10)
        self.assertEqual(len(paper["items"]), 10)
        first = paper["exercises"][0]
        self.assertTrue(first["strategy"]["canonical_order"])
        self.assertTrue(first["mental_chain"]["frames"])
        self.assertTrue(any((ex.get("highlighted") or {}).get("latex") for ex in paper["exercises"]))
        self.assertEqual(first["exam_index"], 0)
        self.assertEqual([ex["exam_index"] for ex in paper["exercises"]], list(range(10)))

        results = [{"index": i["index"], "is_correct": True, "elapsed_sec": 7.5} for i in paper["items"]]
        summ = json.loads(bridge.summarize_exam_json(
            "limits", json.dumps(paper["items"]), json.dumps(results), paper["exam_id"], "bac_blanc"
        ))
        self.assertEqual(summ["status"], "ok", summ.get("error"))
        self.assertEqual(summ["summary"]["score_out_of_20"], 20.0)

        daily = json.loads(bridge.generate_exam_json("daily", "limits", None, "2026-12-24"))
        self.assertEqual(daily["status"], "ok", daily.get("error"))
        self.assertEqual(daily["paper"]["question_count"], 5)
        self.assertEqual(daily["paper"]["date"], "2026-12-24")

        rp = json.loads(bridge.get_review_plan_json("limits", "{}", "[]", "[]"))
        self.assertEqual(rp["status"], "ok", rp.get("error"))
        self.assertEqual(rp["plan"]["items"], [])

        au = json.loads(bridge.get_autopsy_json("limits", "[]", "[]", "[]"))
        self.assertEqual(au["status"], "ok", au.get("error"))
        self.assertEqual(au["autopsy"]["top_mistakes"], [])

        ins = json.loads(bridge.get_insights_json("{}", "[]", "[]", 3, 4, 1, 2, 1, 1, None, None))
        self.assertEqual(ins["status"], "ok", ins.get("error"))
        self.assertEqual(ins["insights"]["achievements_total"], len(ins["insights"]["achievements"]))

        fs = json.loads(bridge.get_formula_sheet_json())
        self.assertEqual(fs["status"], "ok")
        self.assertGreater(fs["count"], 25)


if __name__ == "__main__":
    unittest.main(verbosity=2)
