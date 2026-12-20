package com.adynu.GPSLiveTrackerRN.data.firebase

import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

data class ExistingMembersCheck(
    val duplicateNameActive: Boolean,
    val usedColors: List<String>,
)

@Singleton
class FirebaseRoomRepository @Inject constructor(
    private val database: FirebaseDatabase?,
) {
    fun isReady(): Boolean = database != null

    fun goOnline() {
        database?.goOnline()
    }

    suspend fun checkExistingMembers(
        roomId: String,
        name: String,
        deviceId: String,
    ): ExistingMembersCheck {
        val db = database ?: return ExistingMembersCheck(false, emptyList())
        return try {
            withTimeout(AppConstants.FIREBASE_CHECK_MEMBERS_TIMEOUT_MS) {
                val snapshot = db.getReference("rooms/$roomId/members").get().await()
                val normalized = name.trim().lowercase()
                var duplicate = false
                val usedColors = mutableListOf<String>()
                for (child in snapshot.children) {
                    val dto = child.getValue(MemberDto::class.java) ?: continue
                    dto.color?.let { usedColors.add(it) }
                    val existingName = dto.name?.trim()?.lowercase()
                    val existingDeviceId = dto.deviceId
                    if (existingName == normalized && existingDeviceId != deviceId) {
                        duplicate = true
                    }
                }
                ExistingMembersCheck(duplicateNameActive = duplicate, usedColors = usedColors)
            }
        } catch (_: Exception) {
            // Non-critical check: proceed to presence write if timeout/network error
            ExistingMembersCheck(duplicateNameActive = false, usedColors = emptyList())
        }
    }

    suspend fun writePresenceWithAntiGhost(
        roomId: String,
        memberId: String,
        name: String,
        emoji: String,
        color: String,
        sharing: Boolean,
        lat: Double?,
        lng: Double?,
        joinedAt: Long?,
        deviceId: String,
    ) {
        val db = database ?: error("FirebaseDatabase is not initialized")
        val myRef = db.getReference("rooms/$roomId/members/$memberId")
        val payload = hashMapOf<String, Any?>(
            "name" to name,
            "emoji" to emoji,
            "color" to color,
            "sharing" to sharing,
            "lat" to lat,
            "lng" to lng,
            "ts" to ServerValue.TIMESTAMP,
            "joinedAt" to (joinedAt ?: ServerValue.TIMESTAMP),
            "deviceId" to deviceId,
        )
        try {
            withTimeout(AppConstants.FIREBASE_WRITE_PRESENCE_TIMEOUT_MS) {
                myRef.setValue(payload).await()
            }
            myRef.onDisconnect().removeValue()
        } catch (e: Exception) {
            // Anti-ghost user: queue fire-and-forget removeValue() in FIFO order
            myRef.removeValue()
            throw e
        }
    }

    fun updateLocation(roomId: String, memberId: String, lat: Double, lng: Double) {
        val db = database ?: return
        val updates = hashMapOf<String, Any?>(
            "lat" to lat,
            "lng" to lng,
            "ts" to ServerValue.TIMESTAMP,
        )
        db.getReference("rooms/$roomId/members/$memberId").updateChildren(updates)
    }

    fun setSharing(roomId: String, memberId: String, sharing: Boolean) {
        val db = database ?: return
        db.getReference("rooms/$roomId/members/$memberId/sharing").setValue(sharing)
    }

    suspend fun removePresence(roomId: String, memberId: String) {
        val db = database ?: return
        try {
            withTimeout(AppConstants.FIREBASE_LOGOUT_TIMEOUT_MS) {
                db.getReference("rooms/$roomId/members/$memberId").removeValue().await()
            }
        } catch (_: Exception) {
            // Ignore timeout/error; onDisconnect handles cleanup
        }
    }

    fun observeMembers(roomId: String): Flow<Map<String, MemberData>> {
        val db = database ?: return emptyFlow()
        val ref = db.getReference("rooms/$roomId/members")
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val result = linkedMapOf<String, MemberData>()
                    for (child in snapshot.children) {
                        val key = child.key ?: continue
                        val dto = child.getValue(MemberDto::class.java) ?: continue
                        result[key] = dto.toDomain()
                    }
                    trySend(result)
                }

                override fun onCancelled(error: DatabaseError) {
                    // Keep stream alive; handled via connection state
                }
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }

    fun observeConnected(): Flow<Boolean> {
        val db = database ?: return emptyFlow()
        val ref = db.getReference(".info/connected")
        return callbackFlow {
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    trySend(snapshot.getValue(Boolean::class.java) ?: false)
                }

                override fun onCancelled(error: DatabaseError) = Unit
            }
            ref.addValueEventListener(listener)
            awaitClose { ref.removeEventListener(listener) }
        }
    }
}
