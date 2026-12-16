package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.AppRole
import com.example.core.CallRecordingFile
import com.example.core.CallSession
import com.example.core.GeoAndPricing
import com.example.core.SupportTicket
import com.example.core.UserProfile
import com.example.core.WebRtcCallEngine
import com.example.core.onGoogleSignInClicked
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricBlueRoute
import com.example.ui.theme.EmeraldPartner
import com.example.ui.theme.IndigoAdmin
import kotlinx.coroutines.delay

@Composable
fun LoadingSplashScreen() {
  val infinite = rememberInfiniteTransition(label = "splash")
  val pulse by infinite.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.05f,
    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
    label = "pulse",
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Brush.verticalGradient(listOf(Color(0xFFD92A39), Color(0xFF8C141E)))),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Image(
        painter = painterResource(id = R.drawable.ic_ansheats_logo_clean),
        contentDescription = "AnshEats logo",
        modifier = Modifier.size(116.dp).scale(pulse).clip(RoundedCornerShape(28.dp)),
        contentScale = ContentScale.Crop,
      )
      Spacer(Modifier.height(20.dp))
      Text(
        text = "AnshEats",
        style = MaterialTheme.typography.displaySmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = "Fresh Food • Zero GST • Real-Time GPS",
        style = MaterialTheme.typography.bodyMedium,
        color = Color.White.copy(alpha = 0.88f),
      )
      Spacer(Modifier.height(28.dp))
      CircularProgressIndicator(color = Color.White, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
    }
  }
}

