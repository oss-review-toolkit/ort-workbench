package org.ossreviewtoolkit.workbench.ui.packages

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import java.time.Instant

import org.ossreviewtoolkit.model.CuratedPackage
import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.LicenseSource
import org.ossreviewtoolkit.model.Package
import org.ossreviewtoolkit.model.Severity
import org.ossreviewtoolkit.model.licenses.ConcludedLicenseInfo
import org.ossreviewtoolkit.model.licenses.DeclaredLicenseInfo
import org.ossreviewtoolkit.model.licenses.DetectedLicenseInfo
import org.ossreviewtoolkit.model.licenses.LicenseInfo
import org.ossreviewtoolkit.model.licenses.ResolvedLicense
import org.ossreviewtoolkit.model.licenses.ResolvedLicenseInfo
import org.ossreviewtoolkit.model.licenses.ResolvedOriginalExpression
import org.ossreviewtoolkit.utils.ort.ProcessedDeclaredLicense
import org.ossreviewtoolkit.utils.spdxexpression.SpdxSingleLicenseExpression
import org.ossreviewtoolkit.workbench.model.DependencyReference
import org.ossreviewtoolkit.workbench.model.FilterData
import org.ossreviewtoolkit.workbench.model.ResolvedIssue
import org.ossreviewtoolkit.workbench.model.ResolvedRuleViolation
import org.ossreviewtoolkit.workbench.model.ResolvedVulnerability
import org.ossreviewtoolkit.workbench.model.ScopeReference
import org.ossreviewtoolkit.workbench.model.Tool

class PackagesFilterTest : WordSpec({
    "check()" should {
        "match any package if no filter is set" {
            val filter = PackagesFilter()

            filter.check(createPackageInfo()) shouldBe true
            filter.check(createPackageInfo(id = otherId, references = emptyList())) shouldBe true
        }

        "match the text case-insensitively against the coordinates" {
            PackagesFilter(text = "LIB-A:1.0").check(createPackageInfo()) shouldBe true
            PackagesFilter(text = "lib-b").check(createPackageInfo()) shouldBe false
        }

        "not match the text against other properties" {
            PackagesFilter(text = "compile").check(createPackageInfo()) shouldBe false
            PackagesFilter(text = "MIT").check(createPackageInfo()) shouldBe false
        }

        "match the type exactly" {
            PackagesFilter(type = selected("Maven")).check(createPackageInfo()) shouldBe true
            PackagesFilter(type = selected("Mav")).check(createPackageInfo()) shouldBe false
        }

        "match the namespace exactly" {
            PackagesFilter(namespace = selected("org.example")).check(createPackageInfo()) shouldBe true
            PackagesFilter(namespace = selected("org")).check(createPackageInfo()) shouldBe false
        }

        "match a package that is referenced by the selected project" {
            PackagesFilter(project = selected(projectId)).check(createPackageInfo()) shouldBe true
            PackagesFilter(project = selected(otherId)).check(createPackageInfo()) shouldBe false
        }

        "match a package that is in the selected scope of any project" {
            PackagesFilter(scope = selected("test")).check(createPackageInfo()) shouldBe true
            PackagesFilter(scope = selected("runtime")).check(createPackageInfo()) shouldBe false
        }

        "match a package that has the selected license" {
            PackagesFilter(license = selected(mit)).check(createPackageInfo()) shouldBe true
            PackagesFilter(license = selected(apache)).check(createPackageInfo()) shouldBe false
        }

        "match the issue status" {
            val withIssues = createPackageInfo(issues = listOf(issue))

            PackagesFilter(issueStatus = selected(IssueStatus.HAS_ISSUES)).check(withIssues) shouldBe true
            PackagesFilter(issueStatus = selected(IssueStatus.HAS_ISSUES)).check(createPackageInfo()) shouldBe false
            PackagesFilter(issueStatus = selected(IssueStatus.NO_ISSUES)).check(withIssues) shouldBe false
            PackagesFilter(issueStatus = selected(IssueStatus.NO_ISSUES)).check(createPackageInfo()) shouldBe true
        }

        "match the violation status" {
            val withViolations = createPackageInfo(violations = listOf(violation))
            val hasViolations = PackagesFilter(violationStatus = selected(ViolationStatus.HAS_VIOLATIONS))
            val noViolations = PackagesFilter(violationStatus = selected(ViolationStatus.NO_VIOLATIONS))

            hasViolations.check(withViolations) shouldBe true
            hasViolations.check(createPackageInfo()) shouldBe false
            noViolations.check(withViolations) shouldBe false
            noViolations.check(createPackageInfo()) shouldBe true
        }

        "match the vulnerability status" {
            val withVulnerabilities = createPackageInfo(vulnerabilities = listOf(vulnerability))
            val hasVulnerabilities =
                PackagesFilter(vulnerabilityStatus = selected(VulnerabilityStatus.HAS_VULNERABILITY))
            val noVulnerabilities = PackagesFilter(vulnerabilityStatus = selected(VulnerabilityStatus.NO_VULNERABILITY))

            hasVulnerabilities.check(withVulnerabilities) shouldBe true
            hasVulnerabilities.check(createPackageInfo()) shouldBe false
            noVulnerabilities.check(withVulnerabilities) shouldBe false
            noVulnerabilities.check(createPackageInfo()) shouldBe true
        }

        "treat a package as excluded only if all references or all their scopes are excluded" {
            val excluded = PackagesFilter(exclusionStatus = selected(ExclusionStatus.EXCLUDED))
            val included = PackagesFilter(exclusionStatus = selected(ExclusionStatus.INCLUDED))

            val excludedProject = createPackageInfo(
                references = listOf(DependencyReference(projectId, isExcluded = true, listOf(compileScope)))
            )
            val excludedScopes = createPackageInfo(
                references = listOf(DependencyReference(projectId, isExcluded = false, listOf(excludedTestScope)))
            )
            val partlyExcluded = createPackageInfo(
                references = listOf(
                    DependencyReference(projectId, isExcluded = true, listOf(compileScope)),
                    DependencyReference(otherId, isExcluded = false, listOf(compileScope, excludedTestScope))
                )
            )

            excluded.check(excludedProject) shouldBe true
            excluded.check(excludedScopes) shouldBe true
            excluded.check(partlyExcluded) shouldBe false
            included.check(partlyExcluded) shouldBe true
        }

        "treat a package without references as excluded" {
            val pkg = createPackageInfo(references = emptyList())

            PackagesFilter(exclusionStatus = selected(ExclusionStatus.EXCLUDED)).check(pkg) shouldBe true
            PackagesFilter(exclusionStatus = selected(ExclusionStatus.INCLUDED)).check(pkg) shouldBe false
        }

        "require all filters to match" {
            val filter = PackagesFilter(text = "lib-a", type = selected("Maven"), scope = selected("runtime"))

            filter.check(createPackageInfo()) shouldBe false
        }
    }
})

