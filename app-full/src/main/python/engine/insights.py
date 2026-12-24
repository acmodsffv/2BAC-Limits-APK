"""Gamified progress insights: XP, levels, ranks and offline achievements."""

from __future__ import annotations

from typing import Any

from .adaptive import CHAPTER_CURRICULUM, INITIAL_MASTERY, compute_effective_mastery
from .models import Chapter

XP_PER_LEVEL = 200

_RANKS: tuple[tuple[int, str, str], ...] = (
    (1, "Rookie", "Rookie"),
    (3, "Apprentice", "Apprentice"),
    (5, "Tactician", "Tactician"),
    (7, "Strategist", "Strategist"),
    (9, "Limit Master", "Limit Master"),
    (12, "Bac Legend", "Bac Legend"),
)


def _rank_for(level: int) -> str:
    name = _RANKS[0][1]
    for min_level, ar, fr in _RANKS:
        if level >= min_level:
            name = fr
    return name


def _achievement(
    ach_id: str,
    title: str,
    desc: str,
    icon: str,
    unlocked: bool,
    current: int,
    target: int,
) -> dict[str, Any]:
    return {
        "id": ach_id,
        "title": title,
        "desc": desc,
        "icon": icon,
        "unlocked": bool(unlocked),
        "current": int(min(current, max(target, 0))),
        "target": int(max(target, 0)),
        "progress_pct": round(min(100.0, (current / target * 100.0) if target > 0 else 100.0)),
    }


def build_insights(
    *,
    mastery_rows: dict[str, dict[str, Any]] | None,
    sub_pattern_rows: list[dict[str, Any]] | None = None,
    recent_history: list[dict[str, Any]] | None = None,
    total_solved: int = 0,
    total_attempted: int = 0,
    current_streak: int = 0,
    best_streak: int = 0,
    daily_done_count: int = 0,
    daily_streak: int = 0,
    readiness_limits: dict[str, Any] | None = None,
    readiness_sequences: dict[str, Any] | None = None,
) -> dict[str, Any]:
    """Compute XP, level, rank, achievements and a short study prescription."""
    mastery_rows = mastery_rows or {}
    sub_pattern_rows = sub_pattern_rows or []
    recent_history = recent_history or []

    attempted_techs = sum(1 for r in mastery_rows.values() if int(r.get("attempts", 0)) > 0)
    mastered_techs = sum(
        1
        for r in mastery_rows.values()
        if int(r.get("attempts", 0)) > 0
        and compute_effective_mastery(float(r.get("mastery", INITIAL_MASTERY)), r.get("last_practiced_at")) >= 0.6
    )
    total_techs = sum(len(v) for v in CHAPTER_CURRICULUM.values())
    trap_attempts = int((readiness_limits or {}).get("trap_attempts", 0))
    trap_pct = int((readiness_limits or {}).get("trap_immunity_pct", 0))
    ready_chapters = sum(
        1
        for rv in (readiness_limits, readiness_sequences)
        if rv and rv.get("verdict_code") == "ready"
    )
    accuracy = round((total_solved * 100.0) / total_attempted) if total_attempted else 0
    due_subs = sum(1 for r in sub_pattern_rows if int(r.get("attempts", 0)) > 0)

    xp = (
        max(0, int(total_solved)) * 10
        + max(0, int(best_streak)) * 15
        + mastered_techs * 40
        + ready_chapters * 150
        + daily_done_count * 25
    )
    level = 1 + xp // XP_PER_LEVEL
    xp_into_level = xp % XP_PER_LEVEL
    xp_to_next = XP_PER_LEVEL - xp_into_level

    achievements = [
        _achievement("first_steps", "First Steps", "Solve your first exercise.", "🌱", total_solved >= 1, total_solved, 1),
        _achievement("ten_solved", "Getting Warm", "Solve 10 exercises correctly.", "🔥", total_solved >= 10, total_solved, 10),
        _achievement("fifty_solved", "Half Century", "Solve 50 exercises correctly.", "⚡", total_solved >= 50, total_solved, 50),
        _achievement("century", "Century Club", "Solve 100 exercises correctly.", "💯", total_solved >= 100, total_solved, 100),
        _achievement("streak_3", "On a Roll", "Reach a 3-answer streak.", "🎯", best_streak >= 3, best_streak, 3),
        _achievement("streak_7", "Unstoppable", "Reach a 7-answer streak.", "🚀", best_streak >= 7, best_streak, 7),
        _achievement("sharp_shooter", "Sharp Shooter", "Reach 80% accuracy over 20+ attempts.", "🏹", total_attempted >= 20 and accuracy >= 80, accuracy if total_attempted >= 20 else 0, 80),
        _achievement("trap_hunter", "Trap Hunter", "Beat 3 trap exercises at 75%+ immunity.", "🪤", trap_attempts >= 3 and trap_pct >= 75, min(trap_attempts, 3), 3),
        _achievement("explorer", "Explorer", "Try every technique in both chapters.", "🧭", attempted_techs >= total_techs, attempted_techs, total_techs),
        _achievement("master_mind", "Master Mind", "Push 4 techniques above 60% mastery.", "🧠", mastered_techs >= 4, mastered_techs, 4),
        _achievement("daily_1", "Daily Habit", "Finish your first Daily Challenge.", "📅", daily_done_count >= 1, daily_done_count, 1),
        _achievement("daily_7", "Seven-Day Streak", "Finish the Daily Challenge 7 days in a row.", "🗓️", daily_streak >= 7, daily_streak, 7),
        _achievement("bac_ready", "Bac Ready", "Pass the readiness gate in a chapter.", "🏆", ready_chapters >= 1, ready_chapters, 1),
        _achievement("phase_two", "Two-Chapter Champion", "Pass the readiness gate in both chapters.", "👑", ready_chapters >= 2, ready_chapters, 2),
    ]
    unlocked_count = sum(1 for a in achievements if a["unlocked"])

    # Short study prescription based on the weakest area.
    weakest: tuple[str, float] | None = None
    for row in mastery_rows.items():
        tech, data = row
        if int(data.get("attempts", 0)) < 1:
            continue
        eff = compute_effective_mastery(float(data.get("mastery", INITIAL_MASTERY)), data.get("last_practiced_at"))
        if weakest is None or eff < weakest[1]:
            weakest = (tech, eff)

    if weakest is None:
        prescription = "Start with 3 easy exercises in Practice, then try today's Daily Challenge."
    elif due_subs > 0 and any(
        int(s.get("attempts", 0)) > 0 and float(s.get("mastery", INITIAL_MASTERY)) < 0.6 for s in sub_pattern_rows
    ):
        prescription = f"Open the Review queue now: {due_subs} pattern(s) are tracked and some need reinforcement."
    elif weakest[1] < 0.55:
        prescription = f"Your weakest technique is {weakest[0]}. Run a Weakness Drill, then a short Bac Blanc."
    else:
        prescription = "Solid base. Take a timed Bac Blanc to train exam speed, then review your mistakes."

    return {
        "xp": xp,
        "level": level,
        "rank": _rank_for(level),
        "xp_into_level": xp_into_level,
        "xp_per_level": XP_PER_LEVEL,
        "xp_to_next": xp_to_next,
        "level_progress_pct": round(xp_into_level / XP_PER_LEVEL * 100),
        "achievements_unlocked": unlocked_count,
        "achievements_total": len(achievements),
        "achievements": achievements,
        "prescription": prescription,
        "attempted_techniques": attempted_techs,
        "mastered_techniques": mastered_techs,
    }
