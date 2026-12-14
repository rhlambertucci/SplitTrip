package com.rhlambertucci.splittrip.domain

import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.ExpenseSplitMode
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.RecordedTransfer
import com.rhlambertucci.splittrip.model.SettlementType
import com.rhlambertucci.splittrip.model.TripBundle
import com.rhlambertucci.splittrip.util.TripDateUtil
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure financial calculation engine for multi-day group trips, category exclusions,
 * participant weights, mid-trip partial checkouts, and minimum-Pix debt resolution.
 */
object SplitCalculator {

    private const val EPSILON = 0.009

    data class SuggestedTransfer(
        val fromParticipantId: String,
        val fromLabel: String,
        val toParticipantId: String,
        val toLabel: String,
        val amount: Double
    )

    data class DayBreakdown(
        val dayNumber: Int,
        val dateLabel: String,
        val presentParticipantIds: List<String>,
        val totalWeight: Double,
        val dailyTotalCost: Double,
        val costPerFullWeight: Double,
        val allPresentCheckedOut: Boolean
    )

    data class ParticipantSummary(
        val participant: Participant,
        val totalExpensesPaid: Double,
        val totalFairShare: Double,
        val categoryShares: Map<String, Double>,
        val settlementsPaidOut: Double,
        val settlementsReceived: Double,
        val rawBalanceBeforeSettlements: Double,
        val netBalance: Double,
        val isCheckedOut: Boolean,
        val hasPostCheckoutDrift: Boolean
    )

    data class GroupSummary(
        val groupKey: String,
        val displayName: String,
        val groupName: String?,
        val representativeId: String,
        val representativeLabel: String,
        val members: List<ParticipantSummary>,
        val totalExpensesPaid: Double,
        val totalFairShare: Double,
        val categoryShares: Map<String, Double>,
        val settlementsPaidOut: Double,
        val settlementsReceived: Double,
        val netBalance: Double,
        val isCheckedOut: Boolean,
        val hasPostCheckoutDrift: Boolean
    )

    data class TripCalculation(
        val totalExpenses: Double,
        val categoryTotals: Map<String, Double>,
        val lodgingTotal: Double,
        val averageDailyLodging: Double,
        val dayBreakdowns: List<DayBreakdown>,
        val participantSummaries: List<ParticipantSummary>,
        val groupSummaries: List<GroupSummary>,
        val finalTransfers: List<SuggestedTransfer>,
        val checkedOutParticipantIds: Set<String>
    )

    data class PartialCheckoutProposal(
        val departingParticipants: List<ParticipantSummary>,
        val departingLabel: String,
        val representativeId: String,
        val totalExpensesPaid: Double,
        val totalFairShare: Double,
        val categoryShares: Map<String, Double>,
        val alreadySettledNet: Double,
        val netBalanceToSettle: Double,
        val suggestedTransfers: List<RecordedTransfer>
    )

