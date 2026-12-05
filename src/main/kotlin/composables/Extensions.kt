package org.ossreviewtoolkit.workbench.composables

import org.ossreviewtoolkit.utils.common.titlecase

fun String.enumcase() = replace("_", " ").titlecase()

fun Any?.toStringOrDash() = this?.toString()?.takeIf { it.isNotEmpty() } ?: "-"
