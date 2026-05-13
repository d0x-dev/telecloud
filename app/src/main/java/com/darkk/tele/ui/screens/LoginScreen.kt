package com.darkk.tele.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Colors matching Telegram brand ──────────────────────────────────────────
private val TgBlue = Color(0xFF2AABEE)
private val TgDark = Color(0xFF17212B)
private val TgSurface = Color(0xFF1C2733)
private val TgDivider = Color(0xFF2B3B4C)
private val TgHint = Color(0xFF6E8397)
private val TgText = Color(0xFFFFFFFF)
private val TgSubtext = Color(0xFF8A9EAF)

/**
 * Full Telegram-style login flow:
 *   Step 0 – Enter API ID / API hash + phone
 *   Step 1 – Enter OTP code
 *   Step 2 – Enter 2-FA password (if required)
 */
@Composable
fun LoginScreen(
    apiId: String,
    apiHash: String,
    phone: String,
    code: String,
    password: String,
    codeSent: Boolean,
    passwordRequired: Boolean,
    loading: Boolean,
    onApiIdChange: (String) -> Unit,
    onApiHashChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onLogin: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    // Animated logo pulse
    val infiniteTransition = rememberInfiniteTransition(label = "logo_pulse")
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(56.dp))

            // ── Logo ──────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .scale(logoScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF54C5F8), TgBlue)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── Title ─────────────────────────────────────────────────────
            AnimatedContent(
                targetState = when {
                    passwordRequired -> "Two-Step Verification"
                    codeSent -> "Enter Code"
                    else -> "Your Phone"
                },
                transitionSpec = {
                    slideInVertically { it } + fadeIn() togetherWith
                            slideOutVertically { -it } + fadeOut()
                },
                label = "title_anim"
            ) { title ->
                Text(
                    text = title,
                    color = TgText,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(8.dp))

            AnimatedContent(
                targetState = when {
                    passwordRequired -> "Your account is protected by a\nadditional password"
                    codeSent -> "We have sent you a code via\nTelegram. Enter it below."
                    else -> "Please confirm your country code\nand enter your phone number"
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "sub_anim"
            ) { sub ->
                Text(
                    text = sub,
                    color = TgSubtext,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            Spacer(Modifier.height(36.dp))

            // ── Fields ────────────────────────────────────────────────────
            AnimatedVisibility(
                visible = !codeSent && !passwordRequired,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TgTextField(
                        value = apiId,
                        onValueChange = onApiIdChange,
                        label = "API ID",
                        keyboardType = KeyboardType.Number
                    )
                    TgTextField(
                        value = apiHash,
                        onValueChange = onApiHashChange,
                        label = "API Hash"
                    )
                    TgTextField(
                        value = phone,
                        onValueChange = onPhoneChange,
                        label = "Phone number (+1 234 567 8900)",
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            focusManager.clearFocus()
                            if (!loading) onSendCode()
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = codeSent && !passwordRequired,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                // OTP-style code boxes
                OtpField(
                    value = code,
                    onValueChange = onCodeChange,
                    length = 5
                )
            }

            AnimatedVisibility(
                visible = passwordRequired,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                TgTextField(
                    value = password,
                    onValueChange = onPasswordChange,
                    label = "Password",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        focusManager.clearFocus()
                        if (!loading) onLogin()
                    }
                )
            }

            Spacer(Modifier.height(32.dp))

            // ── Action button ─────────────────────────────────────────────
            val canProceed = !loading &&
                    apiId.isNotBlank() && apiHash.isNotBlank() && phone.isNotBlank()

            Button(
                onClick = if (codeSent) onLogin else onSendCode,
                enabled = if (codeSent || passwordRequired) !loading else canProceed,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TgBlue,
                    disabledContainerColor = TgBlue.copy(alpha = 0.38f)
                )
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = when {
                            passwordRequired -> "Submit Password"
                            codeSent -> "Next"
                            else -> "Next"
                        },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// ── Telegram-style outlined text field ───────────────────────────────────────
@Composable
fun TgTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onImeAction: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TgHint) },
        singleLine = true,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onImeAction?.invoke() },
            onNext = { onImeAction?.invoke() }
        ),
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = TgText,
            unfocusedTextColor = TgText,
            cursorColor = TgBlue,
            focusedBorderColor = TgBlue,
            unfocusedBorderColor = TgDivider,
            focusedContainerColor = TgSurface,
            unfocusedContainerColor = TgSurface,
            focusedLabelColor = TgBlue,
            unfocusedLabelColor = TgHint,
        ),
        shape = RoundedCornerShape(10.dp)
    )
}

// ── 5-cell OTP input ──────────────────────────────────────────────────────────
@Composable
fun OtpField(value: String, onValueChange: (String) -> Unit, length: Int = 5) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
        // Hidden real input
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.length <= length) onValueChange(it.filter(Char::isDigit)) },
            modifier = Modifier
                .size(1.dp)
                .focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent
            )
        )

        // Visual cells
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(length) { i ->
                val char = value.getOrNull(i)
                val isFocused = i == value.length

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TgSurface)
                        .then(
                            if (isFocused) Modifier.background(
                                TgBlue.copy(alpha = 0.12f),
                                RoundedCornerShape(10.dp)
                            ) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (char != null) {
                        Text(
                            text = char.toString(),
                            color = TgText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    // Bottom cursor indicator
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .width(24.dp)
                            .height(2.dp)
                            .background(if (isFocused) TgBlue else TgDivider, RoundedCornerShape(1.dp))
                    )
                }
            }
        }
    }
}