    fun calculate(bundle: TripBundle): TripCalculation {
        val participants = bundle.participants
        val totalDays = maxOf(1, bundle.trip.totalDays)
        val dayNumbers = (1..totalDays).toList()

        val checkedOutIds = bundle.settlements
            .filter { it.type == SettlementType.PARTIAL_CHECKOUT }
            .flatMap { it.settledParticipantIds }
            .toSet()

        val categoryTotals = mutableMapOf<String, Double>()
        bundle.expenses.forEach { expense ->
            categoryTotals[expense.categoryId] =
                (categoryTotals[expense.categoryId] ?: 0.0) + expense.amount
        }
        val totalExpenses = bundle.expenses.sumOf { it.amount }
        val lodgingTotal = categoryTotals[DefaultCategories.LODGING_ID] ?: 0.0
        val averageDailyLodging = lodgingTotal / totalDays.toDouble()

        if (participants.isEmpty()) {
            val emptyDays = dayNumbers.map { day ->
                DayBreakdown(
                    dayNumber = day,
                    dateLabel = TripDateUtil.formatIsoToShortDay(bundle.trip.startDateIso, day - 1),
                    presentParticipantIds = emptyList(),
                    totalWeight = 0.0,
                    dailyTotalCost = 0.0,
                    costPerFullWeight = 0.0,
                    allPresentCheckedOut = false
                )
            }
            return TripCalculation(
                totalExpenses = totalExpenses,
                categoryTotals = categoryTotals,
                lodgingTotal = lodgingTotal,
                averageDailyLodging = averageDailyLodging,
                dayBreakdowns = emptyDays,
                participantSummaries = emptyList(),
                groupSummaries = emptyList(),
                finalTransfers = emptyList(),
                checkedOutParticipantIds = checkedOutIds
            )
        }

        val sharePerParticipantByCat = participants.associate { it.id to mutableMapOf<String, Double>() }
        val dayCosts = dayNumbers.associateWith { 0.0 }.toMutableMap()

        bundle.expenses.forEach { expense ->
            allocateExpense(
                expense = expense,
                participants = participants,
                totalDays = totalDays,
                sharePerParticipantByCat = sharePerParticipantByCat,
                dayCosts = dayCosts
            )
        }

        val dayBreakdowns = dayNumbers.map { day ->
            val present = participants.filter { day in it.presentDays && it.weight > 0.0 }
            val totalWeight = present.sumOf { it.weight }
            val dailyCost = dayCosts[day] ?: 0.0
            val costPerFull = if (totalWeight > 0.0) dailyCost / totalWeight else 0.0
            val allCheckedOut = present.isNotEmpty() && present.all { it.id in checkedOutIds }
            DayBreakdown(
                dayNumber = day,
                dateLabel = TripDateUtil.formatIsoToShortDay(bundle.trip.startDateIso, day - 1),
                presentParticipantIds = present.map { it.id },
                totalWeight = totalWeight,
                dailyTotalCost = dailyCost,
                costPerFullWeight = costPerFull,
                allPresentCheckedOut = allCheckedOut
            )
        }

        val paidByMap = participants.associate { p ->
            p.id to bundle.expenses.filter { it.paidByParticipantId == p.id }.sumOf { it.amount }
        }
        val settledOutMap = mutableMapOf<String, Double>()
        val settledInMap = mutableMapOf<String, Double>()
        bundle.settlements.forEach { record ->
            record.transfers.forEach { transfer ->
                settledOutMap[transfer.fromParticipantId] =
                    (settledOutMap[transfer.fromParticipantId] ?: 0.0) + transfer.amount
                settledInMap[transfer.toParticipantId] =
                    (settledInMap[transfer.toParticipantId] ?: 0.0) + transfer.amount
            }
        }

        val rawSummaries = participants.map { p ->
            val catShares = sharePerParticipantByCat[p.id]?.toMap() ?: emptyMap()
            val totalShare = catShares.values.sum()
            val totalPaid = paidByMap[p.id] ?: 0.0
            val settledOut = settledOutMap[p.id] ?: 0.0
            val settledIn = settledInMap[p.id] ?: 0.0
            val rawBalance = totalPaid - totalShare
            val netBalance = rawBalance + settledOut - settledIn
            val isCheckedOut = p.id in checkedOutIds

            ParticipantSummary(
                participant = p,
                totalExpensesPaid = totalPaid,
                totalFairShare = totalShare,
                categoryShares = catShares,
                settlementsPaidOut = settledOut,
                settlementsReceived = settledIn,
                rawBalanceBeforeSettlements = rawBalance,
                netBalance = netBalance,
                isCheckedOut = isCheckedOut,
                hasPostCheckoutDrift = false
            )
        }

        val groupBuckets = linkedMapOf<String, MutableList<ParticipantSummary>>()
        rawSummaries.forEach { summary ->
            val trimmedGroup = summary.participant.groupName?.trim().orEmpty()
            val key = if (trimmedGroup.isNotEmpty()) "group:$trimmedGroup" else "single:${summary.participant.id}"
            groupBuckets.getOrPut(key) { mutableListOf() }.add(summary)
        }

        val groupSummaries = groupBuckets.map { (key, members) ->
            val groupName = members.first().participant.groupName?.trim()?.takeIf { it.isNotEmpty() }
            val totalPaid = members.sumOf { it.totalExpensesPaid }
            val totalShare = members.sumOf { it.totalFairShare }
            val settledOut = members.sumOf { it.settlementsPaidOut }
            val settledIn = members.sumOf { it.settlementsReceived }
            val netBalance = members.sumOf { it.netBalance }
            val isCheckedOut = members.all { it.isCheckedOut }
            val hasDrift = isCheckedOut && abs(netBalance) > 0.02

            val mergedCategories = mutableMapOf<String, Double>()
            members.forEach { m ->
                m.categoryShares.forEach { (catId, amount) ->
                    mergedCategories[catId] = (mergedCategories[catId] ?: 0.0) + amount
                }
            }

            val representative = members.maxByOrNull { abs(it.rawBalanceBeforeSettlements) } ?: members.first()
            val displayName = groupName ?: representative.participant.name
            val repLabel = if (groupName != null) {
                when {
                    groupName.contains(representative.participant.name, ignoreCase = true) -> groupName
                    members.size == 1 -> "${representative.participant.name} ($groupName)"
                    else -> "$groupName (${representative.participant.name})"
                }
            } else {
                representative.participant.name
            }

            val updatedMembers = members.map { m ->
                m.copy(hasPostCheckoutDrift = m.isCheckedOut && hasDrift)
            }

            GroupSummary(
                groupKey = key,
                displayName = displayName,
                groupName = groupName,
                representativeId = representative.participant.id,
                representativeLabel = repLabel,
                members = updatedMembers,
                totalExpensesPaid = totalPaid,
                totalFairShare = totalShare,
                categoryShares = mergedCategories,
                settlementsPaidOut = settledOut,
                settlementsReceived = settledIn,
                netBalance = netBalance,
                isCheckedOut = isCheckedOut,
                hasPostCheckoutDrift = hasDrift
            )
        }

        val updatedParticipantSummaries = groupSummaries.flatMap { it.members }
        val finalTransfers = computeMinimumTransfers(groupSummaries)

        return TripCalculation(
            totalExpenses = totalExpenses,
            categoryTotals = categoryTotals,
            lodgingTotal = lodgingTotal,
            averageDailyLodging = averageDailyLodging,
            dayBreakdowns = dayBreakdowns,
            participantSummaries = updatedParticipantSummaries,
            groupSummaries = groupSummaries,
            finalTransfers = finalTransfers,
            checkedOutParticipantIds = checkedOutIds
        )
    }

