package pro.cslauncher.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pro.cslauncher.app.audio.MinecraftSound
import pro.cslauncher.app.ui.*
import pro.cslauncher.app.ui.theme.*
import pro.cslauncher.core.account.AccountType
import pro.cslauncher.core.launch.FixAction
import pro.cslauncher.core.profile.Profile

/**
 * Mobile-first unboxed home screen for horizontal/landscape gameplay:
 * - Center Hero: Unboxed 3D character model standing freely on an open stage with grounded radial shadow,
 *   smooth 360° drag rotation, gyro tilt reactivity, and tap-triggered emotes.
 * - Center Bottom: Futuristic glowing Play button with launch state, live progress, profile selector,
 *   one-touch wallpaper customization, and emote triggers.
 * - Left Wing: Floating frosted glass gaming capsules (Worlds, Wardrobe, Discover, Accounts) positioned
 *   for thumb ergonomics.
 * - Right Wing: Floating frosted glass utility capsules (Controls, Friends, Profiles, Captures)
 *   positioned for right thumb ergonomics.
 * - Top Center: Floating diagnostic capsule that alerts on launch issues.
 */
@Composable
fun HomeScreen(
    vm: LauncherViewModel,
    onOpen: (Overlay) -> Unit,
    onTab: (Tab) -> Unit,
    onSkins: () -> Unit = { onTab(Tab.BROWSE) }
) {
    val p = LocalPalette.current
    val ui by vm.ui.collectAsStateWithLifecycle()
    val jobs by vm.uiJobs.collectAsStateWithLifecycle()
    val state = vm.playState(ui, jobs)
    val profile = ui.selected
    var showFailure by remember { mutableStateOf(false) }
    var pickProfile by remember { mutableStateOf(false) }
    val profiles = ui.profiles.profiles
    val accountKey = ui.activeAccount?.id ?: "default"
    var selection by rememberSaveable(accountKey) { mutableStateOf("AUTO") }
    var automatic by remember { mutableIntStateOf(0) }
    var showPlayerOptions by remember { mutableStateOf(false) }
    var repeatEmote by rememberSaveable { mutableStateOf(false) }
    var playTrigger by remember { mutableIntStateOf(0) }
    val reduceMotion = LocalReduceMotion.current
    val job = profile?.let { profileJob(jobs, it) }
    val isLaunching = ui.launching || state in setOf(PlayState.PREPARING, PlayState.LAUNCHING)
    val isDownloading = !isLaunching && (job != null || state in setOf(PlayState.DOWNLOADING, PlayState.VERIFYING, PlayState.UPDATING))
    val autoEmotes = remember { PlayerEmote.entries.filterNot { it == PlayerEmote.ROCKET_HYPE || it == PlayerEmote.DOWNLOADING } }

    LaunchedEffect(selection, reduceMotion, isLaunching, isDownloading) {
        while (selection == "AUTO" && !reduceMotion && !isLaunching && !isDownloading) {
            delay(6000)
            automatic = (automatic + 1) % autoEmotes.size
        }
    }
    LaunchedEffect(selection, playTrigger, repeatEmote, reduceMotion, isLaunching, isDownloading) {
        if (selection != "AUTO" && !repeatEmote && !reduceMotion && !isLaunching && !isDownloading) {
            delay(4800)
            selection = "AUTO"
        }
    }
    val selectedEmote = if (selection == "AUTO") autoEmotes[if (reduceMotion) 0 else automatic % autoEmotes.size]
    else runCatching { PlayerEmote.valueOf(selection) }.getOrDefault(PlayerEmote.IDLE)
    val emote = when {
        isLaunching -> PlayerEmote.ROCKET_HYPE
        isDownloading -> PlayerEmote.DOWNLOADING
        else -> selectedEmote
    }

    val tilt = rememberStageMotion(enabled = !reduceMotion && !showPlayerOptions)
    val skin = rememberAccountSkin(vm, ui.activeAccount)
    val skinVersion by vm.skinVersion.collectAsStateWithLifecycle()
    val account = ui.activeAccount
    val cape = if (account?.type == AccountType.OFFLINE) rememberOfflineCape(vm, account.id) else null
    val slim = remember(account?.id, skinVersion) { if (account?.type == AccountType.OFFLINE) vm.skins.effectiveSlim(account.id) else false }
    val busy = job != null || state in setOf(PlayState.DOWNLOADING, PlayState.VERIFYING, PlayState.UPDATING, PlayState.PREPARING, PlayState.LAUNCHING, PlayState.PLAYING)
    val label = when (state) {
        PlayState.READY -> "PLAY GAME"
        PlayState.INSTALL -> "INSTALL GAME"
        PlayState.LAUNCH_FAILED -> "RETRY"
        PlayState.REPAIR_REQUIRED -> "REPAIR"
        PlayState.NO_PROFILE -> "CREATE PROFILE"
        else -> state.label.uppercase()
    }

    // Wallpaper customization launcher
    val mediaScope = rememberCoroutineScope()
    val pickBackground = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && profile != null) {
            mediaScope.launch {
                vm.importProfileImage(profile.id, pro.cslauncher.app.ui.media.ProfileMedia.Kind.BACKGROUND, uri)
                    .onSuccess { path ->
                        vm.saveProfileLook(profile.id, profile.iconKey, profile.iconImage, path)
                        vm.toast("Custom background applied!")
                    }
                    .onFailure { vm.toast(it.message ?: "Could not apply wallpaper") }
            }
        }
    }

    // Unified unboxed fullscreen canvas
    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)) {
        val wingWidth = if (maxWidth >= 720.dp) 175.dp else 145.dp

        // ==================== 1. UNBOXED 3D HERO CHARACTER (CENTER) ====================
        val modelHeight = maxHeight * 0.68f
        val modelWidth = minOf(maxWidth * 0.44f, 225.dp)
        val cameraPitch = 0.20f + tilt.y * 0.05f

        Box(
            Modifier.align(Alignment.Center)
                .offset(y = (-22).dp)
                .size(width = modelWidth, height = modelHeight),
            contentAlignment = Alignment.Center
        ) {
            // Realistic soft grounded contact shadow under character feet
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth(0.72f)
                    .height(26.dp)
                    .drawBehind {
                        drawOval(
                            Brush.radialGradient(
                                listOf(Color(0x99000000), Color(0x33000000), Color.Transparent),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.5f
                            )
                        )
                    }
            )

            // The 3D Character Model (Unboxed, freely standing, drag to rotate, tap for emote wheel)
            key(emote, playTrigger) {
                SkinModel3D(
                    skin,
                    slim,
                    Modifier.fillMaxSize().pressable { MinecraftSound.playOpen(); showPlayerOptions = true },
                    emote = emote,
                    cape = cape,
                    tilt = tilt,
                    pitch = cameraPitch,
                    launchingAura = isLaunching && !reduceMotion,
                    downloadingActive = isDownloading && !reduceMotion,
                    downloadFraction = job?.fraction
                )
            }
        }

        // ==================== 2. LEFT WING: ACTIVE INSTANCE CARD ====================
        Column(
            Modifier.align(Alignment.CenterStart)
                .width(wingWidth)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                GlassCard(Modifier.fillMaxWidth(), padding = 10.dp, shape = RoundedCornerShape(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (profile != null) ProfileArt(profile, 38.dp, 24.dp)
                        else Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x35FFFFFF)), contentAlignment = Alignment.Center) {
                            AppIcon("plus", size = 18.dp, tint = p.accent)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(profile?.name ?: "New instance", color = p.text, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(profile?.let { profileSubtitle(it) } ?: "Create your first setup", color = p.textSecondary, fontSize = 8.5.sp, lineHeight = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.size(26.dp).clip(CircleShape).background(Color(0x25FFFFFF)).pressable { onTab(Tab.PROFILES) }, contentAlignment = Alignment.Center) {
                            AppIcon("edit", size = 12.dp, tint = p.textSecondary)
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val crashed = profile?.lastRun?.outcome == pro.cslauncher.core.profile.RunOutcome.CRASHED ||
                            profile?.lastRun?.outcome == pro.cslauncher.core.profile.RunOutcome.FAILED_TO_START
                        StatusChip(if (crashed) "CRASHED" else "READY", if (crashed) p.danger else p.success)
                        profile?.loader?.let { StatusChip(it.type.name, p.accent) }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(playedAgo(profile?.lastPlayedAtMs), color = p.textMuted, fontSize = 8.5.sp, maxLines = 1)
                    Spacer(Modifier.height(8.dp))
                    ZeroPlayButton(
                        label = label,
                        icon = if (state == PlayState.INSTALL) "download" else if (profile == null) "plus" else "play",
                        enabled = !busy,
                        danger = state == PlayState.LAUNCH_FAILED || state == PlayState.REPAIR_REQUIRED,
                        onClick = {
                            if (profile == null) onTab(Tab.PROFILES)
                            else { MinecraftSound.playRelease(); vm.primaryAction() }
                        }
                    )
                }
            }
        }

        // ==================== 3. RIGHT WING: FEATURE CARDS ====================
        Column(
            Modifier.align(Alignment.CenterEnd)
                .width(wingWidth)
                .fillMaxHeight()
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("FEATURE CARDS", color = p.text, fontWeight = FontWeight.Black, fontSize = 9.sp, letterSpacing = 0.6.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Text("See all ›", color = p.textSecondary, fontSize = 8.sp, maxLines = 1, modifier = Modifier.pressable { onTab(Tab.BROWSE) })
            }
            Spacer(Modifier.height(5.dp))
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val featureCards = listOf<Triple<String, String, () -> Unit>>(
                    Triple("pickaxe", "Mods", { onTab(Tab.MANAGER) }),
                    Triple("folder", "Packs", { onTab(Tab.MANAGER) }),
                    Triple("world", "Worlds", { onOpen(Overlay.Worlds) }),
                    Triple("gamepad", "Controls", { onOpen(Overlay.Controls) }),
                    Triple("layers", "Control packs", { onOpen(Overlay.ControlsBrowser) }),
                    Triple("bolt", "OptiFine", { onOpen(Overlay.OptiFine(profile?.id)) }),
                    Triple("head", "Skins", { val acc = ui.activeAccount; if (acc != null) onOpen(Overlay.Skin(acc.id)) else onOpen(Overlay.Accounts) }),
                    Triple("link", "Servers", { onTab(Tab.SERVERS) }),
                    Triple("record", "Videos", { onOpen(Overlay.Content(ContentSection.RECORDINGS)) }),
                    Triple("camera", "Shots", { onOpen(Overlay.Content(ContentSection.SCREENSHOTS)) }),
                    Triple("terminal", "Logs", { onOpen(Overlay.Logs) }),
                )
                val twoCols = wingWidth >= 170.dp
                if (twoCols) {
                    featureCards.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            row.forEach { (icon, title, action) -> FeatureCard(icon, title, Modifier.weight(1f), action) }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    featureCards.forEach { (icon, title, action) -> FeatureCard(icon, title, Modifier.fillMaxWidth(), action) }
                }
            }
        }

        // ==================== 4. CENTER BOTTOM: HERO PLAY DECK ====================
        Column(
            Modifier.align(Alignment.BottomCenter)
                .widthIn(max = 350.dp)
                .padding(bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val launchPulse = if (isLaunching && !reduceMotion) {
                val tr = rememberInfiniteTransition(label = "launchPulse")
                tr.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 1.0f,
                    animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                    label = "pulseVal"
                ).value
            } else 1f

            AnimatedVisibility(isDownloading && !isLaunching, enter = fadeIn(tween(180)) + expandVertically(), exit = fadeOut(tween(150)) + shrinkVertically()) {
                val pct = job?.fraction?.let { "${(it * 100).toInt()}%" }
                Row(
                    Modifier.padding(bottom = 5.dp)
                        .glass(PillShape, strong = true)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DownloadOrb(job?.fraction, DlPhase.ACTIVE, size = 18.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        listOfNotNull(job?.stage ?: state.label, pct).joinToString(" · "),
                        color = p.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            AnimatedVisibility(isLaunching, enter = fadeIn(tween(180)) + expandVertically(), exit = fadeOut(tween(150)) + shrinkVertically()) {
                Row(
                    Modifier.padding(bottom = 5.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(p.glassStrong)
                        .border(1.dp, p.accent.copy(alpha = 0.65f * launchPulse), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(6.dp).background(p.accent.copy(alpha = launchPulse), CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        (ui.launch?.message?.takeIf { it.isNotBlank() } ?: state.label).uppercase(),
                        color = p.accent,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        letterSpacing = 0.9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Real-time Download / Install Progress Bar
            job?.let {
                FlowProgress(it.fraction, it.phase(), Modifier.fillMaxWidth().padding(top = 4.dp), height = 4.dp)
            }

            Spacer(Modifier.height(4.dp))

            // CREATE PROFILE bar (the reference's light bar with the violet + key)
            Row(
                Modifier.fillMaxWidth().height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Color(0xE6EDE7F6))
                    .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(17.dp))
                    .pressable { onTab(Tab.PROFILES) }
                    .padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CREATE PROFILE", color = Color(0xFF150F1E), fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 0.8.sp, maxLines = 1)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(26.dp).clip(RoundedCornerShape(9.dp)).background(p.accent), contentAlignment = Alignment.Center) {
                    AppIcon("plus", size = 15.dp, tint = Color.White)
                }
            }

            Spacer(Modifier.height(4.dp))

            // Sub-dock: Active Profile Pill + Wallpaper Customizer + Emotes Trigger
            Row(
                Modifier.fillMaxWidth().height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x35000000))
                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Profile selector
                Row(
                    Modifier.weight(1f).pressable {
                        if (profiles.isEmpty()) onTab(Tab.PROFILES) else { MinecraftSound.playDrawer(true); pickProfile = true }
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(6.dp).background(p.accent, CircleShape))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        profile?.name ?: "Select Setup",
                        color = p.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(Modifier.width(1.dp).height(14.dp).background(Color(0x22FFFFFF)))
                Spacer(Modifier.width(6.dp))

                // 2. Wallpaper picker
                Row(
                    Modifier.pressable {
                        if (profile != null) pickBackground.launch(arrayOf("image/*", "video/mp4")) else onTab(Tab.PROFILES)
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon("image", size = 12.dp, tint = if (profile?.backgroundImage != null) p.accent else p.textSecondary)
                    Spacer(Modifier.width(3.dp))
                    Text(
                        if (profile?.backgroundImage != null) "Change BG" else "Wallpaper",
                        color = if (profile?.backgroundImage != null) p.accent else p.textSecondary,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (profile?.backgroundImage != null) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier.size(20.dp).clip(CircleShape).pressable {
                            vm.saveProfileLook(profile.id, profile.iconKey, profile.iconImage, null)
                            vm.toast("Wallpaper reset to default")
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        AppIcon("trash", size = 10.dp, tint = p.danger)
                    }
                }

                Spacer(Modifier.width(6.dp))
                Box(Modifier.width(1.dp).height(14.dp).background(Color(0x22FFFFFF)))
                Spacer(Modifier.width(6.dp))

                // 3. Emotes trigger
                Row(
                    Modifier.pressable { MinecraftSound.playOpen(); showPlayerOptions = true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppIcon("star", size = 12.dp, tint = p.accent)
                    Spacer(Modifier.width(3.dp))
                    Text("Emotes", color = p.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ==================== 5. TOP CENTER: DIAGNOSTIC ALERT (IF ANY) ====================
        ui.failure?.let { f ->
            Row(
                Modifier.align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x50E85A5A))
                    .border(1.dp, p.danger.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .pressable { showFailure = true }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppIcon("warning", size = 14.dp, tint = p.danger)
                Spacer(Modifier.width(6.dp))
                Text("Launch Issue: ${f.title} • Tap for fixes", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showPlayerOptions) EmoteWheel(
        repeat = repeatEmote,
        onRepeat = { repeatEmote = it },
        onAuto = { selection = "AUTO"; showPlayerOptions = false },
        onEmote = { selection = it.name; playTrigger++; showPlayerOptions = false },
        onDismiss = { showPlayerOptions = false },
        skin = skin,
        slim = slim,
        cape = cape,
        activeEmote = selectedEmote,
        isAuto = selection == "AUTO",
    )

    if (pickProfile) ProfilePickerDialog(
        vm,
        ui.profiles.profiles,
        profile?.id,
        "Choose profile",
        onManage = { pickProfile = false; onTab(Tab.PROFILES) }
    ) { MinecraftSound.playDrawer(false); pickProfile = false }

    if (showFailure) ui.failure?.let { f ->
        val fix = f.issues.firstOrNull { it.fix != FixAction.NONE }?.fix
        GlassDialog({ showFailure = false }, f.title, icon = "warning", tint = Tint.RED, buttons = {
            GlassButton("Dismiss", { showFailure = false; vm.dismissFailure() })
            GlassButton(
                when (fix) {
                    null, FixAction.NONE -> "Open logs"
                    FixAction.SIGN_IN -> "Sign in"
                    FixAction.INSTALL_RUNTIME, FixAction.INSTALL_COMPONENT -> "Runtimes"
                    FixAction.INSTALL_VERSION, FixAction.REPAIR_INSTALLATION -> "Repair"
                    else -> "Edit profile"
                },
                {
                    showFailure = false
                    when (fix) {
                        FixAction.INSTALL_VERSION, FixAction.REPAIR_INSTALLATION -> ui.selected?.let { vm.repair(it.effectiveVersionId) }
                        FixAction.SIGN_IN -> onOpen(Overlay.Accounts)
                        FixAction.INSTALL_RUNTIME, FixAction.INSTALL_COMPONENT, FixAction.FREE_STORAGE -> onTab(Tab.SETTINGS)
                        FixAction.CHOOSE_RENDERER, FixAction.EDIT_PROFILE, FixAction.INSTALL_LOADER, FixAction.FIX_GAME_DIRECTORY -> ui.selected?.let { onOpen(Overlay.EditProfile(it.id)) }
                        else -> onOpen(Overlay.Logs)
                    }
                },
                style = GlassStyle.PRIMARY
            )
        }) {
            Column {
                f.issues.forEach { i ->
                    Text("• [${i.stage.name.lowercase()}] ${i.message}", color = p.textSecondary, fontSize = 11.sp, lineHeight = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
                }
                f.diagnoses.forEach { d ->
                    Text("${d.kind.title} (${(d.confidence * 100).toInt()}%)", color = p.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(d.explanation, color = p.textSecondary, fontSize = 11.sp, lineHeight = 15.sp)
                    d.evidence.take(3).forEach { Text("  › $it", fontSize = 10.sp, color = p.textMuted, maxLines = 2) }
                    d.repairs.forEach { r -> Text("Suggested: ${r.description}", fontSize = 11.sp, color = p.accent) }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

/** "Played 6 d ago" line under the instance chips. */
private fun playedAgo(ms: Long?): String {
    if (ms == null || ms <= 0) return "Never played"
    val days = (System.currentTimeMillis() - ms) / 86_400_000L
    return when {
        days <= 0 -> "Played today"
        days == 1L -> "Played 1 d ago"
        else -> "Played $days d ago"
    }
}

/** Small coloured state pill (READY / CRASHED / loader name). */
@Composable
private fun StatusChip(label: String, color: Color) {
    Text(
        label.uppercase(),
        color = color,
        fontWeight = FontWeight.Bold,
        fontSize = 7.5.sp,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** The violet Play key of the instance card. */
@Composable
private fun ZeroPlayButton(label: String, icon: String, enabled: Boolean, danger: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().height(38.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(if (danger) listOf(p.danger, Color(0xFFB03A4A)) else listOf(Color(0xFFB46BF7), p.accent2)))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .pressable(enabled = enabled, scaleTo = 0.97f, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        AppIcon(icon, size = 14.dp, tint = Color.White)
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One pill of the Feature Cards grid. */
@Composable
private fun FeatureCard(icon: String, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier.height(32.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0x35000000))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(11.dp))
            .pressable(scaleTo = 0.95f, onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIcon(icon, size = 13.dp, tint = p.accent)
        Spacer(Modifier.width(5.dp))
        Text(label, color = p.text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Profile chooser sheet shared by Home and Browse. */
@Composable
fun ProfilePickerDialog(vm: LauncherViewModel, profiles: List<Profile>, selectedId: String?, title: String, onManage: (() -> Unit)? = null, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    GlassDialog(onDismiss, title, widthFraction = 0.62f, icon = "list", buttons = {
        if (onManage != null) GlassButton("Manage", onManage, icon = "list")
        GlassButton("Close", onDismiss)
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            profiles.forEachIndexed { i, pr ->
                GlassCard(Modifier.fillMaxWidth().staggerIn(i), selected = pr.id == selectedId, padding = 8.dp, shape = RoundedCornerShape(16.dp), onClick = { vm.select(pr.id); onDismiss() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProfileArt(pr, 32.dp, 20.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(pr.name, color = p.text, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(profileSubtitle(pr), color = p.textSecondary, fontSize = 9.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (pr.id == selectedId) AppIcon("check", size = 14.dp, tint = p.accent)
                    }
                }
            }
        }
    }
}
