package com.boorce.solar.core

import java.time.LocalDate
import java.time.YearMonth

private val FIRST_DATE: LocalDate = LocalDate.of(2000, 1, 1) // borne basse acceptée par l'API

/**
 * Fenêtre affichée dans l'historique.
 *
 * @param end dernier jour de la fenêtre ; null = la fenêtre se termine aujourd'hui (période actuelle).
 * @param month non null : « zoom » sur les jours d'un mois, ouvert depuis la vue 12 mois.
 */
data class HistoryQuery(
    val range: HistoryRange = HistoryRange.D30,
    val end: LocalDate? = null,
    val month: YearMonth? = null,
) {
    /** Une colonne par mois (vue 12 mois) ; sinon une colonne par jour. */
    val monthly: Boolean get() = range == HistoryRange.Y1 && month == null

    /** Premier et dernier jour à demander à l'API (jamais au-delà d'aujourd'hui). */
    fun bounds(today: LocalDate): Pair<LocalDate, LocalDate> {
        month?.let { return it.atDay(1) to minOf(it.atEndOfMonth(), today) }
        if (range == HistoryRange.Y1) { // 12 mois calendaires
            val last = YearMonth.from(end ?: today)
            return last.minusMonths(11).atDay(1) to minOf(last.atEndOfMonth(), today)
        }
        val to = end ?: today
        return to.minusDays(range.days - 1L) to to
    }

    /** Décale d'un cran par unité de [delta] : un mois (vues 12 mois et mois), sinon un jour. */
    fun shifted(delta: Long, today: LocalDate): HistoryQuery {
        val current = YearMonth.from(today)
        month?.let {
            val m = it.plusMonths(delta)
            return copy(month = if (m.isAfter(current)) current else m)
        }
        if (range == HistoryRange.Y1) {
            val m = YearMonth.from(end ?: today).plusMonths(delta)
            return copy(end = if (m.isBefore(current)) m.atEndOfMonth() else null)
        }
        val d = (end ?: today).plusDays(delta)
        return copy(end = if (d.isBefore(today)) d else null)
    }

    fun canGoForward(today: LocalDate): Boolean =
        month?.isBefore(YearMonth.from(today)) ?: (end != null)

    fun canGoBack(today: LocalDate): Boolean = !shifted(-1, today).bounds(today).first.isBefore(FIRST_DATE)

    /** Retour à la période actuelle, sans quitter le zoom sur un mois. */
    fun current(today: LocalDate): HistoryQuery =
        if (month != null) copy(month = YearMonth.from(today)) else copy(end = null)

    /** Libellé de la fenêtre, ex. « 03/11 – 02/12/2026 » ou « juillet 2026 ». */
    fun label(today: LocalDate): String {
        month?.let { return Fmt.monthLong(it) }
        val (from, to) = bounds(today)
        return if (range == HistoryRange.Y1) {
            "${Fmt.monthShort(YearMonth.from(from))} ${from.year} – ${Fmt.monthShort(YearMonth.from(to))} ${to.year}"
        } else {
            "${Fmt.dateShort(from)} – ${Fmt.dateShort(to)}/${to.year}"
        }
    }
}
