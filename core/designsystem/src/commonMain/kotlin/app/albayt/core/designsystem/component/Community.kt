package app.albayt.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import app.albayt.core.designsystem.AppTheme
import app.albayt.core.designsystem.icon.AppIcon
import app.albayt.core.designsystem.icon.Icon
import app.albayt.core.designsystem.tokens.Border
import app.albayt.core.designsystem.tokens.DarkPalette
import app.albayt.core.designsystem.tokens.LightPalette
import app.albayt.core.designsystem.tokens.Radius
import app.albayt.core.designsystem.tokens.Size
import app.albayt.core.designsystem.tokens.Space

/** A member's initial in an `accentTint` circle (`avatar`, or `avatarL`). Decorative: the name is said next to it. */
@Composable
fun Avatar(initial: String, modifier: Modifier = Modifier, size: Dp = Size.avatar) {
    Box(
        modifier.size(size).background(AppTheme.colors.accentTint, CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        BasicText(initial, style = AppTheme.text.label.copy(color = AppTheme.colors.accent))
    }
}

/** A member's grade: [level] from 1 to [GRADE_LEVELS], and its [name] («مشارك فاعل»). */
data class Grade(val level: Int, val name: String)

/** The number of grades (H8): جديد، مشارك، مشارك فاعل، متمرّس، من أهل المجتمع. */
const val GRADE_LEVELS = 5

/**
 * The grade badge (design v8 §6): an `accentTint` pill, the grade's name in `caption`, then five 4 dp dots
 * (`accent` up to the level, `accentSoft` after; B2, B5, B6). It shows participation, not knowledge or piety.
 * Screen readers hear the name.
 */
@Composable
fun GradeBadge(grade: Grade, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .background(colors.accentTint, RoundedCornerShape(Radius.pill))
            .padding(horizontal = Space.s8, vertical = Space.s2),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(grade.name, style = AppTheme.text.caption.copy(color = colors.accent))
        Row(Modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Space.s2)) {
            repeat(GRADE_LEVELS) { index ->
                val on = index < grade.level
                Box(Modifier.size(Space.s4).background(if (on) colors.accent else colors.accentSoft, CircleShape))
            }
        }
    }
}

/** Who wrote something: the name and its initial, the grade, and the «مشرف» tag when [moderator] is given. */
data class Author(val name: String, val initial: String, val grade: Grade? = null, val moderator: String? = null)

/** The ⋯ menu on a post or comment («المزيد»: report, and the moderator actions). */
data class MoreMenu(val label: String, val onClick: () -> Unit)

/**
 * The line that says who wrote a post, question or answer (B5, B6): the avatar, the name with its grade, [meta]
 * under it («قبل ساعتين ، سؤال»), and the ⋯ menu on the end side.
 */
@Composable
fun WhoLine(author: Author, meta: String, modifier: Modifier = Modifier, more: MoreMenu? = null) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(author.initial, size = Size.avatarL)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            NameLine(author)
            BasicText(meta, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        if (more != null) IconButton(AppIcon.More, more.label, more.onClick, tint = colors.iconQuiet)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameLine(author: Author, trailing: String? = null) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalArrangement = Arrangement.spacedBy(Space.s4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(author.name, style = AppTheme.text.subhead.copy(color = AppTheme.colors.text))
        if (author.grade != null) GradeBadge(author.grade)
        if (author.moderator != null) Tag(author.moderator, kind = TagKind.Inverse)
        if (trailing != null) BasicText(trailing, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
    }
}

/** Text followed by its verse chips, flowing together (a comment, an answer, a question's verses). */
data class VerseRef(val ref: String, val onClick: () -> Unit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TextWithChips(text: String?, chips: List<VerseRef>, small: Boolean = false) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        if (text != null) {
            val style = if (small) AppTheme.text.bodyS else AppTheme.text.body
            BasicText(text, style = style.copy(color = AppTheme.colors.text))
        }
        chips.forEach { VerseChip(it.ref, it.onClick) }
    }
}

