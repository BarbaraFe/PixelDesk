package com.pixeldesk.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pixeldesk.config.AppConfig
import com.pixeldesk.ui.theme.PixelBorder
import com.pixeldesk.ui.theme.PixelGreen
import com.pixeldesk.ui.theme.PixelTextPrimary
import com.pixeldesk.ui.theme.PixelTextSecondary

/**
 * Tela de primeiro uso pedindo acesso ao calendário (requisito 1). Usa o mecanismo
 * oficial de permissão do Android — esta tela só explica o motivo antes de disparar o
 * diálogo do sistema; ela nunca concede a permissão sozinha.
 */
@Composable
fun PermissionScreen(
    onAllow: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = AppConfig.APP_NAME,
            style = MaterialTheme.typography.titleLarge,
            color = PixelTextSecondary
        )

        Spacer(Modifier.height(40.dp))

        Text(
            text = "ACESSO AO CALENDÁRIO",
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextPrimary
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Para mostrar seus próximos compromissos, precisamos acessar seu calendário.",
            style = MaterialTheme.typography.bodyLarge,
            color = PixelTextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(48.dp))

        RetroButton(text = "PERMITIR", onClick = onAllow, emphasized = true)

        Spacer(Modifier.height(16.dp))

        RetroButton(text = "AGORA NÃO", onClick = onSkip, emphasized = false)
    }
}

@Composable
private fun RetroButton(text: String, onClick: () -> Unit, emphasized: Boolean) {
    Box(
        modifier = Modifier
            .border(width = 1.dp, color = if (emphasized) PixelGreen else PixelBorder)
            .clickable { onClick() }
            .padding(horizontal = 32.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (emphasized) PixelGreen else PixelTextSecondary
        )
    }
}
