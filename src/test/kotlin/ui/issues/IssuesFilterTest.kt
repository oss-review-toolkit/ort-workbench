package org.ossreviewtoolkit.workbench.ui.issues

import io.kotest.core.spec.style.WordSpec
import io.kotest.matchers.shouldBe

import java.time.Instant

import org.ossreviewtoolkit.model.Identifier
import org.ossreviewtoolkit.model.Severity
import org.ossreviewtoolkit.model.config.IssueResolution
import org.ossreviewtoolkit.model.config.IssueResolutionReason
import org.ossreviewtoolkit.workbench.model.FilterData
import org.ossreviewtoolkit.workbench.model.ResolutionStatus
import org.ossreviewtoolkit.workbench.model.ResolvedIssue
import org.ossreviewtoolkit.workbench.model.Tool

class IssuesFilterTest : WordSpec({
    "check()" should {
        "match any issue if no filter is set" {
            IssuesFilter().check(issue) shouldBe true
        }

        "match the identifier" {
            IssuesFilter(identifier = selected(libAId)).check(issue) shouldBe true
            IssuesFilter(identifier = selected(libBId)).check(issue) shouldBe false
        }

        "match the resolution status" {
            val resolvedIssue = issue.copy(resolutions = listOf(resolution))
            val resolved = IssuesFilter(resolutionStatus = selected(ResolutionStatus.RESOLVED))
            val unresolved = IssuesFilter(resolutionStatus = selected(ResolutionStatus.UNRESOLVED))

            resolved.check(resolvedIssue) shouldBe true
            resolved.check(issue) shouldBe false
            unresolved.check(resolvedIssue) shouldBe false
            unresolved.check(issue) shouldBe true
        }

        "match the severity" {
            IssuesFilter(severity = selected(Severity.WARNING)).check(issue) shouldBe true
            IssuesFilter(severity = selected(Severity.ERROR)).check(issue) shouldBe false
        }

        "match the source exactly" {
            IssuesFilter(source = selected("Maven")).check(issue) shouldBe true
            IssuesFilter(source = selected("Mav")).check(issue) shouldBe false
        }

        "match the tool" {
            IssuesFilter(tool = selected(Tool.ANALYZER)).check(issue) shouldBe true
            IssuesFilter(tool = selected(Tool.SCANNER)).check(issue) shouldBe false
        }

        "match the text case-insensitively against the coordinates, source, message, and affected path" {
            IssuesFilter(text = "LIB-A:1.0").check(issue) shouldBe true
            IssuesFilter(text = "maven").check(issue) shouldBe true
            IssuesFilter(text = "could not RESOLVE").check(issue) shouldBe true
            IssuesFilter(text = "lib-a/POM").check(issue) shouldBe true
            IssuesFilter(text = "no match").check(issue) shouldBe false
        }

        "match the text if the issue has no affected path" {
            val issueWithoutPath = issue.copy(affectedPath = null)

            IssuesFilter(text = "lib-a").check(issueWithoutPath) shouldBe true
            IssuesFilter(text = "pom.xml").check(issueWithoutPath) shouldBe false
        }

        "require all filters to match" {
            val filter = IssuesFilter(text = "lib-a", tool = selected(Tool.SCANNER))

            filter.check(issue) shouldBe false
        }
    }
})

private val libAId = Identifier("Maven:org.example:lib-a:1.0")
private val libBId = Identifier("Maven:org.example:lib-b:1.0")

private val issue = ResolvedIssue(
    id = libAId,
    tool = Tool.ANALYZER,
    resolutions = emptyList(),
    timestamp = Instant.EPOCH,
    source = "Maven",
    message = "Could not resolve the POM.",
    severity = Severity.WARNING,
    affectedPath = "lib-a/pom.xml"
)

private val resolution = IssueResolution("Could not.*", IssueResolutionReason.CANT_FIX_ISSUE, "Known issue.")

private fun <T : Any> selected(item: T) = FilterData(options = listOf(item), selectedItem = item)
