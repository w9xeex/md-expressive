package ru.bars33.diary.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import ru.bars33.diary.data.extractUrls

/**
 * Текст, в котором ссылки кликабельны и открываются в браузере.
 */
@OptIn(ExperimentalTextApi::class)
@Composable
fun TextWithLinks(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    linkColor: Color = MaterialTheme.colorScheme.primary
) {
    val uriHandler = LocalUriHandler.current
    val annotated: AnnotatedString = remember(text, linkColor) {
        buildAnnotatedString {
            append(text)
            extractUrls(text).forEach { url ->
                val start = text.indexOf(url)
                if (start >= 0) {
                    val end = start + url.length
                    addLink(
                        LinkAnnotation.Url(
                            url = url,
                            linkInteractionListener = { uriHandler.openUri(url) }
                        ),
                        start,
                        end
                    )
                    addStyle(
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline),
                        start,
                        end
                    )
                }
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}