/** The live dot. On the `accent` card the other theme's `live` is used, as §6 asks, so it stays visible. */
@Composable
fun LiveDot(modifier: Modifier = Modifier, onAccent: Boolean = false) {
    val colors = AppTheme.colors
    val color = when {
        !onAccent -> colors.live
        colors == DarkPalette -> LightPalette.live
        else -> DarkPalette.live
    }
    Box(modifier.size(Space.s8).background(color, CircleShape).clearAndSetSemantics {})
}

/**
 * What the live-now card says: «مباشر الآن ، ١٢٣ يتابعون», the title, «مع … ، للجميع ، بدأ قبل ١٥ دقيقة», and the
 * action.
 */
data class LiveNowState(val status: String, val title: String, val details: String, val action: String)

/** The live-now card at the top of البثوث (design v8 §6): the `accent` card when a live is on. */
@Composable
fun LiveNowCard(state: LiveNowState, onEnter: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.accent, RoundedCornerShape(Radius.l))
            .padding(Space.s16),
        verticalArrangement = Arrangement.spacedBy(Space.s8),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
            LiveDot(onAccent = true)
            BasicText(state.status, style = AppTheme.text.meta.copy(color = colors.onAccent))
        }
        BasicText(
            state.title,
            style = AppTheme.text.title.copy(color = colors.onAccent),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(state.details, style = AppTheme.text.meta.copy(color = colors.onAccentMuted))
        AccentPill(state.action, onEnter, Modifier.padding(top = Space.s4))
    }
}

/** The full-width `onAccent` pill on an `accent` card («ادخل البث والتعليقات»). */
@Composable
internal fun AccentPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.button)
            .background(colors.onAccent, RoundedCornerShape(Radius.pill))
            .tappable(RoundedCornerShape(Radius.pill), Role.Button, onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = AppTheme.text.label.copy(color = colors.accent, textAlign = TextAlign.Center),
            modifier = Modifier.padding(horizontal = Space.s16, vertical = Space.s8),
        )
    }
}

/** A coming live: title, «مع …», the audience tag and the time, and the reminder bell. */
data class LiveRowState(
    val title: String,
    val host: String,
    val audience: String,
    val time: String,
    val reminderSet: Boolean,
    val reminderLabel: String,
    val reminderOn: String,
    val reminderOff: String,
)

/** A row for a coming live (design v8 §6 LiveRow). The bell is `accent` with the reminder set. */
@Composable
fun LiveRow(state: LiveRowState, onReminder: () -> Unit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = AppTheme.colors
    val click = if (onClick != null) Modifier.tappable(RoundedCornerShape(Radius.m), Role.Button, onClick) else Modifier
    Row(
        modifier = modifier.fillMaxWidth().then(click).padding(vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            BasicText(state.title, style = AppTheme.text.subhead.copy(color = colors.text))
            BasicText(state.host, style = AppTheme.text.meta.copy(color = colors.textMuted))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.s8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Tag(state.audience)
                BasicText(state.time, style = AppTheme.text.meta.copy(color = colors.textMuted))
            }
        }
        IconButton(
            icon = if (state.reminderSet) AppIcon.ReminderSet else AppIcon.Reminders,
            label = state.reminderLabel,
            onClick = onReminder,
            tint = if (state.reminderSet) colors.accent else colors.iconQuiet,
            modifier = Modifier.semantics {
                stateDescription = if (state.reminderSet) state.reminderOn else state.reminderOff
            },
        )
    }
}

/** A live comment: who, when, the text and its verse chips. */
data class LiveCommentState(
    val author: Author,
    val time: String,
    val text: String,
    val verses: List<VerseRef> = emptyList(),
)