@Composable
fun AuthPortalScreen(
  selectedRole: AppRole,
  isRoleLocked: Boolean = false,
  onSelectRole: (AppRole) -> Unit,
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .height(170.dp)
        .clip(RoundedCornerShape(24.dp)),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_banner_1797419210654),
        contentDescription = "AnshEats culinary showcase",
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))),
      )
      Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
        Text(
          text = selectedRole.title,
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White,
        )
        Text(
          text = "Package: ${selectedRole.packageNameId}",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
    }

    Spacer(Modifier.height(18.dp))

    if (isRoleLocked) {
      Card(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(selectedRole.title, style = MaterialTheme.typography.titleLarge)
          Text(selectedRole.subtitle, style = MaterialTheme.typography.bodyMedium)
          Text("Isolated App Build • ${selectedRole.packageNameId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
      }
    } else {
      Text(
        text = "Choose Your App Suite",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      )
      Text(
        text = "Each role launches an isolated app panel. Customer cannot access Partner, Driver, or Admin.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(top = 4.dp),
      )

      Spacer(Modifier.height(12.dp))

      Column(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AppRole.entries.forEach { role ->
          val isSelected = role == selectedRole
          val accent =
            when (role) {
              AppRole.CUSTOMER -> CrimsonPrimary
              AppRole.PARTNER -> EmeraldPartner
              AppRole.DELIVERY -> ElectricBlueRoute
              AppRole.ADMIN -> IndigoAdmin
            }
          val icon =
            when (role) {
              AppRole.CUSTOMER -> Icons.Default.Restaurant
              AppRole.PARTNER -> Icons.Default.Storefront
              AppRole.DELIVERY -> Icons.Default.DeliveryDining
              AppRole.ADMIN -> Icons.Default.AdminPanelSettings
            }
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("role_card_${role.name.lowercase()}")
              .clickable { onSelectRole(role) },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = if (isSelected) accent.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface,
            ),
            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(44.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(icon, contentDescription = role.title, tint = accent)
                }
              }
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(role.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(role.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(role.packageNameId, style = MaterialTheme.typography.labelSmall, color = accent)
              }
              if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Selected", tint = accent)
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(18.dp))

    if (errorMsg != null) {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(bottom = 12.dp),
      ) {
        Text(
          text = errorMsg ?: "",
          color = MaterialTheme.colorScheme.onErrorContainer,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    Button(
      onClick = {
        errorMsg = null
        isLoading = true
        onGoogleSignInClicked(
          context = context,
          credentialManager = credentialManager,
          onAuthSuccess = {
            isLoading = false
            onAuthSuccess()
          },
          onAuthError = { msg ->
            isLoading = false
            errorMsg = msg
          },
          scope = scope,
          onAuthCancelled = { isLoading = false },
        )
      },
      enabled = !isLoading,
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth()
        .height(54.dp)
        .testTag("google_sign_in_button"),
      shape = RoundedCornerShape(16.dp),
    ) {
      if (isLoading) {
        CircularProgressIndicator(Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
      } else {
        Text("Continue with Google Account (${selectedRole.title})")
      }
    }

    Spacer(Modifier.height(12.dp))
    Text(
      text = "Support: Customer/Delivery +91 9779502674 • Partner +91 7657833029 (WhatsApp)",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun PhonePasswordGateScreen(
  profile: UserProfile,
  role: AppRole,
  onVerified: (displayName: String, phone: String, newPassword: String) -> Unit,
  onSignOut: () -> Unit,
) {
  val needsSetup = profile.phoneNumber.isBlank() || profile.passwordHash.isBlank()
  var displayName by remember(profile.userId) { mutableStateOf(profile.displayName) }
  var phone by remember(profile.userId) { mutableStateOf(profile.phoneNumber.ifBlank { "+91 " }) }
  var password by remember { mutableStateOf("") }
  var error by remember { mutableStateOf<String?>(null) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
      .padding(20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(Modifier.height(20.dp))
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.primaryContainer,
      modifier = Modifier.size(64.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Lock, contentDescription = "Security Gate", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
      }
    }
    Spacer(Modifier.height(14.dp))
    Text(
      text = if (needsSetup) "${role.title} Phone & Password Setup" else "${role.title} Security Unlock",
      style = MaterialTheme.typography.headlineMedium,
    )
    Text(
      text = "Signed in as ${profile.email.ifBlank { profile.displayName }}",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(20.dp))

    Card(
      modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (needsSetup) {
          OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Full Name") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
          )
        }
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("Phone Number (+91)") },
          leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
          modifier = Modifier.fillMaxWidth().testTag("phone_input"),
          singleLine = true,
        )
        OutlinedTextField(
          value = password,
          onValueChange = { password = it },
          label = { Text(if (needsSetup) "Create Account Password (min 4 chars)" else "Enter Account Password") },
          visualTransformation = PasswordVisualTransformation(),
          modifier = Modifier.fillMaxWidth().testTag("password_input"),
          singleLine = true,
        )
        if (error != null) {
          Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
          onClick = {
            val cleanPhone = phone.trim()
            if (cleanPhone.length < 10) {
              error = "Enter a valid phone number"
              return@Button
            }
            if (password.length < 4) {
              error = "Password must be at least 4 characters"
              return@Button
            }
            if (!needsSetup) {
              val matchesPhone = cleanPhone.filter { it.isDigit() }.takeLast(10) ==
                profile.phoneNumber.filter { it.isDigit() }.takeLast(10)
              val matchesHash = GeoAndPricing.sha256(password) == profile.passwordHash
              if (!matchesPhone || !matchesHash) {
                error = "Phone number or password did not match"
                return@Button
              }
              onVerified(profile.displayName, profile.phoneNumber, "")
            } else {
              onVerified(displayName.ifBlank { profile.displayName }, cleanPhone, password)
            }
          },
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_phone_password_button"),
        ) {
          Text(if (needsSetup) "Save & Enter ${role.title}" else "Unlock ${role.title}")
        }
        OutlinedButton(
          onClick = onSignOut,
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Switch Google Account / App")
        }
      }
    }
  }
}

@Composable
fun OrderDeepTimelineCard(timeline: List<String>, currentStatus: String, pickupOtp: String? = null) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Order Deep Timeline", style = MaterialTheme.typography.titleMedium)
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50)) {
          Text(
            text = currentStatus.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
      if (!pickupOtp.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Pickup OTP: $pickupOtp (Share with Delivery Partner at Restaurant)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
      if (timeline.isEmpty()) {
        Text("Waiting for timeline events...", style = MaterialTheme.typography.bodyMedium)
      } else {
        timeline.forEachIndexed { index, raw ->
          val parts = raw.split("|", limit = 3)
          val stage = parts.getOrNull(0)?.replace('_', ' ') ?: raw
          val time = parts.getOrNull(1) ?: ""
          val note = parts.getOrNull(2) ?: ""
          Row(verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
              Box(
                modifier = Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(if (index == timeline.lastIndex) MaterialTheme.colorScheme.primary else EmeraldPartner),
              )
              if (index != timeline.lastIndex) {
                Box(modifier = Modifier.width(2.dp).height(24.dp).background(MaterialTheme.colorScheme.outline))
              }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stage, style = MaterialTheme.typography.labelLarge)
                Text(time, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              if (note.isNotBlank()) {
                Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
          }
        }
      }
    }
  }
}

data class PendingCallTarget(
  val orderId: String,
  val calleeId: String,
  val calleeName: String,
  val calleeRole: String,
  val virtualNumber: String,
)

@Composable
fun VirtualCallWorkflowOverlay(
  pendingTarget: PendingCallTarget?,
  activeSession: CallSession?,
  incomingRingingSession: CallSession?,
  callerProfile: UserProfile,
  callEngine: WebRtcCallEngine,
  onClearTarget: () -> Unit,
  onStartSession: (PendingCallTarget, String) -> Unit,
  onUpdateSession: (sessionId: String, status: String?, answerSdp: String?, durationSec: Long?, recorded: Boolean?) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var gettingNumber by remember(pendingTarget) { mutableStateOf(pendingTarget != null) }
  var resolvedVirtualNumber by remember(pendingTarget) { mutableStateOf(pendingTarget?.virtualNumber ?: "") }
  var isMuted by remember { mutableStateOf(false) }
  var speakerOn by remember { mutableStateOf(false) }
  var callSeconds by remember { mutableLongStateOf(0L) }
  var appliedAnswer by remember { mutableStateOf(false) }

  val audioPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted && pendingTarget != null) {
        callEngine.startCallerSession(
          onOfferReady = { offer ->
            onStartSession(pendingTarget.copy(virtualNumber = resolvedVirtualNumber), offer)
          },
          onIceCandidateReady = {},
          onError = {
            onStartSession(pendingTarget.copy(virtualNumber = resolvedVirtualNumber), "v=0")
          },
        )
      }
    }

  val incomingPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      val incoming = incomingRingingSession ?: return@rememberLauncherForActivityResult
      if (granted) {
        callEngine.acceptIncomingSession(
          offerSdp = incoming.offerSdp,
          onAnswerReady = { answer ->
            callEngine.startRecording(incoming.id, scope)
            onUpdateSession(incoming.id, "ACCEPTED", answer, null, null)
          },
          onIceCandidateReady = {},
          onError = {
            onUpdateSession(incoming.id, "ACCEPTED", "v=0", null, null)
          },
        )
      }
    }

  LaunchedEffect(pendingTarget) {
    if (pendingTarget != null) {
      gettingNumber = true
      delay(650)
      resolvedVirtualNumber =
        if (pendingTarget.virtualNumber.startsWith("+91 44") ||
          pendingTarget.virtualNumber.startsWith("+91 22") ||
          pendingTarget.virtualNumber.startsWith("+91 80")
        ) {
          pendingTarget.virtualNumber
        } else {
          GeoAndPricing.generateVirtualNumber(pendingTarget.calleeId)
        }
      gettingNumber = false
    }
  }

  LaunchedEffect(activeSession?.status, activeSession?.answerSdp) {
    val s = activeSession ?: return@LaunchedEffect
    if (s.status == "ACCEPTED") {
      if (!appliedAnswer && s.answerSdp.isNotBlank() && s.callerId == callerProfile.userId) {
        callEngine.applyRemoteAnswer(s.answerSdp)
        callEngine.startRecording(s.id, scope)
        appliedAnswer = true
      }
      while (true) {
        delay(1000)
        callSeconds += 1
      }
    } else {
      callSeconds = 0
      appliedAnswer = false
    }
  }

  // 1. Pre-call Virtual Number + "Allow to Call" dialog
  if (pendingTarget != null && activeSession == null) {
    Box(
      modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
        Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Icon(Icons.Default.Call, contentDescription = "Free Virtual Call", tint = EmeraldPartner, modifier = Modifier.size(40.dp))
          Text("Free Masked Call", style = MaterialTheme.typography.headlineMedium)
          Text("Calling ${pendingTarget.calleeName} (${pendingTarget.calleeRole})", style = MaterialTheme.typography.bodyMedium)
          if (gettingNumber) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Text("Getting virtual bridge number (+91 44 / 22 / 80)...", style = MaterialTheme.typography.bodyMedium)
          } else {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(14.dp)) {
              Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Virtual Number Assigned", style = MaterialTheme.typography.labelSmall)
                Text(resolvedVirtualNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Your real phone number stays hidden", style = MaterialTheme.typography.bodyMedium)
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedButton(onClick = onClearTarget, modifier = Modifier.weight(1f).height(48.dp)) {
                Text("Cancel")
              }
              Button(
                onClick = {
                  val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                  if (hasAudio) {
                    callEngine.startCallerSession(
                      onOfferReady = { offer ->
                        onStartSession(pendingTarget.copy(virtualNumber = resolvedVirtualNumber), offer)
                      },
                      onIceCandidateReady = {},
                      onError = {
                        onStartSession(pendingTarget.copy(virtualNumber = resolvedVirtualNumber), "v=0")
                      },
                    )
                  } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                  }
                },
                modifier = Modifier.weight(1f).height(48.dp).testTag("allow_to_call_button"),
              ) {
                Text("Allow to Call")
              }
            }
          }
        }
      }
    }
  }

  // 2. Incoming Ringing Overlay on Receiver App (Accept / Reject)
  if (incomingRingingSession != null && incomingRingingSession.status == "RINGING") {
    Box(
      modifier = Modifier.fillMaxSize().background(Color(0xFF0E1520).copy(alpha = 0.94f)).padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = CircleShape, color = EmeraldPartner.copy(alpha = 0.2f), modifier = Modifier.size(84.dp)) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Call, contentDescription = "Incoming Call", tint = EmeraldPartner, modifier = Modifier.size(40.dp))
          }
        }
        Text("Incoming AnshEats Call", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("${incomingRingingSession.callerName} (${incomingRingingSession.callerRole})", style = MaterialTheme.typography.titleLarge, color = Color.White)
        Text("Virtual Bridge: ${incomingRingingSession.virtualNumber}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
        Text("WebRTC Audio • Auto Recording Active", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f))
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
          Button(
            onClick = { onUpdateSession(incomingRingingSession.id, "REJECTED", null, 0L, false) },
            colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
            modifier = Modifier.height(54.dp).testTag("reject_call_button"),
          ) {
            Icon(Icons.Default.CallEnd, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Reject")
          }
          Button(
            onClick = {
              val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
              if (hasAudio) {
                callEngine.acceptIncomingSession(
                  offerSdp = incomingRingingSession.offerSdp,
                  onAnswerReady = { answer ->
                    callEngine.startRecording(incomingRingingSession.id, scope)
                    onUpdateSession(incomingRingingSession.id, "ACCEPTED", answer, null, null)
                  },
                  onIceCandidateReady = {},
                  onError = {
                    onUpdateSession(incomingRingingSession.id, "ACCEPTED", "v=0", null, null)
                  },
                )
              } else {
                incomingPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPartner),
            modifier = Modifier.height(54.dp).testTag("accept_call_button"),
          ) {
            Icon(Icons.Default.Call, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Accept")
          }
        }
      }
    }
  }

  // 3. Active Ringing / Connected WebRTC Call Screen
  if (activeSession != null && (activeSession.status == "RINGING" || activeSession.status == "ACCEPTED")) {
    val peerName = if (activeSession.callerId == callerProfile.userId) activeSession.calleeName else activeSession.callerName
    Box(
      modifier = Modifier.fillMaxSize().background(Color(0xFF10141D).copy(alpha = 0.96f)).padding(24.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(Icons.Default.GraphicEq, contentDescription = "WebRTC Audio", tint = Color(0xFF60A5FA), modifier = Modifier.size(56.dp))
        Text(peerName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Text("Virtual Line: ${activeSession.virtualNumber}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF93C5FD))
        Text(
          text = if (activeSession.status == "RINGING") "Ringing..." else "Connected • ${callSeconds}s (Recording WAV)",
          style = MaterialTheme.typography.titleMedium,
          color = if (activeSession.status == "RINGING") Color(0xFFFBBF24) else EmeraldPartner,
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          IconButton(
            onClick = {
              isMuted = !isMuted
              callEngine.setMuted(isMuted)
            },
            modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.12f), CircleShape),
          ) {
            Icon(if (isMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = "Mute", tint = Color.White)
          }
          IconButton(
            onClick = {
              speakerOn = !speakerOn
              callEngine.setSpeakerEnabled(speakerOn)
            },
            modifier = Modifier.size(56.dp).background(Color.White.copy(alpha = 0.12f), CircleShape),
          ) {
            Icon(Icons.Default.VolumeUp, contentDescription = "Speaker", tint = if (speakerOn) Color(0xFF60A5FA) else Color.White)
          }
        }
        Spacer(Modifier.height(14.dp))
        Button(
          onClick = {
            val recorded = callEngine.closeSession()
            onUpdateSession(activeSession.id, "ENDED", null, callSeconds, recorded)
            onClearTarget()
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary),
          modifier = Modifier.height(54.dp).width(200.dp).testTag("end_call_button"),
        ) {
          Icon(Icons.Default.CallEnd, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("End Call")
        }
      }
    }
  }
}

@Composable
fun SupportAndCallAnalyticsSection(
  role: AppRole,
  tickets: List<SupportTicket>,
  calls: List<CallSession>,
  callEngine: WebRtcCallEngine,
  onCreateTicket: (subject: String, message: String) -> Unit,
) {
  val context = LocalContext.current
  var subject by remember { mutableStateOf("") }
  var message by remember { mutableStateOf("") }
  var recordings by remember { mutableStateOf(callEngine.listRecordings()) }
  var playingPath by remember { mutableStateOf<String?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text("${role.title} Helpline", style = MaterialTheme.typography.titleMedium)
        }
        Text(
          text = if (role.whatsappOnly) {
            "Restaurant Partner Support: ${role.supportPhone} (WhatsApp Call / Message Only)"
          } else {
            "24x7 Support Helpline: ${role.supportPhone}"
          },
          style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          if (role.whatsappOnly) {
            Button(
              onClick = {
                val clean = role.supportPhone.filter { it.isDigit() }
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$clean")))
              },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text("WhatsApp Message / Call")
            }
          } else {
            Button(
              onClick = {
                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${role.supportPhone}")))
              },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Text("Call ${role.supportPhone}")
            }
          }
        }
      }
    }

    Card(shape = RoundedCornerShape(18.dp)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Raise Support Ticket", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
          value = subject,
          onValueChange = { subject = it },
          label = { Text("Issue Subject") },
          modifier = Modifier.fillMaxWidth(),
          singleLine = true,
        )
        OutlinedTextField(
          value = message,
          onValueChange = { message = it },
          label = { Text("Describe your issue") },
          modifier = Modifier.fillMaxWidth(),
          minLines = 2,
        )
        Button(
          onClick = {
            if (subject.isNotBlank() && message.isNotBlank()) {
              onCreateTicket(subject, message)
              subject = ""
              message = ""
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Submit Ticket")
        }
      }
    }

    // Call Analytics & Recordings
    Card(shape = RoundedCornerShape(18.dp)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("WebRTC Call Analytics & Recordings", style = MaterialTheme.typography.titleMedium)
          OutlinedButton(onClick = { recordings = callEngine.listRecordings() }) { Text("Refresh") }
        }
        val acceptedCount = calls.count { it.status == "ACCEPTED" || it.status == "ENDED" }
        val rejectedCount = calls.count { it.status == "REJECTED" }
        val totalDuration = calls.sumOf { it.durationSeconds }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
          StatPill("Total Calls", "${calls.size}")
          StatPill("Answered", "$acceptedCount")
          StatPill("Rejected", "$rejectedCount")
          StatPill("Talk Time", "${totalDuration}s")
        }
        HorizontalDivider()
        if (recordings.isEmpty()) {
          Text("No call recordings saved yet on this device.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
          recordings.forEach { rec: CallRecordingFile ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text(rec.fileName, style = MaterialTheme.typography.labelLarge)
                Text("${rec.sizeBytes / 1024} KB WAV", style = MaterialTheme.typography.labelSmall)
              }
              IconButton(
                onClick = {
                  if (playingPath == rec.filePath) {
                    callEngine.stopPlayback()
                    playingPath = null
                  } else {
                    playingPath = rec.filePath
                    callEngine.playRecording(rec.filePath) { playingPath = null }
                  }
                },
              ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Play Recording")
              }
            }
          }
        }
      }
    }

    if (tickets.isNotEmpty()) {
      Text("Your Tickets", style = MaterialTheme.typography.titleMedium)
      tickets.forEach { t ->
        Card(shape = RoundedCornerShape(14.dp)) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(t.subject, style = MaterialTheme.typography.titleMedium)
              Text(t.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(t.message, style = MaterialTheme.typography.bodyMedium)
            if (t.adminReply.isNotBlank()) {
              Text("Admin: ${t.adminReply}", style = MaterialTheme.typography.bodyMedium, color = EmeraldPartner)
            }
          }
        }
      }
    }
  }
}

