package org.ossreviewtoolkit.workbench.ui.vulnerabilities

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import java.net.URI

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.config.VulnerabilityResolution
import org.ossreviewtoolkit.model.config.VulnerabilityResolutionReason
import org.ossreviewtoolkit.model.vulnerabilities.VulnerabilityReference
import org.ossreviewtoolkit.workbench.model.FilterData
import org.ossreviewtoolkit.workbench.model.ResolutionStatus
import org.ossreviewtoolkit.workbench.model.ResolvedVulnerability

class VulnerabilitiesFilterTest : WordSpec({
    "check()" should {
        "match any vulnerability if no filter is set" {
            VulnerabilitiesFilter().check(vulnerability) shouldBe true
            VulnerabilitiesFilter().check(vulnerability.copy(references = emptyList())) shouldBe true
        }

        "match the advisor exactly" {
            VulnerabilitiesFilter(advisor = selected("OSV")).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(advisor = selected("OS")).check(vulnerability) shouldBe false
        }

        "match the identifier" {
            VulnerabilitiesFilter(identifier = selected(libAId)).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(identifier = selected(libBId)).check(vulnerability) shouldBe false
        }

        "match the resolution status" {
            val resolvedVulnerability = vulnerability.copy(resolutions = listOf(resolution))
            val resolved = VulnerabilitiesFilter(resolutionStatus = selected(ResolutionStatus.RESOLVED))
            val unresolved = VulnerabilitiesFilter(resolutionStatus = selected(ResolutionStatus.UNRESOLVED))

            resolved.check(resolvedVulnerability) shouldBe true
            resolved.check(vulnerability) shouldBe false
            unresolved.check(resolvedVulnerability) shouldBe false
            unresolved.check(vulnerability) shouldBe true
        }

        "match a vulnerability that has a reference with the selected scoring system" {
            VulnerabilitiesFilter(scoringSystem = selected("CVSS:3.1")).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(scoringSystem = selected("CVSS:2.0")).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(scoringSystem = selected("CVSS")).check(vulnerability) shouldBe false
        }

        "match a vulnerability that has a reference with the selected severity" {
            VulnerabilitiesFilter(severity = selected("HIGH")).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(severity = selected("MEDIUM")).check(vulnerability) shouldBe true
            VulnerabilitiesFilter(severity = selected("LOW")).check(vulnerability) shouldBe false
        }

        "not match a vulnerability without references if a scoring system or severity is selected" {
            val vulnerabilityWithoutReferences = vulnerability.copy(references = emptyList())

            VulnerabilitiesFilter(scoringSystem = selected("CVSS:3.1"))
                .check(vulnerabilityWithoutReferences) shouldBe false
            VulnerabilitiesFilter(severity = selected("HIGH")).check(vulnerabilityWithoutReferences) shouldBe false
        }

        "match the text case-insensitively against the coordinates, ID, and advisor" {
            VulnerabilitiesFilter(text = "LIB-A:1.0").check(vulnerability) shouldBe true
            VulnerabilitiesFilter(text = "cve-2026").check(vulnerability) shouldBe true
            VulnerabilitiesFilter(text = "osv").check(vulnerability) shouldBe true
            VulnerabilitiesFilter(text = "high").check(vulnerability) shouldBe false
        }

        "require all filters to match" {
            val filter = VulnerabilitiesFilter(text = "lib-a", advisor = selected("VulnerableCode"))

            filter.check(vulnerability) shouldBe false
        }
    }
})

private val libAId = Identifier("Maven:org.example:lib-a:1.0")
private val libBId = Identifier("Maven:org.example:lib-b:1.0")

private val vulnerability = ResolvedVulnerability(
    pkg = libAId,
    resolutions = emptyList(),
    advisor = "OSV",
    id = "CVE-2026-0001",
    references = listOf(
        VulnerabilityReference(URI("https://example.com/1"), "CVSS:3.1", "HIGH", 7.5f, null),
        VulnerabilityReference(URI("https://example.com/2"), "CVSS:2.0", "MEDIUM", 5.0f, null),
        VulnerabilityReference(URI("https://example.com/3"), null, null, null, null)
    )
)

private val resolution = VulnerabilityResolution(
    id = "CVE-2026-0001",
    reason = VulnerabilityResolutionReason.INEFFECTIVE_VULNERABILITY,
    comment = "Not used."
)

private fun <T : Any> selected(item: T) = FilterData(options = listOf(item), selectedItem = item)
