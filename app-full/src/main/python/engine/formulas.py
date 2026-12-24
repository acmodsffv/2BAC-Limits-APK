"""Offline KaTeX formula sheet for the 2BAC PC Limits & Sequences chapters."""

from __future__ import annotations

from typing import Any

FORMULA_SHEET: tuple[dict[str, str], ...] = (
    # ---------- Standard limits ----------
    {"id": "lim_sin_x", "chapter": "limits", "category": "Standard limits", "title": "sin(x) / x at 0",
     "latex": r"\lim_{x \to 0}\frac{\sin x}{x}=1", "note": "The base limit for all trigonometric forms."},
    {"id": "lim_tan_x", "chapter": "limits", "category": "Standard limits", "title": "tan(x) / x at 0",
     "latex": r"\lim_{x \to 0}\frac{\tan x}{x}=1", "note": "Comes from tan = sin / cos."},
    {"id": "lim_one_minus_cos", "chapter": "limits", "category": "Standard limits", "title": "1 − cos(x) at 0",
     "latex": r"\lim_{x \to 0}\frac{1-\cos x}{x^2}=\frac{1}{2}", "note": "Use 1 − cos x = 2 sin²(x/2)."},
    {"id": "lim_ln", "chapter": "limits", "category": "Standard limits", "title": "ln(1+x) / x at 0",
     "latex": r"\lim_{x \to 0}\frac{\ln(1+x)}{x}=1", "note": "Needs 1 + x > 0."},
    {"id": "lim_exp", "chapter": "limits", "category": "Standard limits", "title": "(eˣ − 1) / x at 0",
     "latex": r"\lim_{x \to 0}\frac{e^{x}-1}{x}=1", "note": "Key for exponential indeterminate forms."},
    {"id": "lim_ratio_sin", "chapter": "limits", "category": "Standard limits", "title": "Special trig ratio",
     "latex": r"\lim_{x \to 0}\frac{\sin(ax)}{\sin(bx)}=\frac{a}{b}", "note": "Derived from sin u / u → 1."},
    # ---------- Growth comparisons ----------
    {"id": "cmp_ln_x", "chapter": "limits", "category": "Growth comparison", "title": "ln x vs x",
     "latex": r"\lim_{x \to +\infty}\frac{\ln x}{x}=0", "note": "Logarithm grows slower than any power."},
    {"id": "cmp_ln_xn", "chapter": "limits", "category": "Growth comparison", "title": "ln x vs xⁿ",
     "latex": r"\lim_{x \to +\infty}\frac{\ln x}{x^{n}}=0\quad(n\in\mathbb{N}^{*})", "note": "Also true for xⁿ ln x → +∞."},
    {"id": "cmp_exp_x", "chapter": "limits", "category": "Growth comparison", "title": "eˣ vs x",
     "latex": r"\lim_{x \to +\infty}\frac{e^{x}}{x}=+\infty", "note": "Exponential grows faster than any power."},
    {"id": "cmp_exp_xn", "chapter": "limits", "category": "Growth comparison", "title": "eˣ vs xⁿ",
     "latex": r"\lim_{x \to +\infty}\frac{e^{x}}{x^{n}}=+\infty", "note": "Factor out eˣ in sums."},
    {"id": "cmp_x_exp", "chapter": "limits", "category": "Growth comparison", "title": "xⁿ vs eˣ",
     "latex": r"\lim_{x \to +\infty}\frac{x^{n}}{e^{x}}=0", "note": "and xⁿ e^{−x} → 0."},
    {"id": "cmp_exp_neg", "chapter": "limits", "category": "Growth comparison", "title": "eˣ at −∞",
     "latex": r"\lim_{x \to -\infty}e^{x}=0", "note": "Sign trap: do NOT factor eˣ at −∞; set X = −x."},
    {"id": "cmp_ln_zero", "chapter": "limits", "category": "Growth comparison", "title": "ln x at 0⁺",
     "latex": r"\lim_{\substack{x \to 0 \\ x>0}}\ln x=-\infty", "note": "and lim_{x→0⁺} x ln x = 0."},
    {"id": "cmp_x_ln_x", "chapter": "limits", "category": "Growth comparison", "title": "x ln x at 0⁺",
     "latex": r"\lim_{\substack{x \to 0 \\ x>0}} x\ln x=0", "note": "Set t = −ln x."},
    {"id": "cmp_pow_inf", "chapter": "limits", "category": "Growth comparison", "title": "Powers at +∞",
     "latex": r"\lim_{x \to +\infty}\frac{a x^{n}+bx^{n-1}+\dots}{c x^{m}+\dots}=\lim_{x \to +\infty}\frac{a}{c}x^{n-m}", "note": "Only the dominant terms stay."},
    {"id": "cmp_q_n", "chapter": "limits", "category": "Growth comparison", "title": "Geometric growth",
     "latex": r"\lim_{n \to +\infty}q^{n}=0\ \text{if}\ |q|<1;\quad +\infty\ \text{if}\ q>1", "note": "q ≤ −1: no limit. q = 1: constant 1."},
    # ---------- Algebraic tools ----------
    {"id": "alg_diff_squares", "chapter": "limits", "category": "Algebraic tools", "title": "Difference of squares",
     "latex": r"A^{2}-B^{2}=(A-B)(A+B)", "note": "Multiply by the conjugate to remove square roots."},
    {"id": "alg_conjugate", "chapter": "limits", "category": "Algebraic tools", "title": "Square-root conjugate",
     "latex": r"(\sqrt{A}-\sqrt{B})(\sqrt{A}+\sqrt{B})=A-B", "note": "Valid when A, B ≥ 0."},
    {"id": "alg_diff_cubes", "chapter": "limits", "category": "Algebraic tools", "title": "Difference of cubes",
     "latex": r"A^{3}-B^{3}=(A-B)(A^{2}+AB+B^{2})", "note": "Conjugate for cube roots."},
    {"id": "alg_sum_cubes", "chapter": "limits", "category": "Algebraic tools", "title": "Sum of cubes",
     "latex": r"A^{3}+B^{3}=(A+B)(A^{2}-AB+B^{2})", "note": "Used for ⁿ√A + ⁿ√B forms."},
    {"id": "alg_nth_conj", "chapter": "limits", "category": "Algebraic tools", "title": "n-th root factorization",
     "latex": r"A^{n}-B^{n}=(A-B)\sum_{k=0}^{n-1}A^{n-1-k}B^{k}", "note": "Conjugate of ⁿ√A − ⁿ√B."},
    {"id": "alg_double_root", "chapter": "limits", "category": "Algebraic tools", "title": "Double root (x − a)²",
     "latex": r"x^{2}-2ax+a^{2}=(x-a)^{2}", "note": "Cancels (x − a)² with the denominator; check signs."},
    # ---------- Sign traps ----------
    {"id": "trap_abs_neg_inf", "chapter": "limits", "category": "Sign traps", "title": "|x| at −∞",
     "latex": r"\sqrt{x^{2}}=|x|=-x\ \text{when}\ x \to -\infty", "note": "Factor |x| out, never x."},
    {"id": "trap_one_sided", "chapter": "limits", "category": "Sign traps", "title": "k / 0 with sign",
     "latex": r"\lim_{\substack{x \to a^{+}}} \frac{k}{x-a}=+\infty\ (k>0)", "note": "Check 0⁺ or 0⁻ before concluding ±∞."},
    {"id": "trap_add_sub_zero", "chapter": "limits", "category": "Sign traps", "title": "∞ − ∞ roots at +∞",
     "latex": r"\sqrt{x^{2}+x}-x=\frac{x}{\sqrt{x^{2}+x}+x}\to\frac{1}{2}", "note": "Add and subtract 0 to create a standard ratio."},
    {"id": "trap_squeeze", "chapter": "limits", "category": "Sign traps", "title": "Squeeze theorem",
     "latex": r"-1\le \cos x \le 1\Rightarrow \frac{\cos x}{x}\to 0", "note": "Use when a bounded term multiplies a small term."},
    # ---------- Sequences ----------
    {"id": "seq_geo_sum", "chapter": "sequences", "category": "Sequences", "title": "Geometric sum",
     "latex": r"u_{0}+u_{0}q+\dots+u_{0}q^{n}=u_{0}\frac{1-q^{n+1}}{1-q}\ (q\ne 1)", "note": "Limit is u₀/(1 − q) when |q| < 1."},
    {"id": "seq_geo_limit", "chapter": "sequences", "category": "Sequences", "title": "Geometric limit",
     "latex": r"\lim_{n \to +\infty}\sum_{k=0}^{n}q^{k}=\frac{1}{1-q}\quad(|q|<1)", "note": "Otherwise the sum diverges."},
    {"id": "seq_arith_geo", "chapter": "sequences", "category": "Sequences", "title": "Arithmetico-geometric form",
     "latex": r"u_{n+1}=a\,u_{n}+b\Rightarrow v_{n}=u_{n}-\frac{b}{1-a};\ v_{n+1}=a\,v_{n}", "note": "Shift to a geometric sequence when a ≠ 1."},
    {"id": "seq_arith_geo_sum", "chapter": "sequences", "category": "Sequences", "title": "Sum of arithmetico-geometric terms",
     "latex": r"\sum_{k=0}^{n}(ak+b)\,q^{k}", "note": "Write Sₙ − qSₙ = u₀ + aq(1 − qⁿ)/(1 − q) − uₙ₊₁."},
    {"id": "seq_fixed_point", "chapter": "sequences", "category": "Sequences", "title": "Fixed point (contracting)",
     "latex": r"u_{n+1}=f(u_{n}),\ f(l)=l,\ |f'(l)|<1\Rightarrow u_{n}\to l", "note": "First prove the sequence stays in the stable interval."},
    {"id": "seq_avg_cesaro", "chapter": "sequences", "category": "Sequences", "title": "Average sequence",
     "latex": r"u_{n}\to l\Rightarrow \frac{u_{0}+u_{1}+\dots+u_{n}}{n+1}\to l", "note": "Useful when the general term is a sum."},
    {"id": "seq_squeeze", "chapter": "sequences", "category": "Sequences", "title": "Sequence squeeze",
     "latex": r"|u_{n}-l|\le v_{n}\ \text{and}\ v_{n}\to 0\Rightarrow u_{n}\to l", "note": "Typical with (−1)ⁿ or sin(n) factors."},
    {"id": "seq_hidden_base", "chapter": "sequences", "category": "Sequences", "title": "Hidden base trap",
     "latex": r"2^{2n}=4^{n},\quad 3^{2n+1}=3\cdot 9^{n}", "note": "Rewrite to a common base before comparing to 1."},
    {"id": "seq_bernoulli", "chapter": "sequences", "category": "Sequences", "title": "Bernoulli inequality",
     "latex": r"(1+a)^{n}\ge 1+na\ (a\ge 0)", "note": "Useful to prove a sequence tends to +∞."},
)


def get_formula_sheet() -> dict[str, Any]:
    """Return the full offline formula sheet, grouped by chapter and category."""
    def count(ch: str) -> int:
        return sum(1 for f in FORMULA_SHEET if f["chapter"] == ch)

    return {
        "status": "ok",
        "count": len(FORMULA_SHEET),
        "counts": {"limits": count("limits"), "sequences": count("sequences")},
        "formulas": [dict(f) for f in FORMULA_SHEET],
    }
