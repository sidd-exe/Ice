package com.savagetomato.ice.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.savagetomato.ice.domain.model.AppLinks
import com.savagetomato.ice.ui.components.LocalLinkOpenMode
import com.savagetomato.ice.ui.components.openExternalUrl
import com.savagetomato.ice.update.Update

private val inline = Regex("""`([^`]+)`|\*\*([^*]+)\*\*|\*([^*]+)\*|\[([^]]+)]\((https://[^\s)]+)\)|(?<!\w)#(\d+)\b""")
private val heading = Regex("""^#{1,6}\s+""")
private val bullet = Regex("""^[-*+]\s+""")

// Render the subset used in the release workflow. Unrecognized markup stays plain text.
internal fun noteText(line: String, linkStyle: SpanStyle, open: (String) -> Unit) = buildAnnotatedString {
    var start = 0
    for (token in inline.findAll(line)) {
        append(line.substring(start, token.range.first))
        val parts = token.groupValues
        when {
            parts[1].isNotEmpty() -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(parts[1]) }
            parts[2].isNotEmpty() -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(parts[2]) }
            parts[3].isNotEmpty() -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(parts[3]) }
            else -> {
                val url = parts[5].ifEmpty { "${AppLinks.GITHUB_ISSUES_URL}/${parts[6]}" }
                withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle)) { open(url) }) {
                    append(parts[4].ifEmpty { token.value })
                }
            }
        }
        start = token.range.last + 1
    }
    append(line.substring(start))
}

@Composable
internal fun ReleaseNotes(update: Update) {
    val context = LocalContext.current
    val mode = LocalLinkOpenMode.current
    val colors = MaterialTheme.colorScheme
    var expanded by rememberSaveable(update.hash) { mutableStateOf(false) }
    val lines = remember(update.notes) {
        update.notes.lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("What’s new", style = MaterialTheme.typography.titleLarge)
            if (lines.isEmpty()) Text("No release notes were provided.", style = MaterialTheme.typography.bodyMedium)
            for (line in if (expanded) lines else lines.take(5)) {
                val isHeading = heading.containsMatchIn(line)
                val text = line.replaceFirst(heading, "").replaceFirst(bullet, "•  ")
                val color = when (text.lowercase()) {
                    "fixed", "fixes", "bug fixes" -> colors.tertiary
                    "changed", "improved", "improvements" -> colors.secondary
                    else -> colors.primary
                }
                Text(remember(text, context, mode, colors) {
                    noteText(text, SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)) {
                        openExternalUrl(context, it, mode)
                    }
                }, style = if (isHeading) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
                    color = if (isHeading) color else colors.onSurface,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            if (lines.isNotEmpty()) FlowRow {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Show less" else "Expand notes") }
                TextButton(onClick = { openExternalUrl(context, "${AppLinks.GITHUB_REPO_URL}/releases/tag/${update.tag}", mode) }) {
                    Text("Full changelog")
                }
            }
        }
    }
}
