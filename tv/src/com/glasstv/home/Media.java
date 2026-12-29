package com.glasstv.home;

import android.service.notification.NotificationListenerService;

/** Android only tells an app what is playing if it has a service like this. It is empty on purpose: GlassTv never reads notifications. */
public final class Media extends NotificationListenerService { }
