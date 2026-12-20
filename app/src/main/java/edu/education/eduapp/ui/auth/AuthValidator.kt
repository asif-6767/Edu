package edu.education.eduapp.ui.auth

object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 6

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
    )

    data class RegistrationValidation(
        val fullNameError: String? = null,
        val emailError: String? = null,
        val passwordError: String? = null,
        val confirmPasswordError: String? = null
    ) {
        val isValid: Boolean
            get() = fullNameError == null &&
                emailError == null &&
                passwordError == null &&
                confirmPasswordError == null
    }

    data class LoginValidation(
        val emailError: String? = null,
        val passwordError: String? = null
    ) {
        val isValid: Boolean
            get() = emailError == null && passwordError == null
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 150 && EMAIL_REGEX.matches(trimmed)
    }

    fun validateEmailField(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Email address is required."
            !isValidEmail(trimmed) -> "Please enter a valid email address."
            else -> null
        }
    }

    fun validateLogin(email: String, password: String): LoginValidation {
        val emailErr = validateEmailField(email)
        val passErr = when {
            password.isEmpty() -> "Password is required."
            else -> null
        }
        return LoginValidation(emailError = emailErr, passwordError = passErr)
    }

    fun validateRegistration(
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): RegistrationValidation {
        val cleanName = fullName.trim()
        val nameErr = when {
            cleanName.isEmpty() -> "Full name is required."
            cleanName.length < 2 -> "Full name must be at least 2 characters."
            cleanName.length > 100 -> "Full name must be 100 characters or fewer."
            else -> null
        }
        val emailErr = validateEmailField(email)
        val passErr = when {
            password.isEmpty() -> "Password is required."
            password.length < MIN_PASSWORD_LENGTH -> "Password must be at least $MIN_PASSWORD_LENGTH characters."
            else -> null
        }
        val confirmErr = when {
            confirmPassword.isEmpty() -> "Please confirm your password."
            password != confirmPassword -> "Passwords do not match."
            else -> null
        }
        return RegistrationValidation(
            fullNameError = nameErr,
            emailError = emailErr,
            passwordError = passErr,
            confirmPasswordError = confirmErr
        )
    }
}
