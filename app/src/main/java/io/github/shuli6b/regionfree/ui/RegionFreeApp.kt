package io.github.shuli6b.regionfree.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SimCard
import androidx.compose.material.icons.rounded.SimCardAlert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VpnKeyOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shuli6b.regionfree.BuildConfig
import io.github.shuli6b.regionfree.data.ModuleConfig
import io.github.shuli6b.regionfree.data.RegionConfig
import io.github.shuli6b.regionfree.ui.components.ActionPreferenceRow
import io.github.shuli6b.regionfree.ui.components.GroupDivider
import io.github.shuli6b.regionfree.ui.components.IsoMonogramBadge
import io.github.shuli6b.regionfree.ui.components.PreferenceGroup
import io.github.shuli6b.regionfree.ui.components.QuickActionTile
import io.github.shuli6b.regionfree.ui.components.RegionPickerSheet
import io.github.shuli6b.regionfree.ui.components.SwitchPreferenceRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val REPO_URL = "https://github.com/shuli6b/RegionFree"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegionFreeApp(state: PrefsState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showRegionSheet by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showCloneGuideDialog by remember { mutableStateOf(false) }
    var detectedApps by remember { mutableStateOf<List<DetectedApp>>(emptyList()) }

    LaunchedEffect(Unit) {
        detectedApps = withContext(Dispatchers.IO) {
            PrefsState.scanDetectedApps(context)
        }
    }

    fun showTip(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pageTitles = listOf("RegionFree", "伪装设置", "海外应用")

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        text = pageTitles[selectedTab],
                        fontWeight = FontWeight.SemiBold
                    )
                },
                actions = {
                    if (selectedTab == 0) {
                        TextButton(onClick = { openLSPosed(context, ::showTip) }) {
                            Text("LSPosed")
                        }
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 2.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            if (selectedTab == 0) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard,
                            contentDescription = "概览"
                        )
                    },
                    label = { Text("概览") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            if (selectedTab == 1) Icons.Rounded.Tune else Icons.Outlined.Tune,
                            contentDescription = "伪装"
                        )
                    },
                    label = { Text("伪装") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            if (selectedTab == 2) Icons.Rounded.Apps else Icons.Outlined.Apps,
                            contentDescription = "应用"
                        )
                    },
                    label = { Text("应用") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
            ) {
                when (selectedTab) {
                    0 -> OverviewTab(
                        state = state,
                        onOpenRegionSheet = { showRegionSheet = true },
                        onSelectQuickRegion = { idx ->
                            state.setRegion(idx)
                            val r = RegionConfig.getSafe(idx)
                            showTip("已切换至 ${r.displayName}，重启目标应用生效")
                        },
                        onSelectMode = { mode ->
                            state.setMode(mode)
                            showTip(
                                if (mode == ModuleConfig.SIM_MODE_HIDE_SIM)
                                    "已切为纯 Wi-Fi 无卡，重启目标应用生效"
                                else
                                    "已切为海外单卡，重启目标应用生效"
                            )
                        },
                        onTriggerCacheClean = {
                            state.triggerCacheClean()
                            showTip("已标记清理，目标应用下次启动前自动清除旧地区缓存")
                        },
                        onOpenLSPosed = { openLSPosed(context, ::showTip) }
                    )

                    1 -> SpoofSettingsTab(
                        state = state,
                        onToggle = { key, title, value ->
                            state.setBool(key, value)
                            showTip("$title：${if (value) "已开启" else "已关闭"}")
                        },
                        onSelectTheme = { mode -> state.updateTheme(mode) },
                        onRequestReset = { showResetDialog = true }
                    )

                    2 -> AppsTab(
                        state = state,
                        detectedApps = detectedApps,
                        onRequestAllScope = {
                            state.requestScopeBatch(detectedApps.map { it.packageName }, ::showTip)
                        },
                        onToggleAppScope = { pkg, enable ->
                            state.toggleAppScope(pkg, enable, ::showTip)
                        },
                        onLaunch = { pkg, label -> launchApp(context, pkg, label, ::showTip) },
                        onAppInfo = { pkg -> openAppInfo(context, pkg) },
                        onOpenLSPosed = { openLSPosed(context, ::showTip) },
                        onOpenCloneGuide = { showCloneGuideDialog = true },
                        onOpenRepo = { openUrl(context, REPO_URL) }
                    )
                }
            }
        }
    }

    if (showRegionSheet) {
        RegionPickerSheet(
            selectedIndex = state.regionIndex,
            onSelect = { idx ->
                state.setRegion(idx)
                val r = RegionConfig.getSafe(idx)
                showTip("已切换至 ${r.displayName}，重启目标应用生效")
            },
            onDismiss = { showRegionSheet = false }
        )
    }

    if (showCloneGuideDialog) {
        AlertDialog(
            onDismissRequest = { showCloneGuideDialog = false },
            title = { Text("应用分身配置说明") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "1. 系统应用分身与双开\nLSPosed 按用户空间隔离生效，仅在主空间勾选对分身无效。需先将本模块也双开或安装至分身空间，再切换到 LSPosed 对应分身标签页启用模块并勾选分身应用；主空间与分身可独立设置不同地区。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "2. 分身网络代理\n常规 VPN 默认仅代理主空间流量，分身应用需同时在分身中开启代理，或使用支持多用户的透明代理模块。",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "3. 第三方沙盒多开\n若使用第三方多开软件，请在 LSPosed 中直接勾选该多开容器应用并重启。",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCloneGuideDialog = false }) {
                    Text("知道了")
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("恢复默认配置") },
            text = { Text("将重置为美国 T-Mobile 与海外单卡，并开启默认防护项。") },
            confirmButton = {
                TextButton(onClick = {
                    state.resetDefaults()
                    showResetDialog = false
                    showTip("已恢复默认配置")
                }) {
                    Text("恢复")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

// ==================== Tab 1: 概览 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverviewTab(
    state: PrefsState,
    onOpenRegionSheet: () -> Unit,
    onSelectQuickRegion: (Int) -> Unit,
    onSelectMode: (Int) -> Unit,
    onTriggerCacheClean: () -> Unit,
    onOpenLSPosed: () -> Unit
) {
    val region = state.currentRegion()
    val hideSim = state.simSpoofMode == ModuleConfig.SIM_MODE_HIDE_SIM

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val active = state.isActivated && state.spoofEnabled
            val containerColor = when {
                !state.isActivated -> MaterialTheme.colorScheme.errorContainer
                active -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val contentColor = when {
                !state.isActivated -> MaterialTheme.colorScheme.onErrorContainer
                active -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSurface
            }

            Surface(
                onClick = { if (!state.isActivated) onOpenLSPosed() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = containerColor
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (state.isActivated) Icons.Rounded.VerifiedUser else Icons.Rounded.GppMaybe,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                !state.isActivated && state.isCloneUser -> "未激活 · 分身空间"
                                !state.isActivated -> "未激活"
                                active && state.isCloneUser -> "已激活 · 分身空间"
                                active -> "已激活"
                                state.isCloneUser -> "已暂停 · 分身空间"
                                else -> "已暂停"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = contentColor
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (state.isActivated) {
                                "${region.displayName} · ${if (hideSim) "纯 Wi-Fi 无卡" else "海外单卡"}"
                            } else {
                                "前往 LSPosed 启用模块并勾选目标应用"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = contentColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            PreferenceGroup(title = "目标地区") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRegionSheet)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IsoMonogramBadge(isoUpper = region.isoUpper, selected = true)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = region.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${region.mccmnc} · ${region.timezone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "选择地区",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GroupDivider()

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(RegionConfig.QUICK_PICK_INDICES.toList()) { idx ->
                        val item = RegionConfig.REGIONS[idx]
                        FilterChip(
                            selected = idx == state.regionIndex,
                            onClick = { onSelectQuickRegion(idx) },
                            label = { Text(item.countryName) }
                        )
                    }
                }
            }
        }

        item {
            PreferenceGroup(title = "SIM 伪装方式") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !hideSim,
                            onClick = { onSelectMode(ModuleConfig.SIM_MODE_SPOOF_CARRIER) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(
                                    Icons.Rounded.SimCard,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text("海外单卡")
                        }
                        SegmentedButton(
                            selected = hideSim,
                            onClick = { onSelectMode(ModuleConfig.SIM_MODE_HIDE_SIM) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(
                                    Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        ) {
                            Text("纯 Wi-Fi 无卡")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (hideSim) {
                            "隐藏实体卡与通信共享虚拟卡，向应用呈现纯 Wi-Fi 设备。"
                        } else {
                            "将实体双卡或通信共享虚拟卡覆写为目标地区单卡，兼容性最佳。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Rounded.CleaningServices,
                    title = "清理地区缓存",
                    subtitle = "下次启动自动清除",
                    onClick = onTriggerCacheClean,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Rounded.Tune,
                    title = "管理作用域",
                    subtitle = "前往 LSPosed 一键勾选",
                    onClick = onOpenLSPosed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// ==================== Tab 2: 伪装设置 ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpoofSettingsTab(
    state: PrefsState,
    onToggle: (key: String, title: String, value: Boolean) -> Unit,
    onSelectTheme: (Int) -> Unit,
    onRequestReset: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PreferenceGroup(title = "核心防护") {
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Public,
                    title = "地区与 SIM 伪装",
                    subtitle = "拦截 TelephonyManager 运营商与卡槽接口",
                    checked = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_ENABLED, "地区与 SIM 伪装", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.SimCardAlert,
                    title = "双卡与通信共享拦截",
                    subtitle = "拦截 SubscriptionManager 多卡与虚拟卡槽",
                    checked = state.spoofSubscription,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_SUBSCRIPTION, "双卡与通信共享拦截", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Memory,
                    title = "系统属性清洗",
                    subtitle = "覆写 gsm、virtualcomm 与地区系统属性",
                    checked = state.spoofSystemProps,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_SYSTEM_PROPS, "系统属性清洗", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.CellTower,
                    title = "基站与网络状态屏蔽",
                    subtitle = "过滤 CellInfo 与 ServiceState 归属地信息",
                    checked = state.spoofCell,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_CELL, "基站与网络状态屏蔽", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.VpnKeyOff,
                    title = "隐藏 VPN 检测",
                    subtitle = "屏蔽 VPN 传输标识、tun0 网卡与 TTNet 检测",
                    checked = state.hideVpn,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_HIDE_VPN, "隐藏 VPN 检测", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Security,
                    title = "基础反检测",
                    subtitle = "隐藏 Xposed 环境、模块包名并规范安装来源",
                    checked = state.antiDetection,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_ANTI_DETECTION, "基础反检测", it) }
                )
            }
        }

        item {
            PreferenceGroup(title = "进阶选项") {
                SwitchPreferenceRow(
                    icon = Icons.Rounded.CleaningServices,
                    title = "切区自动清理缓存",
                    subtitle = "切换地区后，目标应用下次启动前自动清除旧缓存",
                    checked = state.autoClearCache,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_AUTO_CLEAR_CACHE, "切区自动清理缓存", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Schedule,
                    title = "伪装系统时区",
                    subtitle = "将应用内时区对齐目标地区",
                    checked = state.spoofTimezone,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_TIMEZONE, "伪装系统时区", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Language,
                    title = "伪装系统语言",
                    subtitle = "默认关闭以保留中文界面",
                    checked = state.spoofLocale,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_SPOOF_LOCALE, "伪装系统语言", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.Tune,
                    title = "字节系 AppInfo 覆写",
                    subtitle = "默认关闭，常规情况无需开启",
                    checked = state.bytedanceAppInfo,
                    enabled = state.spoofEnabled,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_BYTEDANCE_APPINFO, "字节系 AppInfo 覆写", it) }
                )
                GroupDivider()
                SwitchPreferenceRow(
                    icon = Icons.Rounded.BugReport,
                    title = "详细诊断日志",
                    subtitle = "将详细拦截记录写入 LSPosed 日志",
                    checked = state.verboseLog,
                    onCheckedChange = { onToggle(ModuleConfig.KEY_VERBOSE_LOG, "详细诊断日志", it) }
                )
            }
        }

        item {
            PreferenceGroup(title = "外观与重置") {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "主题模式",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val labels = listOf("跟随系统", "浅色", "深色")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        labels.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = state.themeMode == idx,
                                onClick = { onSelectTheme(idx) },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size)
                            ) {
                                Text(label)
                            }
                        }
                    }
                }
                GroupDivider()
                ActionPreferenceRow(
                    icon = Icons.Rounded.RestartAlt,
                    title = "恢复默认配置",
                    subtitle = "将全部开关重置为默认状态",
                    onClick = onRequestReset
                )
            }
        }
    }
}