@Composable
fun StatPill(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

fun encodePickedPhotoToDataUri(context: android.content.Context, uri: Uri): String {
  return runCatching {
    val input = context.contentResolver.openInputStream(uri) ?: return@runCatching uri.toString()
    val original = input.use { android.graphics.BitmapFactory.decodeStream(it) } ?: return@runCatching uri.toString()
    val maxSide = 320
    val ratio = minOf(maxSide.toFloat() / original.width, maxSide.toFloat() / original.height, 1f)
    val targetW = (original.width * ratio).toInt().coerceAtLeast(1)
    val targetH = (original.height * ratio).toInt().coerceAtLeast(1)
    val scaled = android.graphics.Bitmap.createScaledBitmap(original, targetW, targetH, true)
    val baos = java.io.ByteArrayOutputStream()
    scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 55, baos)
    if (scaled != original) scaled.recycle()
    original.recycle()
    val b64 = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)
    "data:image/jpeg;base64,$b64"
  }.getOrElse { uri.toString() }
}

@Composable
fun KycPhotoPreview(
  uriOrDataUri: String,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val decodedBitmap =
    remember(uriOrDataUri) {
      if (uriOrDataUri.startsWith("data:image")) {
        runCatching {
          val b64Part = uriOrDataUri.substringAfter("base64,", "")
          val bytes = android.util.Base64.decode(b64Part, android.util.Base64.DEFAULT)
          android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
      } else {
        null
      }
    }
  if (decodedBitmap != null) {
    Image(
      bitmap = decodedBitmap,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    coil.compose.AsyncImage(
      model = uriOrDataUri,
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  }
}

