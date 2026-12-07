package com.zabanyar.app.ui.classroom

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.ui.components.AnimatedBar
import com.zabanyar.app.ui.components.ConfettiOverlay
import com.zabanyar.app.util.scheduleSummary
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CoPresent
import com.zabanyar.app.ui.components.ConfirmDialog
import com.zabanyar.app.ui.components.EmptyState
import com.zabanyar.app.ui.components.FormDialog
import androidx.compose.ui.text.style.TextOverflow
import com.zabanyar.app.ui.components.GradientButton
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.HeaderIconButton
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.components.rememberStaggerState
import com.zabanyar.app.ui.components.staggered
import com.zabanyar.app.ui.home.LiveBadge
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.Navy900
import com.zabanyar.app.ui.timer.FloatingTimerBar
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ClassScreen(
    onBack: () -> Unit,
    onOpenStudent: (Long) -> Unit,
    onOpenTerms: (Long) -> Unit,
    onOpenSessionReport: (Long) -> Unit,
    onOpenTermReport: (Long) -> Unit,
    onOpenTimers: () -> Unit,
) {
    val vm = appViewModel { c, h -> ClassViewModel(h, c.repository, c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val stagger = rememberStaggerState()

    var confetti by remember { mutableIntStateOf(0) }
    val shakes = remember { mutableStateMapOf<Long, Int>() }
    var scoreTarget by remember { mutableStateOf<Pair<StudentEntity, Boolean>?>(null) }
    var needSessionFor by remember { mutableStateOf<Pair<StudentEntity, Boolean>?>(null) }
    var confirmEnd by remember { mutableStateOf(false) }
    var addStudent by remember { mutableStateOf(false) }
    var bulkAdd by remember { mutableStateOf(false) }
    var editStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var deleteStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var editClass by remember { mutableStateOf(false) }
    var lectureFor by remember { mutableStateOf<StudentItem?>(null) }
    val otherSlots by vm.otherSlots.collectAsStateWithLifecycle()
    val defaultDuration by vm.defaultDuration.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.events.collect { e ->
            when (e) {
                is ClassEvent.Confetti -> confetti++
                is ClassEvent.Shake -> shakes[e.studentId] = (shakes[e.studentId] ?: 0) + 1
                is ClassEvent.SessionEnded -> onOpenSessionReport(e.sessionId)
                ClassEvent.NeedSession -> Unit
                is ClassEvent.Message -> scope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    val r = snackbar.showSnackbar(
                        e.text, actionLabel = if (e.undoable) "بازگردانی" else null,
                        duration = SnackbarDuration.Short,
                    )
                    if (r == SnackbarResult.ActionPerformed) vm.undo()
                }
            }
        }
    }

    fun requestScore(s: StudentEntity, positive: Boolean) {
        if (state.session == null) needSessionFor = s to positive else scoreTarget = s to positive
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 190.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                ClassHeader(
                    state = state,
                    onBack = onBack,
                    onUndo = { haptics.click(); vm.undo() },
                    onTimers = onOpenTimers,
                    onTerms = { onOpenTerms(vm.classId) },
                    onTermReport = { state.term?.let { onOpenTermReport(it.id) } },
                    onEditClass = { editClass = true },
                    onBulkAdd = { bulkAdd = true },
                    onStart = { haptics.confirm(); vm.startSession() },
                    onEnd = { confirmEnd = true },
                )
            }
            if (state.students.isNotEmpty()) item(key = "toolbar") {
                ListToolbar(state, onScope = { haptics.tick(); vm.setScope(it) }, onSort = { haptics.tick(); vm.toggleSort() })
            }
            if (!state.loading && state.students.isEmpty()) item(key = "empty") {
                EmptyState(Icons.Rounded.Groups, "هنوز شاگردی اضافه نشده", "شاگردان این کلاس را یکی‌یکی یا گروهی اضافه کنید") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GradientButton("افزودن شاگرد", icon = Icons.Rounded.PersonAdd) { addStudent = true }
                        GradientButton("افزودن گروهی", icon = Icons.Rounded.GroupAdd, colors = listOf(GoldDeep, Gold)) { bulkAdd = true }
                    }
                }
            }
            itemsIndexed(state.students, key = { _, it -> it.student.id }) { i, item ->
                StudentCard(
                    item = item,
                    scope = state.scope,
                    shakeTrigger = shakes[item.student.id] ?: 0,
                    modifier = Modifier.padding(horizontal = 16.dp).staggered(stagger, item.student.id, i).animateItem(),
                    onPositive = { requestScore(item.student, true) },
                    onNegative = { requestScore(item.student, false) },
                    onAttendance = if (state.session != null) { s -> vm.setAttendance(item.student.id, s) } else null,
                    onLecture = { lectureFor = item },
                    onOpen = { onOpenStudent(item.student.id) },
                    onEdit = { editStudent = item.student },
                    onDelete = { deleteStudent = item.student },
                )
            }
        }

        // دکمه‌ی افزودن شاگرد و نوار تایمر شناور
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            if (state.students.isNotEmpty()) {
                GradientButton("شاگرد جدید", icon = Icons.Rounded.PersonAdd, height = 46.dp) { addStudent = true }
                Spacer(Modifier.height(10.dp))
            }
            FloatingTimerBar(onOpen = onOpenTimers)
        }

        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).padding(top = 96.dp)) { data ->
            Snackbar(
                data,
                shape = RoundedCornerShape(18.dp),
                containerColor = Navy900.copy(alpha = 0.95f),
                contentColor = Color.White,
                actionColor = Gold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        ConfettiOverlay(confetti, Modifier.fillMaxSize())
    }

    // ───── دیالوگ‌ها ─────
    scoreTarget?.let { (s, positive) ->
        ScoreSheet(s, positive, onSubmit = { vm.addScore(s.id, it) }, onDismiss = { scoreTarget = null })
    }
    needSessionFor?.let { target ->
        ConfirmDialog(
            "جلسه‌ای در جریان نیست",
            "برای ثبت امتیاز ابتدا باید جلسه را شروع کنید. همین حالا جلسه‌ی جدید شروع شود؟",
            "شروع جلسه",
            onConfirm = { vm.startSession(); scoreTarget = target },
            onDismiss = { needSessionFor = null },
            destructive = false, icon = Icons.Rounded.PlayArrow,
        )
    }
    if (confirmEnd) ConfirmDialog(
        "پایان جلسه؟",
        "با پایان جلسه، امتیازها و حضور و غیاب ذخیره و قفل می‌شوند و گزارش جلسه نمایش داده می‌شود.",
        "پایان و ذخیره",
        onConfirm = { haptics.confirm(); vm.endSession() }, onDismiss = { confirmEnd = false },
        destructive = false, icon = Icons.Rounded.Stop,
    )
    if (addStudent) FormDialog(
        "شاگرد جدید", "نام شاگرد", label2 = "یادداشت (اختیاری)", confirmText = "افزودن",
        onSubmit = { n, note, _ -> vm.addStudent(n, note) }, onDismiss = { addStudent = false },
    )
    if (bulkAdd) BulkAddDialog(onSubmit = vm::addStudents, onDismiss = { bulkAdd = false })
    editStudent?.let { s ->
        FormDialog(
            "ویرایش شاگرد", "نام شاگرد", s.name, "یادداشت", s.note,
            onSubmit = { n, note, _ -> vm.updateStudent(s, n, note) }, onDismiss = { editStudent = null },
        )
    }
    deleteStudent?.let { s ->
        ConfirmDialog(
            "حذف ${s.name}؟", "همه‌ی امتیازها و سوابق حضور این شاگرد هم حذف می‌شوند.", "حذف",
            onConfirm = { vm.deleteStudent(s) }, onDismiss = { deleteStudent = null },
        )
    }
    if (editClass) state.cls?.let { c ->
        ClassFormDialog(
            "ویرایش کلاس", "ذخیره",
            ClassForm(c.name, c.description, c.colorIndex, c.plannedSessions, state.slots),
            defaultDuration, otherSlots,
            onSubmit = vm::updateClass, onDismiss = { editClass = false },
        )
    }
    lectureFor?.let { item ->
        LectureDialog(
            item.student.name, item.lecture,
            onSave = { g, topic -> haptics.confirm(); vm.setLecture(item.student.id, g, topic) },
            onDelete = { vm.deleteLecture(item.student.id) },
            onDismiss = { lectureFor = null },
        )
    }
}

