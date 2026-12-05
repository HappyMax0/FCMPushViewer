package com.happymax.fcmpushviewer

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happymax.fcmpushviewer.ui.theme.FCMPushViewerTheme

enum class HelpTopic(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
) {
    FCM_GUIDE(
        id = "fcm_guide",
        titleRes = R.string.help_topic_fcm_title,
        subtitleRes = R.string.help_topic_fcm_subtitle,
    ),
    CN_PUSH_ECOSYSTEM(
        id = "cn_push_ecosystem",
        titleRes = R.string.help_topic_cn_push_title,
        subtitleRes = R.string.help_topic_cn_push_subtitle,
    ),
    SAMSUNG_PUSH(
        id = "samsung_push",
        titleRes = R.string.help_topic_samsung_title,
        subtitleRes = R.string.help_topic_samsung_subtitle,
    );

    companion object {
        fun fromId(id: String): HelpTopic = entries.firstOrNull { it.id == id } ?: FCM_GUIDE
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpPage(
    onBackBtnPressed: () -> Unit = {},
    onTopicClick: (HelpTopic) -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.toolbar_help)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    IconButton(onClick = onBackBtnPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.toolbar_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HelpTopicEntryCard(
                title = stringResource(HelpTopic.FCM_GUIDE.titleRes),
                subtitle = stringResource(HelpTopic.FCM_GUIDE.subtitleRes),
                iconBg = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                iconPainter = painterResource(R.drawable.cloud_done_24px),
                onClick = { onTopicClick(HelpTopic.FCM_GUIDE) },
            )

            HelpTopicEntryCard(
                title = stringResource(HelpTopic.CN_PUSH_ECOSYSTEM.titleRes),
                subtitle = stringResource(HelpTopic.CN_PUSH_ECOSYSTEM.subtitleRes),
                iconBg = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                iconVector = Icons.Default.Notifications,
                onClick = { onTopicClick(HelpTopic.CN_PUSH_ECOSYSTEM) },
            )

            HelpTopicEntryCard(
                title = stringResource(HelpTopic.SAMSUNG_PUSH.titleRes),
                subtitle = stringResource(HelpTopic.SAMSUNG_PUSH.subtitleRes),
                iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                iconVector = Icons.Default.Info,
                onClick = { onTopicClick(HelpTopic.SAMSUNG_PUSH) },
            )

            Spacer(modifier = Modifier.weight(1f, fill = true))

            Text(
                text = stringResource(R.string.help_copyright_statement_google),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(vertical = 12.dp, horizontal = 8.dp)
                    .align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun HelpTopicEntryCard(
    title: String,
    subtitle: String,
    iconBg: Color,
    iconTint: Color,
    iconPainter: Painter? = null,
    iconVector: ImageVector? = null,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp),
                color = iconBg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (iconPainter != null) {
                        Icon(
                            painter = iconPainter,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(26.dp),
                        )
                    } else if (iconVector != null) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = title,
                            tint = iconTint,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpDetailPage(
    topicId: String,
    onBackBtnPressed: () -> Unit = {},
) {
    val topic = remember(topicId) { HelpTopic.fromId(topicId) }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(topic.titleRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    IconButton(onClick = onBackBtnPressed) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.toolbar_back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (topic) {
                HelpTopic.FCM_GUIDE -> FcmGuideDetailContent()
                HelpTopic.CN_PUSH_ECOSYSTEM -> CnPushEcosystemDetailContent()
                HelpTopic.SAMSUNG_PUSH -> SamsungPushDetailContent()
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun FcmGuideDetailContent() {
    HelpArticleSectionCard(title = stringResource(R.string.help_whatsfcm)) {
        RichHelpParagraph(text = stringResource(R.string.help_whatsfcm_description))
    }

    HelpArticleSectionCard(title = stringResource(R.string.help_user_guide)) {
        val guides = listOf(
            R.string.help_user_guide_1,
            R.string.help_user_guide_2,
            R.string.help_user_guide_3,
            R.string.help_user_guide_4,
        )
        guides.forEachIndexed { index, resId ->
            RichHelpParagraph(text = stringResource(resId))
            if (index < guides.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            }
        }
    }

    Text(
        text = stringResource(R.string.help_copyright_statement_google),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 8.dp, start = 8.dp, end = 8.dp),
    )
}

@Composable
private fun CnPushEcosystemDetailContent() {
    HelpIntroHighlightCard(
        text = stringResource(R.string.help_cn_push_intro),
        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )

    HelpArticleSectionCard(title = stringResource(R.string.help_cn_push_sec1_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_cn_push_sec1_desc))
        Spacer(modifier = Modifier.height(10.dp))
        HelpBulletList(
            items = listOf(
                stringResource(R.string.help_cn_push_sec1_b1),
                stringResource(R.string.help_cn_push_sec1_b2),
                stringResource(R.string.help_cn_push_sec1_b3),
                stringResource(R.string.help_cn_push_sec1_b4),
                stringResource(R.string.help_cn_push_sec1_b5),
            ),
        )
    }

    HelpArticleSectionCard(title = stringResource(R.string.help_cn_push_sec2_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_cn_push_sec2_desc))
        Spacer(modifier = Modifier.height(10.dp))
        HelpBulletList(
            items = listOf(
                stringResource(R.string.help_cn_push_sec2_b1),
                stringResource(R.string.help_cn_push_sec2_b2),
                stringResource(R.string.help_cn_push_sec2_b3),
                stringResource(R.string.help_cn_push_sec2_b4),
                stringResource(R.string.help_cn_push_sec2_b5),
                stringResource(R.string.help_cn_push_sec2_b6),
            ),
        )
    }

    HelpArticleSectionCard(title = stringResource(R.string.help_cn_push_sec3_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_cn_push_sec3_desc))
    }
}

@Composable
private fun SamsungPushDetailContent() {
    HelpIntroHighlightCard(
        text = stringResource(R.string.help_samsung_intro),
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    )

    HelpArticleSectionCard(title = stringResource(R.string.help_samsung_sec1_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_samsung_sec1_desc))
    }

    HelpArticleSectionCard(title = stringResource(R.string.help_samsung_sec2_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_samsung_sec2_desc))
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(R.string.help_samsung_pain_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                RichHelpParagraph(
                    text = stringResource(R.string.help_samsung_pain_1),
                    textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                RichHelpParagraph(
                    text = stringResource(R.string.help_samsung_pain_2),
                    textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }

    HelpArticleSectionCard(title = stringResource(R.string.help_samsung_sec3_title)) {
        RichHelpParagraph(text = stringResource(R.string.help_samsung_sec3_desc))
        Spacer(modifier = Modifier.height(10.dp))
        HelpBulletList(
            items = listOf(
                stringResource(R.string.help_samsung_sec3_b1),
                stringResource(R.string.help_samsung_sec3_b2),
                stringResource(R.string.help_samsung_sec3_b3),
            ),
        )
    }
}

@Composable
private fun HelpIntroHighlightCard(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(modifier = Modifier.padding(18.dp)) {
            RichHelpParagraph(
                text = text,
                textColor = contentColor,
            )
        }
    }
}

@Composable
private fun HelpArticleSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun HelpBulletList(items: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = "•",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp, top = 1.dp),
                )
                RichHelpParagraph(
                    text = item,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RichHelpParagraph(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val codeBg = MaterialTheme.colorScheme.surfaceContainerHighest
    val codeColor = MaterialTheme.colorScheme.primary
    val annotated = remember(text, textColor, codeBg, codeColor) {
        parseMarkdownRichText(
            raw = text,
            boldColor = textColor,
            codeBgColor = codeBg,
            codeTextColor = codeColor,
        )
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
        color = textColor,
        modifier = modifier,
    )
}

internal fun parseMarkdownRichText(
    raw: String,
    boldColor: Color,
    codeBgColor: Color,
    codeTextColor: Color,
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < raw.length) {
        if (i + 1 < raw.length && raw[i] == '*' && raw[i + 1] == '*') {
            val end = raw.indexOf("**", startIndex = i + 2)
            if (end != -1) {
                pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = boldColor))
                append(raw.substring(i + 2, end))
                pop()
                i = end + 2
                continue
            }
        }
        if (raw[i] == '`') {
            val end = raw.indexOf('`', startIndex = i + 1)
            if (end != -1) {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = codeBgColor,
                        color = codeTextColor,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                append(" ${raw.substring(i + 1, end)} ")
                pop()
                i = end + 1
                continue
            }
        }
        append(raw[i])
        i++
    }
}

@Preview(showBackground = true)
@Composable
private fun HelpHubPreview() {
    FCMPushViewerTheme {
        HelpPage()
    }
}
