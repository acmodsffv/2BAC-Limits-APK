package com.ayoub.baclimits.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayoub.baclimits.data.StrategyTool
import com.ayoub.baclimits.ui.screens.parseAccentColor
import com.ayoub.baclimits.ui.theme.OledColors

data class ToolHelp(
    val arabicName: String,
    val what: String,
    val whenToUse: String,
    val caution: String = ""
)

/**
 * Arabic plain-language explanation for each strategy tool button:
 * what the tool is, and exactly when to choose it.
 */
object ArabicToolGuide {
    private val entries: Map<String, ToolHelp> = mapOf(
        // ---------------- LIMITS ----------------
        "direct" to ToolHelp(
            arabicName = "التعويض المباشر / دراسة الإشارة",
            what = "نعوّض بقيمة x في العبارة مباشرة. إذا أعطت النتيجة عددا حقيقيا فهو الجواب. وإذا أعطت ك/0 (ك ≠ 0) ندرس إشارة المقام على يسار ويمين x₀.",
            whenToUse = "استعمله أولا دائما. وهو الجواب الصحيح عندما لا يكون الشكل غير محدد: مثل e^(−∞) = 0، ln(0⁺) = −∞، أو كسر بسطه غير منعدم ومقامه يؤول إلى 0.",
            caution = "لا تستعمله إذا حصلت على 0/0 أو ∞/∞ أو ∞−∞ أو 0×∞. هذه أشكال غير محددة وتحتاج أداة أخرى."
        ),
        "factor" to ToolHelp(
            arabicName = "التحليل والاختزال",
            what = "نحلل كثيرة الحدود (عامل مشترك، متطابقة هامة، القسمة على x−a) ثم نختزل العامل (x−x₀) من البسط والمقام.",
            whenToUse = "عندما يكون الشكل 0/0 والبسط والمقام كثيرا حدود، أو عند ظهور 1−cos u أو tan u(1−cos u) التي تُحلل.",
            caution = "إذا كانت العبارة فيها جذور أو ln أو e^x فلا تحللها؛ استعمل المرافق أو المتغير الجديد."
        ),
        "dominant" to ToolHelp(
            arabicName = "العنصر المهيمن (القوى الكبرى)",
            what = "نُخرج أعلى قوة لـ x أو |x| أو e^x عاملا مشتركا من البسط والمقام ثم نختزل.",
            whenToUse = "عندما x تؤول إلى +∞ أو −∞ والشكل ∞/∞: كسر كثير حدود، أو جذور، أو أسس مثل e^x.",
            caution = "لا تستعمله عند x تؤول إلى عدد محدود (مثل x→2)؛ المهيمن خاص بالنهايات عند اللانهاية."
        ),
        "conj_2" to ToolHelp(
            arabicName = "المرافق من الرتبة 2",
            what = "نضرب البسط والمقام في المرافق (√u + √v) لنستعمل (√u−√v)(√u+√v) = u−v ونزيل الجذر التربيعي.",
            whenToUse = "عندما يظهر فرق أو مجموع جذرين تربيعيين √u ± √v، في شكل 0/0 أو ∞−∞، أو في كسر فيه جذر تربيعي.",
            caution = "إذا كان الجذر تكعيبيا أو من الرتبة 4 فاستعمل «المرافق من الرتبة n»."
        ),
        "conj_n" to ToolHelp(
            arabicName = "المرافق من الرتبة n",
            what = "نستعمل متطابقة aⁿ−bⁿ ونضرب في المرافق المناسب من الرتبة 3 أو 4 لإزالة الجذر.",
            whenToUse = "عندما تحتوي العبارة على جذر تكعيبي ∛u أو جذري ∜u، مثل ∛u − v أو ∛u − ∛v.",
            caution = "إذا كان الجذر تربيعيا فقط فاستعمل «المرافق من الرتبة 2»."
        ),
        "common_denom" to ToolHelp(
            arabicName = "توحيد المقامات",
            what = "نجمع الكسور فوق مقام مشترك ثم نبسط البسط.",
            whenToUse = "عندما تكون العبارة فرق كسرين 1/A − 1/B (شكل ∞−∞) أو مجموع كسور.",
            caution = "وحّد المقامات قبل أي مرافق؛ المرافق وحده لا يفيد قبل التوحيد."
        ),
        "add_zero" to ToolHelp(
            arabicName = "إضافة وطرح المحور",
            what = "نضيف ونطرح نفس المقدار (المحور) لنفصل العبارة إلى جزأين ونستعمل نهايات مرجعية.",
            whenToUse = "عند x→±∞ وظهور فرق جذور من رتب مختلفة أو حاصل ضرب معقد، مثل √(x²+x) − x.",
            caution = "أضف واطرح نفس المقدار بالضبط حتى لا تتغير العبارة."
        ),
        "subst" to ToolHelp(
            arabicName = "تغيير المتغير",
            what = "نضع متغيرا جديدا مثل t = x−x₀ أو t = 1/x أو t = ᵏ√(…) لتحويل النهاية إلى شكل معروف.",
            whenToUse = "عندما تظهر eˣ−1 أو ln(1+u) أو sin u مع u→0، أو نهاية عند اللانهاية نحولها بـ t = 1/x.",
            caution = "لا تنس تحويل جهة النهاية: إذا x→+∞ فإن t = 1/x تؤول إلى 0⁺."
        ),
        "root_powers" to ToolHelp(
            arabicName = "الكتابة بقوى كسرية",
            what = "نكتب الجذور المتراكمة كقوى كسرية x^(r/p) لنسهّل التحليل والاختزال.",
            whenToUse = "عندما تكون في العبارة جذور متداخلة (جذر داخل جذر) أو قوى كسرية.",
            caution = "انتبه لإشارة x عند القوى الزوجية."
        ),
        "usual_lim" to ToolHelp(
            arabicName = "النهايات المرجعية",
            what = "نستعمل النهايات المعروفة: sin u/u → 1، (1−cos u)/u² → 1/2، ln(1+u)/u → 1، (e^u−1)/u → 1.",
            whenToUse = "عندما تقترب العبارة من أحد هذه الأشكال بعد إخراج عامل مشترك أو تغيير المتغير.",
            caution = "الشرط أن المقدار داخل الدالة يؤول إلى 0؛ وإلا فحوّل المتغير أولا."
        ),
        "func_prop" to ToolHelp(
            arabicName = "العلاقات والمتطابقات",
            what = "نستعمل قوانين ln و e^x والمتطابقات المثلثية مثل 1−cos 2u = 2sin²u لتبسيط العبارة.",
            whenToUse = "عندما تظهر ln(A/B) أو ln(A·B) أو e^(ln A) أو 1−cos 2u أو ضعف الزاوية.",
            caution = "تأكد أن كل القوانين المستعملة صحيحة في مجال التعريف."
        ),
        "squeeze" to ToolHelp(
            arabicName = "نظرية الحصر (Squeeze)",
            what = "نحصر العبارة بين قيمتين لهما نفس النهاية باستعمال −1 ≤ sin ≤ 1 و −1 ≤ cos ≤ 1.",
            whenToUse = "عندما تظهر sin(1/x) أو cos(1/x) أو (−1)ⁿ مضروبة في مقدار يؤول إلى 0.",
            caution = "لا تستعمل الحصر إذا كان المقدار المضروب لا يؤول إلى 0."
        ),
        // ---------------- SEQUENCES ----------------
        "power_rewrite" to ToolHelp(
            arabicName = "توحيد الأساس / إعادة كتابة القوى",
            what = "نكتب p^(n+k) = p^k · pⁿ ونوحّد الأساسات مثل 2²ⁿ = 4ⁿ.",
            whenToUse = "عندما تظهر قوى بأساسات مختلفة (2ⁿ، 3ⁿ، 4ⁿ) أو 2²ⁿ أو 3^(n+1).",
            caution = "وحّد الأساسات قبل تفعيل «العنصر المهيمن»."
        ),
        "dominant_n" to ToolHelp(
            arabicName = "العنصر المهيمن (n)",
            what = "نُخرج أكبر قوة nᵏ أو أكبر أساس pⁿ عاملا مشتركا من العبارة.",
            whenToUse = "عندما تحتوي uₙ على كثير حدود في n أو على أسس، عند n→+∞.",
            caution = "قارن الأساسات أولا (مثلا 3ⁿ أكبر من 2ⁿ) لتختار المهيمن الصحيح."
        ),
        "geo_rule" to ToolHelp(
            arabicName = "قاعدة qⁿ الهندسية",
            what = "نقارن الأساس q بـ 1: إذا |q| < 1 فإن qⁿ→0، وإذا q > 1 فإن qⁿ→+∞.",
            whenToUse = "عندما يكون المتغير n في الأس فقط، مثل qⁿ أو q^(n+k).",
            caution = "لا تستعملها إذا كان الأساس يتغير مع n مثل (1+1/n)ⁿ."
        ),
        "squeeze_n" to ToolHelp(
            arabicName = "نظرية الحصر (متتاليات)",
            what = "نحصر (−1)ⁿ أو sin(n) أو cos(n) بين −1 و 1 ثم نحصر uₙ.",
            whenToUse = "عندما تظهر (−1)ⁿ أو cos n أو sin n داخل uₙ.",
            caution = "يجب أن يؤول الطرفان المحيطان إلى نفس النهاية."
        ),
        "continuity_comp" to ToolHelp(
            arabicName = "الاتصال f(uₙ)",
            what = "إذا uₙ→l وكانت f متصلة فإن f(uₙ)→f(l): نمرر النهاية داخل الدالة.",
            whenToUse = "عندما vₙ = ln(uₙ) أو e^(uₙ) أو √uₙ؛ نحسب أولا نهاية uₙ ثم نطبق f.",
            caution = "تأكد أن l داخل مجال تعريف f (مثلا uₙ > 0 للوغاريتم)."
        ),
        "aux_seq" to ToolHelp(
            arabicName = "المتتالية المساعدة vₙ",
            what = "نحدد نوع vₙ (حسابية أو هندسية)، أساسها أو فرقها، وحدها الأول v₀.",
            whenToUse = "عندما تعطى علاقة مثل vₙ₊₁ = q·vₙ أو vₙ₊₁ = vₙ + r أو vₙ₊₁ = f(vₙ).",
            caution = "احسب v₀ دائما قبل كتابة الحد العام."
        ),
        "isolate_un" to ToolHelp(
            arabicName = "استخراج uₙ / المجموع Sₙ",
            what = "نعيد كتابة uₙ بدلالة n أو نحسب المجموع الجزئي Sₙ.",
            whenToUse = "عندما يعطى Sₙ أو علاقة بين uₙ و Sₙ، أو تحتاج صيغة صريحة لـ uₙ.",
            caution = "تذكر uₙ = Sₙ − Sₙ₋₁ عند n ≥ 1."
        ),
        "fixed_point" to ToolHelp(
            arabicName = "النقطة الصامدة / الرتبة n₀",
            what = "نحل f(l) = l داخل مجال الثبات، أو نحدد الرتبة n₀ التي يتغير بعدها سلوك المتتالية.",
            whenToUse = "عندما uₙ₊₁ = f(uₙ) معينة، أو يسأل التمرين عن الرتبة n₀.",
            caution = "تحقق أن l تنتمي إلى مجال الثبات المذكور في التمرين."
        )
    )