private val pkgId = Identifier("Maven:org.example:lib-a:1.0")
private val otherId = Identifier("Gradle:com.example:other:2.0")
private val projectId = Identifier("Maven:org.example:app:1.0")

private val mit = SpdxSingleLicenseExpression.parse("MIT")
private val apache = SpdxSingleLicenseExpression.parse("Apache-2.0")

private val compileScope = ScopeReference("compile", isExcluded = false)
private val excludedTestScope = ScopeReference("test", isExcluded = true)

private val issue = ResolvedIssue(
    id = pkgId,
    tool = Tool.ANALYZER,
    resolutions = emptyList(),
    timestamp = Instant.EPOCH,
    source = "Maven",
    message = "message"
)

private val violation = ResolvedRuleViolation(
    pkg = pkgId,
    rule = "RULE",
    license = null,
    licenseSources = emptySet(),
    severity = Severity.ERROR,
    message = "message",
    howToFix = "how to fix",
    resolutions = emptyList()
)

private val vulnerability = ResolvedVulnerability(
    pkg = pkgId,
    resolutions = emptyList(),
    advisor = "OSV",
    id = "CVE-2026-0001",
    references = emptyList()
)

private fun <T : Any> selected(item: T) = FilterData(options = listOf(item), selectedItem = item)

private fun createPackageInfo(
    id: Identifier = pkgId,
    references: List<DependencyReference> = listOf(
        DependencyReference(projectId, isExcluded = false, listOf(compileScope, excludedTestScope))
    ),
    issues: List<ResolvedIssue> = emptyList(),
    violations: List<ResolvedRuleViolation> = emptyList(),
    vulnerabilities: List<ResolvedVulnerability> = emptyList()
) = PackageInfo(
    curatedPackage = CuratedPackage(Package.EMPTY.copy(id = id)),
    resolvedLicenseInfo = createResolvedLicenseInfo(id, mit),
    references = references,
    issues = issues,
    violations = violations,
    vulnerabilities = vulnerabilities,
    scanResultInfos = emptyList()
)

private fun createResolvedLicenseInfo(id: Identifier, vararg licenses: SpdxSingleLicenseExpression) =
    ResolvedLicenseInfo(
        id = id,
        licenseInfo = LicenseInfo(
            id = id,
            declaredLicenseInfo = DeclaredLicenseInfo(
                emptySet(),
                emptySet(),
                ProcessedDeclaredLicense(null),
                emptyList()
            ),
            detectedLicenseInfo = DetectedLicenseInfo(emptyList()),
            concludedLicenseInfo = ConcludedLicenseInfo(null, emptyList())
        ),
        licenses = licenses.map {
            ResolvedLicense(
                license = it,
                originalDeclaredLicenses = emptySet(),
                originalExpressions = setOf(ResolvedOriginalExpression(it, LicenseSource.DECLARED)),
                locations = emptySet()
            )
        },
        copyrightGarbage = emptyMap(),
        unmatchedCopyrights = emptyMap()
    )
