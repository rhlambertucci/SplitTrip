package com.rhlambertucci.splittrip

import com.rhlambertucci.splittrip.domain.SplitCalculator
import com.rhlambertucci.splittrip.model.DefaultCategories
import com.rhlambertucci.splittrip.model.Expense
import com.rhlambertucci.splittrip.model.ExpenseSplitMode
import com.rhlambertucci.splittrip.model.Participant
import com.rhlambertucci.splittrip.model.RecordedTransfer
import com.rhlambertucci.splittrip.model.SettlementRecord
import com.rhlambertucci.splittrip.model.SettlementType
import com.rhlambertucci.splittrip.model.Trip
import com.rhlambertucci.splittrip.model.TripBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SplitCalculatorTest {

    private fun buildReveillonBaseBundle(): TripBundle {
        val tripId = "trip-reveillon"
        val trip = Trip(id = tripId, name = "Réveillon", startDateIso = "2026-12-28", totalDays = 7)
        val allDays = (1..7).toList()
        val earlyDays = listOf(1, 2)

        val rafael = Participant(id = "rafael", tripId = tripId, name = "Rafael", presentDays = allDays)
        val ana = Participant(id = "ana", tripId = tripId, name = "Ana", presentDays = allDays)
        val bruno = Participant(id = "bruno", tripId = tripId, name = "Bruno", presentDays = allDays)
        val carla = Participant(id = "carla", tripId = tripId, name = "Carla", presentDays = allDays)
        val diego = Participant(id = "diego", tripId = tripId, name = "Diego", groupName = "Casal", presentDays = earlyDays)
        val bia = Participant(id = "bia", tripId = tripId, name = "Bia", groupName = "Casal", presentDays = earlyDays)

        val expenses = listOf(
            Expense(
                id = "e-house",
                tripId = tripId,
                description = "Aluguel 7 diárias",
                amount = 7000.0,
                paidByParticipantId = rafael.id,
                categoryId = DefaultCategories.LODGING_ID,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = allDays
            ),
            Expense(
                id = "e-food-12",
                tripId = tripId,
                description = "Mercado Dias 1–2",
                amount = 600.0,
                paidByParticipantId = ana.id,
                categoryId = DefaultCategories.FOOD_ID,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = earlyDays
            ),
            Expense(
                id = "e-bbq-1",
                tripId = tripId,
                description = "Churrasco Dia 1",
                amount = 200.0,
                paidByParticipantId = diego.id,
                categoryId = DefaultCategories.BBQ_ID,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = listOf(1)
            ),
            Expense(
                id = "e-food-37",
                tripId = tripId,
                description = "Mercado Dias 3–7",
                amount = 1200.0,
                paidByParticipantId = bruno.id,
                categoryId = DefaultCategories.FOOD_ID,
                splitMode = ExpenseSplitMode.BY_DAYS,
                coveredDays = listOf(3, 4, 5, 6, 7)
            )
        )

        return TripBundle(
            trip = trip,
            participants = listOf(rafael, ana, bruno, carla, diego, bia),
            expenses = expenses
        )
    }

    @Test
    fun reveillonPartialCheckoutAndFinalSettlementCarryOver() {
        val bundle = buildReveillonBaseBundle()
        val calcBefore = SplitCalculator.calculate(bundle)

        assertEquals(9000.0, calcBefore.totalExpenses, 0.01)
        assertEquals(7000.0, calcBefore.lodgingTotal, 0.01)
        assertEquals(1000.0, calcBefore.averageDailyLodging, 0.01)

        val casalBefore = calcBefore.groupSummaries.first { it.groupName == "Casal" }
        // Casa dias 1-2: 1000/6 * 2 * 2 = 666.67; Mercado 1-2: 600/6 * 2 = 200; Churrasco d1: 200/6 * 2 = 66.67 -> 933.33
        assertEquals(933.333, casalBefore.totalFairShare, 0.02)
        assertEquals(200.0, casalBefore.totalExpensesPaid, 0.01)
        assertEquals(-733.333, casalBefore.netBalance, 0.02)

        // Propose Day 2 checkout for Casal
        val proposal = SplitCalculator.proposePartialCheckout(bundle, setOf("diego", "bia"))
        assertNotNull(proposal)
        assertEquals(-733.333, proposal!!.netBalanceToSettle, 0.02)
        assertEquals(1, proposal.suggestedTransfers.size)
        val transfer = proposal.suggestedTransfers.first()
        assertEquals("rafael", transfer.toParticipantId)
        assertEquals(733.33, transfer.amount, 0.02)

        // Confirm partial checkout
        val record = SettlementRecord(
            id = "settle-casal",
            tripId = bundle.trip.id,
            title = "Acerto de saída — Casal",
            type = SettlementType.PARTIAL_CHECKOUT,
            settledParticipantIds = listOf("diego", "bia"),
            transfers = listOf(transfer)
        )
        val afterCheckoutBundle = bundle.copy(settlements = listOf(record))
        val calcAfter = SplitCalculator.calculate(afterCheckoutBundle)

        val casalAfter = calcAfter.groupSummaries.first { it.groupName == "Casal" }
        assertTrue(casalAfter.isCheckedOut)
        assertFalse(casalAfter.hasPostCheckoutDrift)
        assertEquals(0.0, casalAfter.netBalance, 0.02)

        // Rafael paid 7000, fair share = 1583.333 + 100 + 33.333 + 300 = 2016.667, received 733.33 -> remaining +4250.00
        val rafaelAfter = calcAfter.groupSummaries.first { it.displayName == "Rafael" }
        assertEquals(4250.0, rafaelAfter.netBalance, 0.02)

        // Final transfers should NOT include Casal at all
        assertFalse(calcAfter.finalTransfers.any { it.fromParticipantId == "diego" || it.fromParticipantId == "bia" })
        assertEquals(4250.0, calcAfter.finalTransfers.sumOf { it.amount }, 0.05)

        // Zero-sum invariant
        val totalNetSum = calcAfter.groupSummaries.sumOf { it.netBalance }
        assertEquals(0.0, totalNetSum, 0.02)
    }

    @Test
    fun calendarDayImmutabilityWhenLaterGuestArrives() {
        val base = buildReveillonBaseBundle()
        val calcBase = SplitCalculator.calculate(base)
        val casalBaseShare = calcBase.groupSummaries.first { it.groupName == "Casal" }.totalFairShare

        // Add late guest only on Days 5-7
        val lateGuest = Participant(
            id = "lucas",
            tripId = base.trip.id,
            name = "Lucas",
            presentDays = listOf(5, 6, 7)
        )
        val updated = base.copy(participants = base.participants + lateGuest)
        val calcUpdated = SplitCalculator.calculate(updated)
        val casalUpdatedShare = calcUpdated.groupSummaries.first { it.groupName == "Casal" }.totalFairShare

        // Casal's share on Days 1-2 MUST remain completely unchanged
        assertEquals(casalBaseShare, casalUpdatedShare, 0.001)
    }

    @Test
    fun earlyCheckoutReimbursementWhenDepartingGuestOverpaid() {
        val tripId = "trip-overpaid"
        val trip = Trip(id = tripId, name = "Chácara", startDateIso = "2026-12-20", totalDays = 4)
        val p1 = Participant(id = "p1", tripId = tripId, name = "Diego", presentDays = listOf(1))
        val p2 = Participant(id = "p2", tripId = tripId, name = "Rafael", presentDays = listOf(1, 2, 3, 4))
        val expense = Expense(
            id = "e1",
            tripId = tripId,
            description = "Carnes",
            amount = 400.0,
            paidByParticipantId = p1.id,
            categoryId = DefaultCategories.BBQ_ID,
            splitMode = ExpenseSplitMode.BY_DAYS,
            coveredDays = listOf(1, 2)
        )
        val bundle = TripBundle(trip = trip, participants = listOf(p1, p2), expenses = listOf(expense))
        val proposal = SplitCalculator.proposePartialCheckout(bundle, setOf(p1.id))!!

        // Day 1 cost = 200 split 2 ways -> 100 each. Day 2 cost = 200 only Rafael.
        // Diego fair share = 100, paid = 400 -> reimbursement +300 from Rafael
        assertEquals(300.0, proposal.netBalanceToSettle, 0.01)
        assertEquals(1, proposal.suggestedTransfers.size)
        val t = proposal.suggestedTransfers.first()
        assertEquals(p2.id, t.fromParticipantId)
        assertEquals(p1.id, t.toParticipantId)
        assertEquals(300.0, t.amount, 0.01)
    }

    @Test
    fun reopeningPartialCheckoutRestoresOriginalBalances() {
        val base = buildReveillonBaseBundle()
        val proposal = SplitCalculator.proposePartialCheckout(base, setOf("diego", "bia"))!!
        val settled = base.copy(
            settlements = listOf(
                SettlementRecord(
                    id = "s1",
                    tripId = base.trip.id,
                    title = "Saída Casal",
                    settledParticipantIds = listOf("diego", "bia"),
                    transfers = proposal.suggestedTransfers
                )
            )
        )
        val reopened = settled.copy(settlements = emptyList())

        val calcOriginal = SplitCalculator.calculate(base)
        val calcReopened = SplitCalculator.calculate(reopened)

        assertEquals(calcOriginal.finalTransfers, calcReopened.finalTransfers)
        assertFalse(calcReopened.groupSummaries.first { it.groupName == "Casal" }.isCheckedOut)
    }

    @Test
    fun postCheckoutDriftDetectedIfLateExpenseHitsSettledDays() {
        val base = buildReveillonBaseBundle()
        val proposal = SplitCalculator.proposePartialCheckout(base, setOf("diego", "bia"))!!
        val settled = base.copy(
            settlements = listOf(
                SettlementRecord(
                    id = "s1",
                    tripId = base.trip.id,
                    title = "Saída Casal",
                    settledParticipantIds = listOf("diego", "bia"),
                    transfers = proposal.suggestedTransfers
                )
            )
        )
        val lateExpenseDay1 = Expense(
            id = "e-late",
            tripId = base.trip.id,
            description = "Gelo esquecido Dia 1",
            amount = 60.0,
            paidByParticipantId = "ana",
            categoryId = DefaultCategories.FOOD_ID,
            splitMode = ExpenseSplitMode.BY_DAYS,
            coveredDays = listOf(1)
        )
        val affected = SplitCalculator.findCheckedOutAffectedByExpense(
            bundle = settled,
            splitMode = ExpenseSplitMode.BY_DAYS,
            coveredDays = listOf(1),
            categoryId = DefaultCategories.FOOD_ID,
            includedParticipantIds = null
        )
        assertEquals(2, affected.size)

        val driftedCalc = SplitCalculator.calculate(settled.copy(expenses = settled.expenses + lateExpenseDay1))
        val casalDrifted = driftedCalc.groupSummaries.first { it.groupName == "Casal" }
        assertTrue(casalDrifted.hasPostCheckoutDrift)
        assertTrue(abs(casalDrifted.netBalance) > 1.0)
    }

    @Test
    fun weightsAndCategoryOptOutSplitFairly() {
        val tripId = "trip-weights"
        val trip = Trip(id = tripId, name = "Praia", startDateIso = "2026-12-10", totalDays = 2)
        val adultDrinker = Participant(id = "a1", tripId = tripId, name = "João", presentDays = listOf(1, 2), weight = 1.0)
        val adultNonDrinker = Participant(
            id = "a2",
            tripId = tripId,
            name = "Maria",
            presentDays = listOf(1, 2),
            weight = 1.0,
            excludedCategoryIds = setOf(DefaultCategories.DRINKS_ID)
        )
        val childHalf = Participant(
            id = "c1",
            tripId = tripId,
            name = "Léo",
            presentDays = listOf(1, 2),
            weight = 0.5,
            excludedCategoryIds = setOf(DefaultCategories.DRINKS_ID)
        )

        val drinks = Expense(
            id = "e-drinks",
            tripId = tripId,
            description = "Cerveja e Vinho",
            amount = 150.0,
            paidByParticipantId = adultNonDrinker.id,
            categoryId = DefaultCategories.DRINKS_ID,
            splitMode = ExpenseSplitMode.BY_DAYS,
            coveredDays = listOf(1, 2)
        )
        val food = Expense(
            id = "e-food",
            tripId = tripId,
            description = "Almoço",
            amount = 250.0,
            paidByParticipantId = adultDrinker.id,
            categoryId = DefaultCategories.FOOD_ID,
            splitMode = ExpenseSplitMode.EQUAL_PEOPLE
        )

        val calc = SplitCalculator.calculate(
            TripBundle(trip, listOf(adultDrinker, adultNonDrinker, childHalf), listOf(drinks, food))
        )

        val joao = calc.participantSummaries.first { it.participant.id == "a1" }
        val maria = calc.participantSummaries.first { it.participant.id == "a2" }
        val leo = calc.participantSummaries.first { it.participant.id == "c1" }

        // Drinks: 150 all on João. Food: 250 / 2.5 = 100/x -> João 100, Maria 100, Léo 50
        assertEquals(250.0, joao.totalFairShare, 0.01)
        assertEquals(100.0, maria.totalFairShare, 0.01)
        assertEquals(50.0, leo.totalFairShare, 0.01)
        assertEquals(0.0, calc.participantSummaries.sumOf { it.netBalance }, 0.01)
    }
}
