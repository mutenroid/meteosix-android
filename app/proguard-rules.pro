# Reglas de R8.
# kotlinx.serialization incluye sus propias reglas de consumidor.

# Glance instancia los ActionCallback por reflexión desde el broadcast.
-keep class * extends androidx.glance.appwidget.action.ActionCallback {
    <init>();
}

