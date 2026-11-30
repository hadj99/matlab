package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.AthleteProfilePrefs
import com.example.data.local.GameplanEntity
import com.example.data.model.CombatStyle
import com.example.data.model.PoseFeedback
import com.example.domain.GeneratedGameplan
import com.example.domain.OpponentInput
import com.example.pose.NormalizedSkeleton
import com.example.pose.PoseFormAnalyzer
import com.example.ui.AsyncUiState
import com.example.ui.theme.CombatCrimson
import com.example.ui.theme.OptimalGreen
import com.example.ui.theme.StrikingCyan
import com.example.ui.theme.TacticalAmber
import java.util.concurrent.Executors

@Composable
fun FormAndPlanScreen(
    initialTab: Int,
    initialFormCategory: String,
    initialFormMove: String,
    profile: AthleteProfilePrefs,
    generatedPlan: GeneratedGameplan?,
    aiPlanNotesState: AsyncUiState<String>,
    savedPlans: List<GameplanEntity>,
    onToggleLowPowerCamera: (Boolean) -> Unit,
    onGeneratePlan: (OpponentInput) -> Unit,
    onEnhancePlanWithGemini: () -> Unit,
    onSavePlan: () -> Unit,
    onDeletePlan: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val tabs = listOf("Form Checker", "Gameplanner")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    modifier = Modifier.testTag("formplan_tab_$idx")
                ) {
                    Text(label)
                }
            }
        }

        if (selectedTab == 0) {
            FormCheckerTab(
                initialCategory = initialFormCategory,
                initialMove = initialFormMove,
                lowPowerMode = profile.lowPowerCamera,
                onToggleLowPower = onToggleLowPowerCamera
            )
        } else {
            GameplannerTab(
                profile = profile,
                generatedPlan = generatedPlan,
                aiPlanNotesState = aiPlanNotesState,
                savedPlans = savedPlans,
                onGeneratePlan = onGeneratePlan,
                onEnhancePlanWithGemini = onEnhancePlanWithGemini,
                onSavePlan = onSavePlan,
                onDeletePlan = onDeletePlan
            )
        }
    }
}