/** One comment in a live room (design v8 §6 LiveComment): name, grade, «مشرف», time; the text in `bodyS`. */
@Composable
fun LiveComment(state: LiveCommentState, modifier: Modifier = Modifier, more: MoreMenu? = null) {
    Row(modifier.fillMaxWidth().padding(vertical = Space.s8), verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(Space.s4),
        ) {
            NameLine(state.author, trailing = state.time)
            TextWithChips(state.text, state.verses, small = true)
        }
        if (more != null) IconButton(AppIcon.More, more.label, more.onClick, tint = AppTheme.colors.iconQuiet)
    }
}

/** What a composer says aloud and shows: the placeholder, «أرفق آية», «أرسل», and an optional target tag. */
data class ComposerLabels(val placeholder: String, val attachVerse: String, val send: String)

/**
 * The comment and reply composer (design v8 §6): a pill field on `surface` with a `lineStrong` border, the quote
 * button on the start side (adds a verse through the picker) and send on the end side. A reply can carry a
 * sub-question [target] tag («السؤال ١»). The corners are `xl` (24), half the field's height: a pill on one line,
 * a rounded box rather than an oval when the text grows. The placeholder keeps to one line.
 */
@Composable
fun Composer(
    value: String,
    onValueChange: (String) -> Unit,
    labels: ComposerLabels,
    onAttachVerse: () -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier,
    target: String? = null,
) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.xl)
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = Size.searchField)
            .background(colors.surface, shape)
            .border(
                width = if (focused) Border.focus else Border.hairline,
                color = if (focused) colors.accent else colors.lineStrong,
                shape = shape,
            )
            .padding(horizontal = Space.s4),
        horizontalArrangement = Arrangement.spacedBy(Space.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(AppIcon.ShareVerse, labels.attachVerse, onAttachVerse, tint = colors.accent)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                BasicText(
                    labels.placeholder,
                    style = AppTheme.text.body.copy(color = colors.textFaint),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = AppTheme.text.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                interactionSource = interaction,
                maxLines = COMPOSER_LINES,
                modifier = Modifier.fillMaxWidth().padding(vertical = Space.s8).semantics {
                    contentDescription = labels.placeholder
                },
            )
        }
        if (target != null) Tag(target)
        IconButton(AppIcon.Send, labels.send, onSend, tint = colors.accent)
    }
}

/** How many lines a composer grows to before it scrolls. */
private const val COMPOSER_LINES = 4

/** «مفيد ١٢»، «أتابعه»، «ردّ»: a quiet action with an optional icon, `accent` when [active]. */
data class MetaAction(
    val label: String,
    val onClick: () -> Unit,
    val icon: AppIcon? = null,
    val active: Boolean = false,
)

@Composable
private fun MetaActions(actions: List<MetaAction>) {
    if (actions.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(Space.s8), verticalAlignment = Alignment.CenterVertically) {
        actions.forEach { action ->
            val tint = if (action.active) AppTheme.colors.accent else AppTheme.colors.textMuted
            TouchTarget(Modifier.tappable(RoundedCornerShape(Radius.pill), Role.Button, action.onClick)) {
                Row(
                    Modifier.padding(horizontal = Space.s4),
                    horizontalArrangement = Arrangement.spacedBy(Space.s4),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (action.icon != null) Icon(action.icon, null, tint, Size.iconS)
                    BasicText(action.label, style = AppTheme.text.meta.copy(color = tint))
                }
            }
        }
    }
}

/** A question in the feed (design v8 §6 QuestionCard): who, the title, its verse chips and «سؤالان ، ٤ أجوبة …». */
data class QuestionCardState(
    val author: Author,
    val meta: String,
    val title: String,
    val verses: List<VerseRef>,
    val summary: String,
)

