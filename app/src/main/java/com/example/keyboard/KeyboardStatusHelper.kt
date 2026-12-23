package com.example.keyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

data class KeyboardActivationStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean
) {
    val isReady: Boolean get() = isEnabled && isSelected
}

object KeyboardStatusHelper {
    private const val IME_CLASS_NAME = "com.example.keyboard.SmartAiInputMethodService"

    fun checkStatus(context: Context): KeyboardActivationStatus {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return KeyboardActivationStatus(false, false)
        val pkg = context.packageName
        val enabled = imm.enabledInputMethodList.any { info ->
            info.packageName == pkg && (info.serviceName == IME_CLASS_NAME || info.id.contains("SmartAiInputMethodService"))
        }
        val defaultIme = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()
        val selected = defaultIme.contains(pkg) && defaultIme.contains("SmartAiInputMethodService")
        return KeyboardActivationStatus(isEnabled = enabled, isSelected = selected)
    }

    fun openKeyboardSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun showInputMethodPicker(context: Context) {
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }
}
