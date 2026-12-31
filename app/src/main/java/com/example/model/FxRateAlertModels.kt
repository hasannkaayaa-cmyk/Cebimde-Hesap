package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class FxAlertDirection(val key: String, val labelTr: String, val labelEn: String) {
    ABOVE("ABOVE", "Üstüne Çıkınca", "Rises Above"),
    BELOW("BELOW", "Altına Düşünce", "Drops Below");

    companion object {
        fun fromRaw(raw: String?): FxAlertDirection =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: ABOVE
    }
}

data class FxRateAlert(
    val id: String = UUID.randomUUID().toString(),
    val code: String = "USD",
    val direction: String = FxAlertDirection.ABOVE.key,
    val targetRate: Double = 0.0,
    val enabled: Boolean = true,
    val triggered: Boolean = false,
    val autoRearm: Boolean = true,
    val lastTriggeredEpoch: Long? = null,
    val lastSeenRate: Double? = null,
    val note: String = "",
    val createdEpoch: Long = System.currentTimeMillis()
) {
    val directionEnum: FxAlertDirection get() = FxAlertDirection.fromRaw(direction)

    fun isConditionMet(currentRate: Double): Boolean {
        if (currentRate <= 0.0 || targetRate <= 0.0) return false
        return when (directionEnum) {
            FxAlertDirection.ABOVE -> currentRate >= targetRate
            FxAlertDirection.BELOW -> currentRate <= targetRate
        }
    }

    /**
     * Progress toward target in [0f..1f] for UI tracking bars.
     */
    fun progressTowardTarget(currentRate: Double): Float {
        if (currentRate <= 0.0 || targetRate <= 0.0) return 0f
        return when (directionEnum) {
            FxAlertDirection.ABOVE -> (currentRate / targetRate).toFloat().coerceIn(0f, 1f)
            FxAlertDirection.BELOW -> (targetRate / currentRate).toFloat().coerceIn(0f, 1f)
        }
    }

    fun distancePercent(currentRate: Double): Double {
        if (currentRate <= 0.0 || targetRate <= 0.0) return 0.0
        return ((targetRate - currentRate) / currentRate) * 100.0
    }
}

data class FxRateAlertEvalResult(
    val updatedAlerts: List<FxRateAlert>,
    val newlyTriggered: List<Pair<FxRateAlert, Double>>,
    val rearmedIds: List<String>
)

object FxRateAlertEvaluator {
    private const val REARM_HYSTERESIS_RATIO = 0.005 // 0.5% pullback prevents alert flapping

    fun evaluate(
        alerts: List<FxRateAlert>,
        quotes: List<MarketQuote>,
        nowEpoch: Long = System.currentTimeMillis()
    ): FxRateAlertEvalResult {
        if (alerts.isEmpty() || quotes.isEmpty()) {
            return FxRateAlertEvalResult(alerts, emptyList(), emptyList())
        }
        val quoteByCode = quotes.associateBy { it.code.uppercase() }
        val updated = mutableListOf<FxRateAlert>()
        val triggeredPairs = mutableListOf<Pair<FxRateAlert, Double>>()
        val rearmed = mutableListOf<String>()

        for (alert in alerts) {
            val quote = quoteByCode[alert.code.uppercase()]
            val currentRate = quote?.priceTry?.takeIf { it > 0.0 }
            if (currentRate == null) {
                updated += alert
                continue
            }
            if (!alert.enabled) {
                updated += alert.copy(lastSeenRate = currentRate)
                continue
            }
            val met = alert.isConditionMet(currentRate)
            when {
                met && !alert.triggered -> {
                    val fired = alert.copy(
                        triggered = true,
                        lastTriggeredEpoch = nowEpoch,
                        lastSeenRate = currentRate
                    )
                    updated += fired
                    triggeredPairs += fired to currentRate
                }
                !met && alert.triggered && alert.autoRearm -> {
                    val shouldRearm = when (alert.directionEnum) {
                        FxAlertDirection.ABOVE -> currentRate <= alert.targetRate * (1.0 - REARM_HYSTERESIS_RATIO)
                        FxAlertDirection.BELOW -> currentRate >= alert.targetRate * (1.0 + REARM_HYSTERESIS_RATIO)
                    }
                    if (shouldRearm) {
                        updated += alert.copy(triggered = false, lastSeenRate = currentRate)
                        rearmed += alert.id
                    } else {
                        updated += alert.copy(lastSeenRate = currentRate)
                    }
                }
                else -> {
                    updated += alert.copy(lastSeenRate = currentRate)
                }
            }
        }
        return FxRateAlertEvalResult(
            updatedAlerts = updated,
            newlyTriggered = triggeredPairs,
            rearmedIds = rearmed
        )
    }
}

object FxRateAlertCodec {
    fun encode(alerts: List<FxRateAlert>): String {
        val arr = JSONArray()
        alerts.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("code", a.code)
                    put("direction", a.direction)
                    put("targetRate", a.targetRate)
                    put("enabled", a.enabled)
                    put("triggered", a.triggered)
                    put("autoRearm", a.autoRearm)
                    if (a.lastTriggeredEpoch != null) put("lastTriggeredEpoch", a.lastTriggeredEpoch)
                    if (a.lastSeenRate != null) put("lastSeenRate", a.lastSeenRate)
                    put("note", a.note)
                    put("createdEpoch", a.createdEpoch)
                }
            )
        }
        return arr.toString()
    }

    fun decode(raw: String?): List<FxRateAlert> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val target = o.optDouble("targetRate", 0.0)
                    val code = o.optString("code", "").trim().uppercase()
                    if (code.isBlank() || target <= 0.0) continue
                    add(
                        FxRateAlert(
                            id = o.optString("id", UUID.randomUUID().toString()).ifBlank { UUID.randomUUID().toString() },
                            code = code,
                            direction = FxAlertDirection.fromRaw(o.optString("direction", FxAlertDirection.ABOVE.key)).key,
                            targetRate = target,
                            enabled = o.optBoolean("enabled", true),
                            triggered = o.optBoolean("triggered", false),
                            autoRearm = o.optBoolean("autoRearm", true),
                            lastTriggeredEpoch = if (o.has("lastTriggeredEpoch") && !o.isNull("lastTriggeredEpoch")) o.optLong("lastTriggeredEpoch") else null,
                            lastSeenRate = if (o.has("lastSeenRate") && !o.isNull("lastSeenRate")) o.optDouble("lastSeenRate") else null,
                            note = o.optString("note", ""),
                            createdEpoch = o.optLong("createdEpoch", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
