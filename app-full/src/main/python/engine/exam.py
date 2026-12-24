"""Exam simulation engine: Bac Blanc papers, Daily Challenge and Weakness Drill.

Every paper is deterministic for a given anchor (date for Daily, token for Bac Blanc)
so a paper can be replayed, shared and graded offline without any server.
"""

from __future__ import annotations

import hashlib
import random
from datetime import datetime, timezone
from typing import Any

from .adaptive import CHAPTER_CURRICULUM, INITIAL_MASTERY, compute_effective_mastery
from .models import Chapter, Difficulty, GeneratedExercise, Technique
from .selector import encode_seed, generate_exercise
from .strategy import ALL_TOOLS_BY_ID, build_strategy_plan

EXAM_MODES: dict[str, dict[str, Any]] = {
    "bac_blanc": {
        "question_count": 10,
        "duration_sec": 1200,
        "points_total": 20.0,
        "label_ar": "Bac Blanc — 10 questions in 20 minutes",
        "label_fr": "Bac Blanc — 10 questions in 20 minutes",
    },
    "daily": {
        "question_count": 5,
        "duration_sec": 600,
        "points_total": 20.0,
        "label_ar": "Daily Challenge — 5 questions, same paper for everyone today",
        "label_fr": "Daily Challenge — 5 questions, same paper for everyone today",
    },
    "weakness": {
        "question_count": 8,
        "duration_sec": 900,
        "points_total": 20.0,
        "label_ar": "Weakness Drill — 8 questions aimed at your weakest patterns",
        "label_fr": "Weakness Drill — 8 questions aimed at your weakest patterns",
    },
}

_BAC_BLANC_DIFFS: tuple[Difficulty, ...] = (
    Difficulty.BASIC,
    Difficulty.INTERMEDIATE,
    Difficulty.INTERMEDIATE,
    Difficulty.BASIC,
    Difficulty.INTERMEDIATE,
    Difficulty.INTERMEDIATE,
    Difficulty.CHALLENGE,
    Difficulty.BASIC,
    Difficulty.CHALLENGE,
    Difficulty.INTERMEDIATE,
)

_DAILY_DIFFS: tuple[Difficulty, ...] = (
    Difficulty.BASIC,
    Difficulty.BASIC,
    Difficulty.INTERMEDIATE,
    Difficulty.INTERMEDIATE,
    Difficulty.CHALLENGE,
)

_WEAKNESS_DIFFS: tuple[Difficulty, ...] = (
    Difficulty.BASIC,
    Difficulty.BASIC,
    Difficulty.INTERMEDIATE,
    Difficulty.BASIC,
    Difficulty.INTERMEDIATE,
    Difficulty.INTERMEDIATE,
    Difficulty.CHALLENGE,
    Difficulty.INTERMEDIATE,
)


def _digest(*parts: str) -> str:
    raw = "|".join(parts).encode("utf-8")
    return hashlib.sha256(raw).hexdigest()


def _hex_token(digest: str, length: int = 10) -> str:
    return digest[:length].upper()


def _chapter_techniques(chapter: Chapter) -> list[Technique]:
    return list(CHAPTER_CURRICULUM[chapter])


def _difficulty_sequence(mode: str, count: int) -> list[Difficulty]:
    if mode == "bac_blanc":
        base = list(_BAC_BLANC_DIFFS)
    elif mode == "daily":
        base = list(_DAILY_DIFFS)
    else:
        base = list(_WEAKNESS_DIFFS)
    out: list[Difficulty] = []
    while len(out) < count:
        out.extend(base)
    return out[:count]


def _effective_scores(
    chapter: Chapter,
    mastery_rows: dict[str, dict[str, Any]] | None,
    now: datetime | None = None,
) -> dict[str, float]:
    scores: dict[str, float] = {}
    for tech in _chapter_techniques(chapter):
        row = (mastery_rows or {}).get(tech.value) or {}
        raw = float(row.get("mastery", INITIAL_MASTERY))
        att = int(row.get("attempts", 0))
        eff = compute_effective_mastery(raw, row.get("last_practiced_at"), now=now)
        # Never-practised techniques are unknown, not weak: rank them after practised weak ones.
        scores[tech.value] = eff if att > 0 else 0.50
    return scores


def _select_techniques(
    mode: str,
    chapter: Chapter,
    count: int,
    rng: random.Random,
    mastery_rows: dict[str, dict[str, Any]] | None,
) -> list[Technique]:
    techs = _chapter_techniques(chapter)
    if mode == "weakness":
        scores = _effective_scores(chapter, mastery_rows)
        ranked = sorted(techs, key=lambda t: (scores.get(t.value, 0.0), t.value))
        # Keep the three weakest techniques in rotation, weakest first.
        core = ranked[: min(3, len(ranked))]
        out: list[Technique] = []
        while len(out) < count:
            out.extend(core)
        return out[:count]

    shuffled = techs[:]
    rng.shuffle(shuffled)
    out = list(shuffled[:count])
    sweep = list(shuffled)
    while len(out) < count:
        rng.shuffle(sweep)
        out.extend(sweep)
    return out[:count]