@Composable
private fun ClassHeader(
    state: ClassUiState,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onTimers: () -> Unit,
    onTerms: () -> Unit,
    onTermReport: () -> Unit,
    onEditClass: () -> Unit,
    onBulkAdd: () -> Unit,
    onStart: () -> Unit,
    onEnd: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    GradientHeader(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(bottom = 18.dp)) {
            HeaderBar(
                title = state.cls?.name.orEmpty(),
                subtitle = state.term?.let { "${it.name} · ${state.students.size.fa()} شاگرد" },
                onBack = onBack,
            ) {
                AnimatedVisibility(state.session != null && state.sessionEntryCount > 0, enter = fadeIn(), exit = fadeOut()) {
                    HeaderIconButton(Icons.AutoMirrored.Rounded.Undo, "بازگردانی آخرین امتیاز", onUndo)
                }
                HeaderIconButton(Icons.Rounded.Timer, "تایمرها", onTimers)
                Box {
                    HeaderIconButton(Icons.Rounded.MoreVert, "گزینه‌ها") { menu = true }
                    DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(16.dp)) {
                        DropdownMenuItem({ Text("ترم‌ها و جلسات") }, { menu = false; onTerms() }, leadingIcon = { Icon(Icons.AutoMirrored.Rounded.EventNote, null) })
                        DropdownMenuItem({ Text("گزارش ترم جاری") }, { menu = false; onTermReport() }, leadingIcon = { Icon(Icons.Rounded.Insights, null) })
                        DropdownMenuItem({ Text("افزودن گروهی شاگردان") }, { menu = false; onBulkAdd() }, leadingIcon = { Icon(Icons.Rounded.GroupAdd, null) })
                        DropdownMenuItem({ Text("ویرایش کلاس") }, { menu = false; onEditClass() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    }
                }
            }
            TermProgress(state, onEditClass)
            Spacer(Modifier.height(6.dp))
            AnimatedContent(
                state.session,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 3 }).togetherWith(fadeOut() + slideOutVertically { -it / 3 })
                },
                contentKey = { it?.id },
                label = "sessionPanel",
            ) { session ->
                if (session != null) OpenSessionPanel(session, state, onEnd) else IdlePanel(state.loading, onStart)
            }
        }
    }
}

