package org.ossreviewtoolkit.workbench.utils

import org.ossreviewtoolkit.utils.spdxexpression.SpdxExpression

/**
 * A [Comparator] that compares [SpdxExpression]s by their string representation.
 */
val spdxExpressionStringComparator = compareBy<SpdxExpression> { it.toString() }
