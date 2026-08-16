package com.example.diary.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diary.data.DiaryNote
import com.example.diary.data.NotesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AccentBlue = Color(0xFF087EAE)
private val FabBlue = Color(0xFF087BC1)
private val MainText = Color(0xFF202124)
private val SecondaryText = Color(0xFF92969B)
private val Divider = Color(0xFFE8E8E8)

@Composable
fun DiaryApp() {
    val context = LocalContext.current
    val repository = remember(context) { NotesRepository(context.applicationContext) }
    val notes = remember { mutableStateListOf<DiaryNote>() }
    var editedNoteCreatedAt by rememberSaveable { mutableStateOf<Long?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(repository) {
        notes.clear()
        notes.addAll(withContext(Dispatchers.IO) { repository.load() })
        loaded = true
    }

    fun updateNotes(updated: List<DiaryNote>) {
        notes.clear()
        notes.addAll(updated.sortedByDescending(DiaryNote::createdAt))
    }

    LaunchedEffect(notes.toList(), loaded) {
        if (loaded) {
            val snapshot = notes.toList()
            withContext(Dispatchers.IO) { repository.save(snapshot) }
        }
    }

    val createdAt = editedNoteCreatedAt
    if (createdAt == null) {
        NotesListScreen(
            notes = notes,
            onCreate = {
                editedNoteCreatedAt = System.currentTimeMillis()
            },
            onOpen = { editedNoteCreatedAt = it.createdAt },
        )
    } else {
        NoteEditorScreen(
            createdAt = createdAt,
            initialText = notes.firstOrNull { it.createdAt == createdAt }?.text.orEmpty(),
            onSaveAndClose = { text ->
                val trimmedText = text.trim()
                val updated = notes.filterNot { it.createdAt == createdAt }.toMutableList()
                if (trimmedText.isNotEmpty()) {
                    updated += DiaryNote(createdAt, trimmedText)
                }
                updateNotes(updated)
                editedNoteCreatedAt = null
            },
            onDelete = {
                updateNotes(notes.filterNot { it.createdAt == createdAt })
                editedNoteCreatedAt = null
            },
        )
    }
}

@Composable
private fun NotesListScreen(
    notes: List<DiaryNote>,
    onCreate: () -> Unit,
    onOpen: (DiaryNote) -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreate,
                modifier = Modifier
                    .navigationBarsPadding()
                    .size(66.dp)
                    .semantics { contentDescription = "Создать заметку" },
                shape = CircleShape,
                containerColor = FabBlue,
                contentColor = Color.White,
            ) {
                PlusIcon()
            }
        },
    ) { padding ->
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Здесь пока нет записей",
                    color = SecondaryText,
                    fontSize = 17.sp,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = 92.dp),
            ) {
                items(
                    items = notes,
                    key = DiaryNote::createdAt,
                ) { note ->
                    NoteRow(note = note, onClick = { onOpen(note) })
                }
            }
        }
    }
}

@Composable
private fun NoteRow(note: DiaryNote, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 24.dp),
    ) {
        NoteGlyph(
            modifier = Modifier
                .padding(top = 27.dp)
                .size(23.dp),
        )
        Column(
            modifier = Modifier
                .padding(start = 24.dp)
                .weight(1f),
        ) {
            Spacer(Modifier.height(20.dp))
            Text(
                text = formatDate(note.createdAt),
                modifier = Modifier.padding(end = 18.dp),
                color = MainText,
                fontSize = 20.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = note.text.replace('\n', ' '),
                modifier = Modifier.padding(top = 5.dp, end = 18.dp),
                color = MainText,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = formatDate(note.createdAt),
                modifier = Modifier.padding(top = 7.dp, end = 18.dp),
                color = SecondaryText,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(
                modifier = Modifier.padding(top = 20.dp),
                thickness = 1.dp,
                color = Divider,
            )
        }
    }
}

@Composable
private fun NoteEditorScreen(
    createdAt: Long,
    initialText: String,
    onSaveAndClose: (String) -> Unit,
    onDelete: () -> Unit,
) {
    var text by rememberSaveable(createdAt) { mutableStateOf(initialText) }
    var menuExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun close() {
        keyboard?.hide()
        onSaveAndClose(text)
    }

    BackHandler(onBack = ::close)
    LaunchedEffect(createdAt) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .imePadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp),
        ) {
            CircleAction(
                label = "‹",
                description = "Назад",
                onClick = ::close,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 18.dp),
                labelSize = 40.sp,
                labelOffset = (-2).dp,
            )
            Text(
                text = formatDate(createdAt),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 82.dp),
                color = MainText,
                fontSize = 19.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 18.dp),
            ) {
                CircleAction(
                    label = "•••",
                    description = "Ещё",
                    onClick = { menuExpanded = true },
                    labelSize = 17.sp,
                    letterSpacing = 0.sp,
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Удалить заметку") },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        },
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = Divider)
        BasicTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .focusRequester(focusRequester)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            textStyle = TextStyle(
                color = MainText,
                fontSize = 19.sp,
                lineHeight = 27.sp,
            ),
            cursorBrush = SolidColor(MainText),
        )
    }
}

@Composable
private fun CircleAction(
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labelSize: TextUnit,
    labelOffset: Dp = 0.dp,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) {
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Divider,
                radius = size.minDimension / 2 - 0.7.dp.toPx(),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )
        }
        Text(
            text = label,
            modifier = Modifier.offset(y = labelOffset),
            color = Color(0xFF71767B),
            fontSize = labelSize,
            lineHeight = labelSize,
            letterSpacing = letterSpacing,
        )
    }
}

@Composable
private fun NoteGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.semantics { contentDescription = "Заметка" }) {
        val stroke = 2.dp.toPx()
        val startX = 2.dp.toPx()
        val fullEnd = size.width - 1.dp.toPx()
        val shortEnd = size.width * 0.65f
        listOf(
            5.dp.toPx() to fullEnd,
            10.dp.toPx() to fullEnd,
            15.dp.toPx() to shortEnd,
        ).forEach { (y, endX) ->
            drawLine(
                color = AccentBlue,
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun PlusIcon() {
    Canvas(Modifier.size(32.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val half = 12.dp.toPx()
        val stroke = 3.dp.toPx()
        drawLine(
            color = Color.White,
            start = Offset(center.x - half, center.y),
            end = Offset(center.x + half, center.y),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(center.x, center.y - half),
            end = Offset(center.x, center.y + half),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

internal fun formatDate(epochMillis: Long): String {
    val formatter = DateTimeFormatter.ofPattern(
        "EEEE, d MMM yyyy 'г.,' HH:mm",
        Locale.forLanguageTag("ru"),
    )
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}
