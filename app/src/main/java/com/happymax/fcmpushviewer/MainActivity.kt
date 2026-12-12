package com.happymax.fcmpushviewer

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity.MODE_PRIVATE
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.happymax.fcmpushviewer.ui.theme.FCMPushViewerTheme
import kotlinx.serialization.Serializable
import androidx.compose.ui.graphics.Color
import android.net.Uri
import android.provider.Settings
import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.material3.Surface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import java.util.Locale.getDefault

@Serializable
object Main

@Serializable
object Search

@Serializable
object Help

@Serializable
data class HelpDetail(val topicId: String)

@Serializable
data class AppDetail(val packageName: String)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FCMPushViewerTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    NavBase()
                }
            }
        }
    }

    private fun calculateSpanCount(): Int {
        val displayMetrics = resources.displayMetrics
        val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density
        val columnWidthDp = 400 // 每列的宽度（dp）

        return (screenWidthDp / columnWidthDp).toInt().coerceAtLeast(1)
    }

}

@Composable
fun NavBase(){
    val navController = rememberNavController()
    val context = LocalContext.current
    NavHost(
        navController = navController,
        startDestination = Main,
        // Material 3 预见式返回与页面切换动画（Navigation Compose 2.8+ 自动在 Android 14+ 跟随手势进度，低版本平滑降级）
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(320),
            ) + fadeIn(animationSpec = tween(240))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(320),
                targetOffset = { it / 4 },
            ) + fadeOut(animationSpec = tween(200))
        },
        popEnterTransition = {
            scaleIn(
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(300),
            ) + fadeIn(animationSpec = tween(260))
        },
        popExitTransition = {
            scaleOut(
                targetScale = 0.90f,
                transformOrigin = TransformOrigin(0.5f, 0.5f),
                animationSpec = tween(300),
            ) + fadeOut(animationSpec = tween(250))
        },
    ) {
        composable<Main> { backStackEntry ->
            // 获取 Parent 路由或当前导航图的 ViewModel
            val viewModel: AppListViewModel = viewModel(viewModelStoreOwner = backStackEntry)

            AdaptiveMainScreen(
                viewModel = viewModel,
                onNavigateToDetail = { packageName ->
                    navController.navigate(route = AppDetail(packageName))
                },
                onFloatButtonClick = {
                    val intent = Intent(context, FCMActivity::class.java)
                    context.startActivity(intent)
                },
                onSearchClick = { navController.navigate(route = Search) },
                onHelpItemClick = { navController.navigate(route = Help) },
            )
        }

        composable<Search> { backStackEntry ->
            // 同样获取刚才那个页面的 ViewModel (取决于你的导航层级)
            // 或者通过 parentEntry 共享：
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Main)
            }
            val viewModel: AppListViewModel = viewModel(viewModelStoreOwner = parentEntry)
            SearchPage(onItemClick = { packageName ->
                viewModel.selectPackage(packageName)
                navController.navigate(route = AppDetail(packageName))
            },
                { navController.popBackStack() },
                viewModel) }

        composable<AppDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<AppDetail>()
            val parentEntry = remember(backStackEntry) {
                navController.getBackStackEntry(Main)
            }
            val viewModel: AppListViewModel = viewModel(viewModelStoreOwner = parentEntry)
            val appList by viewModel.appList.collectAsStateWithLifecycle()
            val appInfo = remember(appList, route.packageName) {
                appList.find { it.packageName == route.packageName }
            }
            AppDetailScreen(
                packageName = route.packageName,
                initialAppInfo = appInfo,
                onBackBtnPressed = { navController.popBackStack() },
            )
        }

        composable<Help> {
            HelpPage(
                onBackBtnPressed = { navController.popBackStack() },
                onTopicClick = { topic ->
                    navController.navigate(route = HelpDetail(topic.id))
                },
            )
        }

        composable<HelpDetail> { backStackEntry ->
            val route = backStackEntry.toRoute<HelpDetail>()
            HelpDetailPage(
                topicId = route.topicId,
                onBackBtnPressed = { navController.popBackStack() },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleSearchBar(
    source: List<AppInfo>,
    onItemClick: (String) -> Unit ={} ,
    onBackBtnPressed: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Controls expansion state of the search bar
    var expanded by rememberSaveable { mutableStateOf(true) }
    // Manage query state
    var query by rememberSaveable { mutableStateOf("") }

    // Filter items based on query
    val resultList by remember {
        derivedStateOf {
            source.filter {
                it.appName.lowercase(getDefault()).contains(query.trim().lowercase(getDefault()))
                        || it.packageName.lowercase(getDefault()).contains(query.trim().lowercase(getDefault()))
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .semantics { isTraversalGroup = true }
    ) {
        SearchBar(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .semantics { traversalIndex = 0f },
            inputField = {
                SearchBarDefaults.InputField(
                    query = query,
                    onQueryChange = {
                        query = it
                        Log.d("SimpleSearchBar", query)
                    },
                    onSearch = {
                        // expanded = false
                    },
                    expanded = expanded,
                    onExpandedChange = { isExpanded ->
                        val wasExpanded = expanded
                        expanded = isExpanded
                        if (wasExpanded && !isExpanded) {
                            onBackBtnPressed()
                        }
                    },
                    placeholder = { Text(stringResource(R.string.toolbar_search)) },
                    leadingIcon =  { IconButton(onClick = { onBackBtnPressed() }) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.toolbar_back))
                    }},
                    trailingIcon = { IconButton(onClick = {
                        query = ""
                    }) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(id = R.string.toolbar_exitSearch)) }
                    },
                )
            },
            expanded = expanded,
            onExpandedChange = { isExpanded ->
                val wasExpanded = expanded
                expanded = isExpanded
                if (wasExpanded && !isExpanded) {
                    onBackBtnPressed()
                }
            },
        ) {
            // Show search results in a lazy grid with alphabetical fast scrollbar
            val searchGridState = rememberLazyGridState()
            Box(modifier = Modifier.fillMaxSize()) {
                LazyVerticalGrid(
                    state = searchGridState,
                    columns = GridCells.Adaptive(minSize = 360.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = resultList,
                        key = { it.packageName },
                    ) { item ->
                        ShowAppInfo(
                            appInfo = item,
                            onClick = { appInfo -> onItemClick(appInfo.packageName) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                AlphabetFastScrollbar(
                    items = resultList,
                    gridState = searchGridState,
                    modifier = Modifier.align(Alignment.CenterEnd),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun AppListScreen(
    onItemClick: (String) -> Unit = {},
    onFloatButtonClick: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    onHelpItemClick: () -> Unit = {},
    viewModel: AppListViewModel = viewModel(),
    selectedPackageName: String? = null,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())
    val context = LocalContext.current
    val sharedPreferences = context.getSharedPreferences("settings", MODE_PRIVATE)
    var showSystemApp by rememberSaveable { mutableStateOf(!sharedPreferences.getBoolean("HideSystemApp", false)) }
    var showNotSupportedApp by rememberSaveable { mutableStateOf(sharedPreferences.getBoolean("ShowNotSupportedApp", false)) }
    var menuExpanded by remember { mutableStateOf(false) }
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val fullAppList: List<AppInfo> by viewModel.appList.collectAsStateWithLifecycle()
    val appList = remember(fullAppList, showSystemApp, showNotSupportedApp) {
        fullAppList.filter {
            (!it.systemApp || (it.systemApp && showSystemApp)) &&
                (it.supportFCM || it.supportFCM != showNotSupportedApp)
        }
    }
    val gridState = rememberLazyGridState()
    val pullToRefreshState = rememberPullToRefreshState()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(id = R.string.app_name))
                        Spacer(modifier = Modifier.width(8.dp))
                        // 数量显示：例如 " (120)"
                        Text(
                            text = "(${appList.size})",
                            style = MaterialTheme.typography.titleMedium, // 数量可以用稍小的字体
                            color = MaterialTheme.colorScheme.onSurfaceVariant // 使用副文本颜色
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer // 滚动后也不变色
                ),
                actions = {
                    IconButton(onClick = { onSearchClick() }) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(id = R.string.toolbar_search))
                    }

                    //more button
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.toolbar_more))
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = stringResource(id = R.string.toolbar_showSystemApp))

                                Checkbox(
                                    checked = showSystemApp,
                                    onCheckedChange = {
                                        showSystemApp = it
                                        val editor = sharedPreferences.edit()
                                        editor.putBoolean("HideSystemApp", !showSystemApp)
                                        editor.apply()
                                    })
                            }
                        }, onClick = {
                            showSystemApp = !showSystemApp
                            val editor = sharedPreferences.edit()
                            editor.putBoolean("HideSystemApp", !showSystemApp)
                            editor.apply()
                        })
                        DropdownMenuItem(text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = stringResource(id = R.string.toolbar_showUnsupportApp))

                                Checkbox(
                                    checked = showNotSupportedApp,
                                    onCheckedChange = {
                                        showNotSupportedApp = it
                                        val editor = sharedPreferences.edit()
                                        editor.putBoolean("ShowNotSupportedApp", showNotSupportedApp)
                                        editor.apply()
                                    })
                            }
                        }, onClick = {
                            showNotSupportedApp = !showNotSupportedApp
                            val editor = sharedPreferences.edit()
                            editor.putBoolean("ShowNotSupportedApp", showNotSupportedApp)
                            editor.apply()
                        })
                        DropdownMenuItem(text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = stringResource(id = R.string.toolbar_help))
                            }
                        }, onClick = {
                            menuExpanded = false
                            onHelpItemClick()
                        })
                    }
                },
                scrollBehavior = scrollBehavior)
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                onFloatButtonClick()
            })
            {
                Icon(painterResource(R.drawable.baseline_cloud_sync), contentDescription = stringResource(R.string.toolbar_openGcmDiagnostics))
            }
        }
    ) { innerPadding ->

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                viewModel.loadData()
            },
            state = pullToRefreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullToRefreshState,
                    isRefreshing = isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding) // 确保内容避开 TopAppBar 和 BottomBar
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                MaterialYouRefreshBar(visible = isRefreshing && fullAppList.isNotEmpty())

                AnimatedContent(
                    targetState = isRefreshing && fullAppList.isEmpty(),
                    transitionSpec = {
                        fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                    },
                    label = "appListLoadingTransition",
                    modifier = Modifier.fillMaxSize(),
                ) { showSkeleton ->
                    if (showSkeleton) {
                        MaterialYouAppListLoadingSkeleton()
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Adaptive(minSize = 360.dp),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(
                                    items = appList,
                                    key = { it.packageName },
                                ) { item ->
                                    ShowAppInfo(
                                        appInfo = item,
                                        selected = item.packageName == selectedPackageName,
                                        onClick = { clicked ->
                                            onItemClick(clicked.packageName)
                                        },
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = tween(220),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                            fadeOutSpec = tween(160),
                                        ),
                                    )
                                }
                            }

                            AlphabetFastScrollbar(
                                items = appList,
                                gridState = gridState,
                                modifier = Modifier.align(Alignment.CenterEnd),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShowAppInfo(
    appInfo: AppInfo,
    onClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        animationSpec = tween(200),
        label = "appCardContainerColor",
    )
    val border = if (selected) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
    } else {
        null
    }

    // 使用 Card 或 Surface 来自动处理圆角和深色模式背景
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(6.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick(appInfo) }, // 左右外边距
        shape = RoundedCornerShape(24.dp), // 设置较大的圆角
        border = border,
        colors = CardDefaults.cardColors(
            // 关键：容器颜色会自动随系统深/浅色模式切换
            containerColor = containerColor
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp) // 如果不需要阴影可以设为0
    ){
        Row(modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp)
            , horizontalArrangement = Arrangement.SpaceBetween){
            Box(modifier=Modifier.weight(1f)){
                Row {
                    if(appInfo.icon != null)
                        Image(bitmap = appInfo.icon.asImageBitmap(), contentDescription = appInfo.appName,
                            modifier = Modifier
                                .width(60.dp)
                                .height(60.dp)
                                .padding(10.dp)
                                .alpha(if (appInfo.isDisabled) 0.55f else 1f))
                    Column(modifier = Modifier
                        .align(Alignment.CenterVertically)) {
                        Row(verticalAlignment = Alignment.CenterVertically){
                            Text(
                                text = appInfo.appName,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (appInfo.isDisabled) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_app_disabled_24),
                                    contentDescription = stringResource(R.string.app_status_disabled),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(
                                        start = 4.dp,
                                        top = 4.dp,
                                        end = if (appInfo.supportFCM) 2.dp else 10.dp,
                                        bottom = 4.dp,
                                    ),
                                )
                            }
                            if(appInfo.supportFCM)
                                Icon(painterResource(R.drawable.cloud_done_24px),
                                    contentDescription = stringResource(R.string.shortcut_shortlabel_GcmDiagnostics),
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    modifier=Modifier.padding(4.dp, 4.dp, 10.dp, 4.dp))
                        }

                        Text(
                            text = appInfo.packageName,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }

                }
            }
        }
    }
}

fun drawableToBitmap(drawable: Drawable): Bitmap {
    if (drawable is BitmapDrawable) {
        return drawable.bitmap
    }

    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1
    val bitmap = Bitmap.createBitmap(
        width,
        height,
        Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchPage(onItemClick: (String) -> Unit ={} , onBackBtnPressed: () -> Unit ={} ,viewModel: AppListViewModel = viewModel()){
    val fullAppList: List<AppInfo> by viewModel.appList.collectAsStateWithLifecycle()

    SimpleSearchBar(fullAppList, onItemClick, onBackBtnPressed)

}

@Preview
@Composable
fun HelpPagePreview() {
    MaterialTheme{
        HelpPage()
    }
}

@Preview
@Composable
fun AppListPreview() {
    MaterialTheme{
        AppListScreen()
    }
}