// ==================== Tab 3: 海外应用与关于 ====================

@Composable
private fun AppsTab(
    state: PrefsState,
    detectedApps: List<DetectedApp>,
    onRequestAllScope: () -> Unit,
    onToggleAppScope: (pkg: String, enable: Boolean) -> Unit,
    onLaunch: (pkg: String, label: String) -> Unit,
    onAppInfo: (pkg: String) -> Unit,
    onOpenLSPosed: () -> Unit,
    onOpenCloneGuide: () -> Unit,
    onOpenRepo: () -> Unit
) {
    val scopedSet = state.scopedPackages
    val unscopedCount = detectedApps.count { it.packageName !in scopedSet }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.supportsDirectScope && detectedApps.isNotEmpty()) {
            item {
                Surface(
                    onClick = onRequestAllScope,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (unscopedCount > 0) "一键勾选全部已装海外应用" else "已装海外应用均已勾选",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = if (unscopedCount > 0) "待勾选 $unscopedCount 款应用，授权后重启即可生效" else "也可前往 LSPosed 添加其他任意应用",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    onClick = onOpenLSPosed,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "在 LSPosed 中可一键勾选推荐海外应用，也可手动添加任意应用。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        item {
            PreferenceGroup(title = "已安装的海外应用") {
                if (detectedApps.isEmpty()) {
                    ActionPreferenceRow(
                        icon = Icons.Rounded.Apps,
                        title = "暂未发现常见海外应用",
                        subtitle = "前往 LSPosed 手动勾选任意应用",
                        onClick = onOpenLSPosed
                    )
                } else {
                    detectedApps.forEachIndexed { idx, app ->
                        if (idx > 0) GroupDivider()
                        DetectedAppRow(
                            app = app,
                            showScopeToggle = state.supportsDirectScope,
                            inScope = app.packageName in scopedSet,
                            onToggleScope = { enable -> onToggleAppScope(app.packageName, enable) },
                            onInfo = { onAppInfo(app.packageName) },
                            onLaunch = { onLaunch(app.packageName, app.label) }
                        )
                    }
                }
            }
        }

        item {
            PreferenceGroup(title = "多开与分身") {
                ActionPreferenceRow(
                    icon = Icons.Rounded.ContentCopy,
                    title = "应用分身配置说明",
                    subtitle = if (state.isCloneUser) "当前位于分身空间，配置与主空间独立" else "系统双开、分身空间与第三方多开适配指南",
                    onClick = onOpenCloneGuide
                )
            }
        }

        item {
            PreferenceGroup(title = "关于") {
                ActionPreferenceRow(
                    icon = Icons.Rounded.Info,
                    title = "RegionFree",
                    subtitle = "v${BuildConfig.VERSION_NAME} · shuli",
                    showChevron = false
                )
                GroupDivider()
                ActionPreferenceRow(
                    icon = Icons.Rounded.Code,
                    title = "GitHub 仓库",
                    subtitle = "github.com/shuli6b/RegionFree",
                    onClick = onOpenRepo
                )
            }
        }
    }
}

@Composable
private fun DetectedAppRow(
    app: DetectedApp,
    showScopeToggle: Boolean,
    inScope: Boolean,
    onToggleScope: (Boolean) -> Unit,
    onInfo: () -> Unit,
    onLaunch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLaunch)
            .padding(start = 16.dp, end = 12.dp, top = 11.dp, bottom = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onInfo) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "应用详情",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showScopeToggle) {
            androidx.compose.material3.Switch(
                checked = inScope,
                onCheckedChange = onToggleScope
            )
        } else {
            IconButton(onClick = onLaunch) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "打开应用",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// ==================== Helpers ====================

private fun openLSPosed(context: Context, onError: (String) -> Unit) {
    try {
        val intent = context.packageManager.getLaunchIntentForPackage("org.lsposed.manager")
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
    } catch (_: Throwable) {}
    onError("请从桌面或通知栏打开 LSPosed 管理器")
}

private fun launchApp(context: Context, pkg: String, label: String, onError: (String) -> Unit) {
    try {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }
    } catch (_: Throwable) {}
    onError("无法启动 $label")
}

private fun openAppInfo(context: Context, pkg: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$pkg")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) {}
}

private fun openUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Throwable) {}
}
