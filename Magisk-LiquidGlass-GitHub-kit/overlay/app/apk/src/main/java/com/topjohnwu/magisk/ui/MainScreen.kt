package com.topjohnwu.magisk.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventDispatcherOwner
import androidx.navigationevent.compose.rememberNavigationEventState
import com.topjohnwu.magisk.R
import com.topjohnwu.magisk.arch.VMFactory
import com.topjohnwu.magisk.core.Info
import com.topjohnwu.magisk.core.model.module.LocalModule
import com.topjohnwu.magisk.ui.component.GlassBarGap
import com.topjohnwu.magisk.ui.component.GlassBarHeight
import com.topjohnwu.magisk.ui.component.LocalGlassBarPadding
import com.topjohnwu.magisk.ui.component.glass
import com.topjohnwu.magisk.ui.home.HomeScreen
import com.topjohnwu.magisk.ui.home.HomeViewModel
import com.topjohnwu.magisk.ui.install.InstallViewModel
import com.topjohnwu.magisk.ui.log.LogScreen
import com.topjohnwu.magisk.ui.log.LogViewModel
import com.topjohnwu.magisk.ui.module.ModuleScreen
import com.topjohnwu.magisk.ui.module.ModuleViewModel
import com.topjohnwu.magisk.ui.navigation.CollectNavEvents
import com.topjohnwu.magisk.ui.navigation.LocalNavigator
import com.topjohnwu.magisk.ui.navigation.Route
import com.topjohnwu.magisk.ui.settings.SettingsScreen
import com.topjohnwu.magisk.ui.settings.SettingsViewModel
import com.topjohnwu.magisk.ui.superuser.SuperuserScreen
import com.topjohnwu.magisk.ui.superuser.SuperuserViewModel
import kotlinx.coroutines.launch
import com.topjohnwu.magisk.core.R as CoreR

enum class Tab(val titleRes: Int, val iconRes: Int) {
    MODULES(CoreR.string.modules, R.drawable.ic_module),
    SUPERUSER(CoreR.string.superuser, CoreR.drawable.ic_superuser),
    HOME(CoreR.string.section_home, R.drawable.ic_home),
    LOG(CoreR.string.logs, R.drawable.ic_bug),
    SETTINGS(CoreR.string.settings, R.drawable.ic_settings);
}

