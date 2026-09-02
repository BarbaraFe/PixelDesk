package com.pixeldesk.media

import android.service.notification.NotificationListenerService

/**
 * Serviço "vazio" de propósito: o PixelDesk não lê notificações, só precisa que este
 * serviço exista e esteja habilitado (Ajustes → Acesso a notificações) para que
 * `MediaSessionManager.getActiveSessions()` funcione — é o mecanismo compatível com
 * qualquer app Android que exponha uma MediaSession (Spotify, YouTube Music, etc.),
 * sem integração específica com nenhum deles.
 *
 * Nenhum método de `NotificationListenerService` é sobrescrito porque o PixelDesk nunca
 * lê o conteúdo das notificações em si — só usa a permissão que este serviço concede
 * para consultar sessões de mídia ativas (ver [MediaRepository]).
 */
class MediaNotificationListenerService : NotificationListenerService()
