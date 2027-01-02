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
        instructions: String,
        monthlySalary: Long = 0L
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        val cleanRole = roleTitle.trim().take(80)
        val cleanInst = instructions.trim().take(1500)
        val safeSalary = monthlySalary.coerceIn(0L, 1_000_000L)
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
                "monthlySalary" to safeSalary,
                "totalPaid" to 0L,
                "lastPaidMonth" to "",
                "lastPaidAt" to null,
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

    suspend fun updateAiEmployeeSalary(employee: AiEmployee, monthlySalary: Long): Result<Unit> {
        val path = "ai_employees/${employee.id}"
        val safeSalary = monthlySalary.coerceIn(0L, 1_000_000L)
        return try {
            requireUserId()
            db.collection("ai_employees").document(employee.id)
                .update(
                    mapOf(
                        "monthlySalary" to safeSalary,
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

    suspend fun payAiEmployeeSalary(employee: AiEmployee, monthKey: String): Result<Unit> {
        val path = "ai_employees/${employee.id}"
        if (employee.monthlySalary <= 0L) {
            return Result.failure(IllegalArgumentException("Set a monthly salary above ₹0 first."))
        }
        if (employee.isPaidForMonth(monthKey)) {
            return Result.failure(IllegalArgumentException("${employee.name} is already paid for $monthKey."))
        }
        return try {
            requireUserId()
            db.collection("ai_employees").document(employee.id)
                .update(
                    mapOf(
                        "totalPaid" to (employee.totalPaid + employee.monthlySalary),
                        "lastPaidMonth" to monthKey.take(10),
                        "lastPaidAt" to FieldValue.serverTimestamp(),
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

    // --- ADMIN-ONLY AI CEO PAYROLL & DAILY BRIEFING ---

    fun observeAiCeoPayroll(): Flow<com.example.data.model.AiCeoPayroll> = flow {
        emitAll(
            db.collection("ai_ceo_payroll").document("ceo")
                .snapshots()
                .map { snap ->
                    snap.toObject(
                        com.example.data.model.AiCeoPayroll::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: com.example.data.model.AiCeoPayroll()
                }
        )
    }

    suspend fun saveAiCeoPayroll(payroll: com.example.data.model.AiCeoPayroll): Result<Unit> {
        val path = "ai_ceo_payroll/ceo"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ceoMonthlySalary" to payroll.ceoMonthlySalary.coerceIn(0L, 5_000_000L),
                "totalCeoPaid" to payroll.totalCeoPaid.coerceIn(0L, 500_000_000L),
                "lastCeoPaidMonth" to payroll.lastCeoPaidMonth.take(10),
                "lastCeoPaidAt" to payroll.lastCeoPaidAt,
                "dailyBriefingEnabled" to payroll.dailyBriefingEnabled,
                "lastBriefingDate" to payroll.lastBriefingDate.take(16),
                "lastBriefingText" to payroll.lastBriefingText.take(6000),
                "preferredLanguage" to if (payroll.isNepali) "ne" else "en",
                "autoPilotEnabled" to payroll.autoPilotEnabled,
                "lastAutoPilotDate" to payroll.lastAutoPilotDate.take(16),
                "lastAutoPilotSummary" to payroll.lastAutoPilotSummary.take(4000),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ai_ceo_payroll").document("ceo").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun payAiCeoSalary(current: com.example.data.model.AiCeoPayroll, monthKey: String): Result<Unit> {
        val path = "ai_ceo_payroll/ceo"
        if (current.ceoMonthlySalary <= 0L) {
            return Result.failure(IllegalArgumentException("Set AI CEO monthly salary above ₹0 first."))
        }
        if (current.isCeoPaidForMonth(monthKey)) {
            return Result.failure(IllegalArgumentException("AI CEO is already paid for $monthKey."))
        }
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "ceoMonthlySalary" to current.ceoMonthlySalary.coerceIn(0L, 5_000_000L),
                "totalCeoPaid" to (current.totalCeoPaid + current.ceoMonthlySalary).coerceIn(0L, 500_000_000L),
                "lastCeoPaidMonth" to monthKey.take(10),
                "lastCeoPaidAt" to FieldValue.serverTimestamp(),
                "dailyBriefingEnabled" to current.dailyBriefingEnabled,
                "lastBriefingDate" to current.lastBriefingDate.take(16),
                "lastBriefingText" to current.lastBriefingText.take(6000),
                "preferredLanguage" to if (current.isNepali) "ne" else "en",
                "autoPilotEnabled" to current.autoPilotEnabled,
                "lastAutoPilotDate" to current.lastAutoPilotDate.take(16),
                "lastAutoPilotSummary" to current.lastAutoPilotSummary.take(4000),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("ai_ceo_payroll").document("ceo").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun payAllActiveAiSalaries(
        currentPayroll: com.example.data.model.AiCeoPayroll,
        employees: List<AiEmployee>,
        monthKey: String
    ): Result<Int> {
        return try {
            val uid = requireUserId()
            var count = 0
            val batch = db.batch()
            if (currentPayroll.ceoMonthlySalary > 0L && !currentPayroll.isCeoPaidForMonth(monthKey)) {
                val payload = mapOf(
                    "ceoMonthlySalary" to currentPayroll.ceoMonthlySalary.coerceIn(0L, 5_000_000L),
                    "totalCeoPaid" to (currentPayroll.totalCeoPaid + currentPayroll.ceoMonthlySalary).coerceIn(0L, 500_000_000L),
                    "lastCeoPaidMonth" to monthKey.take(10),
                    "lastCeoPaidAt" to FieldValue.serverTimestamp(),
                    "dailyBriefingEnabled" to currentPayroll.dailyBriefingEnabled,
                    "lastBriefingDate" to currentPayroll.lastBriefingDate.take(16),
                    "lastBriefingText" to currentPayroll.lastBriefingText.take(6000),
                    "preferredLanguage" to if (currentPayroll.isNepali) "ne" else "en",
                    "autoPilotEnabled" to currentPayroll.autoPilotEnabled,
                    "lastAutoPilotDate" to currentPayroll.lastAutoPilotDate.take(16),
                    "lastAutoPilotSummary" to currentPayroll.lastAutoPilotSummary.take(4000),
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(db.collection("ai_ceo_payroll").document("ceo"), payload)
                count += 1
            }
            employees.filter { it.isActive && it.monthlySalary > 0L && !it.isPaidForMonth(monthKey) }.forEach { emp ->
                batch.update(
                    db.collection("ai_employees").document(emp.id),
                    mapOf(
                        "totalPaid" to (emp.totalPaid + emp.monthlySalary),
                        "lastPaidMonth" to monthKey.take(10),
                        "lastPaidAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count += 1
            }
            if (count == 0) {
                return Result.failure(IllegalArgumentException("Everyone active is already paid for $monthKey."))
            }
            batch.commit().await()
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "ai_ceo_payroll/ceo")
            Result.failure(e)
        }
    }

    // --- USER DEVICE & APPROXIMATE REGION TELEMETRY ---

    suspend fun recordMyDeviceInfo(snapshot: com.example.util.DeviceSnapshot): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "user_devices/$uid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "deviceHash" to snapshot.deviceHash.take(64),
                "deviceBrand" to snapshot.deviceBrand.take(40),
                "deviceModel" to snapshot.deviceModel.take(60),
                "androidVersion" to snapshot.androidVersion.take(20),
                "countryCode" to snapshot.countryCode.take(8),
                "countryName" to snapshot.countryName.take(60),
                "timezone" to snapshot.timezone.take(60),
                "localeTag" to snapshot.localeTag.take(20),
                "appVersion" to snapshot.appVersion.take(20),
                "lastSeenAt" to FieldValue.serverTimestamp()
            )
            db.collection("user_devices").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeAllUserDevices(): Flow<List<com.example.data.model.UserDeviceInfo>> = flow {
        emitAll(
            db.collection("user_devices")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            com.example.data.model.UserDeviceInfo::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
        )
    }
}