def _weakness_difficulty(tech_mastery: float, plan: Difficulty) -> Difficulty:
    """For weakness drill, never throw a challenge-level trap at a near-zero skill."""
    if tech_mastery < 0.35 and plan == Difficulty.CHALLENGE:
        return Difficulty.INTERMEDIATE
    if tech_mastery < 0.20 and plan == Difficulty.INTERMEDIATE:
        return Difficulty.BASIC
    return plan


def build_exam_paper(
    *,
    mode: str = "bac_blanc",
    chapter: str = "limits",
    count: int | None = None,
    token: str | None = None,
    date_str: str | None = None,
    mastery_rows: dict[str, dict[str, Any]] | None = None,
) -> dict[str, Any]:
    """Generate a deterministic exam paper.

    Returns a dict with metadata and ``exercises`` (list of GeneratedExercise) plus
    ``items`` (lightweight metadata used for grading/summary).
    Daily mode anchors on the calendar day (UTC) so the paper is shared by everyone.
    """
    clean_mode = mode if mode in EXAM_MODES else "bac_blanc"
    cfg = EXAM_MODES[clean_mode]
    chap = Chapter.SEQUENCES if chapter == "sequences" else Chapter.LIMITS
    q_count = max(1, min(20, int(count or cfg["question_count"])))

    if clean_mode == "daily":
        anchor = date_str or datetime.now(timezone.utc).strftime("%Y-%m-%d")
        anchor_key = f"DAILY-{anchor}"
    else:
        anchor_key = (token or _hex_token(_digest(clean_mode, chap.value, str(random.random())), 8)).upper()

    paper_digest = _digest("2BAC-EXAM", clean_mode, chap.value, anchor_key)
    rng = random.Random(paper_digest)
    exam_id = f"EXAM-{clean_mode.upper()}-{chap.value[:3].upper()}-{_hex_token(paper_digest, 8)}"

    n = q_count
    techniques = _select_techniques(clean_mode, chap, n, rng, mastery_rows)
    difficulties = _difficulty_sequence(clean_mode, n)
    points_each = round(float(cfg["points_total"]) / n, 4)
    eff_scores = _effective_scores(chap, mastery_rows)

    exercises: list[GeneratedExercise] = []
    items: list[dict[str, Any]] = []
    seen_exprs: set[str] = set()

    for idx in range(n):
        tech = techniques[idx]
        diff = difficulties[idx]
        if clean_mode == "weakness":
            diff = _weakness_difficulty(eff_scores.get(tech.value, 0.0), diff)
        # Slight difficulty ramp for daily challenge is already in the sequence.
        ex: GeneratedExercise | None = None
        for attempt in range(6):
            seed_digest = _digest(paper_digest, str(idx), str(attempt), tech.value, str(int(diff)))
            seed = encode_seed(tech, diff, _hex_token(seed_digest, 10))
            candidate = generate_exercise(seed=seed)
            if candidate.expr_latex not in seen_exprs:
                ex = candidate
                break
            ex = candidate
        assert ex is not None
        if ex.strategy is None:
            ex.strategy = build_strategy_plan(ex)
        seen_exprs.add(ex.expr_latex)
        exercises.append(ex)
        items.append({
            "index": idx,
            "seed": ex.seed,
            "technique": ex.technique.value,
            "sub_pattern": ex.sub_pattern,
            "difficulty": int(ex.difficulty),
            "points": points_each,
            "full_limit_latex": ex.full_limit_latex,
            "answer_latex": ex.answer_latex,
            "indeterminate_form": ex.indeterminate_form,
            "verified_by_cas": bool(ex.verified_by_cas),
        })

    return {
        "exam_id": exam_id,
        "mode": clean_mode,
        "chapter": chap.value,
        "anchor_key": anchor_key,
        "date": anchor_key.replace("DAILY-", "") if clean_mode == "daily" else None,
        "title_ar": cfg["label_ar"],
        "title_fr": cfg["label_fr"],
        "question_count": n,
        "duration_sec": int(cfg["duration_sec"]),
        "points_total": float(cfg["points_total"]),
        "items": items,
        "exercises": exercises,
    }


def _grade_key(score_pct: float) -> tuple[str, str, str]:
    if score_pct >= 90:
        return ("excellent", "Excellent — National Exam level mastery!", "Excellent — National Exam level mastery!")
    if score_pct >= 80:
        return ("very_good", "Very good — small details left to polish.", "Very good — small details left to polish.")
    if score_pct >= 70:
        return ("good", "Good — solid base, keep sharpening speed.", "Good — solid base, keep sharpening speed.")
    if score_pct >= 60:
        return ("fair", "Fair — review the missed techniques before the next paper.", "Fair — review the missed techniques before the next paper.")
    if score_pct >= 50:
        return ("pass", "Just passing — targeted review will raise this fast.", "Just passing — targeted review will raise this fast.")
    return ("insufficient", "Not enough yet — drill the weak techniques, then retry.", "Not enough yet — drill the weak techniques, then retry.")