/** نوار پیشرفت ترم: جلسات باقی‌مانده، برنامه‌ی هفتگی و تعداد لکچرها. */
@Composable
private fun TermProgress(state: ClassUiState, onEditClass: () -> Unit) {
    if (state.loading || state.cls == null) return
    val planned = state.plannedSessions
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 8.dp)) {
        if (state.slots.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AccessTime, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(scheduleSummary(state.slots), style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            val remaining = state.remainingSessions
            Text(
                when {
                    remaining == null -> "${state.termSessionCount.fa()} جلسه در این ترم · تعداد جلسات ترم رو مشخص کنید"
                    remaining == 0 -> "جلسات ترم تموم شد 🎉 (${state.termSessionCount.fa()} از ${planned.fa()})"
                    else -> "جلسه‌ی ${state.termSessionCount.fa()} از ${planned.fa()} · ${remaining.fa()} جلسه مانده"
                },
                style = MaterialTheme.typography.labelLarge, color = Color.White,
                modifier = Modifier.weight(1f).then(if (remaining == null) Modifier.bounceClick(scaleDown = 0.98f, onClick = onEditClass) else Modifier),
            )
            if (state.students.isNotEmpty()) {
                Row(
                    Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.16f)).padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CoPresent, null, tint = Gold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("لکچر ${state.lectureCount.fa()}/${state.students.size.fa()}", style = MaterialTheme.typography.labelMedium, color = Color.White, maxLines = 1, softWrap = false)
                }
            }
        }
        if (planned > 0) {
            Spacer(Modifier.height(6.dp))
            AnimatedBar(state.termSessionCount / planned.toFloat(), Gold, Modifier.fillMaxWidth(), height = 6.dp)
        }
    }
}

