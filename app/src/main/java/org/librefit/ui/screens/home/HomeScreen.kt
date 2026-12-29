/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 * Copyright (c) 2024-2026. The LibreFit Contributors
 *
 * LibreFit is subject to additional terms covering author attribution and trademark usage;
 * see the ADDITIONAL_TERMS.md and TRADEMARK_POLICY.md files in the project root.
 */

package org.librefit.ui.screens.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.persistentListOf
import org.koin.androidx.compose.koinViewModel
import org.librefit.R
import org.librefit.enums.InfoMode
import org.librefit.enums.pages.MainScreenPages
import org.librefit.enums.userPreferences.ThemeMode
import org.librefit.ui.components.GetAppNameInAnnotatedBuilder
import org.librefit.ui.components.HeadlineText
import org.librefit.ui.components.LibreFitButton
import org.librefit.ui.components.LibreFitLazyColumn
import org.librefit.ui.components.LibreFitScaffold
import org.librefit.ui.components.dialogs.ConfirmDialog
import org.librefit.ui.components.modalBottomSheets.InfoModalBottomSheet
import org.librefit.ui.models.UiWorkout
import org.librefit.ui.theme.LibreFitTheme
import org.librefit.util.Formatter
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.random.Random

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.HomeScreen(
    onNavigateToInfoWorkout: (Long) -> Unit,
    onNavigateToRequestPermissionScreen: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onNavigateToTutorialScreen: () -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    onCreateRoutine: () -> Unit = {},
    viewModel: HomeScreenViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val showKeepAndroidOpen by viewModel.showKeepAndroidOpen.collectAsStateWithLifecycle()

    val requestPermissionNextTime by viewModel.requestPermissionNextTime.collectAsStateWithLifecycle()

    val routines by viewModel.routines.collectAsStateWithLifecycle()

    val runningWorkout by viewModel.runningWorkout.collectAsStateWithLifecycle()

    val nextRoutine by viewModel.nextRoutine.collectAsStateWithLifecycle()

    val showBeginnerGuide by viewModel.showBeginnerGuide.collectAsStateWithLifecycle()

    val planUpdateAvailable by viewModel.planUpdateAvailable.collectAsStateWithLifecycle()

    val daysSinceLastWorkout by viewModel.daysSinceLastWorkout.collectAsStateWithLifecycle()

    HomeScreenContent(
        nextRoutine = nextRoutine,
        daysSinceLastWorkout = daysSinceLastWorkout,
        showBeginnerGuide = showBeginnerGuide,
        dismissBeginnerGuide = viewModel::dismissBeginnerGuide,
        planUpdateAvailable = planUpdateAvailable,
        updatePlan = viewModel::updatePlan,
        onCreateRoutine = onCreateRoutine,
        onNavigateToInfoWorkout = onNavigateToInfoWorkout,
        onNavigateToTutorialScreen = onNavigateToTutorialScreen,
        runningWorkout = runningWorkout,
        routines = routines,
        animatedVisibilityScope = animatedVisibilityScope,
        deleteRunningWorkout = viewModel::deleteRunningWorkout,
        showKeepAndroidOpen = showKeepAndroidOpen,
        onKeepAndroidOpenCheckboxChange = viewModel::saveKeepOpenAndroidCheckbox,
        moveRoutine = viewModel::moveRoutine,
        navigateToRoutine = { workoutId ->
            val requestPermission = !hasNotificationPermission && requestPermissionNextTime

            if (requestPermission) {
                onNavigateToRequestPermissionScreen(workoutId)
            } else {
                onNavigateToWorkout(workoutId)
            }
        }
    )
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SharedTransitionScope.HomeScreenContent(
    onNavigateToInfoWorkout: (Long) -> Unit,
    onNavigateToTutorialScreen: () -> Unit,
    routines: List<UiWorkout>,
    runningWorkout: UiWorkout?,
    showKeepAndroidOpen: Boolean,
    onKeepAndroidOpenCheckboxChange: (Boolean) -> Unit,
    animatedVisibilityScope: AnimatedVisibilityScope,
    deleteRunningWorkout: () -> Unit,
    moveRoutine: (Int, Int) -> Unit,
    navigateToRoutine: (Long) -> Unit,
    nextRoutine: UiWorkout? = null,
    daysSinceLastWorkout: Long? = null,
    showBeginnerGuide: Boolean = false,
    dismissBeginnerGuide: () -> Unit = {},
    planUpdateAvailable: Boolean = false,
    updatePlan: () -> Unit = {},
    onCreateRoutine: () -> Unit = {}
) {
    val showConfirmDeleteRunningWorkoutDialog = rememberSaveable { mutableStateOf(false) }

    if (showConfirmDeleteRunningWorkoutDialog.value) {
        ConfirmDialog(
            title = stringResource(R.string.discard_running_workout_question),
            text = stringResource(R.string.delete_running_workout_text),
            confirmText = stringResource(R.string.discard_dialog),
            onConfirm = {
                deleteRunningWorkout()
                showConfirmDeleteRunningWorkoutDialog.value = false
            },
            onDismiss = {
                showConfirmDeleteRunningWorkoutDialog.value = false
            }
        )
    }

    val showModalBottomSheet = rememberSaveable {
        mutableStateOf(false) // AbraFit: no promo sheet over Home
    }

    if(showModalBottomSheet.value) {
        InfoModalBottomSheet(
            infoMode = InfoMode.KEEP_ANDROID_OPEN,
            keepAndroidCheckboxCheck = !showKeepAndroidOpen,
            onKeepAndroidOpenCheckboxChange = onKeepAndroidOpenCheckboxChange
        ) {
            showModalBottomSheet.value = false
        }
    }

    // It is triggered when there's an unsaved, running workout but user taps a routine
    val routineIdToStart = remember { mutableStateOf<Long?>(null) }

    routineIdToStart.value?.let {
        ConfirmDialog(
            title = stringResource(R.string.discard_running_workout_question),
            text = stringResource(R.string.discard_running_workout_and_select_routine_text),
            confirmText = stringResource(R.string.discard_dialog),
            onConfirm = {
                deleteRunningWorkout()
                navigateToRoutine(it)
                routineIdToStart.value = null
            },
            onDismiss = {
                routineIdToStart.value = null
            }
        )
    }

    val lazyListState = rememberLazyListState()
    val hapticFeedback = LocalHapticFeedback.current
    var isReorderingEnabled by rememberSaveable { mutableStateOf(false) }

    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        // Get the actual Workout IDs from the Reorderable keys
        val fromId = from.key as? Long ?: return@rememberReorderableLazyListState
        val toId = to.key as? Long ?: return@rememberReorderableLazyListState

        // Find their real indices in domain list
        val fromListIndex = routines.indexOfFirst { it.id == fromId }
        val toListIndex = routines.indexOfFirst { it.id == toId }

        if (fromListIndex != -1 && toListIndex != -1) {
            moveRoutine(fromListIndex, toListIndex)
            hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        }
    }

    LibreFitLazyColumn(lazyListState = lazyListState) {
        if (showBeginnerGuide) {
            item(key = "abrafit_beginner_guide") {
                org.librefit.abrafit.BeginnerGuideCard(onDismiss = dismissBeginnerGuide)
            }
        }

        val today = runningWorkout ?: nextRoutine
        if (today != null) {
            item(key = "abrafit_today") {
                org.librefit.abrafit.TodayCard(
                    routineTitle = today.title,
                    daysSinceLastWorkout = daysSinceLastWorkout,
                    minutesDone = runningWorkout?.let { it.timeElapsed / 60 },
                    onStart = { navigateToRoutine(today.id) },
                    onDiscard = { showConfirmDeleteRunningWorkoutDialog.value = true }
                )
            }
        }

        if (planUpdateAvailable && runningWorkout == null) {
            item(key = "abrafit_plan_update") {
                org.librefit.abrafit.PlanUpdateCard(onAccept = updatePlan)
            }
        }

        item {
            HeadlineText(stringResource(id = R.string.your_routines))
        }

        if (routines.isEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.start_creating_routine),
                        textAlign = TextAlign.Center
                    )
                    IconButton(
                        onClick = onNavigateToTutorialScreen
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_help),
                            contentDescription = stringResource(R.string.help)
                        )
                    }
                }
            }
        }

        itemsIndexed(routines, key = { _, e -> e.id }) { _, routine ->
            ReorderableItem(reorderableLazyListState, key = routine.id) { isDragging ->
                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else 0.dp,
                    label = "drag_elevation"
                )
                val interactionSource = remember { MutableInteractionSource() }

                ElevatedCard(
                    onClick = { if (!isReorderingEnabled) onNavigateToInfoWorkout(routine.id) },
                    interactionSource = interactionSource,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier
                        .animateItem()
                        .sharedBounds(
                            sharedContentState = rememberSharedContentState(routine.id),
                            animatedVisibilityScope = animatedVisibilityScope
                        )
                        .shadow(
                            elevation = elevation,
                            shape = MaterialTheme.shapes.extraLarge
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = routine.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .weight(1f)
                                    .sharedElement(
                                        sharedContentState = rememberSharedContentState(
                                            routine.id.toString() + routine.title
                                        ),
                                        animatedVisibilityScope = animatedVisibilityScope
                                    )
                            )
                            if (!isReorderingEnabled) {
                                IconButton(
                                    onClick = {
                                        if (runningWorkout != null) routineIdToStart.value = routine.id
                                        else navigateToRoutine(routine.id)
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_play_arrow),
                                        contentDescription = stringResource(R.string.start_routine),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            AnimatedContent(
                                targetState = isReorderingEnabled,
                                label = "DragHandleTransition"
                            ) { isReordering ->
                                if (isReordering) {
                                    IconButton(
                                        modifier = Modifier.draggableHandle(
                                            interactionSource = interactionSource,
                                            onDragStarted = {
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.GestureThresholdActivate
                                                )
                                            },
                                            onDragStopped = {
                                                isReorderingEnabled = false
                                                hapticFeedback.performHapticFeedback(
                                                    HapticFeedbackType.GestureEnd
                                                )
                                            }
                                        ),
                                        onClick = {}
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = stringResource(R.string.reorder)
                                        )
                                    }
                                } else {
                                    var showMenu by remember { mutableStateOf(false) }

                                    IconButton(
                                        onClick = { showMenu = true }
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_more_options),
                                            contentDescription = stringResource(R.string.more_options)
                                        )
                                    }
                                    DropdownMenuPopup(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        DropdownMenuGroup(
                                            shapes = MenuDefaults.groupShape(0, 1)
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.info)) },
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.ic_info),
                                                        stringResource(R.string.info)
                                                    )
                                                },
                                                onClick = {
                                                    onNavigateToInfoWorkout(routine.id)
                                                    showMenu = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.reorder)) },
                                                leadingIcon = {
                                                    Icon(
                                                        painterResource(R.drawable.ic_reorder),
                                                        stringResource(R.string.reorder)
                                                    )
                                                },
                                                onClick = {
                                                    isReorderingEnabled = true
                                                    showMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "abrafit_more") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                androidx.compose.material3.TextButton(onClick = onCreateRoutine) {
                    Text(stringResource(R.string.create_routine), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (runningWorkout == null) {
                    androidx.compose.material3.TextButton(onClick = { navigateToRoutine(0) }) {
                        Text(stringResource(R.string.start_empty_workout), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Preview(device = "id:medium_phone", locale = "en")
@Composable
fun HomeScreenPreview() {
    val pagerState = rememberPagerState(
        initialPage = MainScreenPages.HOME.ordinal,
        pageCount = { MainScreenPages.entries.size }
    )

    val runningWorkout = remember { mutableStateOf<UiWorkout?>(UiWorkout(timeElapsed = 1000)) }

    LibreFitTheme(dynamicColor = false, themeMode = ThemeMode.DARK) {

        LibreFitScaffold(
            title = buildAnnotatedString {
                GetAppNameInAnnotatedBuilder(MaterialTheme.typography.titleLargeEmphasized)
            },
            actions = persistentListOf({ }, { }, { }),
            actionsIcons = persistentListOf(
                painterResource(R.drawable.ic_favorite),
                painterResource(R.drawable.ic_info),
                painterResource(R.drawable.ic_settings)
            ),
            actionsElevated = persistentListOf(true, false, false),
            fabAction = {},
            fabIcon = painterResource(R.drawable.ic_add),
            fabText = stringResource(R.string.create_routine),
            bottomBar = {
                ShortNavigationBar {
                    MainScreenPages.entries.forEach { page ->
                        ShortNavigationBarItem(
                            selected = pagerState.currentPage == page.ordinal,
                            onClick = { },
                            icon = {
                                Icon(
                                    painter = painterResource(
                                        id = when (page) {
                                            MainScreenPages.LIBRARY -> R.drawable.ic_library
                                            MainScreenPages.HOME -> R.drawable.ic_home
                                            MainScreenPages.PROFILE -> R.drawable.ic_person
                                        }
                                    ),
                                    contentDescription = stringResource(
                                        id = when (page) {
                                            MainScreenPages.LIBRARY -> R.string.library
                                            MainScreenPages.HOME -> R.string.home
                                            MainScreenPages.PROFILE -> R.string.profile
                                        }
                                    )
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(
                                        id = when (page) {
                                            MainScreenPages.LIBRARY -> R.string.library
                                            MainScreenPages.HOME -> R.string.home
                                            MainScreenPages.PROFILE -> R.string.profile
                                        }
                                    )
                                )
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            HorizontalPager(
                state = rememberPagerState { 0 },
                contentPadding = innerPadding
            ) {
                SharedTransitionLayout {
                    AnimatedVisibility(visible = true) {
                        HomeScreenContent(
                            onNavigateToInfoWorkout = {},
                            onNavigateToTutorialScreen = {},
                            runningWorkout = runningWorkout.value,
                            showKeepAndroidOpen = false,
                            onKeepAndroidOpenCheckboxChange = {},
                            routines = listOf(
                                UiWorkout(
                                    id = Random.nextLong(),
                                    title = "\uD83C\uDFCB Upper body"
                                ),
                                UiWorkout(
                                    id = Random.nextLong(),
                                    title = "\uD83D\uDD31 Lower body"
                                ),
                                UiWorkout(
                                    id = Random.nextLong(),
                                    title = "\uD83C\uDFC3 Tempo run"
                                )
                            ),
                            navigateToRoutine = {},
                            deleteRunningWorkout = { runningWorkout.value = null },
                            moveRoutine = { _, _ -> },
                            animatedVisibilityScope = this
                        )
                    }
                }
            }
        }
    }
}
