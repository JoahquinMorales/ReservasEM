package cl.duoc.reservasem.utils

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometriaHelper {

    fun Context.findFragmentActivity(): FragmentActivity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is FragmentActivity) return current
            current = current.baseContext
        }
        return null
    }

    fun puedeAutenticar(context: Context): Pair<Boolean, String> {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS ->
                true to "Biometría disponible"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                false to "El dispositivo no cuenta con sensor biométrico"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                false to "Sensor biométrico no disponible temporalmente"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                false to "No hay huellas o rostro registrado en el dispositivo"
            else ->
                false to "Autenticación biométrica no disponible"
        }
    }

    fun autenticar(
        activity: FragmentActivity,
        titulo: String = "Identificación Biométrica EM",
        subtitulo: String = "Escuela Militar • Verifique su identidad",
        descripcion: String = "Use su huella digital, reconocimiento facial o clave de pantalla para ingresar.",
        onExito: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titulo)
            .setSubtitle(subtitulo)
            .setDescription(descripcion)
            .setAllowedAuthenticators(BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onExito()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("Dato biométrico no reconocido. Intente nuevamente.")
                }
            }
        )

        biometricPrompt.authenticate(promptInfo)
    }
}
