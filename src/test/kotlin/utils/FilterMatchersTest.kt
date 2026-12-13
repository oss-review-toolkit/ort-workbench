package org.ossreviewtoolkit.workbench.utils

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import java.time.Instant

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.Severity
import org.ossreviewtoolkit.workbench.model.ResolutionStatus
import org.ossreviewtoolkit.workbench.model.ResolvedIssue
import org.ossreviewtoolkit.workbench.model.ResolvedRuleViolation
import org.ossreviewtoolkit.workbench.model.ResolvedVulnerability
import org.ossreviewtoolkit.workbench.model.Tool
import org.ossreviewtoolkit.workbench.ui.packages.ExclusionStatus
import org.ossreviewtoolkit.workbench.ui.packages.IssueStatus
import org.ossreviewtoolkit.workbench.ui.packages.ViolationStatus
import org.ossreviewtoolkit.workbench.ui.packages.VulnerabilityStatus

class FilterMatchersTest : WordSpec({
    "matchExclusionStatus()" should {
        "match any value if no status is selected" {
            matchExclusionStatus(null, true) shouldBe true
            matchExclusionStatus(null, false) shouldBe true
        }

        "match only excluded values if EXCLUDED is selected" {
            matchExclusionStatus(ExclusionStatus.EXCLUDED, true) shouldBe true
            matchExclusionStatus(ExclusionStatus.EXCLUDED, false) shouldBe false
        }

        "match only included values if INCLUDED is selected" {
            matchExclusionStatus(ExclusionStatus.INCLUDED, true) shouldBe false
            matchExclusionStatus(ExclusionStatus.INCLUDED, false) shouldBe true
        }
    }

    "matchIssueStatus()" should {
        "match any value if no status is selected" {
            matchIssueStatus(null, emptyList()) shouldBe true
            matchIssueStatus(null, listOf(issue)) shouldBe true
        }

        "match only non-empty lists if HAS_ISSUES is selected" {
            matchIssueStatus(IssueStatus.HAS_ISSUES, listOf(issue)) shouldBe true
            matchIssueStatus(IssueStatus.HAS_ISSUES, emptyList()) shouldBe false
        }

        "match only empty lists if NO_ISSUES is selected" {
            matchIssueStatus(IssueStatus.NO_ISSUES, listOf(issue)) shouldBe false
            matchIssueStatus(IssueStatus.NO_ISSUES, emptyList()) shouldBe true
        }
    }

    "matchResolutionStatus()" should {
        "match any value if no status is selected" {
            matchResolutionStatus(null, emptyList<String>()) shouldBe true
            matchResolutionStatus(null, listOf("resolution")) shouldBe true
        }

        "match only non-empty lists if RESOLVED is selected" {
            matchResolutionStatus(ResolutionStatus.RESOLVED, listOf("resolution")) shouldBe true
            matchResolutionStatus(ResolutionStatus.RESOLVED, emptyList<String>()) shouldBe false
        }

        "match only empty lists if UNRESOLVED is selected" {
            matchResolutionStatus(ResolutionStatus.UNRESOLVED, listOf("resolution")) shouldBe false
            matchResolutionStatus(ResolutionStatus.UNRESOLVED, emptyList<String>()) shouldBe true
        }
    }

    "matchViolationStatus()" should {
        "match any value if no status is selected" {
            matchViolationStatus(null, emptyList()) shouldBe true
            matchViolationStatus(null, listOf(violation)) shouldBe true
        }

        "match only non-empty lists if HAS_VIOLATIONS is selected" {
            matchViolationStatus(ViolationStatus.HAS_VIOLATIONS, listOf(violation)) shouldBe true
            matchViolationStatus(ViolationStatus.HAS_VIOLATIONS, emptyList()) shouldBe false
        }

        "match only empty lists if NO_VIOLATIONS is selected" {
            matchViolationStatus(ViolationStatus.NO_VIOLATIONS, listOf(violation)) shouldBe false
            matchViolationStatus(ViolationStatus.NO_VIOLATIONS, emptyList()) shouldBe true
        }
    }

    "matchVulnerabilityStatus()" should {
        "match any value if no status is selected" {
            matchVulnerabilityStatus(null, emptyList()) shouldBe true
            matchVulnerabilityStatus(null, listOf(vulnerability)) shouldBe true
        }

        "match only non-empty lists if HAS_VULNERABILITY is selected" {
            matchVulnerabilityStatus(VulnerabilityStatus.HAS_VULNERABILITY, listOf(vulnerability)) shouldBe true
            matchVulnerabilityStatus(VulnerabilityStatus.HAS_VULNERABILITY, emptyList()) shouldBe false
        }

        "match only empty lists if NO_VULNERABILITY is selected" {
            matchVulnerabilityStatus(VulnerabilityStatus.NO_VULNERABILITY, listOf(vulnerability)) shouldBe false
            matchVulnerabilityStatus(VulnerabilityStatus.NO_VULNERABILITY, emptyList()) shouldBe true
        }
    }

    "matchString() with varargs" should {
        "match any values if the filter is null or empty" {
            matchString(null, "a", "b") shouldBe true
            matchString("", "a", "b") shouldBe true
            matchString(null) shouldBe true
        }

        "match if any value equals the filter" {
            matchString("b", "a", "b") shouldBe true
        }

        "not match if no value equals the filter" {
            matchString("x", "a", "b") shouldBe false
            matchString("x") shouldBe false
        }

        "compare the values exactly" {
            matchString("a", "abc") shouldBe false
            matchString("A", "a") shouldBe false
        }
    }

    "matchString() with a collection" should {
        "match any values if the filter is null or empty" {
            matchString(null, listOf("a", "b")) shouldBe true
            matchString("", emptyList()) shouldBe true
        }

        "match if any value equals the filter" {
            matchString("b", listOf("a", "b")) shouldBe true
        }

        "not match if no value equals the filter" {
            matchString("x", listOf("a", "b")) shouldBe false
            matchString("x", emptyList()) shouldBe false
        }

        "compare the values exactly" {
            matchString("a", listOf("abc")) shouldBe false
            matchString("A", listOf("a")) shouldBe false
        }
    }

    "matchStringContains() with varargs" should {
        "match any values if the filter is null or empty" {
            matchStringContains(null, "a") shouldBe true
            matchStringContains("", "a") shouldBe true
            matchStringContains(null) shouldBe true
        }

        "match if any value contains the filter" {
            matchStringContains("ib-b", "lib-a", "lib-b") shouldBe true
        }

        "ignore the case" {
            matchStringContains("LIB", "lib-a") shouldBe true
            matchStringContains("lib", "LIB-A") shouldBe true
        }

        "not match if no value contains the filter" {
            matchStringContains("lib-c", "lib-a", "lib-b") shouldBe false
            matchStringContains("lib") shouldBe false
        }

        "ignore leading and trailing whitespace of the filter" {
            matchStringContains(" lib ", "lib-a") shouldBe true
            matchStringContains("lib-a ", "lib-b") shouldBe false
        }

        "match any values if the filter is blank" {
            matchStringContains("  ", "lib-a") shouldBe true
            matchStringContains(" ") shouldBe true
        }
    }

    "matchStringContains() with a list" should {
        "match any values if the filter is null or empty" {
            matchStringContains(null, listOf("a")) shouldBe true
            matchStringContains("", emptyList()) shouldBe true
        }

        "match if any value contains the filter" {
            matchStringContains("ib-b", listOf("lib-a", "lib-b")) shouldBe true
        }

        "ignore the case" {
            matchStringContains("LIB", listOf("lib-a")) shouldBe true
        }

        "ignore leading and trailing whitespace of the filter" {
            matchStringContains(" lib ", listOf("lib-a")) shouldBe true
        }

        "match any values if the filter is blank" {
            matchStringContains("  ", listOf("lib-a")) shouldBe true
            matchStringContains(" ", emptyList()) shouldBe true
        }

        "not match if no value contains the filter" {
            matchStringContains("lib-c", listOf("lib-a", "lib-b")) shouldBe false
            matchStringContains("lib", emptyList()) shouldBe false
        }
    }

    "matchValue()" should {
        "match any value if the filter is null" {
            matchValue(null, "a") shouldBe true
            matchValue<String?>(null, null) shouldBe true
        }

        "match only a value that equals the filter" {
            matchValue(Severity.ERROR, Severity.ERROR) shouldBe true
            matchValue(Severity.ERROR, Severity.WARNING) shouldBe false
            matchValue<Severity?>(Severity.ERROR, null) shouldBe false
        }
    }

    "matchAnyValue()" should {
        "match any values if the filter is null" {
            matchAnyValue(null, listOf("a")) shouldBe true
            matchAnyValue(null, emptyList<String>()) shouldBe true
        }

        "match if any value equals the filter" {
            matchAnyValue("b", listOf("a", "b")) shouldBe true
        }

        "not match if no value equals the filter" {
            matchAnyValue("x", listOf("a", "b")) shouldBe false
            matchAnyValue("x", emptyList()) shouldBe false
        }
    }
})

private val id = Identifier("Maven:org.example:lib-a:1.0")

private val issue = ResolvedIssue(
    id = id,
    tool = Tool.ANALYZER,
    resolutions = emptyList(),
    timestamp = Instant.EPOCH,
    source = "Maven",
    message = "message"
)

private val violation = ResolvedRuleViolation(
    pkg = id,
    rule = "RULE",
    license = null,
    licenseSources = emptySet(),
    severity = Severity.ERROR,
    message = "message",
    howToFix = "how to fix",
    resolutions = emptyList()
)

private val vulnerability = ResolvedVulnerability(
    pkg = id,
    resolutions = emptyList(),
    advisor = "OSV",
    id = "CVE-2026-0001",
    references = emptyList()
)