/** A question card; tapping it opens the thread. */
@Composable
fun QuestionCard(state: QuestionCardState, onClick: () -> Unit, modifier: Modifier = Modifier, more: MoreMenu? = null) {
    Card(modifier.fillMaxWidth(), onClick = onClick) {
        WhoLine(state.author, state.meta, more = more)
        BasicText(state.title, style = AppTheme.text.subhead.copy(color = AppTheme.colors.text))
        TextWithChips(null, state.verses)
        BasicText(state.summary, style = AppTheme.text.meta.copy(color = AppTheme.colors.textMuted))
    }
}

/**
 * A shared verse or reflection in the feed (design v8 §6 PostCard): who, the attached [verse] (a VerseCard at
 * `quranAttach` on `surfaceSunk`, drawn by the caller), the [text], and [footer] in `caption` (a reflection ends with
 * «فهم شخصي، ليس نصًا»).
 */
@Composable
fun PostCard(
    author: Author,
    meta: String,
    text: String,
    modifier: Modifier = Modifier,
    footer: String? = null,
    more: MoreMenu? = null,
    onClick: (() -> Unit)? = null,
    verse: (@Composable () -> Unit)? = null,
) {
    Card(modifier.fillMaxWidth(), onClick = onClick) {
        WhoLine(author, meta, more = more)
        verse?.invoke()
        BasicText(text, style = AppTheme.text.body.copy(color = AppTheme.colors.text))
        if (footer != null) BasicText(footer, style = AppTheme.text.caption.copy(color = AppTheme.colors.textMuted))
    }
}

/** A numbered sub-question («١», «هل الصبر في الآيتين بمعنى واحد؟»). */
data class SubQuestion(val number: String, val text: String)

/**
 * The question at the top of a thread (design v8 §6 Thread): who, the title, every attached verse ([verses], drawn
 * by the caller as VerseCards), the numbered sub-questions (numbers in `accentTint` circles), and the actions
 * («مفيد ١٢»، «أتابعه»).
 */
@Composable
fun ThreadQuestion(
    author: Author,
    meta: String,
    title: String,
    subQuestions: List<SubQuestion>,
    actions: List<MetaAction>,
    modifier: Modifier = Modifier,
    more: MoreMenu? = null,
    verses: @Composable ColumnScope.() -> Unit = {},
) {
    Card(modifier.fillMaxWidth()) {
        WhoLine(author, meta, more = more)
        BasicText(
            title,
            style = AppTheme.text.title.copy(color = AppTheme.colors.text),
            modifier = Modifier.semantics { heading() },
        )
        verses()
        subQuestions.forEach { SubQuestionRow(it) }
        MetaActions(actions)
    }
}

@Composable
private fun SubQuestionRow(question: SubQuestion) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.Top,
    ) {
        // The circle grows with the text so the number stays inside it at large sizes.
        Box(
            Modifier.defaultMinSize(Space.s24, Space.s24).background(colors.accentTint, CircleShape).padding(Space.s4),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(question.number, style = AppTheme.text.caption.copy(color = colors.accent))
        }
        BasicText(question.text, style = AppTheme.text.body.copy(color = colors.text), modifier = Modifier.weight(1f))
    }
}

/** An answer or a reply: who, the optional «أفضل رد» and «عن السؤال ٢» tags, the text and its verse chips. */
data class AnswerState(
    val author: Author,
    val meta: String,
    val text: String,
    val verses: List<VerseRef> = emptyList(),
    val best: String? = null,
    val about: String? = null,
)

/**
 * An answer in a thread (design v8 §6 AnswerCard): «أفضل رد» on top, who, «عن السؤال ٢», the text with its chips,
 * the attached verses ([attached], VerseCards by the caller), the actions («مفيد ٨»، «ردّ»), then the replies one
 * level deep, indented behind a 2 dp `line` on the start side.
 */