def summarize_exam(
    *,
    chapter: str,
    items: list[dict[str, Any]],
    results: list[dict[str, Any]],
    exam_id: str = "",
    mode: str = "bac_blanc",
) -> dict[str, Any]:
    """Aggregate per-question results into a /20 score, per-technique breakdown and advice.

    ``items``: list of {index, seed, technique, sub_pattern, difficulty, points}
    ``results``: list of {index, is_correct, elapsed_sec, solution_viewed?}
    """
    by_index: dict[int, dict[str, Any]] = {}
    for r in results or []:
        if isinstance(r, dict) and "index" in r:
            try:
                by_index[int(r.get("index", -1))] = r
            except Exception:
                continue

    total_points = 0.0
    earned_points = 0.0
    correct_count = 0
    answered = 0
    total_time = 0.0
    weakest_hit: dict[str, dict[str, Any]] = {}
    wrong_subs: dict[str, dict[str, Any]] = {}

    for item in items or []:
        idx = int(item.get("index", 0))
        pts = float(item.get("points", 0.0))
        total_points += pts
        res = by_index.get(idx)
        tech = str(item.get("technique", ""))
        sub = str(item.get("sub_pattern", ""))
        bucket = weakest_hit.setdefault(tech, {"technique": tech, "correct": 0, "total": 0, "earned": 0.0, "points": 0.0})
        bucket["total"] += 1
        bucket["points"] += pts
        if res is None:
            continue
        answered += 1
        total_time += float(res.get("elapsed_sec") or 0.0)
        ok = bool(res.get("is_correct")) and not bool(res.get("solution_viewed"))
        if ok:
            correct_count += 1
            earned_points += pts
            bucket["correct"] += 1
            bucket["earned"] += pts
        else:
            w = wrong_subs.setdefault(sub, {
                "sub_pattern": sub,
                "technique": tech,
                "missed": 0,
                "difficulty": int(item.get("difficulty") or 1),
                "answer_latex": str(item.get("answer_latex") or ""),
                "full_limit_latex": str(item.get("full_limit_latex") or ""),
                "seed": str(item.get("seed") or ""),
            })
            w["missed"] += 1

    score_pct = (earned_points / total_points * 100.0) if total_points > 0 else 0.0
    score_out_of_20 = round((earned_points / total_points * 20.0) * 4) / 4 if total_points > 0 else 0.0
    grade_code, verdict_ar, verdict_fr = _grade_key(score_pct)

    per_technique: list[dict[str, Any]] = []
    for tech, b in weakest_hit.items():
        pct = round((b["earned"] / b["points"]) * 100.0) if b["points"] > 0 else 0.0
        per_technique.append({
            "technique": tech,
            "correct": int(b["correct"]),
            "total": int(b["total"]),
            "points_earned": round(float(b["earned"]), 2),
            "points_total": round(float(b["points"]), 2),
            "pct": round(pct),
        })
    per_technique.sort(key=lambda row: (row["pct"], row["technique"]))

    wrong_list = sorted(wrong_subs.values(), key=lambda w: (-w["missed"], w["technique"], w["sub_pattern"]))
    weakest_tech = per_technique[0]["technique"] if per_technique else None

    advice_parts_ar: list[str] = []
    advice_parts_fr: list[str] = []
    if wrong_list:
        top = wrong_list[:2]
        names = ", ".join(f"{w['sub_pattern']} ({w['technique']})" for w in top)
        advice_parts_ar.append(f"Review these patterns first: {names}.")
        advice_parts_fr.append(f"Review these patterns first: {names}.")
    if weakest_tech:
        advice_parts_ar.append(f"Weakest technique on this paper: {weakest_tech}.")
        advice_parts_fr.append(f"Weakest technique on this paper: {weakest_tech}.")
    if not advice_parts_ar:
        advice_parts_ar.append("Perfect paper — raise the difficulty or try a Blitz sprint!")
        advice_parts_fr.append("Perfect paper — raise the difficulty or try a Blitz sprint!")

    return {
        "exam_id": exam_id,
        "mode": mode,
        "chapter": chapter if chapter in ("limits", "sequences") else "limits",
        "score_out_of_20": score_out_of_20,
        "score_pct": round(score_pct),
        "earned_points": round(earned_points, 2),
        "total_points": round(total_points, 2),
        "correct_count": correct_count,
        "question_count": len(items or []),
        "answered_count": answered,
        "accuracy_pct": round((correct_count / answered * 100.0)) if answered else 0,
        "total_time_sec": round(total_time, 1),
        "grade_code": grade_code,
        "grade_label": {
            "excellent": "Excellent", "very_good": "Very good", "good": "Good",
            "fair": "Fair", "pass": "Pass", "insufficient": "Insufficient",
        }.get(grade_code, grade_code),
        "verdict_ar": " ".join(advice_parts_ar),
        "verdict_fr": " ".join(advice_parts_fr),
        "passed": score_pct >= 50.0,
        "per_technique": per_technique,
        "weakest_technique": weakest_tech,
        "mistakes": wrong_list[:6],
    }


def _tool_ids_in_plan(ex: GeneratedExercise) -> list[str]:
    strat = ex.strategy or {}
    order = list(strat.get("canonical_order") or [])
    return [t for t in order if t in ALL_TOOLS_BY_ID]
