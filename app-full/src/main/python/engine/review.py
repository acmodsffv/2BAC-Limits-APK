"""Smart Review Queue and Mistake Autopsy.

Turns sub-pattern spaced-repetition rows and recent history into a prioritized
offline review plan plus a diagnosis of the student's most frequent mistakes.
"""

from __future__ import annotations

import math
from datetime import datetime, timezone
from typing import Any

from .adaptive import CHAPTER_CURRICULUM, INITIAL_MASTERY, compute_effective_mastery
from .models import Chapter, Technique
from .strategy import ALL_TOOLS_BY_ID

_REASON_PRIORITY: dict[str, float] = {
    "overdue_weak": 3.0,
    "overdue": 2.2,
    "recent_mistake": 2.0,
    "weak_technique": 1.6,
    "upcoming": 0.4,
}


def _parse_iso(ts: str | None) -> datetime | None:
    if not ts:
        return None
    try:
        dt = datetime.fromisoformat(str(ts).replace("Z", "+00:00"))
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=timezone.utc)
        return dt
    except Exception:
        return None


def _chapter_of(row_chapter: str | None, chapter: str) -> str:
    if row_chapter in ("limits", "sequences"):
        return str(row_chapter)
    return "sequences" if chapter == "sequences" else "limits"


def build_review_plan(
    *,
    chapter: str = "limits",
    mastery_rows: dict[str, dict[str, Any]] | None,
    sub_pattern_rows: list[dict[str, Any]] | None,
    history_rows: list[dict[str, Any]] | None,
    now: datetime | None = None,
    limit: int = 12,
) -> dict[str, Any]:
    """Build a prioritized, offline spaced-repetition review queue for one chapter."""
    ref = now or datetime.now(timezone.utc)
    chap = Chapter.SEQUENCES if chapter == "sequences" else Chapter.LIMITS
    chap_techs = {t.value for t in CHAPTER_CURRICULUM[chap]}
    mastery_rows = mastery_rows or {}
    history_rows = history_rows or []

    errors_by_sub: dict[str, int] = {}
    errors_by_tech: dict[str, int] = {}
    chap_history: list[dict[str, Any]] = []
    for h in history_rows:
        tech = str(h.get("technique") or "")
        if tech not in chap_techs:
            continue
        chap_history.append(h)
        if h.get("is_correct") is False or h.get("solution_viewed"):
            sub = str(h.get("sub_pattern") or "")
            if sub:
                errors_by_sub[sub] = errors_by_sub.get(sub, 0) + 1
            errors_by_tech[tech] = errors_by_tech.get(tech, 0) + 1

    queue: list[dict[str, Any]] = []
    seen_sub: set[str] = set()
    due_count = 0
    upcoming_hours: list[float] = []

    for row in (sub_pattern_rows or []):
        tech = str(row.get("technique") or "")
        if tech not in chap_techs:
            continue
        sub = str(row.get("sub_pattern") or "")
        if not sub:
            continue
        m = max(0.0, min(1.0, float(row.get("mastery", INITIAL_MASTERY))))
        next_dt = _parse_iso(row.get("next_review_at"))
        due = next_dt is not None and next_dt <= ref
        recent_errors = errors_by_sub.get(sub, 0)
        overdue_hours = 0.0
        if next_dt is not None:
            delta_h = (ref - next_dt).total_seconds() / 3600.0
            if delta_h > 0:
                overdue_hours = delta_h
            else:
                upcoming_hours.append(-delta_h)

        if due and m < 0.78:
            due_count += 1
        elif recent_errors > 0 and m < 0.62:
            due = True
        elif m < 0.72 and int(row.get("attempts", 0)) >= 1 and next_dt is None:
            due = True
        if not due:
            continue

        if m < 0.5:
            reason_code = "overdue_weak"
        elif overdue_hours > 0:
            reason_code = "overdue"
        elif recent_errors > 0:
            reason_code = "recent_mistake"
        else:
            reason_code = "weak_technique"

        priority = (1.0 - m) * 2.2 + min(2.0, math.log1p(max(0.0, overdue_hours)) * 0.3) + 0.35 * min(3, recent_errors)
        priority += _REASON_PRIORITY.get(reason_code, 0.0) * 0.25
        queue.append({
            "kind": "sub_pattern",
            "technique": tech,
            "sub_pattern": sub,
            "mastery": round(m, 3),
            "mastery_pct": round(m * 100),
            "overdue_hours": round(overdue_hours, 1),
            "priority": round(priority, 3),
            "reason_code": reason_code,
            "suggested_difficulty": 1 if m < 0.48 else 2,
        })
        seen_sub.add(sub)

    # Techniques with weak effective mastery and no due sub-pattern yet.
    weak_techniques: list[dict[str, Any]] = []
    for tech_enum in CHAPTER_CURRICULUM[chap]:
        row = mastery_rows.get(tech_enum.value) or {}
        att = int(row.get("attempts", 0))
        raw = float(row.get("mastery", INITIAL_MASTERY))
        eff = compute_effective_mastery(raw, row.get("last_practiced_at"), now=ref)
        if att < 1:
            continue
        if eff < 0.62 or errors_by_tech.get(tech_enum.value, 0) >= 2:
            weak_techniques.append({
                "technology": tech_enum.value,
                "technique": tech_enum.value,
                "effective_mastery": round(eff, 3),
                "mastery_pct": round(eff * 100),
                "attempts": att,
                "recent_errors": errors_by_tech.get(tech_enum.value, 0),
            })
    weak_techniques.sort(key=lambda t: (t["effective_mastery"], -t["recent_errors"]))
    weak_techniques = weak_techniques[:5]

    # If the queue is thin, promote weak techniques as fallback review cards.
    queued_techs = {q["technique"] for q in queue}
    for wt in weak_techniques:
        if wt["technique"] in queued_techs:
            continue
        eff = wt["effective_mastery"]
        queue.append({
            "kind": "technique",
            "technique": wt["technique"],
            "sub_pattern": "",
            "mastery": eff,
            "mastery_pct": wt["mastery_pct"],
            "overdue_hours": 0.0,
            "priority": round((1.0 - eff) * 2.2 + _REASON_PRIORITY["weak_technique"] * 0.25, 3),
            "reason_code": "weak_technique",
            "suggested_difficulty": 1 if eff < 0.48 else 2,
        })

    queue.sort(key=lambda q: (-q["priority"], q["technique"], q["sub_pattern"]))
    queue = queue[:limit]

    weakest_tech = weak_techniques[0]["technique"] if weak_techniques else (
        queue[0]["technique"] if queue else None
    )
    if due_count == 0 and not queue:
        summary_ar = "No reviews due — your memory is fresh. Take a Bac Blanc or start a new technique."
        summary_fr = "No reviews due — your memory is fresh. Take a Bac Blanc or start a new technique."
    elif due_count > 0:
        summary_ar = f"{due_count} spaced-repetition review(s) are due now."
        summary_fr = f"{due_count} spaced-repetition review(s) are due now."
    else:
        summary_ar = "Some patterns need reinforcement before they slip away."
        summary_fr = "Some patterns need reinforcement before they slip away."

    return {
        "chapter": chap.value,
        "due_count": due_count,
        "queue_count": len(queue),
        "next_review_in_hours": round(min(upcoming_hours), 2) if upcoming_hours else None,
        "summary_ar": summary_ar,
        "summary_fr": summary_fr,
        "weakest_technique": weakest_tech,
        "items": queue,
        "weak_techniques": [
            {
                "technique": w["technique"],
                "effective_mastery": w["effective_mastery"],
                "mastery_pct": w["mastery_pct"],
                "recent_errors": w["recent_errors"],
            }
            for w in weak_techniques
        ],
    }