@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    initialTab: Int = Tab.HOME.ordinal,
    requestedTab: Int? = null,
    onTabRequestHandled: () -> Unit = {},
    superuserViewModel: SuperuserViewModel? = null,
) {
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val visibleTabs = remember {
        Tab.entries.filter { tab ->
            when (tab) {
                Tab.SUPERUSER -> Info.showSuperUser
                Tab.MODULES -> Info.env.isActive && LocalModule.loaded()
                else -> true
            }
        }
    }
    val initialPage = visibleTabs.indexOf(Tab.entries[initialTab]).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { visibleTabs.size })

    // Show a tab requested while the app is already running, e.g. by the system settings
    val currentOnTabRequestHandled by rememberUpdatedState(onTabRequestHandled)
    LaunchedEffect(requestedTab) {
        if (requestedTab == null) return@LaunchedEffect
        val page = visibleTabs.indexOf(Tab.entries[requestedTab])
        if (page >= 0) pagerState.scrollToPage(page)
        currentOnTabRequestHandled()
    }
    val moduleContentFocusRequester = remember { FocusRequester() }
    val superuserContentFocusRequester = remember { FocusRequester() }
    var moduleFabAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var superuserFabAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val isModulesTab = visibleTabs.getOrNull(pagerState.currentPage) == Tab.MODULES
    val isSuperuserTab = visibleTabs.getOrNull(pagerState.currentPage) == Tab.SUPERUSER

    val homePageIndex = remember(visibleTabs) { visibleTabs.indexOf(Tab.HOME).coerceAtLeast(0) }
    val isNotAtHome = pagerState.currentPage != homePageIndex && navigator.current() == Route.Main
    val tabBackState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = tabBackState,
        isBackEnabled = isNotAtHome,
        onBackCompleted = {
            scope.launch {
                pagerState.animateScrollToPage(homePageIndex)
            }
        }
    )

    val showFab = (isModulesTab && moduleFabAction != null) || (isSuperuserTab && superuserFabAction != null)

    Box(modifier = modifier.fillMaxSize()) {
        // Pages scroll underneath the floating glass bar
        CompositionLocalProvider(LocalGlassBarPadding provides GlassBarHeight + GlassBarGap * 2) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 0,
            ) { page ->
                val isCurrentPage = pagerState.currentPage == page
                val childOwner = rememberNavigationEventDispatcherOwner(enabled = isCurrentPage)
                CompositionLocalProvider(
                    LocalNavigationEventDispatcherOwner provides childOwner,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusGroup()
                    ) {
                        when (visibleTabs[page]) {
                            Tab.HOME -> {
                                val vm: HomeViewModel = viewModel(factory = VMFactory)
                                val installVm: InstallViewModel = viewModel(factory = VMFactory)
                                LaunchedEffect(isCurrentPage) {
                                    if (isCurrentPage) vm.startLoading()
                                }
                                CollectNavEvents(vm, navigator)
                                CollectNavEvents(installVm, navigator)
                                HomeScreen(vm, installVm)
                            }
                            Tab.SUPERUSER -> {
                                val activity = LocalActivity.current as? ComponentActivity
                                val vm: SuperuserViewModel = superuserViewModel
                                    ?: if (activity != null) {
                                        viewModel(viewModelStoreOwner = activity, factory = VMFactory)
                                    } else {
                                        viewModel(factory = VMFactory)
                                    }
                                LaunchedEffect(isCurrentPage) {
                                    if (isCurrentPage) vm.startLoading()
                                }
                                CollectNavEvents(vm, navigator)
                                SuperuserScreen(
                                    viewModel = vm,
                                    onRegisterFab = { superuserFabAction = it },
                                    isFabAtBottom = true,
                                    contentFocusRequester = superuserContentFocusRequester,
                                )
                            }
                            Tab.LOG -> {
                                val vm: LogViewModel = viewModel(factory = VMFactory)
                                LaunchedEffect(isCurrentPage) {
                                    if (isCurrentPage) vm.startLoading()
                                }
                                LogScreen(vm)
                            }
                            Tab.MODULES -> {
                                val vm: ModuleViewModel = viewModel(factory = VMFactory)
                                LaunchedEffect(isCurrentPage) {
                                    if (isCurrentPage) vm.startLoading()
                                }
                                CollectNavEvents(vm, navigator)
                                ModuleScreen(
                                    viewModel = vm,
                                    onRegisterFab = { moduleFabAction = it },
                                    isFabAtBottom = true,
                                    contentFocusRequester = moduleContentFocusRequester,
                                )
                            }
                            Tab.SETTINGS -> {
                                val vm: SettingsViewModel = viewModel(factory = VMFactory)
                                CollectNavEvents(vm, navigator)
                                SettingsScreen(vm)
                            }
                        }
                    }
                }
            }
        }

        // Floating Liquid Glass tab bar + round glass "+" button
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = GlassBarGap)
                .widthIn(max = 620.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassTabBar(
                tabs = visibleTabs,
                selectedIndex = pagerState.currentPage,
                onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
                modifier = Modifier.weight(1f),
            )
            AnimatedVisibility(
                visible = showFab,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                Row {
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(GlassBarHeight)
                            .glass(CircleShape, strong = true)
                            .clip(CircleShape)
                            .selectable(
                                selected = false,
                                role = Role.Button,
                                onClick = {
                                    if (isModulesTab) moduleFabAction?.invoke()
                                    else if (isSuperuserTab) superuserFabAction?.invoke()
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = stringResource(
                                if (isModulesTab) CoreR.string.module_action_install_external
                                else CoreR.string.superuser_grant
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassTabBar(
    tabs: List<Tab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val barShape = RoundedCornerShape(percent = 50)
    BoxWithConstraints(
        modifier = modifier
            .height(GlassBarHeight)
            .glass(barShape)
            .padding(5.dp)
    ) {
        val itemWidth = maxWidth / tabs.size.coerceAtLeast(1)
        // The sliding glass "lens" behind the selected tab
        val lensOffset by animateDpAsState(
            targetValue = itemWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "lens",
        )
        Box(
            modifier = Modifier
                .offset(x = lensOffset)
                .width(itemWidth)
                .fillMaxHeight()
                .glass(barShape, strong = true)
        )
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, tab ->
                val selected = index == selectedIndex
                val color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(barShape)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(index) },
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(tab.iconRes),
                        // The label below already names the tab
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(if (selected) 25.dp else 23.dp),
                    )
                    Text(
                        text = stringResource(tab.titleRes),
                        color = color,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }
    }
}