@Composable
fun AnswerCard(
    answer: AnswerState,
    actions: List<MetaAction>,
    modifier: Modifier = Modifier,
    more: MoreMenu? = null,
    replies: List<Pair<AnswerState, MoreMenu?>> = emptyList(),
    attached: @Composable ColumnScope.() -> Unit = {},
) {
    Card(modifier.fillMaxWidth()) {
        if (answer.best != null) Tag(answer.best, icon = AppIcon.Done)
        AnswerBody(answer, more)
        attached()
        MetaActions(actions)
        replies.forEach { (reply, replyMore) ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                Box(Modifier.width(Border.focus).fillMaxHeight().background(AppTheme.colors.line))
                Column(
                    modifier = Modifier.weight(1f).padding(start = Space.s12),
                    verticalArrangement = Arrangement.spacedBy(Space.s8),
                ) {
                    AnswerBody(reply, replyMore)
                }
            }
        }
    }
}

@Composable
private fun AnswerBody(answer: AnswerState, more: MoreMenu?) {
    WhoLine(answer.author, answer.meta, more = more)
    if (answer.about != null) Tag(answer.about)
    TextWithChips(answer.text, answer.verses)
}

/** The floating action on النقاش (design v8 §6 FAB): an `inverse` pill, `fab` high, a plus and «اسأل أو شارك». */
@Composable
fun Fab(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shape = RoundedCornerShape(Radius.pill)
    TouchTarget(modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = Size.fab)
                .background(colors.inverse, shape)
                .tappable(shape, Role.Button, onClick)
                .padding(horizontal = Space.s16),
            horizontalArrangement = Arrangement.spacedBy(Space.s8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcon.Add, null, colors.onInverse, Size.iconM)
            BasicText(label, style = AppTheme.text.label.copy(color = colors.onInverse))
        }
    }
}

/** A message to the moderators in «رسائلك»: its text, when, and its status tag. */
data class ModeratorMessage(val text: String, val meta: String, val status: String, val answered: Boolean)

/**
 * A row in «رسائلك» (design v8 §6 ModeratorInbox): the message, when, and the status: «تم الرد» on `accentTint`,
 * «قيد المراجعة» on `reflectTint`.
 */
@Composable
fun ModeratorMessageRow(message: ModeratorMessage, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val colors = AppTheme.colors
    val click = if (onClick != null) Modifier.tappable(RoundedCornerShape(Radius.m), Role.Button, onClick) else Modifier
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(click)
            .semantics(mergeDescendants = true) {}
            .padding(vertical = Space.s8),
        horizontalArrangement = Arrangement.spacedBy(Space.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(message.text, style = AppTheme.text.body.copy(color = colors.text), maxLines = 2)
            BasicText(message.meta, style = AppTheme.text.meta.copy(color = colors.textMuted))
        }
        Tag(message.status, kind = if (message.answered) TagKind.Accent else TagKind.Reflect)
    }
}

/** What the sign-in prompt says: «سجّل دخولك لتشارك», why, «المتابعة بحساب Google», «ليس الآن». */
data class SignInText(val title: String, val why: String, val signIn: String, val notNow: String)

/**
 * The sign-in prompt (design v8 §6 SignInSheet), shown in a sheet only when a signed-out member acts: the icon in an
 * `accentTint` circle, the title, one line on why, the primary «المتابعة بحساب Google» and «ليس الآن».
 */
@Composable
fun SignInPrompt(text: SignInText, onSignIn: () -> Unit, onNotNow: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.s12),
    ) {
        Box(Modifier.size(Space.s40 + Space.s16).background(colors.accentTint, CircleShape), Alignment.Center) {
            Icon(AppIcon.Account, null, colors.accent, Size.iconL)
        }
        BasicText(
            text.title,
            style = AppTheme.text.title.copy(color = colors.text, textAlign = TextAlign.Center),
            modifier = Modifier.semantics { heading() },
        )
        BasicText(text.why, style = AppTheme.text.bodyS.copy(color = colors.textMuted, textAlign = TextAlign.Center))
        Button(text.signIn, onSignIn, Modifier.fillMaxWidth())
        Button(text.notNow, onNotNow, Modifier.fillMaxWidth(), kind = ButtonKind.Text)
    }
}