    fun proposePartialCheckout(
        bundle: TripBundle,
        departingParticipantIds: Set<String>
    ): PartialCheckoutProposal? {
        if (departingParticipantIds.isEmpty()) return null
        val calc = calculate(bundle)
        val departingMembers = calc.participantSummaries.filter { it.participant.id in departingParticipantIds }
        if (departingMembers.isEmpty()) return null

        val departingGroups = calc.groupSummaries.filter { group ->
            group.members.any { it.participant.id in departingParticipantIds }
        }
        val departingLabel = when {
            departingGroups.size == 1 && departingGroups.first().members.all { it.participant.id in departingParticipantIds } ->
                departingGroups.first().representativeLabel
            departingMembers.size == 1 -> departingMembers.first().participant.name
            else -> departingMembers.joinToString(", ") { it.participant.name }
        }
        val representative = departingMembers.maxByOrNull { abs(it.rawBalanceBeforeSettlements) }
            ?: departingMembers.first()

        val totalPaid = departingMembers.sumOf { it.totalExpensesPaid }
        val totalShare = departingMembers.sumOf { it.totalFairShare }
        val settledOut = departingMembers.sumOf { it.settlementsPaidOut }
        val settledIn = departingMembers.sumOf { it.settlementsReceived }
        val netToSettle = totalPaid - totalShare + settledOut - settledIn

        val mergedCats = mutableMapOf<String, Double>()
        departingMembers.forEach { m ->
            m.categoryShares.forEach { (catId, amount) ->
                mergedCats[catId] = (mergedCats[catId] ?: 0.0) + amount
            }
        }

        val remainingGroups = calc.groupSummaries.filter { group ->
            group.members.none { it.participant.id in departingParticipantIds }
        }

        val transfers = mutableListOf<RecordedTransfer>()
        if (remainingGroups.isNotEmpty() && abs(netToSettle) > EPSILON) {
            if (netToSettle < -EPSILON) {
                // Departing party owes money -> match to remaining creditors with highest positive balance
                var remainingOwed = roundCents(-netToSettle)
                val creditors = remainingGroups
                    .filter { it.netBalance > EPSILON }
                    .sortedByDescending { it.netBalance }

                for (creditor in creditors) {
                    if (remainingOwed <= EPSILON) break
                    val take = roundCents(min(remainingOwed, creditor.netBalance))
                    if (take > EPSILON) {
                        transfers += RecordedTransfer(
                            fromParticipantId = representative.participant.id,
                            fromLabel = departingLabel,
                            toParticipantId = creditor.representativeId,
                            toLabel = creditor.representativeLabel,
                            amount = take
                        )
                        remainingOwed = roundCents(remainingOwed - take)
                    }
                }
                // Fallback if total remaining creditors couldn't absorb full amount (e.g. another group is in debt)
                if (remainingOwed > EPSILON) {
                    val fallbackTarget = remainingGroups.maxByOrNull { it.totalExpensesPaid } ?: remainingGroups.first()
                    val existingIdx = transfers.indexOfFirst { it.toParticipantId == fallbackTarget.representativeId }
                    if (existingIdx >= 0) {
                        val current = transfers[existingIdx]
                        transfers[existingIdx] = current.copy(amount = roundCents(current.amount + remainingOwed))
                    } else {
                        transfers += RecordedTransfer(
                            fromParticipantId = representative.participant.id,
                            fromLabel = departingLabel,
                            toParticipantId = fallbackTarget.representativeId,
                            toLabel = fallbackTarget.representativeLabel,
                            amount = remainingOwed
                        )
                    }
                }
            } else {
                // Departing party is owed a reimbursement -> match to remaining debtors with most negative balance
                var remainingCredit = roundCents(netToSettle)
                val debtors = remainingGroups
                    .filter { it.netBalance < -EPSILON }
                    .sortedBy { it.netBalance }

                for (debtor in debtors) {
                    if (remainingCredit <= EPSILON) break
                    val pay = roundCents(min(remainingCredit, -debtor.netBalance))
                    if (pay > EPSILON) {
                        transfers += RecordedTransfer(
                            fromParticipantId = debtor.representativeId,
                            fromLabel = debtor.representativeLabel,
                            toParticipantId = representative.participant.id,
                            toLabel = departingLabel,
                            amount = pay
                        )
                        remainingCredit = roundCents(remainingCredit - pay)
                    }
                }
                if (remainingCredit > EPSILON) {
                    val fallbackPayer = remainingGroups.maxByOrNull { it.totalFairShare } ?: remainingGroups.first()
                    val existingIdx = transfers.indexOfFirst { it.fromParticipantId == fallbackPayer.representativeId }
                    if (existingIdx >= 0) {
                        val current = transfers[existingIdx]
                        transfers[existingIdx] = current.copy(amount = roundCents(current.amount + remainingCredit))
                    } else {
                        transfers += RecordedTransfer(
                            fromParticipantId = fallbackPayer.representativeId,
                            fromLabel = fallbackPayer.representativeLabel,
                            toParticipantId = representative.participant.id,
                            toLabel = departingLabel,
                            amount = remainingCredit
                        )
                    }
                }
            }
        }

        return PartialCheckoutProposal(
            departingParticipants = departingMembers,
            departingLabel = departingLabel,
            representativeId = representative.participant.id,
            totalExpensesPaid = totalPaid,
            totalFairShare = totalShare,
            categoryShares = mergedCats,
            alreadySettledNet = settledOut - settledIn,
            netBalanceToSettle = netToSettle,
            suggestedTransfers = transfers
        )
    }

