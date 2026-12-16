package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.apps.admin.AdminAppScreen
import com.example.apps.customer.CustomerAppScreen
import com.example.apps.delivery.DeliveryAppScreen
import com.example.apps.partner.PartnerAppScreen
import com.example.core.AnshEatsRepository
import com.example.core.AppRole
import com.example.core.authStateFlow
import com.example.core.signOut
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.AuthPortalScreen
import com.example.ui.components.LoadingSplashScreen
import com.example.ui.components.PhonePasswordGateScreen
import com.example.ui.theme.AnshEatsTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    ensureFirebaseInitialized()
    enableEdgeToEdge()
    setContent {
      AnshEatsTheme {
        AnshEatsRoot()
      }
    }
  }

  private fun ensureFirebaseInitialized() {
    if (FirebaseApp.getApps(this).isNotEmpty()) return
    fun resStr(name: String): String {
      val id = resources.getIdentifier(name, "string", packageName)
      return if (id != 0) getString(id) else ""
    }
    val appId = resStr("google_app_id")
    val apiKey = resStr("google_api_key")
    val projectId = resStr("project_id")
    val senderId = resStr("gcm_defaultSenderId")
    val bucket = resStr("google_storage_bucket")
    if (appId.isNotBlank() && apiKey.isNotBlank() && projectId.isNotBlank()) {
      val options =
        FirebaseOptions.Builder()
          .setApplicationId(appId)
          .setApiKey(apiKey)
          .setProjectId(projectId)
          .apply {
            if (senderId.isNotBlank()) setGcmSenderId(senderId)
            if (bucket.isNotBlank()) setStorageBucket(bucket)
          }
          .build()
      FirebaseApp.initializeApp(this, options)
    }
  }
}

@Composable
fun AnshEatsRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val lockedApkRole = remember {
    if (BuildConfig.LOCKED_ROLE == "PORTAL") null else AppRole.fromString(BuildConfig.LOCKED_ROLE)
  }

  var splashFinished by remember { mutableStateOf(false) }
  var selectedPortalRole by remember { mutableStateOf(lockedApkRole ?: AppRole.CUSTOMER) }
  var phoneGatePassedForUid by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    delay(1100L)
    splashFinished = true
  }

  val auth = Firebase.auth
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

  if (!splashFinished) {
    LoadingSplashScreen()
    return
  }

  val user = currentUser
  if (user == null) {
    phoneGatePassedForUid = null
    AuthPortalScreen(
      selectedRole = lockedApkRole ?: selectedPortalRole,
      isRoleLocked = lockedApkRole != null,
      onSelectRole = { if (lockedApkRole == null) selectedPortalRole = it },
      onAuthSuccess = {},
    )
  } else {
    val uid = user.uid
    val activeLaunchRole = lockedApkRole ?: selectedPortalRole
    key(uid, activeLaunchRole) {
      val repo = remember(context) { AnshEatsRepository(context) }
      var bootstrapDone by remember(uid) { mutableStateOf(false) }
      var bootstrapError by remember(uid) { mutableStateOf<String?>(null) }

      LaunchedEffect(uid, activeLaunchRole) {
        bootstrapError = null
        repo.createOrLoadUserProfile(
          role = activeLaunchRole,
          displayName = user.displayName ?: "AnshEats User",
          phoneNumber = "",
          passwordPlain = "",
        ).onSuccess {
          bootstrapDone = true
        }.onFailure { err ->
          bootstrapError = err.localizedMessage ?: "Failed to initialize user profile"
        }
      }

      if (bootstrapError != null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(bootstrapError ?: "Error", color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Button(onClick = { signOut(credentialManager, scope) }) { Text("Sign Out & Retry") }
          }
        }
      } else if (!bootstrapDone) {
        LoadingSplashScreen()
      } else {
        val isBootstrapAdmin = user.email.equals("anshxff3@gmail.com", ignoreCase = true)
        val effectiveRole =
          if (isBootstrapAdmin) activeLaunchRole
          else if (activeLaunchRole == AppRole.ADMIN) AppRole.ADMIN
          else activeLaunchRole

        val vm: MainViewModel =
          viewModel(
            key = "${uid}_${effectiveRole.name}",
            factory = viewModelFactory {
              initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(AnshEatsRepository(db), uid, effectiveRole)
              }
            },
          )

        val profileState by vm.userProfile.collectAsStateWithLifecycle()
        when (val pState = profileState) {
          UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
          is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(pState.message, color = MaterialTheme.colorScheme.error)
              Spacer(Modifier.height(12.dp))
              Button(onClick = { signOut(credentialManager, scope) }) { Text("Sign Out") }
            }
          }
          is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
              Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            } else {
              val dbRole = AppRole.fromString(profile.role)
              val allowedAdmin = isBootstrapAdmin || dbRole == AppRole.ADMIN
              val roleMismatch =
                when {
                  lockedApkRole == AppRole.ADMIN -> !allowedAdmin
                  lockedApkRole != null -> !isBootstrapAdmin && dbRole != lockedApkRole
                  else -> false
                }
              val lockedRole =
                when {
                  isBootstrapAdmin -> activeLaunchRole
                  lockedApkRole != null -> lockedApkRole
                  else -> if (dbRole == AppRole.ADMIN && activeLaunchRole == AppRole.ADMIN) AppRole.ADMIN
                  else if (dbRole == AppRole.ADMIN) activeLaunchRole
                  else dbRole
                }

              if (profile.accountStatus == "SUSPENDED") {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Account Suspended by AnshEats Admin", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { signOut(credentialManager, scope) }) { Text("Sign Out") }
                  }
                }
              } else if (roleMismatch) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      "${lockedApkRole?.title} Access Locked",
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                      "This app (${lockedApkRole?.packageNameId}) only permits ${lockedApkRole?.name} accounts. Your signed-in account (${profile.email}) has role ${profile.role}.",
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = { signOut(credentialManager, scope) }) { Text("Switch Google Account") }
                  }
                }
              } else if (phoneGatePassedForUid != uid) {
                PhonePasswordGateScreen(
                  profile = profile,
                  role = lockedRole,
                  onVerified = { name, phone, newPass ->
                    if (newPass.isNotBlank() || profile.phoneNumber.isBlank()) {
                      vm.saveCredentialsAndPhone(name, phone, newPass)
                    }
                    phoneGatePassedForUid = uid
                  },
                  onSignOut = { signOut(credentialManager, scope) },
                )
              } else {
                when (lockedRole) {
                  AppRole.CUSTOMER -> CustomerAppScreen(vm, profile) { signOut(credentialManager, scope) }
                  AppRole.PARTNER -> PartnerAppScreen(vm, profile) { signOut(credentialManager, scope) }
                  AppRole.DELIVERY -> DeliveryAppScreen(vm, profile) { signOut(credentialManager, scope) }
                  AppRole.ADMIN -> AdminAppScreen(vm, profile) { signOut(credentialManager, scope) }
                }
              }
            }
          }
        }
      }
    }
  }
}
