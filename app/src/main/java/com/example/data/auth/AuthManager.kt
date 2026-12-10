package com.example.data.auth

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class AuthStatus {
    CHECKING,
    AUTHENTICATING,
    AUTHENTICATED,
    UNAUTHENTICATED,
    ERROR
}

data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoURL: String = "",
    val photoUrl: String = "",
    val bio: String = "",
    val provider: String = "google",
    val createdAt: Any? = null,
    val updatedAt: Any? = null
) {
    fun getAvatarUrl(): String = photoURL.ifBlank { photoUrl }
}

class AuthManager(private val context: Context) {

    private val TAG = "AuthManager"
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val auth: FirebaseAuth?
        get() = try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAuth not available: ${e.message}")
            null
        }

    private val firestore: FirebaseFirestore?
        get() = try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseFirestore not available: ${e.message}")
            null
        }

    private val credentialManager by lazy { CredentialManager.create(context) }

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    val isLoggedIn: Boolean
        get() = auth?.currentUser != null

    private val _authStatus = MutableStateFlow(
        if (currentUser != null) AuthStatus.AUTHENTICATED else AuthStatus.UNAUTHENTICATED
    )
    val authStatus: StateFlow<AuthStatus> = _authStatus.asStateFlow()

    private val _currentUserFlow = MutableStateFlow<FirebaseUser?>(currentUser)
    val currentUserFlow: StateFlow<FirebaseUser?> = _currentUserFlow.asStateFlow()

    init {
        try {
            auth?.addAuthStateListener { firebaseAuth ->
                val user = firebaseAuth.currentUser
                _currentUserFlow.value = user
                _authStatus.value = if (user != null) AuthStatus.AUTHENTICATED else AuthStatus.UNAUTHENTICATED
                Log.d(TAG, "FirebaseAuth state changed: user=${user?.uid}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not attach FirebaseAuth listener: ${e.message}")
        }
    }

    val authState: Flow<FirebaseUser?> = callbackFlow {
        val authInstance = auth
        if (authInstance == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        trySend(authInstance.currentUser)
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        authInstance.addAuthStateListener(listener)
        awaitClose { authInstance.removeAuthStateListener(listener) }
    }

    suspend fun signInWithEmail(email: String, pass: String): Result<FirebaseUser> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud authentication service is initializing. Please try again."))
        _authStatus.value = AuthStatus.AUTHENTICATING
        return try {
            val result = authInstance.signInWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw Exception("Login failed: empty user")
            _currentUserFlow.value = user
            _authStatus.value = AuthStatus.AUTHENTICATED
            scope.launch { syncUserProfileToFirestore(user) }
            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "signInWithEmail error: ${e.message}", e)
            _authStatus.value = AuthStatus.ERROR
            Result.failure(e)
        }
    }

    suspend fun registerWithEmail(name: String, email: String, pass: String): Result<FirebaseUser> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud authentication service is initializing. Please try again."))
        _authStatus.value = AuthStatus.AUTHENTICATING
        return try {
            val result = authInstance.createUserWithEmailAndPassword(email.trim(), pass).await()
            val user = result.user ?: throw Exception("Registration failed")
            
            // Set display name in Firebase Auth
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim())
                .build()
            user.updateProfile(profileUpdates).await()

            _currentUserFlow.value = user
            _authStatus.value = AuthStatus.AUTHENTICATED
            scope.launch { syncUserProfileToFirestore(user, nameOverride = name.trim()) }
            Result.success(user)
        } catch (e: Exception) {
            Log.e(TAG, "registerWithEmail error: ${e.message}", e)
            _authStatus.value = AuthStatus.ERROR
            Result.failure(e)
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud authentication service is initializing. Please try again."))
        return try {
            authInstance.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "sendPasswordReset error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun signInWithGoogle(activityContext: Context, webClientId: String? = null): Result<FirebaseUser> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud authentication service is initializing. Please try again."))
        _authStatus.value = AuthStatus.AUTHENTICATING
        return try {
            val googleIdOptionBuilder = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)

            val defaultResId = activityContext.resources.getIdentifier("default_web_client_id", "string", activityContext.packageName)
            val generatedClientId = if (defaultResId != 0) try { activityContext.getString(defaultResId) } catch (e: Exception) { null } else null

            val targetClientId = webClientId 
                ?: generatedClientId?.takeIf { it.isNotBlank() }
                ?: "992297893550-e63rdjsnh6uvsho46lq0pejju0e6pjeq.apps.googleusercontent.com"

            googleIdOptionBuilder.setServerClientId(targetClientId)

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOptionBuilder.build())
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = result.credential
            if (credential is androidx.credentials.CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken
                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = authInstance.signInWithCredential(authCredential).await()
                val user = authResult.user ?: throw Exception("Google sign in failed")

                // Update state immediately so UI navigates without delay
                _currentUserFlow.value = user
                _authStatus.value = AuthStatus.AUTHENTICATED

                // Sync profile in background so it never slows down or blocks navigation to Home
                scope.launch {
                    syncUserProfileToFirestore(user)
                }

                Result.success(user)
            } else {
                _authStatus.value = AuthStatus.ERROR
                Result.failure(Exception("Unsupported credential type"))
            }
        } catch (e: GetCredentialCancellationException) {
            _authStatus.value = if (authInstance.currentUser != null) AuthStatus.AUTHENTICATED else AuthStatus.UNAUTHENTICATED
            Result.failure(Exception("Sign in cancelled"))
        } catch (e: Exception) {
            Log.e(TAG, "signInWithGoogle error: ${e.message}", e)
            _authStatus.value = if (authInstance.currentUser != null) AuthStatus.AUTHENTICATED else AuthStatus.ERROR
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        photoUrl: String? = null,
        bio: String? = null
    ): Result<Unit> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud service unavailable"))
        val user = authInstance.currentUser ?: return Result.failure(Exception("User not logged in"))
        return try {
            val updates = UserProfileChangeRequest.Builder()
                .setDisplayName(displayName.trim())
                .apply {
                    if (!photoUrl.isNullOrBlank()) setPhotoUri(android.net.Uri.parse(photoUrl.trim()))
                }
                .build()
            user.updateProfile(updates).await()
            _currentUserFlow.value = user

            syncUserProfileToFirestore(
                user = user,
                nameOverride = displayName.trim(),
                photoUrlOverride = photoUrl?.trim(),
                bioOverride = bio?.trim()
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateProfile error: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAccount(): Result<Unit> {
        val authInstance = auth ?: return Result.failure(Exception("Cloud service unavailable"))
        val user = authInstance.currentUser ?: return Result.failure(Exception("User not logged in"))
        return try {
            val uid = user.uid
            // Remove user document from Firestore
            firestore?.collection("users")?.document(uid)?.delete()?.await()
            // Delete user in Firebase Authentication
            user.delete().await()

            _currentUserFlow.value = null
            _authStatus.value = AuthStatus.UNAUTHENTICATED
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "deleteAccount error: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun signOut() {
        try {
            auth?.signOut()
            _currentUserFlow.value = null
            _authStatus.value = AuthStatus.UNAUTHENTICATED
        } catch (e: Exception) {
            Log.e(TAG, "signOut error: ${e.message}", e)
        }
    }

    private suspend fun syncUserProfileToFirestore(
        user: FirebaseUser,
        nameOverride: String? = null,
        photoUrlOverride: String? = null,
        bioOverride: String? = null
    ) {
        val firestoreInstance = firestore ?: return
        try {
            val userDoc = firestoreInstance.collection("users").document(user.uid)
            val snapshot = try { userDoc.get().await() } catch (e: Exception) { null }
            val existingCreatedAt = snapshot?.get("createdAt")
            val existingBio = snapshot?.getString("bio") ?: ""

            val photo = photoUrlOverride ?: user.photoUrl?.toString() ?: ""
            val name = nameOverride ?: user.displayName ?: "MPLAYER Listener"
            val email = user.email ?: ""
            val bio = bioOverride ?: existingBio

            val data = hashMapOf<String, Any?>(
                "uid" to user.uid,
                "displayName" to name,
                "email" to email,
                "photoURL" to photo,
                "photoUrl" to photo,
                "bio" to bio,
                "provider" to "google",
                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
            )
            if (existingCreatedAt == null) {
                data["createdAt"] = com.google.firebase.firestore.FieldValue.serverTimestamp()
            }
            userDoc.set(data, SetOptions.merge()).await()
            Log.i(TAG, "Successfully synced user document users/${user.uid} to Firestore")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync user profile to Firestore: ${e.message}")
        }
    }

    suspend fun fetchUserProfile(uid: String): UserProfile? {
        val firestoreInstance = firestore ?: return null
        return try {
            val snapshot = firestoreInstance.collection("users").document(uid).get().await()
            snapshot.toObject(UserProfile::class.java)
        } catch (e: Exception) {
            Log.w(TAG, "fetchUserProfile error: ${e.message}")
            null
        }
    }
}
