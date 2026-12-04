package ru.allisighs.funpaytools

/**
 * Полное выключение FunPay Tools (кнопка в "Управлении"). На iOS фоновых сторожей нет,
 * поэтому выключение просто останавливает сервис, а isOff() спрашивают все, кто его запускает.
 */
object AppPower {
    private const val PREFS = "funpay_prefs"
    private const val KEY = "app_fully_disabled"

    fun isOff(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    /** Остановить всё фоновое. Флаг выключения ставит вызывающий код до вызова. */
    fun shutdownBackground(context: Context) {
        try { FunPayService.stop() } catch (_: Exception) {}
        try { DynamicAvatarManager.stop() } catch (_: Exception) {}
    }

    /** После включения обратно: динамическая аватарка (сам сервис запускает вызывающий код). */
    fun restoreBackground(context: Context, repository: FunPayRepository) {
        try { DynamicAvatarManager.startOrUpdate(context, repository) } catch (_: Exception) {}
    }
}
