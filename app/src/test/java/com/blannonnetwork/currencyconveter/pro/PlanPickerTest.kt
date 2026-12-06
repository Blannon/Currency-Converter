package com.blannonnetwork.currencyconveter.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanPickerTest {
    private val yearly = PricePhase(14_990_000, "$14.99", "P1Y")
    private val monthly = PricePhase(2_990_000, "$2.99", "P1M")
    private val trial = PricePhase(0, "Free", "P7D")

    @Test
    fun trialOfferWinsWhenPlayOffersIt() {
        val plans =
            PlanPicker.subscriptionPlans(
                listOf(
                    SubscriptionOffer("yearly", null, "y-base", listOf(yearly)),
                    SubscriptionOffer("yearly", "trial-7d", "y-trial", listOf(trial, yearly)),
                    SubscriptionOffer("monthly", null, "m-base", listOf(monthly)),
                ),
            )
        assertEquals(listOf(PlanKind.YEARLY, PlanKind.MONTHLY), plans.map { it.kind })
        assertEquals(PlanOption(PlanKind.YEARLY, "$14.99", 7, "y-trial"), plans[0])
        assertEquals(PlanOption(PlanKind.MONTHLY, "$2.99", 0, "m-base"), plans[1])
    }

    @Test
    fun basePlanUsedWhenUserIsNotEligibleForTrial() {
        val plans = PlanPicker.subscriptionPlans(listOf(SubscriptionOffer("yearly", null, "y-base", listOf(yearly))))
        assertEquals(listOf(PlanOption(PlanKind.YEARLY, "$14.99", 0, "y-base")), plans)
    }

    @Test
    fun unknownBasePlansAreIgnored() {
        assertTrue(PlanPicker.subscriptionPlans(listOf(SubscriptionOffer("weekly", null, "w", listOf(monthly)))).isEmpty())
    }

    @Test
    fun periodDays() {
        assertEquals(7, PlanPicker.periodDays("P7D"))
        assertEquals(14, PlanPicker.periodDays("P2W"))
        assertEquals(30, PlanPicker.periodDays("P1M"))
        assertEquals(0, PlanPicker.periodDays("nonsense"))
    }

    @Test
    fun ownership() {
        assertTrue(PlanPicker.ownsPro(listOf(ProProducts.LIFETIME)))
        assertTrue(PlanPicker.ownsPro(listOf("other", ProProducts.SUBSCRIPTION)))
        assertFalse(PlanPicker.ownsPro(listOf("other")))
        assertEquals(3, ProLimits.maxAlerts(false))
        assertEquals(25, ProLimits.maxAlerts(true))
    }
}
