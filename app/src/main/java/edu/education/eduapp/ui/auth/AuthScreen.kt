package edu.education.eduapp.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EduuEmerald
import com.example.ui.theme.EduuEmeraldSoft
import com.example.ui.theme.EduuInk
import com.example.ui.theme.EduuInkLight
import com.example.ui.theme.EduuPrimary
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import edu.education.eduapp.data.friendlyFirestoreMessage
import edu.education.eduapp.repository.EduuRepository
import edu.education.eduapp.ui.components.EduuLogoBadge
import kotlinx.coroutines.launch

private enum class AuthMode {
    LOGIN, REGISTER, FORGOT_PASSWORD
}

@Composable
fun AuthScreen(
    auth: FirebaseAuth,
    db: FirebaseFirestore,
    onRegistrationStateChanged: (Boolean) -> Unit,
    onAuthSuccess: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val repository = remember(db, auth) { EduuRepository(db = db, auth = auth) }

    var mode by remember { mutableStateOf(AuthMode.LOGIN) }

    // Shared / form state
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    // Validation & feedback state
    var fullNameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    var bannerError by remember { mutableStateOf<String?>(null) }
    var bannerSuccess by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    fun clearErrorsAndMessages() {
        fullNameError = null
        emailError = null
        passwordError = null
        confirmPasswordError = null
        bannerError = null
        bannerSuccess = null
    }

    fun switchMode(next: AuthMode) {
        clearErrorsAndMessages()
        password = ""
        confirmPassword = ""
        showPassword = false
        showConfirmPassword = false
        mode = next
    }

    BackHandler(enabled = mode != AuthMode.LOGIN && !isLoading) {
        switchMode(AuthMode.LOGIN)
    }

    fun submitLogin() {
        clearErrorsAndMessages()
        focusManager.clearFocus()
        val validation = AuthValidator.validateLogin(email = email, password = password)
        emailError = validation.emailError
        passwordError = validation.passwordError
        if (!validation.isValid) return

        isLoading = true
        scope.launch {
            val result = EmailAuthHelper.signInWithEmail(
                auth = auth,
                email = email,
                password = password
            )
            result.onSuccess {
                isLoading = false
                onAuthSuccess()
            }.onFailure { err ->
                isLoading = false
                bannerError = err.message ?: "Login failed. Please check your credentials."
            }
        }
    }

    fun submitRegistration() {
        clearErrorsAndMessages()
        focusManager.clearFocus()
        val validation = AuthValidator.validateRegistration(
            fullName = fullName,
            email = email,
            password = password,
            confirmPassword = confirmPassword
        )
        fullNameError = validation.fullNameError
        emailError = validation.emailError
        passwordError = validation.passwordError
        confirmPasswordError = validation.confirmPasswordError
        if (!validation.isValid) return

        isLoading = true
        onRegistrationStateChanged(true)
        scope.launch {
            val authResult = EmailAuthHelper.registerWithEmail(
                auth = auth,
                fullName = fullName,
                email = email,
                password = password
            )
            authResult.onSuccess { user ->
                val profileResult = repository.ensureUserProfile(
                    user = user,
                    fullNameOverride = fullName.trim()
                )
                profileResult.onFailure { profileErr ->
                    // User account is created; still proceed, and AuthenticatedEduuShell will retry ensureProfileExists.
                    bannerError = friendlyFirestoreMessage(
                        profileErr,
                        "Account created, but profile sync is pending."
                    )
                }
                isLoading = false
                onRegistrationStateChanged(false)
                onAuthSuccess()
            }.onFailure { err ->
                isLoading = false
                onRegistrationStateChanged(false)
                bannerError = err.message ?: "Could not create account. Please try again."
            }
        }
    }

    fun submitPasswordReset() {
        clearErrorsAndMessages()
        focusManager.clearFocus()
        val err = AuthValidator.validateEmailField(email)
        emailError = err
        if (err != null) return

        isLoading = true
        scope.launch {
            val result = EmailAuthHelper.sendPasswordReset(auth = auth, email = email)
            isLoading = false
            result.onSuccess {
                bannerSuccess = "Password reset link sent to ${email.trim()}. Check your inbox (and spam folder)."
            }.onFailure { resetErr ->
                bannerError = resetErr.message ?: "Could not send password reset email."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Dark Obsidian Hero Section
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(EduuInk, EduuInkLight)))
        ) {
            Image(
                painter = painterResource(id = R.drawable.eduu_auth_banner),
                contentDescription = "EDUU learning hero artwork",
                contentScale = ContentScale.Crop,
                alpha = 0.46f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                EduuInk.copy(alpha = 0.55f),
                                Color.Transparent,
                                EduuInk.copy(alpha = 0.94f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
                    .height(194.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                EduuLogoBadge(appName = "EDUU", darkSurface = true)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Welcome back"
                            AuthMode.REGISTER -> "Create Student Account"
                            AuthMode.FORGOT_PASSWORD -> "Reset Your Password"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = when (mode) {
                            AuthMode.LOGIN -> "Sign in with your email and password to access courses."
                            AuthMode.REGISTER -> "শিখুন সহজ ও সুন্দরভাবে। Start learning in seconds."
                            AuthMode.FORGOT_PASSWORD -> "We will email you a secure link to reset your password."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.84f)
                    )
                }
            }
        }

        // Main Auth Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (mode != AuthMode.LOGIN) {
                        TextButton(
                            onClick = { switchMode(AuthMode.LOGIN) },
                            enabled = !isLoading,
                            modifier = Modifier.testTag("auth_back_to_login")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to login",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Back to Login")
                        }
                    }

                    if (bannerError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = bannerError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier
                                    .padding(12.dp)
                                    .testTag("auth_error_banner")
                            )
                        }
                    }

                    if (bannerSuccess != null) {
                        Surface(
                            color = EduuEmeraldSoft,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = EduuEmerald,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = bannerSuccess!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EduuInk,
                                    modifier = Modifier.testTag("auth_success_banner")
                                )
                            }
                        }
                    }

                    if (mode == AuthMode.REGISTER) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it
                                fullNameError = null
                            },
                            label = { Text("Full Name") },
                            leadingIcon = {
                                Icon(Icons.Default.Person, contentDescription = null)
                            },
                            singleLine = true,
                            isError = fullNameError != null,
                            supportingText = fullNameError?.let { err -> { Text(err) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_name_input")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            emailError = null
                        },
                        label = { Text("Email Address") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null)
                        },
                        singleLine = true,
                        isError = emailError != null,
                        supportingText = emailError?.let { err -> { Text(err) } },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = if (mode == AuthMode.FORGOT_PASSWORD) ImeAction.Done else ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (mode == AuthMode.FORGOT_PASSWORD) submitPasswordReset() }
                        ),
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    if (mode != AuthMode.FORGOT_PASSWORD) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                passwordError = null
                            },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("toggle_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showPassword) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            isError = passwordError != null,
                            supportingText = passwordError?.let { err -> { Text(err) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (mode == AuthMode.REGISTER) ImeAction.Next else ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (mode == AuthMode.LOGIN) submitLogin() }
                            ),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )
                    }

                    if (mode == AuthMode.REGISTER) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = {
                                confirmPassword = it
                                confirmPasswordError = null
                            },
                            label = { Text("Confirm Password") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null)
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showConfirmPassword = !showConfirmPassword },
                                    modifier = Modifier.testTag("toggle_confirm_password_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password"
                                    )
                                }
                            },
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            isError = confirmPasswordError != null,
                            supportingText = confirmPasswordError?.let { err -> { Text(err) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { submitRegistration() }
                            ),
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("register_confirm_password_input")
                        )
                    }

                    if (mode == AuthMode.LOGIN) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                            TextButton(
                                onClick = { switchMode(AuthMode.FORGOT_PASSWORD) },
                                enabled = !isLoading,
                                modifier = Modifier.testTag("forgot_password_button")
                            ) {
                                Text("Forgot Password")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            when (mode) {
                                AuthMode.LOGIN -> submitLogin()
                                AuthMode.REGISTER -> submitRegistration()
                                AuthMode.FORGOT_PASSWORD -> submitPasswordReset()
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EduuPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag(
                                when (mode) {
                                    AuthMode.LOGIN -> "login_submit_button"
                                    AuthMode.REGISTER -> "register_submit_button"
                                    AuthMode.FORGOT_PASSWORD -> "reset_password_submit_button"
                                }
                            )
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = when (mode) {
                                    AuthMode.LOGIN -> "Signing in..."
                                    AuthMode.REGISTER -> "Creating account..."
                                    AuthMode.FORGOT_PASSWORD -> "Sending reset link..."
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Text(
                                text = when (mode) {
                                    AuthMode.LOGIN -> "Login"
                                    AuthMode.REGISTER -> "Create Account"
                                    AuthMode.FORGOT_PASSWORD -> "Send Reset Link"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (mode == AuthMode.LOGIN) {
                        OutlinedButton(
                            onClick = { switchMode(AuthMode.REGISTER) },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("create_new_account_button")
                        ) {
                            Text(
                                text = "Create New Account",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }

                    if (mode == AuthMode.REGISTER) {
                        TextButton(
                            onClick = { switchMode(AuthMode.LOGIN) },
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("already_have_account_button")
                        ) {
                            Text("Already have an account? Login")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = EduuEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Email & Password Auth • Role-Protected Firestore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