def build_autopsy(
    *,
    chapter: str = "limits",
    history_rows: list[dict[str, Any]] | None = None,
    tool_confusions: list[dict[str, Any]] | None = None,
    order_confusions: list[dict[str, Any]] | None = None,
) -> dict[str, Any]:
    """Diagnose the student's most frequent mistakes from history and confusion tables."""
    valid_techs = {t.value for t in CHAPTER_CURRICULUM[Chapter.SEQUENCES if chapter == "sequences" else Chapter.LIMITS]}
    sub_miss: dict[str, dict[str, Any]] = {}
    sub_total: dict[str, int] = {}
    for h in (history_rows or []):
        tech = str(h.get("technique") or "")
        if tech not in valid_techs:
            continue
        sub = str(h.get("sub_pattern") or "")
        if not sub:
            continue
        sub_total[sub] = sub_total.get(sub, 0) + 1
        missed = bool(h.get("solution_viewed")) or h.get("is_correct") is False
        if missed:
            entry = sub_miss.setdefault(sub, {"sub_pattern": sub, "technique": tech, "missed": 0})
            entry["missed"] += 1

    mistakes: list[dict[str, Any]] = []
    for sub, e in sub_miss.items():
        total = max(1, sub_total.get(sub, 1))
        rate = round(e["missed"] / total * 100)
        mistakes.append({
            "sub_pattern": sub,
            "technique": e["technique"],
            "missed": e["missed"],
            "attempts": total,
            "miss_rate_pct": rate,
        })
    mistakes.sort(key=lambda m: (-m["missed"], -m["miss_rate_pct"], m["sub_pattern"]))

    confused_tools: list[dict[str, Any]] = []
    for row in (tool_confusions or []):
        exp = str(row.get("expected_tool") or row.get("expected") or "")
        chosen = str(row.get("chosen_tool") or row.get("chosen") or "")
        if not exp and not chosen:
            continue
        e_tool = ALL_TOOLS_BY_ID.get(exp)
        c_tool = ALL_TOOLS_BY_ID.get(chosen)
        if e_tool and e_tool.chapter not in (chapter, "limits" if chapter != "sequences" else "sequences"):
            if not c_tool or c_tool.chapter != chapter:
                continue
        confused_tools.append({
            "expected_tool": exp,
            "chosen_tool": chosen,
            "hits": int(row.get("hits", 0)),
        })
    confused_tools.sort(key=lambda r: -r["hits"])

    confused_orders: list[dict[str, Any]] = []
    for row in (order_confusions or []):
        first = str(row.get("first_tool") or row.get("first") or "")
        second = str(row.get("second_tool") or row.get("second") or "")
        f_tool = ALL_TOOLS_BY_ID.get(first)
        s_tool = ALL_TOOLS_BY_ID.get(second)
        if (f_tool and f_tool.chapter == chapter) or (s_tool and s_tool.chapter == chapter):
            confused_orders.append({"first_tool": first, "second_tool": second, "hits": int(row.get("hits", 0))})
    confused_orders.sort(key=lambda r: -r["hits"])

    return {
        "chapter": chapter,
        "top_mistakes": mistakes[:6],
        "tool_confusions": confused_tools[:5],
        "order_confusions": confused_orders[:5],
        "headline_ar": (
            f"Most repeated mistake: {mistakes[0]['sub_pattern']} ({mistakes[0]['technique']})."
            if mistakes else "No repeated mistakes found yet — keep practising."
        ),
        "headline_fr": (
            f"Most repeated mistake: {mistakes[0]['sub_pattern']} ({mistakes[0]['technique']})."
            if mistakes else "No repeated mistakes found yet — keep practising."
        ),
    }