@Composable
private fun OpenSessionPanel(session: SessionEntity, state: ClassUiState, onEnd: () -> Unit) {
    val elapsed by produceState(0L, session.id) {
        while (true) { value = (System.currentTimeMillis() - session.startedAt) / 1000; delay(1000) }
    }
    val present = state.students.count { it.attendance == com.zabanyar.app.data.db.AttendanceStatus.PRESENT }
    val late = state.students.count { it.attendance == com.zabanyar.app.data.db.AttendanceStatus.LATE }
    val absent = state.students.count { it.attendance == com.zabanyar.app.data.db.AttendanceStatus.ABSENT }
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.12f)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LiveBadge("جلسه‌ی ${session.number.fa()} در جریان", onDark = true)
            Spacer(Modifier.weight(1f))
            Text(formatDuration(elapsed), style = MaterialTheme.typography.titleLarge, color = Color.White)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "شروع: ${Jalali.time(session.startedAt)} · حاضر ${present.fa()} · تأخیر ${late.fa()} · غایب ${absent.fa()}",
            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.92f)).bounceClick(onClick = onEnd),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Rounded.Stop, null, tint = Navy900)
            Spacer(Modifier.width(6.dp))
            Text("پایان جلسه و ذخیره", style = MaterialTheme.typography.titleSmall, color = Navy900)
        }
    }
}

@Composable
private fun IdlePanel(loading: Boolean, onStart: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.12f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("جلسه‌ای در جریان نیست", style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text("با شروع جلسه، امتیاز و حضور ثبت می‌شود", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
        }
        if (!loading) GradientButton("شروع جلسه", icon = Icons.Rounded.PlayArrow, colors = listOf(GoldDeep, Gold), height = 46.dp, onClick = onStart)
    }
}

@Composable
private fun ListToolbar(state: ClassUiState, onScope: (ScoreScope) -> Unit, onSort: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        if (state.session != null) {
            ScopeToggle(state.scope, onScope, Modifier.weight(1f))
        } else {
            Text("امتیازهای کل ترم", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.width(10.dp))
        Row(
            Modifier.height(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                .bounceClick(haptic = false, onClick = onSort).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (state.sort == SortMode.NAME) Icons.Rounded.SortByAlpha else Icons.Rounded.Leaderboard, null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(if (state.sort == SortMode.NAME) "الفبا" else "امتیاز", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ScopeToggle(scope: ScoreScope, onScope: (ScoreScope) -> Unit, modifier: Modifier) {
    BoxWithConstraints(
        modifier.height(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)).padding(3.dp)
    ) {
        val half = maxWidth / 2
        val x by animateDpAsState(if (scope == ScoreScope.SESSION) 0.dp else half, label = "scope")
        Box(
            Modifier.offset(x = x).width(half).height(34.dp).clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary)))
        )
        Row(Modifier.fillMaxWidth()) {
            listOf(ScoreScope.SESSION to "این جلسه", ScoreScope.TERM to "کل ترم").forEach { (s, label) ->
                Box(
                    Modifier.weight(1f).height(34.dp).clip(CircleShape).bounceClick(haptic = false, scaleDown = 1f) { onScope(s) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = if (s == scope) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** افزودن گروهی شاگردان: هر خط یک نام. */
@Composable
private fun BulkAddDialog(onSubmit: (List<String>) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val names = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن گروهی شاگردان") },
        text = {
            Column {
                Text("هر نام را در یک خط بنویسید.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    text, { text = it }, minLines = 6, maxLines = 10, shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = names.isNotEmpty(), onClick = { onSubmit(names); onDismiss() }) {
                Text(if (names.isEmpty()) "افزودن" else "افزودن ${names.size.fa()} شاگرد")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
    )
}