    /**
     * Returns checked-out participants who would receive a share of a candidate expense.
     */
    fun findCheckedOutAffectedByExpense(
        bundle: TripBundle,
        splitMode: ExpenseSplitMode,
        coveredDays: List<Int>,
        categoryId: String,
        includedParticipantIds: List<String>?
    ): List<Participant> {
        val checkedOutIds = bundle.settlements
            .filter { it.type == SettlementType.PARTIAL_CHECKOUT }
            .flatMap { it.settledParticipantIds }
            .toSet()
        if (checkedOutIds.isEmpty()) return emptyList()

        val totalDays = maxOf(1, bundle.trip.totalDays)
        val validDays = coveredDays.filter { it in 1..totalDays }.ifEmpty { (1..totalDays).toList() }

        return bundle.participants.filter { p ->
            if (p.id !in checkedOutIds || p.weight <= 0.0) return@filter false
            val matchesInclusion = if (includedParticipantIds != null) {
                p.id in includedParticipantIds
            } else {
                categoryId !in p.excludedCategoryIds
            }
            if (!matchesInclusion) return@filter false

            when (splitMode) {
                ExpenseSplitMode.BY_DAYS -> validDays.any { it in p.presentDays }
                ExpenseSplitMode.EQUAL_PEOPLE -> true
            }
        }
    }