@Composable
private fun FormCheckerTab(
    initialCategory: String,
    initialMove: String,
    lowPowerMode: Boolean,
    onToggleLowPower: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var useFrontCamera by remember { mutableStateOf(true) }
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory.ifBlank { "Punch" }) }
    var activeMove by remember(initialMove) { mutableStateOf(initialMove.ifBlank { "Jab / Guard" }) }
    var feedback by remember { mutableStateOf(PoseFeedback()) }
    var skeleton by remember { mutableStateOf<NormalizedSkeleton?>(null) }

    val moveModes = listOf(
        "Punch" to "Jab / Cross Guard",
        "Kick" to "Roundhouse / Check",
        "Knee" to "Clinched Knee Drive",
        "Takedown" to "Double-Leg Level Change"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                moveModes.forEach { (cat, label) ->
                    FilterChip(
                        selected = activeCategory == cat,
                        onClick = {
                            activeCategory = cat
                            activeMove = label
                        },
                        label = { Text(cat) },
                        modifier = Modifier.testTag("form_mode_${cat.lowercase()}")
                    )
                }
            }
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Low-Power / Text-Only Feedback", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Caps ML Kit pose to ~10 FPS & hides skeleton overlay for older phones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lowPowerMode,
                        onCheckedChange = onToggleLowPower,
                        modifier = Modifier.testTag("low_power_camera_switch")
                    )
                }
            }
        }

        if (!hasCameraPermission) {
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("On-Device Pose Form Checker", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Grant Camera permission to analyze guard height, stance balance, knee bend, and kick chamber at 320x240 resolution completely offline.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("grant_camera_permission_button")
                        ) {
                            Text("Enable Camera Form Checker")
                        }
                    }
                }
            }
        } else {
            item {
                val previewView = remember { PreviewView(context) }
                val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(useFrontCamera, activeCategory, activeMove, lowPowerMode) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val analyzer = PoseFormAnalyzer(
                        moveCategory = activeCategory,
                        moveName = activeMove,
                        isFrontCamera = { useFrontCamera },
                        isLowPowerMode = { lowPowerMode },
                        onResult = { fb, skel ->
                            feedback = fb
                            skeleton = skel
                        }
                    )

                    val listener = Runnable {
                        try {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val resolutionSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(320, 240),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                    )
                                )
                                .build()

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(cameraExecutor, analyzer) }

                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }

                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                        } catch (_: Exception) {
                        }
                    }
                    cameraProviderFuture.addListener(listener, ContextCompat.getMainExecutor(context))

                    onDispose {
                        try {
                            cameraProviderFuture.get().unbindAll()
                        } catch (_: Exception) {
                        }
                        analyzer.close()
                    }
                }

                DisposableEffect(Unit) {
                    onDispose { cameraExecutor.shutdown() }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )

                    if (!lowPowerMode) {
                        skeleton?.let { skel ->
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = size.width
                                val h = size.height
                                skel.bones.forEach { (a, b) ->
                                    val p1 = skel.points[a]
                                    val p2 = skel.points[b]
                                    if (p1 != null && p2 != null) {
                                        drawLine(
                                            color = OptimalGreen,
                                            start = Offset(p1.x * w, p1.y * h),
                                            end = Offset(p2.x * w, p2.y * h),
                                            strokeWidth = 6f,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                                skel.points.values.forEach { pt ->
                                    drawCircle(
                                        color = StrikingCyan,
                                        radius = 8f,
                                        center = Offset(pt.x * w, pt.y * h)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("switch_camera_lens_button")
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch camera", tint = OptimalGreen)
                    }
                }
            }

            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${feedback.statusLabel} (${feedback.score}/100)",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (feedback.score >= 85) OptimalGreen else TacticalAmber
                            )
                            Text(
                                text = "${feedback.fps} FPS • 320x240",
                                style = MaterialTheme.typography.labelSmall,
                                color = StrikingCyan
                            )
                        }
                        Text(feedback.correctiveCue, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameplannerTab(
    profile: AthleteProfilePrefs,
    generatedPlan: GeneratedGameplan?,
    aiPlanNotesState: AsyncUiState<String>,
    savedPlans: List<GameplanEntity>,
    onGeneratePlan: (OpponentInput) -> Unit,
    onEnhancePlanWithGemini: () -> Unit,
    onSavePlan: () -> Unit,
    onDeletePlan: (String) -> Unit
) {
    var oppName by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("Amateur") }
    var oppStance by remember { mutableStateOf("Orthodox") }
    var oppStyle by remember { mutableStateOf("Wrestling") }
    var weightClass by remember { mutableStateOf("Lightweight") }
    var oppHeightText by remember { mutableStateOf("178") }
    var oppReachText by remember { mutableStateOf("182") }
    val selectedTendencies = remember { mutableStateListOf<String>() }

    val tendencyOptions = listOf(
        "Heavy Leg Kicker",
        "Takedown Spammer",
        "Aggressive Pressure",
        "Counter Striker",
        "Submission Hunter",
        "Clinch Bully"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Offline Opponent Gameplanner", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = oppName,
                        onValueChange = { oppName = it },
                        label = { Text("Opponent Name / Sparring Partner") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("opponent_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = oppHeightText,
                            onValueChange = { oppHeightText = it.filter(Char::isDigit) },
                            label = { Text("Height (cm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = oppReachText,
                            onValueChange = { oppReachText = it.filter(Char::isDigit) },
                            label = { Text("Reach (cm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Experience & Stance", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Novice", "Amateur", "Regional Pro", "Experienced Pro").forEach { exp ->
                            FilterChip(selected = experience == exp, onClick = { experience = exp }, label = { Text(exp) })
                        }
                        listOf("Orthodox", "Southpaw", "Switch").forEach { st ->
                            FilterChip(selected = oppStance == st, onClick = { oppStance = st }, label = { Text(st) })
                        }
                    }

                    Text("Primary Style", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CombatStyle.entries.forEach { style ->
                            FilterChip(
                                selected = oppStyle == style.displayName,
                                onClick = { oppStyle = style.displayName },
                                label = { Text(style.shortTag) }
                            )
                        }
                    }

                    Text("Weight Class", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Flyweight", "Bantamweight", "Featherweight", "Lightweight", "Welterweight", "Middleweight", "Heavyweight").forEach { wc ->
                            FilterChip(selected = weightClass == wc, onClick = { weightClass = wc }, label = { Text(wc) })
                        }
                    }

                    Text("Observed Tendencies", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        tendencyOptions.forEach { t ->
                            val picked = t in selectedTendencies
                            FilterChip(
                                selected = picked,
                                onClick = { if (picked) selectedTendencies.remove(t) else selectedTendencies.add(t) },
                                label = { Text(t) }
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onGeneratePlan(
                                OpponentInput(
                                    opponentName = oppName.ifBlank { "Sparring Opponent" },
                                    experience = experience,
                                    opponentHeightCm = oppHeightText.toIntOrNull()?.coerceIn(140, 225) ?: 178,
                                    opponentReachCm = oppReachText.toIntOrNull()?.coerceIn(140, 235) ?: 182,
                                    userHeightCm = profile.heightCm,
                                    userReachCm = profile.reachCm,
                                    weightClass = weightClass,
                                    opponentStance = oppStance,
                                    userStance = profile.stance,
                                    primaryStyle = oppStyle,
                                    tendencies = selectedTendencies.toList()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CombatCrimson),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("generate_gameplan_button")
                    ) {
                        Text("Generate Gameplan Offline")
                    }
                }
            }
        }

        if (generatedPlan != null) {
            item {
                ElevatedCard(shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tactical Gameplan Output", style = MaterialTheme.typography.titleLarge, color = OptimalGreen)
                        Text("Range & Footwork", style = MaterialTheme.typography.titleSmall, color = TacticalAmber)
                        Text(generatedPlan.rangeAndFootwork, style = MaterialTheme.typography.bodyMedium)

                        Text("Primary Targets", style = MaterialTheme.typography.titleSmall, color = StrikingCyan)
                        Text(generatedPlan.primaryTargets, style = MaterialTheme.typography.bodyMedium)

                        Text("Traps to Avoid", style = MaterialTheme.typography.titleSmall, color = CombatCrimson)
                        Text(generatedPlan.trapsToAvoid, style = MaterialTheme.typography.bodyMedium)

                        Text("Round-by-Round", style = MaterialTheme.typography.titleSmall, color = OptimalGreen)
                        Text(generatedPlan.roundByRoundPlan, style = MaterialTheme.typography.bodyMedium)

                        when (aiPlanNotesState) {
                            AsyncUiState.Loading -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator()
                                Text("Gemini Coach refining strategy...")
                            }
                            is AsyncUiState.Error -> Text(aiPlanNotesState.message, color = CombatCrimson, style = MaterialTheme.typography.bodySmall)
                            is AsyncUiState.Success -> {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Gemini Coach Adjustments", style = MaterialTheme.typography.labelMedium, color = StrikingCyan)
                                        Text(aiPlanNotesState.data, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                            AsyncUiState.Idle -> Unit
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onEnhancePlanWithGemini,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("enhance_gameplan_gemini_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                                Spacer(Modifier.padding(horizontal = 3.dp))
                                Text("Gemini Tune")
                            }
                            Button(
                                onClick = onSavePlan,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_gameplan_button")
                            ) {
                                Text("Save Plan")
                            }
                        }
                    }
                }
            }
        }

        if (savedPlans.isNotEmpty()) {
            item { Text("Saved Fight Gameplans", style = MaterialTheme.typography.titleLarge) }
            items(savedPlans, key = { it.id }) { plan ->
                ElevatedCard(shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${plan.opponentName} (${plan.primaryStyle})", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${plan.experience} • ${plan.stance} • ${plan.weightClass}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalAmber
                                )
                            }
                            IconButton(onClick = { onDeletePlan(plan.id) }) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete gameplan")
                            }
                        }
                        Text(plan.planSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
