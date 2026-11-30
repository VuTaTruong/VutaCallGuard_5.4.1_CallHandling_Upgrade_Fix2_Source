package vn.vuta.callguard

import android.telecom.Call
import android.telecom.CallScreeningService

class SpamCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart
        val incoming = callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        if (!incoming) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val risk = CallerIntelligence.evaluate(this, number)
        val (policyBlock, policyReason) = SpamPolicy.shouldBlock(this, number)
        val autoBlockHighRisk = getSharedPreferences("vuta_ai", MODE_PRIVATE).getBoolean("auto_block_high_risk_calls", false)
        val aiBlock = SpamPolicy.isEnabled(this) && autoBlockHighRisk && risk.score >= 80 && risk.level != "LOW"
        val block = policyBlock || aiBlock
        val reason = if (aiBlock && !policyBlock) "Caller Intelligence: ${risk.level} (${risk.score})" else policyReason
        if (block || reason.startsWith("Cảnh báo số lạ") || risk.score >= 30) {
            if (!block) SpamStore(this).addHistory(number, "CUỘC GỌI", "$reason • Risk ${risk.score}/100")
            SpamStore(this).addSecurityEvent("CALL_RISK", risk.level, "LOCAL_HEURISTIC", if (block) "BLOCK_OR_SILENCE" else "ALLOW_OR_WARN")
        }

        val mode = getSharedPreferences(SpamPolicy.PREFS, MODE_PRIVATE).getString(SpamPolicy.CALL_MODE, "REJECT") ?: "REJECT"
        // REJECT explicitly declines blocked calls at Android call-screening level. The carrier controls any audio/network announcement; this API cannot play a custom unavailable-number message.
        // SILENCE keeps the call in the call flow without ringing.
        if (block) {
            val handling = CallHandlingManager.recordBlockedCall(this, number, mode, reason, risk.score)
            // CallScreeningService can reject or silence. VoIP, carrier forwarding and
            // caller-side announcements require external telephony infrastructure.
            if (mode == "SMART_REJECT" || mode == "VOIP" || mode == "FORWARD" || mode == "REVERSE") {
                CallHandlingManager.notifyBlockedCall(this, number, mode, handling.attempts, handling.message)
            }
        }

        val rejectMode = mode != "SILENCE"
        val response = CallResponse.Builder()
            .setDisallowCall(block && rejectMode)
            .setRejectCall(block && rejectMode)
            .setSilenceCall(block && mode == "SILENCE")
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }
}