    private fun allocateExpense(
        expense: Expense,
        participants: List<Participant>,
        totalDays: Int,
        sharePerParticipantByCat: Map<String, MutableMap<String, Double>>,
        dayCosts: MutableMap<Int, Double>
    ) {
        if (expense.amount <= 0.0 || participants.isEmpty()) return

        fun isEligibleForCategory(p: Participant): Boolean {
            if (p.weight <= 0.0) return false
            val explicit = expense.includedParticipantIds
            return if (explicit != null) {
                p.id in explicit
            } else {
                expense.categoryId !in p.excludedCategoryIds
            }
        }

        when (expense.splitMode) {
            ExpenseSplitMode.BY_DAYS -> {
                val requestedDays = expense.coveredDays
                    .filter { it in 1..totalDays }
                    .distinct()
                    .ifEmpty { (1..totalDays).toList() }

                val activeDays = requestedDays.filter { day ->
                    participants.any { day in it.presentDays && isEligibleForCategory(it) }
                }

                if (activeDays.isNotEmpty()) {
                    val dailyCost = expense.amount / activeDays.size.toDouble()
                    activeDays.forEach { day ->
                        dayCosts[day] = (dayCosts[day] ?: 0.0) + dailyCost
                        val eligibleOnDay = participants.filter { day in it.presentDays && isEligibleForCategory(it) }
                        val dayWeight = eligibleOnDay.sumOf { it.weight }
                        if (dayWeight > 0.0) {
                            eligibleOnDay.forEach { p ->
                                val share = dailyCost * (p.weight / dayWeight)
                                val map = sharePerParticipantByCat[p.id] ?: return@forEach
                                map[expense.categoryId] = (map[expense.categoryId] ?: 0.0) + share
                            }
                        }
                    }
                } else {
                    allocateFallback(expense, participants, sharePerParticipantByCat, ::isEligibleForCategory)
                }
            }

            ExpenseSplitMode.EQUAL_PEOPLE -> {
                val eligible = participants.filter(::isEligibleForCategory)
                val totalWeight = eligible.sumOf { it.weight }
                if (totalWeight > 0.0) {
                    val activeDays = (1..totalDays).filter { day ->
                        participants.any { day in it.presentDays && it.weight > 0.0 }
                    }
                    if (activeDays.isNotEmpty()) {
                        val dailySlice = expense.amount / activeDays.size.toDouble()
                        activeDays.forEach { day -> dayCosts[day] = (dayCosts[day] ?: 0.0) + dailySlice }
                    }
                    eligible.forEach { p ->
                        val share = expense.amount * (p.weight / totalWeight)
                        val map = sharePerParticipantByCat[p.id] ?: return@forEach
                        map[expense.categoryId] = (map[expense.categoryId] ?: 0.0) + share
                    }
                } else {
                    allocateFallback(expense, participants, sharePerParticipantByCat, ::isEligibleForCategory)
                }
            }
        }
    }

    private fun allocateFallback(
        expense: Expense,
        participants: List<Participant>,
        sharePerParticipantByCat: Map<String, MutableMap<String, Double>>,
        isEligible: (Participant) -> Boolean
    ) {
        val eligibleAny = participants.filter(isEligible).ifEmpty {
            participants.filter { it.weight > 0.0 }
        }
        val weightSum = eligibleAny.sumOf { it.weight }
        if (weightSum > 0.0) {
            eligibleAny.forEach { p ->
                val share = expense.amount * (p.weight / weightSum)
                val map = sharePerParticipantByCat[p.id] ?: return@forEach
                map[expense.categoryId] = (map[expense.categoryId] ?: 0.0) + share
            }
        } else {
            val payer = participants.find { it.id == expense.paidByParticipantId } ?: participants.first()
            val map = sharePerParticipantByCat[payer.id] ?: return
            map[expense.categoryId] = (map[expense.categoryId] ?: 0.0) + expense.amount
        }
    }

    private fun computeMinimumTransfers(groupSummaries: List<GroupSummary>): List<SuggestedTransfer> {
        data class BalanceNode(
            val id: String,
            val label: String,
            var balance: Double
        )

        val debtors = groupSummaries
            .filter { it.netBalance < -EPSILON }
            .map { BalanceNode(it.representativeId, it.representativeLabel, -it.netBalance) }
            .sortedByDescending { it.balance }
            .toMutableList()

        val creditors = groupSummaries
            .filter { it.netBalance > EPSILON }
            .map { BalanceNode(it.representativeId, it.representativeLabel, it.netBalance) }
            .sortedByDescending { it.balance }
            .toMutableList()

        val transfers = mutableListOf<SuggestedTransfer>()
        var dIdx = 0
        var cIdx = 0

        while (dIdx < debtors.size && cIdx < creditors.size) {
            val debtor = debtors[dIdx]
            val creditor = creditors[cIdx]
            val amount = min(debtor.balance, creditor.balance)
            val rounded = roundCents(amount)

            if (rounded > EPSILON) {
                transfers += SuggestedTransfer(
                    fromParticipantId = debtor.id,
                    fromLabel = debtor.label,
                    toParticipantId = creditor.id,
                    toLabel = creditor.label,
                    amount = rounded
                )
            }

            debtor.balance -= amount
            creditor.balance -= amount

            if (debtor.balance <= EPSILON) dIdx++
            if (creditor.balance <= EPSILON) cIdx++
        }

        return transfers
    }

    private fun roundCents(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
