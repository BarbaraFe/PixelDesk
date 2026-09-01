package com.pixeldesk.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta PixelDesk — tons foscos, baixa saturação, pensados para conforto visual
// prolongado (inspirada em e-readers e displays digitais antigos).

val PixelBackground = Color(0xFF111313)
val PixelTextPrimary = Color(0xFFD7D7C8)
val PixelTextSecondary = Color(0xFF96988C)
val PixelTextTertiary = Color(0xFF5C5E56)

// Destaque único do sistema (redesign inspirado em Nothing OS/CMF Phone: monocromático,
// com uma única cor de ênfase — nunca neon, nunca gradiente). Usado para o que é
// "principal agora": próximo compromisso, timer ativo, seleção em configurações.
val PixelAmber = Color(0xFFC97A3D)

// Preservadas por compatibilidade com telas que ainda referenciam cores específicas
// (ex.: ícone de clima distinguindo chuva de sol). Deixaram de ser usadas como destaque
// primário do dashboard — esse papel agora é do PixelAmber.
val PixelGreen = Color(0xFF9BAF88)
val PixelYellow = Color(0xFFC2B77C)
val PixelBlue = Color(0xFF8299A3)
val PixelRed = Color(0xFFA77C78)

val PixelBorder = Color(0xFF2A2C2A)
