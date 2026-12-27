package com.example.rentalapp.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API

/** Lists the project's own Android Lint checks. */
class RentalAppIssueRegistry : IssueRegistry() {
    override val issues =
        listOf(HardcodedComposeTextDetector.ISSUE, HardcodedDesignValueDetector.ISSUE)
    override val api = CURRENT_API
    override val vendor = Vendor(vendorName = "Rental Room", identifier = "rental-room")
}
