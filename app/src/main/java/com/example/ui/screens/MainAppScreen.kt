package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.database.DiscussionSession
import com.example.data.database.RoundTableMessage
import com.example.model.AiAgent
import com.example.model.AiAgentType
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.RegistrationStep
import com.example.util.PdfExporter
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

// Custom Dark Slate & Cyber Accent Colors
val SlateDark = Color(0xFF0B132B) // Premium dark background
val SlateMedium = Color(0xFF1C2541) // Secondary cards surface
val SlateLight = Color(0xFF3A506B) // Outline borders
val CyberGreen = Color(0xFF10B981) // Core positive accent
val CyberCyan = Color(0xFF00FFD1) // Glowing speaks lines
val ElectricIndigo = Color(0xFF6366F1) // Onboarding logo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Global Scaffold with deep slate theme matching high-tech AI brain theme
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SlateDark
    ) {
        Crossfade(targetState = state.currentScreen, label = "ScreenTransition") { screen ->
            when (screen) {
                AppScreen.Onboarding -> OnboardingScreen(
                    state = state,
                    onRegister = { name -> viewModel.startRegistration(name) }
                )
                AppScreen.Home -> HomeScreen(
                    state = state,
                    onIdeaChanged = { viewModel.updateProposedIdea(it) },
                    onToggleAgent = { viewModel.toggleAgentSelection(it) },
                    onStartDebate = { viewModel.startNewDebate() },
                    onSelectSession = { viewModel.selectSession(it) },
                    onDeleteSession = { viewModel.deleteSession(it) },
                    onLogout = { viewModel.logout() }
                )
                AppScreen.ActiveDebate -> ActiveDebateScreen(
                    state = state,
                    onFinishEarly = { viewModel.forceFinishAndSummarize() },
                    onBack = { viewModel.navigateBackToHome() }
                )
                AppScreen.ConsensusSummary -> ConsensusSummaryScreen(
                    state = state,
                    onBackToHome = { viewModel.navigateBackToHome() },
                    onExportPdf = {
                        PdfExporter.exportToPdf(context, state.proposedIdea, state.finalSummaryText)
                    },
                    onCopyText = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = android.content.ClipData.newPlainText("AI Roundtable Digest", state.finalSummaryText)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "تم نسخ ملخص الحل بنجاح لكليب بورد!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

/**
 * SCREEN 1: Onboarding with simulated AI account registration protocol
 */
@Composable
fun OnboardingScreen(
    state: com.example.ui.viewmodel.UiState,
    onRegister: (String) -> Unit
) {
    var nameInput by remember { mutableStateOf("") }
    val isError = nameInput.length > 50

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // High-Tech Cyber Globe / Brain Drawing (Custom canvas drawing behind)
        Box(
            modifier = Modifier
                .size(140.dp)
                .drawBehind {
                    // Draw futuristic radio pulsing radar line
                    drawCircle(
                        color = ElectricIndigo.copy(alpha = 0.15f),
                        radius = size.width / 2f
                    )
                    drawCircle(
                        color = CyberCyan.copy(alpha = 0.3f),
                        radius = size.width / 2.5f,
                        style = Stroke(width = 2f)
                    )
                    drawCircle(
                        color = CyberGreen.copy(alpha = 0.5f),
                        radius = size.width / 3.5f,
                        style = Stroke(width = 3f)
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Hub,
                contentDescription = "قبة عقول الذكاء",
                tint = CyberCyan,
                modifier = Modifier.size(56.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Title and description in clean custom fonts RTL aligned
        Text(
            text = stringResource(id = R.string.onboarding_title),
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = stringResource(id = R.string.onboarding_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFFA5B4FC),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(36.dp))

        if (!state.isRegistering) {
            // Normal Landing, asking user's name
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateMedium),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, SlateLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "سجل معلومات هويتك لتنشيط اللجنة المشتركة 👤",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 50) nameInput = it },
                        placeholder = { Text("أدخل اسمك الكريم (مثال: أحمد العتيبي)", color = Color.Gray, textAlign = TextAlign.Right) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = SlateLight,
                            focusedContainerColor = SlateDark,
                            unfocusedContainerColor = SlateDark
                        ),
                        isError = isError,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("username_input"),
                        singleLine = true
                    )

                    if (isError) {
                        Text(
                            text = "يجب ألا يتعدى الاسم 50 حرفاً",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Right
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { onRegister(nameInput) },
                        enabled = nameInput.isNotBlank() && !isError,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberGreen,
                            contentColor = Color.White,
                            disabledContainerColor = SlateLight
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("register_button")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "تسجيل وتأمين الاتصال بالذكاء الروبوتي 🔐",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        } else {
            // Live Simulated Platform Registration Protocol
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateMedium),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "جاري تهيئة وتأصيل بروتوكول التسجيل الفردي ⌛",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberCyan,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "نقوم بنسج وتأصيل هويتك لتوليد حساب آمن داخل النظم:",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Progress Loader indicator
                    LinearProgressIndicator(
                        progress = { state.registrationProgress },
                        color = CyberGreen,
                        trackColor = SlateDark,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Account lists with real-time reactive ticks
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        state.registrationSteps.forEach { step ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SlateDark.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left Status Icon
                                when (step.status) {
                                    "IDLE" -> Icon(
                                        imageVector = Icons.Default.RadioButtonUnchecked,
                                        contentDescription = "في الانتظار",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    "CONNECTING" -> CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = CyberCyan,
                                        strokeWidth = 2.dp
                                    )
                                    "LINKING" -> Icon(
                                        imageVector = Icons.Default.SyncAlt,
                                        contentDescription = "صياغة التوكين",
                                        tint = ElectricIndigo,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    "SUCCESS" -> Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "مكتمل وآمن",
                                        tint = CyberGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                // Right Name in Arabic & English
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val agent = AiAgent.ALL_AGENTS.first { it.type == step.agentType }
                                    Text(
                                        text = step.name,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(agent.color, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = agent.logoText,
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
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
}

/**
 * SCREEN 2: Home hub with discussion proposals & active options toggling
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: com.example.ui.viewmodel.UiState,
    onIdeaChanged: (String) -> Unit,
    onToggleAgent: (AiAgentType) -> Unit,
    onStartDebate: () -> Unit,
    onSelectSession: (DiscussionSession) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Welcome Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onLogout,
                modifier = Modifier
                    .size(44.dp)
                    .background(SlateMedium, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Logout,
                    contentDescription = "تسجيل خروج",
                    tint = Color.Red
                )
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "مرحباً، ${state.username} 👋",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "لجنة الذكاء الاصطناعي جاهزة للتحاور",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA5B4FC)
                )
            }
        }

        // Parent LazyColumn to scroll everything smoothly
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // New Proposal Section
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SlateMedium),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SlateLight)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "💡 اقترح فكرتك المبتكرة للتحاور والصياغة:",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        OutlinedTextField(
                            value = state.proposedIdea,
                            onValueChange = onIdeaChanged,
                            placeholder = { 
                                Text(
                                    "مثال: تأسيس تطبيق توصيل فوري يعتمد على الدرونات بميناء تجاري ذكي لتفادي زحمات الشاحنات.",
                                    color = Color.LightGray.copy(alpha = 0.6f),
                                    textAlign = TextAlign.Right
                                ) 
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyberCyan,
                                unfocusedBorderColor = SlateLight,
                                focusedContainerColor = SlateDark,
                                unfocusedContainerColor = SlateDark
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .testTag("idea_input"),
                            maxLines = 4
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Action Button
                        Button(
                            onClick = onStartDebate,
                            enabled = state.proposedIdea.isNotBlank() && state.selectedAgentTypes.size >= 2,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyberGreen,
                                contentColor = Color.White,
                                disabledContainerColor = SlateLight.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("start_debate_button")
                        ) {
                            Text(
                                text = "ابدأ نقاش الطاولة المستديرة ⚔️",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }

            // Participating Agent Selection Section
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "👥 حدد أعضاء اللجنة المشاركة بالنقاش:",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.padding(bottom = 8.dp).fillMaxWidth()
                    )
                    Text(
                        text = "(يتحاورون بالترتيب وبشكل متكامل لتوليف المخرج النهائي المشترك)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.padding(bottom = 12.dp).fillMaxWidth()
                    )

                    // Grid-like layout for agents cards
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AiAgent.ALL_AGENTS.forEach { agent ->
                            val isSelected = state.selectedAgentTypes.contains(agent.type)
                            val borderThickness = if (isSelected) 2.dp else 1.dp
                            val borderColor = if (isSelected) agent.color else SlateLight.copy(alpha = 0.4f)
                            
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) SlateMedium else SlateDark
                                ),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(borderThickness, borderColor),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .widthIn(min = 145.dp)
                                    .clickable { onToggleAgent(agent.type) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Left indicator checkbox
                                        Icon(
                                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (isSelected) "تم الاختبار" else "تجاهل",
                                            tint = if (isSelected) agent.color else Color.Gray,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        
                                        // Header visual logo text
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .background(agent.color, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = agent.logoText,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Text(
                                        text = agent.name,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    
                                    Spacer(modifier = Modifier.height(4.dp))
                                    
                                    Text(
                                        text = agent.arabicDescription,
                                        color = Color.LightGray.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Historical sessions logs lists in premium drawer elements
            item {
                Text(
                    text = "🗄️ سجل الأفكار والمناقشات السابقة:",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp).fillMaxWidth()
                )
            }

            if (state.savedSessions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .background(SlateMedium.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.AllInbox,
                                contentDescription = null,
                                tint = SlateLight,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "لم تطرح أي فكرة نقاشية حتى الآن.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(state.savedSessions, key = { it.id }) { session ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateMedium.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SlateLight.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSession(session) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onDeleteSession(session.id) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "حذف الجلسة",
                                    tint = Color.Red.copy(alpha = 0.8f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            
                            Column(
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (session.finalSummary.isNotEmpty()) "الـتقرير مـنجز ومـستخلص 🟢" else "حوار لم يكتمل 🟡",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (session.finalSummary.isNotEmpty()) CyberGreen else Color.Yellow,
                                    fontSize = 11.sp
                                )
                            }
                            
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "عرض التفاصيل",
                                tint = CyberCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            // Bottom breathing padding space
            item {
                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}

/**
 * SCREEN 3: Active circular Roundtable debate simulator
 */
@Composable
fun ActiveDebateScreen(
    state: com.example.ui.viewmodel.UiState,
    onFinishEarly: () -> Unit,
    onBack: () -> Unit
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Whenever a new message is appended, scroll down automatically immediately 
    LaunchedEffect(state.activeDiscussionMessages.size) {
        if (state.activeDiscussionMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.activeDiscussionMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Sticky Header with Proposed Idea
        Card(
            colors = CardDefaults.cardColors(containerColor = SlateMedium),
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            border = BorderStroke(1.dp, SlateLight.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "الرجوع للرئيسية",
                            tint = Color.White
                        )
                    }
                    
                    Text(
                        text = "نقاش ومداولات الطاولة المستديرة ⚔️",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberCyan,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "الفكرة: ${state.proposedIdea}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = "الجولة الحالية: ${state.currentRoundNumber} من ${state.maxRoundNumbers}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.LightGray
                )
            }
        }

        // Floating Speak State Indicator
        AnimatedVisibility(
            visible = state.currentSpeakingAgent != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val agent = state.currentSpeakingAgent?.let { type ->
                AiAgent.ALL_AGENTS.first { it.type == type }
            }
            
            if (agent != null) {
                // Neon-Lit speak banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(agent.color.copy(alpha = 0.15f))
                        .border(1.dp, agent.color.copy(alpha = 0.4f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Pulsating Glowing Ring visual indicator on left
                    val infiniteTransition = rememberInfiniteTransition(label = "ringPulse")
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 0.8f,
                        targetValue = 1.4f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1200, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "scale"
                    )

                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .drawBehind {
                                drawCircle(
                                    color = agent.color.copy(alpha = 0.6f),
                                    radius = (size.width / 2f) * pulseScale
                                )
                                drawCircle(
                                    color = agent.color,
                                    radius = size.width / 3f
                                )
                            }
                    )
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "يرد الآن: ${agent.name} ✍️",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.activeStatusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.LightGray
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(10.dp))
                        
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .background(agent.color, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = agent.logoText,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        // Live Dialogue Board
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(state.activeDiscussionMessages) { message ->
                val agentType = try { AiAgentType.valueOf(message.agentType) } catch(e: Exception) { AiAgentType.CHATGPT }
                val agent = AiAgent.ALL_AGENTS.first { it.type == agentType }
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End // All bubbles RTL
                ) {
                    // Chat speech bubble content
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateMedium.copy(alpha = 0.9f)),
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = 16.dp,
                            bottomEnd = 0.dp // Tail at bottom right
                        ),
                        border = BorderStroke(1.dp, agent.color.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            // Badge info
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = SimpleDateFormat("H:mm", Locale.getDefault()).format(Date(message.timestamp)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray,
                                    fontSize = 10.sp
                                )
                                
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = agent.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = agent.color,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(agent.color, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = agent.logoText,
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Statement
                            Text(
                                text = message.messageText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }

        // Stop and summarize early button panel
        Card(
            colors = CardDefaults.cardColors(containerColor = SlateDark),
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HorizontalDivider(color = SlateLight.copy(alpha = 0.3f), thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Button(
                    onClick = onFinishEarly,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.8f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("finish_early_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Summarize,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إنهاء السجال وصياغة الـملخص النهائي فوراً 📄",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * SCREEN 4: Master Consensus report view with system PDF download actions
 */
@Composable
fun ConsensusSummaryScreen(
    state: com.example.ui.viewmodel.UiState,
    onBackToHome: () -> Unit,
    onExportPdf: () -> Unit,
    onCopyText: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Sticky Header card
        Card(
            colors = CardDefaults.cardColors(containerColor = SlateMedium),
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            border = BorderStroke(1.dp, SlateLight.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBackToHome) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "الرجوع للصفحة الرئيسية",
                            tint = Color.White
                        )
                    }
                    
                    Text(
                        text = "الـتقرير التوجيهي والـملخص الاستثماري 📜",
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(10.dp))
                
                Text(
                    text = state.proposedIdea,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Main viewer screen or loading indicator
        if (state.isGeneratingSummary) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = CyberGreen,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "جاري توليف وصقل الـتقرير الفني المشترك بذكاء...",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "نقوم بجمع توصيات كل نموذج ومقارنتها لوضع خلاصة معيارية شاملة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Elegant Book-like display card
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateMedium.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SlateLight.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp)
                ) {
                    MarkdownViewer(markdownText = state.finalSummaryText)
                }
            }
            
            // Actions Row board
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateDark),
                shape = RoundedCornerShape(0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HorizontalDivider(color = SlateLight.copy(alpha = 0.3f), thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Export PDF Button
                    Button(
                        onClick = onExportPdf,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_pdf_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "تصدير PDF 📄",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    // Copy Text Button
                    Button(
                        onClick = onCopyText,
                        colors = ButtonDefaults.buttonColors(containerColor = SlateLight),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_text_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "نسخ التقرير 📋",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Built-In lightweight RTL markdown renderer
 */
@Composable
fun MarkdownViewer(markdownText: String) {
    if (markdownText.isBlank()) return
    
    val lines = markdownText.split("\n")
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                continue
            }
            
            when {
                trimmed.startsWith("#") -> {
                    // Title Header levels
                    val cleanHeader = trimmed.replace("#", "").trim()
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = cleanHeader,
                        style = MaterialTheme.typography.titleMedium,
                        color = CyberCyan,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(color = SlateLight.copy(alpha = 0.5f), thickness = 1.dp)
                }
                trimmed.startsWith("-") || trimmed.startsWith("*") -> {
                    // Bullet list item 
                    val cleanItem = trimmed.substring(1).trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = cleanItem,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                trimmed.firstOrNull()?.isDigit() == true && trimmed.contains(".") -> {
                    // Number list item (like "1. ", "2. " etc)
                    val prefixNumber = trimmed.takeWhile { it != ' ' }
                    val cleanBody = trimmed.substring(prefixNumber.length).trim()
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = cleanBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = prefixNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CyberCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                else -> {
                    // Regular generic paragraph text
                    // If paragraphs starts with markdown bold like '**' parse nicely 
                    val textToDisplay = trimmed.replace("**", "")
                    
                    Text(
                        text = textToDisplay,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFE2E8F0),
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
