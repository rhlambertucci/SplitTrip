package com.rhlambertucci.splittrip.util

import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.SettlementRecord
import com.rhlambertucci.splittrip.model.TripBundle
import kotlin.math.abs

/**
 * Formats clear, verifiable pt-BR WhatsApp settlement summaries for partial checkouts and final closings.
 */
object WhatsAppShareFormatter {

    fun formatFinalSummary(bundle: TripBundle, calc: SplitCalculator.TripCalculation): String {
        val trip = bundle.trip
        val categories = trip.allCategories()

        return buildString {
            append("*SplitTrip — ${trip.name}*\n")
            append("Período: ${TripDateUtil.formatDateRange(trip.startDateIso, trip.totalDays)} (${trip.totalDays} dias)\n")
            append("Total gasto na viagem: *${TripDateUtil.formatBrl(calc.totalExpenses)}*\n\n")

            if (calc.categoryTotals.isNotEmpty()) {
                append("*Gastos por categoria:*\n")
                categories.forEach { cat ->
                    val amount = calc.categoryTotals[cat.id] ?: 0.0
                    if (amount > 0.005) {
                        append("• ${cat.name}: ${TripDateUtil.formatBrl(amount)}\n")
                    }
                }
                append("\n")
            }

            append("*Resumo por pessoa / grupo:*\n")
            calc.groupSummaries.forEach { group ->
                val daysSet = group.members.flatMap { it.participant.presentDays }.distinct().sorted()
                val daysLabel = TripDateUtil.formatCompactDays(daysSet)
                val statusLabel = when {
                    group.isCheckedOut && !group.hasPostCheckoutDrift -> "Quitado (Acerto parcial)"
                    group.netBalance > 0.009 -> "A receber ${TripDateUtil.formatBrl(group.netBalance)}"
                    group.netBalance < -0.009 -> "A pagar ${TripDateUtil.formatBrl(abs(group.netBalance))}"
                    else -> "Quitado"
                }
                append("• *${group.displayName}* ($daysLabel): Parte ${TripDateUtil.formatBrl(group.totalFairShare)} · Pago ${TripDateUtil.formatBrl(group.totalExpensesPaid)} → *$statusLabel*\n")
            }

            if (bundle.settlements.isNotEmpty()) {
                append("\n*Acertos parciais já realizados:*\n")
                bundle.settlements.forEach { record ->
                    record.transfers.forEach { t ->
                        append("✓ ${record.title}: ${t.fromLabel} → ${t.toLabel} (${TripDateUtil.formatBrl(t.amount)})\n")
                    }
                }
            }

            append("\n*Acertos finais sugeridos (Pix):*\n")
            if (calc.finalTransfers.isEmpty()) {
                append("Tudo quitado! Nenhuma transferência pendente.\n")
            } else {
                calc.finalTransfers.forEach { t ->
                    append("→ *${t.fromLabel}* transfere *${TripDateUtil.formatBrl(t.amount)}* para *${t.toLabel}*\n")
                }
            }
        }.trimEnd()
    }

    fun formatPartialCheckoutSummary(
        bundle: TripBundle,
        record: SettlementRecord,
        calc: SplitCalculator.TripCalculation
    ): String {
        val trip = bundle.trip
        val settledMembers = calc.participantSummaries.filter { it.participant.id in record.settledParticipantIds }
        val days = settledMembers.flatMap { it.participant.presentDays }.distinct().sorted()
        val totalShare = settledMembers.sumOf { it.totalFairShare }
        val totalPaid = settledMembers.sumOf { it.totalExpensesPaid }

        val mergedCats = mutableMapOf<String, Double>()
        settledMembers.forEach { m ->
            m.categoryShares.forEach { (catId, amount) ->
                mergedCats[catId] = (mergedCats[catId] ?: 0.0) + amount
            }
        }

        return buildString {
            append("*SplitTrip — ${record.title}*\n")
            append("Viagem: ${trip.name} (${TripDateUtil.formatDateRange(trip.startDateIso, trip.totalDays)})\n")
            if (days.isNotEmpty()) {
                append("Estadia considerada: ${TripDateUtil.formatCompactDays(days)}\n")
            }
            append("\n")

            if (mergedCats.isNotEmpty()) {
                append("*Composição da parte justa:*\n")
                mergedCats.entries
                    .filter { it.value > 0.005 }
                    .sortedByDescending { it.value }
                    .forEach { (catId, value) ->
                        val catName = DefaultCategories.findById(catId, trip.customCategories).name
                        append("• $catName: ${TripDateUtil.formatBrl(value)}\n")
                    }
            }

            append("• Total da parte justa: ${TripDateUtil.formatBrl(totalShare)}\n")
            append("• Já pago diretamente: ${TripDateUtil.formatBrl(totalPaid)}\n")

            if (record.transfers.isNotEmpty()) {
                append("\n*Pix registrado no acerto de saída:*\n")
                record.transfers.forEach { t ->
                    append("✓ *${t.fromLabel}* → *${t.toLabel}*: *${TripDateUtil.formatBrl(t.amount)}*\n")
                }
            }
            if (record.note.isNotBlank()) {
                append("Obs.: ${record.note}\n")
            }
            append("\nStatus: *Quitado*")
        }.trimEnd()
    }
}