    fun forId(id: String): ToolHelp? = entries[id]
}

@Composable
fun ToolHelpDialog(tool: StrategyTool, help: ToolHelp, onDismiss: () -> Unit) {
    val accent = parseAccentColor(tool.colorHex)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = OledColors.SurfaceElevated,
            titleContentColor = OledColors.TextPrimary,
            textContentColor = OledColors.TextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = help.arabicName,
                        style = MaterialTheme.typography.titleLarge,
                        color = accent,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "${tool.label("en")} • ${tool.symbolHint}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = OledColors.TextMuted,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HelpSection(
                        label = "ما هي؟",
                        body = help.what,
                        accent = accent
                    )
                    HelpSection(
                        label = "متى تستعملها؟",
                        body = help.whenToUse,
                        accent = OledColors.Green
                    )
                    if (help.caution.isNotBlank()) {
                        HelpSection(
                            label = "انتبه",
                            body = help.caution,
                            accent = OledColors.Amber
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("فهمت", color = OledColors.Primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HelpSection(label: String, body: String, accent: androidx.compose.ui.graphics.Color) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Right,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = OledColors.TextPrimary,
                textAlign = TextAlign.Right,
                lineHeight = 21.sp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ToolLongPressHint(modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اضغط مطولاً على أي زر لترى شرحه بالعربية ومتى تستعمله",
                style = MaterialTheme.typography.labelSmall,
                color = OledColors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
