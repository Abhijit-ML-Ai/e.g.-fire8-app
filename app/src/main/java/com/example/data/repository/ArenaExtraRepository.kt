package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AiEmployee
import com.example.data.model.AiEmployeeSpecialty
import com.example.data.model.DisputeCategory
import com.example.data.model.DisputeStatus
import com.example.data.model.DisputeTicket
import com.example.data.model.ReferralRecord
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ArenaExtraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- AGREEMENT & SIGNATURE PERSISTENCE ---

    suspend fun saveAgreementAcceptance(
        version: String,
        signatureType: String,
        signatureName: String,
        signatureData: String
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val cleanType = if (signatureType.equals("DRAWN", ignoreCase = true)) "DRAWN" else "TYPED"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "agreementAccepted" to true,
                        "agreementVersion" to version.trim().ifBlank { UserProfile.CURRENT_AGREEMENT_VERSION }.take(24),
                        "agreementSignatureType" to cleanType,
                        "agreementSignatureName" to signatureName.trim().take(80),
                        "agreementSignatureData" to signatureData.take(12000),
                        "agreementAcceptedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/agreement")
            Result.failure(e)
        }
    }

    // --- REFERRAL ("REFERENCE") SYSTEM ---

    suspend fun ensureMyReferralCode(profile: UserProfile): Result<String> {
        return try {
            val uid = requireUserId()
            if (profile.referralCode.trim().length >= 6) {
                val existingCode = profile.referralCode.trim().uppercase()
                val lookupRef = db.collection("referral_codes").document(existingCode)
                val lookupSnap = lookupRef.get().await()
                if (!lookupSnap.exists()) {
                    lookupRef.set(
                        mapOf(
                            "code" to existingCode,
                            "ownerUid" to uid,
                            "ownerName" to profile.inGameName.ifBlank { profile.displayName }.ifBlank { "Player" }.take(80),
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(existingCode)
            }

            var candidate = UserProfile.generateReferralCode(uid)
            val lookupSnap = db.collection("referral_codes").document(candidate).get().await()
            if (lookupSnap.exists() && lookupSnap.getString("ownerUid") != uid) {
                candidate = "${candidate}${uid.filter { it.isLetterOrDigit() }.uppercase().takeLast(2).padEnd(2, 'X')}"
            }

            val lookupRef = db.collection("referral_codes").document(candidate)
            val existingLookup = lookupRef.get().await()
            if (!existingLookup.exists()) {
                lookupRef.set(
                    mapOf(
                        "code" to candidate,
                        "ownerUid" to uid,
                        "ownerName" to profile.inGameName.ifBlank { profile.displayName }.ifBlank { "Player" }.take(80),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "referralCode" to candidate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()

            Result.success(candidate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referral_codes")
            Result.failure(e)
        }
    }

    fun observeMyReferrals(userId: String): Flow<List<ReferralRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    fun observeAllReferrals(): Flow<List<ReferralRecord>> = flow {
        emitAll(
            db.collection("referrals")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(ReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    suspend fun redeemReferralCode(rawCode: String): Result<Long> {
        val code = rawCode.trim().uppercase()
        if (!Regex("^[A-Z0-9\\-]{6,24}$").matches(code)) {
            return Result.failure(IllegalArgumentException("Enter a valid referral code (example: F8-ABC123)."))
        }
        return try {
            val uid = requireUserId()
            val codeSnap = db.collection("referral_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Referral code '$code' not found. Please check with your friend."))
            }
            val referrerUid = codeSnap.getString("ownerUid").orEmpty()
            if (referrerUid.isBlank()) {
                return Result.failure(IllegalStateException("Referral code is invalid."))
            }
            if (referrerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot redeem your own referral code."))
            }

            val referrerName = codeSnap.getString("ownerName").orEmpty().take(32)
            val configSnap = db.collection("app_config").document("settings").get().await()
            val bonusAmount = (configSnap.getLong("referralBonus") ?: 5L).coerceIn(0L, 1000L)

            val myUserRef = db.collection("users").document(uid)
            val referrerRef = db.collection("users").document(referrerUid)
            val referralRef = db.collection("referrals").document(uid)
            val myTxRef = db.collection("transactions").document()
            val referrerTxRef = db.collection("transactions").document()

            db.runTransaction { tx ->
                val mySnap = tx.get(myUserRef)
                val existingRefSnap = tx.get(referralRef)

                if (!mySnap.exists()) throw IllegalStateException("Your profile is still syncing. Try again.")
                if (existingRefSnap.exists() || !mySnap.getString("referredByUid").isNullOrBlank()) {
                    throw IllegalStateException("You have already redeemed a referral code.")
                }

                val myName = mySnap.getString("inGameName")?.ifBlank { mySnap.getString("displayName") }
                    ?.ifBlank { "Player" }.orEmpty().take(80)
                val myEmail = mySnap.getString("email").orEmpty()
                val myIgn = mySnap.getString("inGameName").orEmpty()
                val myFfUid = mySnap.getString("ffUid").orEmpty()

                val myWallet = mySnap.getLong("walletBalance") ?: 0L
                val myRefEarn = mySnap.getLong("referralEarnings") ?: 0L

                tx.set(
                    referralRef,
                    mapOf(
                        "referrerUid" to referrerUid,
                        "referrerCode" to code,
                        "referredUid" to uid,
                        "referredName" to myName,
                        "bonusAmount" to bonusAmount,
                        "status" to "CREDITED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    myUserRef,
                    mapOf(
                        "walletBalance" to (myWallet + bonusAmount),
                        "referredByUid" to referrerUid,
                        "referredByCode" to code,
                        "referralEarnings" to (myRefEarn + bonusAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    referrerRef,
                    mapOf(
                        "walletBalance" to FieldValue.increment(bonusAmount),
                        "referralCount" to FieldValue.increment(1L),
                        "referralEarnings" to FieldValue.increment(bonusAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (bonusAmount > 0L) {
                    tx.set(
                        myTxRef,
                        mapOf(
                            "userId" to uid,
                            "userEmail" to myEmail,
                            "inGameName" to myIgn,
                            "ffUid" to myFfUid,
                            "type" to "REFERRAL_BONUS",
                            "amount" to bonusAmount,
                            "status" to "COMPLETED",
                            "note" to "Welcome referral bonus using code $code".take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        referrerTxRef,
                        mapOf(
                            "userId" to referrerUid,
                            "userEmail" to "",
                            "inGameName" to referrerName,
                            "ffUid" to "",
                            "type" to "REFERRAL_BONUS",
                            "amount" to bonusAmount,
                            "status" to "COMPLETED",
                            "note" to "Friend referral bonus ($myName joined with $code)".take(300),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(bonusAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "referrals")
            Result.failure(e)
        }
    }

    // --- USER DISPUTES & SUPPORT TICKETS ---

    fun observeMyDisputes(userId: String): Flow<List<DisputeTicket>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("disputes")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(DisputeTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    fun observeAllDisputes(): Flow<List<DisputeTicket>> = flow {
        emitAll(
            db.collection("disputes")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(DisputeTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedWith(
                        compareBy<DisputeTicket> {
                            when (it.parsedStatus) {
                                DisputeStatus.OPEN -> 0
                                DisputeStatus.IN_REVIEW -> 1
                                DisputeStatus.RESOLVED -> 2
                                DisputeStatus.REJECTED -> 3
                            }
                        }.thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
                }
        )
    }

    suspend fun submitDispute(
        profile: UserProfile,
        category: DisputeCategory,
        subject: String,
        description: String,
        tournamentId: String = "",
        tournamentTitle: String = "",
        proofScreenshotBase64: String = ""
    ): Result<Unit> {
        val cleanSubject = subject.trim().take(100)
        val cleanDesc = description.trim().take(1500)
        if (cleanSubject.length < 3) {
            return Result.failure(IllegalArgumentException("Please enter a short dispute subject (at least 3 characters)."))
        }
        if (cleanDesc.length < 5) {
            return Result.failure(IllegalArgumentException("Please describe your issue clearly (at least 5 characters)."))
        }
        if (proofScreenshotBase64.length > 720_000) {
            return Result.failure(IllegalArgumentException("Screenshot is too large. Please pick a smaller image."))
        }
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to profile.email.take(150),
                "inGameName" to profile.inGameName.take(32),
                "ffUid" to profile.ffUid.take(24),
                "tournamentId" to tournamentId.trim().take(128),
                "tournamentTitle" to tournamentTitle.trim().take(100),
                "category" to category.key,
                "subject" to cleanSubject,
                "description" to cleanDesc,
                "proofScreenshotBase64" to proofScreenshotBase64.trim(),
                "status" to DisputeStatus.OPEN.key,
                "adminResponse" to "",
                "resolvedBy" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("disputes").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "disputes")
            Result.failure(e)
        }
    }

    suspend fun updateDisputeStatus(
        ticket: DisputeTicket,
        newStatus: DisputeStatus,
        responseNote: String
    ): Result<Unit> {
        val path = "disputes/${ticket.id}"
        return try {
            val staffUid = requireUserId()
            val cleanResp = responseNote.trim().take(1000)
            db.collection("disputes").document(ticket.id)
                .update(
                    mapOf(
                        "status" to newStatus.key,
                        "adminResponse" to cleanResp,
                        "resolvedBy" to staffUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDispute(ticket: DisputeTicket): Result<Unit> {
        val path = "disputes/${ticket.id}"
        return try {
            requireUserId()
            db.collection("disputes").document(ticket.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN-ONLY AI CEO EMPLOYEES ---

    fun observeAiEmployees(): Flow<List<AiEmployee>> = flow {
        emitAll(
            db.collection("ai_employees")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(AiEmployee::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
        )
    }

    suspend fun createAiEmployee(
        name: String,
        roleTitle: String,
        specialty: AiEmployeeSpecialty,
        instructions: String
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        val cleanRole = roleTitle.trim().take(80)
        val cleanInst = instructions.trim().take(1500)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Employee name needs at least 2 characters."))
        if (cleanRole.length < 2) return Result.failure(IllegalArgumentException("Role title needs at least 2 characters."))
        if (cleanInst.length < 5) return Result.failure(IllegalArgumentException("Mission instructions need at least 5 characters."))
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "name" to cleanName,
                "roleTitle" to cleanRole,
                "specialty" to specialty.key,
                "instructions" to cleanInst,
                "lastReport" to "",
                "status" to "ACTIVE",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ai_employees").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ai_employees")
            Result.failure(e)
        }
    }

    suspend fun updateAiEmployeeReport(employee: AiEmployee, report: String): Result<Unit> {
        val path = "ai_employees/${employee.id}"
        return try {
            requireUserId()
            db.collection("ai_employees").document(employee.id)
                .update(
                    mapOf(
                        "lastReport" to report.trim().take(4000),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleAiEmployeeStatus(employee: AiEmployee, active: Boolean): Result<Unit> {
        val path = "ai_employees/${employee.id}"
        return try {
            requireUserId()
            db.collection("ai_employees").document(employee.id)
                .update(
                    mapOf(
                        "status" to if (active) "ACTIVE" else "PAUSED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiEmployee(employee: AiEmployee): Result<Unit> {
        val path = "ai_employees/${employee.id}"
        return try {
            requireUserId()
            db.collection("ai_employees").document(employee.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
