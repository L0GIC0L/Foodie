package com.foodie.app.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.webkit.CookieManager
import android.webkit.ValueCallback
import android.widget.Toast
import android.webkit.WebChromeClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.foodie.app.data.Card
import com.foodie.app.data.withCode
import com.foodie.app.data.backupText
import com.foodie.app.data.isOver
import com.foodie.app.data.spending
import com.foodie.app.reminders.ExpiryReminder
import com.foodie.app.ui.expressive.Badge
import com.foodie.app.ui.expressive.ConnectedChoice
import com.foodie.app.ui.expressive.ShapeBadge
import java.time.LocalDate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun RestaurantsScreen(vm: FoodieViewModel, host: WebViewHost, modifier: Modifier = Modifier) {
    val cards by vm.cards.collectAsState()
    val sort by vm.sort.collectAsState()
    val selectedId by vm.selectedId.collectAsState()
    val navigator = rememberListDetailPaneScaffoldNavigator<String>()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(cards) { host.retainOnly(cards.map { it.id }.toSet()) }

    // File upload from web pages.
    var pending by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = if (result.resultCode == Activity.RESULT_OK) {
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        } else {
            null
        }
        pending?.onReceiveValue(data)
        pending = null
    }
    DisposableEffect(chooser) {
        host.fileChooser = { intent, callback ->
            pending?.onReceiveValue(null)
            pending = callback
            try {
                chooser.launch(intent)
                true
            } catch (_: Exception) {
                pending = null
                callback.onReceiveValue(null)
                false
            }
        }
        onDispose {
            host.fileChooser = null
            pending?.onReceiveValue(null)
            pending = null
        }
    }

    // Persist cookies when the app is paused.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> host.setResumed(true)
                Lifecycle.Event.ON_PAUSE -> {
                    host.setResumed(false)
                    CookieManager.getInstance().flush()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            host.setResumed(false)
        }
    }

    // Restore the saved selection, then mirror the navigator's selection into the ViewModel.
    LaunchedEffect(navigator) {
        val saved = vm.selectedId.value
        if (saved != null && navigator.currentDestination?.contentKey == null && vm.cards.value.any { it.id == saved }) {
            navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, saved)
        }
        snapshotFlow {
            navigator.currentDestination?.takeIf { it.pane == ListDetailPaneScaffoldRole.Detail }?.contentKey
        }.collect { vm.select(it) }
    }

    // If the open card is removed, leave the detail pane.
    val currentKey = navigator.currentDestination
        ?.takeIf { it.pane == ListDetailPaneScaffoldRole.Detail }?.contentKey
    LaunchedEffect(currentKey, cards) {
        if (currentKey != null && cards.none { it.id == currentKey }) navigator.navigateBack()
    }

    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showCustom by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var couponsId by rememberSaveable { mutableStateOf<String?>(null) }
    var ordersId by rememberSaveable { mutableStateOf<String?>(null) }
    var showSpending by rememberSaveable { mutableStateOf(false) }
    val months = remember(cards) { spending(cards) }
    var pointsId by rememberSaveable { mutableStateOf<String?>(null) }
    var memberDialogId by rememberSaveable { mutableStateOf<String?>(null) }

    val askedCode by vm.askedCode.collectAsState()
    LaunchedEffect(askedCode) {
        if (askedCode == null) return@LaunchedEffect
        memberDialogId = askedCode
        vm.askCode(null)
    }

    // Android asks only once a card has a day to be reminded of.
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun askToRemind(expires: String) {
        if (expires.isNotBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ExpiryReminder.allowed(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    fun open(id: String) {
        scope.launch { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, id) }
    }

    val log by vm.backupLog.collectAsState()
    val today = LocalDate.now()
    val saveBackup = rememberSaveBackup(vm) { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }

    NavigableListDetailPaneScaffold(
        modifier = modifier,
        navigator = navigator,
        listPane = {
            AnimatedPane {
                RestaurantList(
                    cards = cards,
                    selectedId = selectedId ?: currentKey,
                    onOpen = { open(it.id) },
                    onAdd = { showAdd = true },
                    onSpending = if (months.isEmpty()) null else ({ showSpending = true }),
                    sort = sort,
                    note = if (log.isDue(cards, today)) ({ BackupNote(backupText(log, today), onSave = saveBackup, onLater = vm::backUpLater) }) else null,
                    onSort = vm::sortBy,
                    actions = CardActions(
                        code = { memberDialogId = it.id },
                        favorite = { c -> vm.change(c.id) { copy(favorite = !favorite) } },
                        points = { pointsId = it.id },
                        orders = { ordersId = it.id },
                        coupons = { couponsId = it.id },
                        edit = { editingId = it.id },
                    ),
                )
            }
        },
        detailPane = {
            AnimatedPane {
                val card = navigator.currentDestination?.contentKey?.let { id -> cards.firstOrNull { it.id == id } }
                if (card == null) {
                    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                        ShapeBadge(Icons.Rounded.Restaurant, Badge.PUFFY, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, size = 88.dp)
                        Text("Pick a restaurant", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    val listHidden = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden
                    RestaurantDetail(
                        card = card,
                        host = host,
                        state = host.stateFor(context, card.id),
                        showBack = listHidden,
                        onBack = { scope.launch { navigator.navigateBack() } },
                        onEdit = { editingId = card.id },
                        onMemberCode = { memberDialogId = card.id },
                        onCoupons = { couponsId = card.id },
                    )
                }
            }
        },
    )

    if (showAdd) {
        AddRestaurantSheet(
            existingNames = cards.map { it.name }.toSet(),
            onPreset = { p ->
                val card = vm.addPreset(p)
                showAdd = false
                open(card.id)
            },
            onCustom = {
                showAdd = false
                showCustom = true
            },
            onDismiss = { showAdd = false },
        )
    }
    if (showCustom) {
        EditCardSheet(
            card = null,
            onSave = { draft ->
                val created = vm.addCustom(draft)
                askToRemind(created.expires)
                showCustom = false
                open(created.id)
            },
            onRemove = null,
            onDismiss = { showCustom = false },
        )
    }
    val editing = cards.firstOrNull { it.id == editingId }
    if (editing != null) {
        EditCardSheet(
            card = editing,
            onSave = {
                vm.save(it)
                if (it.expires != editing.expires) askToRemind(it.expires)
                editingId = null
            },
            onRemove = {
                vm.remove(editing.id)
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
    val memberCard = cards.firstOrNull { it.id == memberDialogId }
    if (memberCard != null && memberCard.member.isNotBlank()) {
        MemberCodeDialog(
            memberCard,
            onType = { type -> vm.change(memberCard.id) { withCode(type) } },
            onPoints = { memberDialogId = null; pointsId = memberCard.id },
            onDismiss = { memberDialogId = null },
        )
    }
    if (showSpending) SpendingSheet(months, onDismiss = { showSpending = false })
    cards.firstOrNull { it.id == couponsId }?.let { card ->
        CouponsSheet(
            card, LocalDate.now(),
            onAdd = { coupon -> vm.change(card.id) { copy(coupons = coupons + coupon) }; askToRemind(coupon.expires) },
            onRemove = { coupon -> vm.change(card.id) { copy(coupons = coupons - coupon) } },
            onDismiss = { couponsId = null },
        )
    }
    cards.firstOrNull { it.id == ordersId }?.let { card ->
        OrdersSheet(card, LocalDate.now(), onChange = { vm.change(card.id, it) }, onDismiss = { ordersId = null })
    }
    cards.firstOrNull { it.id == pointsId }?.let { card ->
        PointsSheet(card, onSave = { n -> vm.change(card.id) { copy(points = n.toString()) }; pointsId = null }, onDismiss = { pointsId = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RestaurantDetail(
    card: Card,
    host: WebViewHost,
    state: BrowserState,
    showBack: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onMemberCode: () -> Unit,
    onCoupons: () -> Unit,
) {
    DisposableEffect(card.id) {
        host.setVisible(card.id)
        onDispose { host.clearVisible(card.id) }
    }
    // Rewards is unavailable without a URL; fall back to Order.
    val mode = if (state.mode == SiteMode.Rewards && card.rewardsUrl.isBlank()) SiteMode.Order else state.mode
    val target = if (mode == SiteMode.Rewards) card.rewardsUrl else card.url

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(card.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (showBack) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to list")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { state.webView.reload() }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Reload")
                        }
                        if (card.coupons.any { !it.isOver(LocalDate.now()) }) IconButton(onClick = onCoupons) { Icon(Icons.Rounded.LocalOffer, contentDescription = "Coupons") }
                        IconButton(onClick = onMemberCode, enabled = card.member.isNotBlank()) {
                            Icon(Icons.Filled.QrCode2, contentDescription = "Member code")
                        }
                        IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
                    },
                )
                ConnectedChoice(
                    options = listOf("Order", "Rewards"),
                    selected = mode.ordinal,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    icons = listOf(Icons.Rounded.ShoppingBag, Icons.Rounded.Redeem),
                    enabled = { it == SiteMode.Order.ordinal || card.rewardsUrl.isNotBlank() },
                ) { state.mode = SiteMode.entries[it] }
            }
        },
    ) { padding ->
        InAppBrowser(state, target, backEnabled = true, modifier = Modifier.padding(padding).consumeWindowInsets(padding))
    }
}
