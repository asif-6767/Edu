package edu.education.eduapp.ui.auth

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object EmailAuthHelper {
    suspend fun signInWithEmail(
        auth: FirebaseAuth,
        email: String,
        password: String
    ): Result<FirebaseUser> = try {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Sign-in succeeded but no user was returned."))
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mapAuthErrorMessage(e), e))
    }

    suspend fun registerWithEmail(
        auth: FirebaseAuth,
        fullName: String,
        email: String,
        password: String
    ): Result<FirebaseUser> = try {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: return Result.failure(IllegalStateException("Account created but no user was returned."))
        val cleanName = fullName.trim().take(100)
        if (cleanName.isNotEmpty()) {
            try {
                val request = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                user.updateProfile(request).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Non-fatal: Firestore profile stores the authoritative full name.
            }
        }
        Result.success(user)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mapAuthErrorMessage(e), e))
    }

    suspend fun sendPasswordReset(
        auth: FirebaseAuth,
        email: String
    ): Result<Unit> = try {
        auth.sendPasswordResetEmail(email.trim()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(IllegalStateException(mapAuthErrorMessage(e), e))
    }

    fun signOut(auth: FirebaseAuth) {
        auth.signOut()
    }

    fun mapAuthErrorMessage(error: Throwable): String {
        return when (error) {
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please use at least ${AuthValidator.MIN_PASSWORD_LENGTH} characters."
            is FirebaseAuthInvalidCredentialsException ->
                "Invalid email or password. Please check your details and try again."
            is FirebaseAuthUserCollisionException ->
                "An account with this email already exists. Please login instead."
            is FirebaseAuthInvalidUserException -> when (error.errorCode) {
                "ERROR_USER_DISABLED" -> "This account has been disabled. Please contact support."
                else -> "No account found with this email address."
            }
            is FirebaseNetworkException ->
                "Network error. Please check your internet connection and try again."
            is FirebaseTooManyRequestsException ->
                "Too many attempts. Please wait a moment before trying again."
            is FirebaseAuthException -> when (error.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Email/Password sign-in is not enabled in Firebase Console (Authentication → Sign-in method)."
                "ERROR_INVALID_API_KEY" ->
                    "Firebase API key is invalid. Check your FIREBASE_API_KEY configuration."
                "ERROR_INVALID_EMAIL" ->
                    "Please enter a valid email address."
                "ERROR_WRONG_PASSWORD" ->
                    "Incorrect password. Please try again or reset your password."
                else -> error.localizedMessage ?: "Authentication failed. Please try again."
            }
            else -> error.localizedMessage ?: "Authentication failed. Please try again."
        }
    }
}
