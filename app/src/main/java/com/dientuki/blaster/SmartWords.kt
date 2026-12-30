package com.dientuki.blaster

import android.content.res.Resources
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

private const val NAMES_SEPARATOR = ", "
private const val PLACE = "%s"

val SmartThing.title: Int
    get() = when (this) {
        SmartThing.Genre -> R.string.smart_genre
        SmartThing.Artist -> R.string.smart_artist
        SmartThing.Year -> R.string.sort_year
        SmartThing.Added -> R.string.sort_added
        SmartThing.Times -> R.string.smart_times
        SmartThing.Heard -> R.string.smart_heard
        SmartThing.Favorite -> R.string.smart_favorite
    }

val SmartThing.icon: Int
    get() = when (this) {
        SmartThing.Genre -> R.drawable.ic_genre
        SmartThing.Artist -> R.drawable.ic_artist
        SmartThing.Year -> R.drawable.ic_calendar
        SmartThing.Added -> R.drawable.ic_add
        SmartThing.Times -> R.drawable.ic_times
        SmartThing.Heard -> R.drawable.ic_clock
        SmartThing.Favorite -> R.drawable.ic_favorite
    }

val SmartOrder.title: Int
    get() = when (this) {
        SmartOrder.Name -> R.string.sort_name
        SmartOrder.Added -> R.string.smart_order_added
        SmartOrder.Most -> R.string.smart_order_most
        SmartOrder.Unheard -> R.string.smart_order_unheard
        SmartOrder.Random -> R.string.smart_order_random
    }

val Comparison.title: Int
    get() = when (this) {
        Comparison.AnyOf -> R.string.smart_op_any
        Comparison.NoneOf -> R.string.smart_op_none
        Comparison.Is -> R.string.smart_op_is
        Comparison.Before -> R.string.smart_op_before
        Comparison.After -> R.string.smart_op_after
        Comparison.InLast -> R.string.smart_op_in_last
        Comparison.NotInLast -> R.string.smart_op_not_in_last
        Comparison.BeforeLast -> R.string.smart_op_before_last
        Comparison.MoreThan -> R.string.smart_op_more
        Comparison.FewerThan -> R.string.smart_op_fewer
        Comparison.Never -> R.string.smart_op_never
        Comparison.Yes -> R.string.smart_yes
        Comparison.No -> R.string.smart_no
    }

// Spec 042, REQ-4
fun ruleWords(rule: SmartRule, resources: Resources, left: Color): AnnotatedString {
    fun plural(id: Int) = AnnotatedString(resources.getQuantityString(id, rule.number, rule.number))
    fun red(text: String) = buildAnnotatedString { withStyle(SpanStyle(color = left)) { append(text) } }
    val names = rule.names.joinToString(NAMES_SEPARATOR)
    val several = rule.names.size > 1
    return when (rule.comparison) {
        Comparison.AnyOf -> AnnotatedString(
            resources.getString(if (several) R.string.smart_is_any else R.string.smart_is, names),
        )
        Comparison.NoneOf -> {
            val pattern = resources.getString(if (several) R.string.smart_is_none else R.string.smart_is_not)
            buildAnnotatedString {
                withStyle(SpanStyle(color = left)) { append(pattern.substringBefore(PLACE).trimEnd()) }
                append(' ')
                append(names)
                append(pattern.substringAfter(PLACE, ""))
            }
        }
        Comparison.Is -> AnnotatedString(resources.getString(R.string.smart_is, rule.number.toString()))
        Comparison.Before -> AnnotatedString(resources.getString(R.string.smart_before, rule.number))
        Comparison.After -> AnnotatedString(resources.getString(R.string.smart_after, rule.number))
        Comparison.InLast -> plural(R.plurals.smart_in_last)
        Comparison.NotInLast -> plural(R.plurals.smart_not_in_last)
        Comparison.BeforeLast -> plural(R.plurals.smart_before_last)
        Comparison.MoreThan -> plural(R.plurals.smart_more_than)
        Comparison.FewerThan -> plural(R.plurals.smart_fewer_than)
        Comparison.Never -> AnnotatedString(resources.getString(R.string.smart_never))
        Comparison.Yes -> AnnotatedString(resources.getString(R.string.smart_yes))
        Comparison.No -> red(resources.getString(R.string.smart_no))
    }
}
