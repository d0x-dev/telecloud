package com.darkk.tele.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.darkk.tele.ui.components.GlassCard
import com.darkk.tele.ui.components.PillButton
import com.darkk.tele.ui.theme.Blue
import com.darkk.tele.ui.theme.CloudBg
import com.darkk.tele.ui.theme.Ink
import com.darkk.tele.ui.theme.Mint
import com.darkk.tele.ui.theme.Muted

@Composable
fun CloudLoginScreen(
    phone: String,
    code: String,
    password: String,
    codeSent: Boolean,
    passwordRequired: Boolean,
    loading: Boolean,
    onPhoneChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSendCode: () -> Unit,
    onLogin: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .background(CloudBg),
        contentPadding = PaddingValues(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Blue, Mint))),
                contentAlignment = Alignment.Center
            ) {
                Text("C", color = Color.White, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineLarge)
            }
        }
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Tele Cloud", color = Ink, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Sign in once, then use Saved Messages as your private cloud.",
                    color = Muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
        item {
            GlassCard {
                when {
                    passwordRequired -> {
                        CloudField(password, onPasswordChange, "Two-step password", true)
                    }
                    codeSent -> {
                        CloudField(code, onCodeChange, "Telegram login code")
                    }
                    else -> {
                        CloudField(phone, onPhoneChange, "Phone number")
                    }
                }
                Spacer(Modifier.height(16.dp))
                PillButton(
                    text = when {
                        passwordRequired -> "Unlock cloud"
                        codeSent -> "Verify code"
                        else -> "Send login code"
                    },
                    onClick = if (codeSent || passwordRequired) onLogin else onSendCode,
                    modifier = Modifier.fillMaxWidth()
                )
                if (loading) {
                    Spacer(Modifier.height(14.dp))
                    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = Blue)
                }
            }
        }
    }
}

@Composable
private fun CloudField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValue,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None
    )
}
