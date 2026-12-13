package org.ossreviewtoolkit.workbench.ui.violations

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.LicenseSource
import org.ossreviewtoolkit.model.Severity
import org.ossreviewtoolkit.model.config.RuleViolationResolution
import org.ossreviewtoolkit.model.config.RuleViolationResolutionReason
import org.ossreviewtoolkit.utils.spdxexpression.SpdxSingleLicenseExpression
import org.ossreviewtoolkit.workbench.model.FilterData
import org.ossreviewtoolkit.workbench.model.ResolutionStatus
import org.ossreviewtoolkit.workbench.model.ResolvedRuleViolation

class ViolationsFilterTest : WordSpec({
    "check()" should {
        "match any violation if no filter is set" {
            ViolationsFilter().check(violation) shouldBe true
            ViolationsFilter().check(violation.copy(pkg = null, license = null)) shouldBe true
        }

        "match the identifier" {
            ViolationsFilter(identifier = selected(libAId)).check(violation) shouldBe true
            ViolationsFilter(identifier = selected(libBId)).check(violation) shouldBe false
            ViolationsFilter(identifier = selected(libAId)).check(violation.copy(pkg = null)) shouldBe false
        }

        "match the license" {
            ViolationsFilter(license = selected(mit)).check(violation) shouldBe true
            ViolationsFilter(license = selected(apache)).check(violation) shouldBe false
            ViolationsFilter(license = selected(mit)).check(violation.copy(license = null)) shouldBe false
        }

        "match a violation that has the selected license source" {
            ViolationsFilter(licenseSource = selected(LicenseSource.DECLARED)).check(violation) shouldBe true
            ViolationsFilter(licenseSource = selected(LicenseSource.DETECTED)).check(violation) shouldBe false
        }

        "match a violation that has the selected license source among others" {
            val sources = violation.copy(licenseSources = setOf(LicenseSource.DECLARED, LicenseSource.DETECTED))

            ViolationsFilter(licenseSource = selected(LicenseSource.DETECTED)).check(sources) shouldBe true
            ViolationsFilter(licenseSource = selected(LicenseSource.CONCLUDED)).check(sources) shouldBe false
        }

        "not match a violation without license sources if a license source is selected" {
            val noSources = violation.copy(licenseSources = emptySet())

            ViolationsFilter(licenseSource = selected(LicenseSource.DECLARED)).check(noSources) shouldBe false
        }

        "match the resolution status" {
            val resolvedViolation = violation.copy(resolutions = listOf(resolution))
            val resolved = ViolationsFilter(resolutionStatus = selected(ResolutionStatus.RESOLVED))
            val unresolved = ViolationsFilter(resolutionStatus = selected(ResolutionStatus.UNRESOLVED))

            resolved.check(resolvedViolation) shouldBe true
            resolved.check(violation) shouldBe false
            unresolved.check(resolvedViolation) shouldBe false
            unresolved.check(violation) shouldBe true
        }

        "match the rule exactly" {
            ViolationsFilter(rule = selected("COPYLEFT_RULE")).check(violation) shouldBe true
            ViolationsFilter(rule = selected("COPYLEFT")).check(violation) shouldBe false
        }

        "match the severity" {
            ViolationsFilter(severity = selected(Severity.ERROR)).check(violation) shouldBe true
            ViolationsFilter(severity = selected(Severity.HINT)).check(violation) shouldBe false
        }

        "match the text case-insensitively against the coordinates, rule, license, message, and how to fix" {
            ViolationsFilter(text = "LIB-A:1.0").check(violation) shouldBe true
            ViolationsFilter(text = "copyleft_rule").check(violation) shouldBe true
            ViolationsFilter(text = "mit").check(violation) shouldBe true
            ViolationsFilter(text = "NOT ALLOWED").check(violation) shouldBe true
            ViolationsFilter(text = "remove the").check(violation) shouldBe true
            ViolationsFilter(text = "no match").check(violation) shouldBe false
        }

        "match the text case-insensitively against the names of the license sources" {
            ViolationsFilter(text = "declared").check(violation) shouldBe true
            ViolationsFilter(text = "detected").check(violation) shouldBe false
        }

        "match the text if the violation has no package and no license" {
            val violationWithoutPackage = violation.copy(pkg = null, license = null)

            ViolationsFilter(text = "copyleft").check(violationWithoutPackage) shouldBe true
            ViolationsFilter(text = "lib-a").check(violationWithoutPackage) shouldBe false
        }

        "require all filters to match" {
            val filter = ViolationsFilter(text = "lib-a", severity = selected(Severity.HINT))

            filter.check(violation) shouldBe false
        }
    }
})

private val libAId = Identifier("Maven:org.example:lib-a:1.0")
private val libBId = Identifier("Maven:org.example:lib-b:1.0")

private val mit = SpdxSingleLicenseExpression.parse("MIT")
private val apache = SpdxSingleLicenseExpression.parse("Apache-2.0")

private val violation = ResolvedRuleViolation(
    pkg = libAId,
    rule = "COPYLEFT_RULE",
    license = mit,
    licenseSources = setOf(LicenseSource.DECLARED),
    severity = Severity.ERROR,
    message = "The license is not allowed.",
    howToFix = "Remove the dependency.",
    resolutions = emptyList()
)

private val resolution = RuleViolationResolution(
    message = "The license.*",
    reason = RuleViolationResolutionReason.CANT_FIX_EXCEPTION,
    comment = "Known violation."
)

private fun <T : Any> selected(item: T) = FilterData(options = listOf(item), selectedItem = item)
