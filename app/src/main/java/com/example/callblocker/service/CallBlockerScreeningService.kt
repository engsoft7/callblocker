package com.example.callblocker.service

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.callblocker.database.AppDatabase
import com.example.callblocker.database.CallEntity
import com.example.callblocker.helper.ContactHelper
import com.example.callblocker.util.BlockDecision
import com.example.callblocker.util.PhoneNumberUtil
import com.example.callblocker.util.PreferencesManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.N)
class CallBlockerScreeningService : CallScreeningService() {
    
    private val scope = CoroutineScope(Dispatchers.IO)
    
    override fun onScreenCall(callDetails: Call.Details) {
        // No Android 10+ este serviço também vê as chamadas feitas por você: nada a filtrar nelas.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            callDetails.callDirection == Call.Details.DIRECTION_OUTGOING
        ) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val phoneNumber = callDetails.handle?.schemeSpecificPart ?: "Desconhecido"

        // Este método roda na thread principal, onde o Room não deixa consultar o banco.
        scope.launch {
            val shouldBlock = try {
                shouldBlock(phoneNumber)
            } catch (e: Exception) {
                // Na dúvida, o telefone toca.
                Log.e("CallBlocker", "Falha ao avaliar a chamada", e)
                false
            }

            val response = CallResponse.Builder()
            if (shouldBlock) {
                response.setDisallowCall(true)
                response.setRejectCall(true)
                response.setSkipCallLog(false)
                response.setSkipNotification(true)
            }
            respondToCall(callDetails, response.build())

            try {
                AppDatabase.getDatabase(applicationContext).callDao().insertCall(
                    CallEntity(
                        phoneNumber = phoneNumber,
                        timestamp = System.currentTimeMillis(),
                        wasBlocked = shouldBlock
                    )
                )
            } catch (e: Exception) {
                Log.e("CallBlocker", "Falha ao salvar no histórico", e)
            }
        }
    }

    private fun shouldBlock(phoneNumber: String): Boolean {
        val mode = PreferencesManager(this).blockMode
        val blacklist = AppDatabase.getDatabase(applicationContext).blacklistDao().getAllNumbers()
        return BlockDecision.shouldBlock(
            mode = mode,
            isBlacklisted = PhoneNumberUtil.matchesAny(blacklist, phoneNumber),
            isInContacts = { ContactHelper.isNumberInContacts(this, phoneNumber) }
        )
    }
}
