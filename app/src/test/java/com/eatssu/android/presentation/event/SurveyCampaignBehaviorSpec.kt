package com.eatssu.android.presentation.event

import com.eatssu.android.domain.model.SurveyCampaign
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import java.time.Instant
import java.time.LocalDate

class SurveyCampaignBehaviorSpec : BehaviorSpec({
    given("survey eligibility in the Seoul time zone") {
        then("the survey is visible through the last second of January 7 only") {
            SurveyCampaign.displayDay(Instant.parse("2027-01-07T14:59:59Z")) shouldBe
                    LocalDate.of(2027, 1, 7).toEpochDay()
            SurveyCampaign.displayDay(Instant.parse("2027-01-07T15:00:00Z")) shouldBe null
            SurveyCampaign.displayDay(Instant.parse("2027-01-08T01:00:00Z")) shouldBe null
        }

        then("the day changes at Korean midnight regardless of the device time zone") {
            SurveyCampaign.displayDay(Instant.parse("2027-01-06T14:59:59Z")) shouldBe
                    LocalDate.of(2027, 1, 6).toEpochDay()
            SurveyCampaign.displayDay(Instant.parse("2027-01-06T15:00:00Z")) shouldBe
                    LocalDate.of(2027, 1, 7).toEpochDay()
        }

        then("a first impression is allowed but repeats and clock rollbacks are not") {
            val day = LocalDate.of(2027, 1, 6).toEpochDay()
            SurveyCampaign.isNewDisplayDay(day, null) shouldBe true
            SurveyCampaign.isNewDisplayDay(day, day) shouldBe false
            SurveyCampaign.isNewDisplayDay(day + 1, day) shouldBe true
            SurveyCampaign.isNewDisplayDay(day - 1, day) shouldBe false
        }
    }
})
