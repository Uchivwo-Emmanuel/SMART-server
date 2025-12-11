package org.example.smartserver.controller

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.Size
import org.example.smartserver.configUtil.ConfigUtility
import org.example.smartserver.dto.*
import org.example.smartserver.entity.User
import org.example.smartserver.repository.UserRepository
import org.example.smartserver.security.JwtUtil
import org.example.smartserver.service.CloudinaryService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile
import org.springframework.web.server.ResponseStatusException
import java.security.Principal

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val passwordEncoder: PasswordEncoder,
    private val jwtUtil: JwtUtil,
    private val userRepo: UserRepository,
    private val cloudinaryService: CloudinaryService,
    private val configUtil: ConfigUtility,
) {

    /* ---------------------  LOGIN  --------------------- */
    @PostMapping("/login")
    fun login(
        @Valid @RequestBody body: LoginRequest,
        response: HttpServletResponse
    ): LoginResponse {
        val user = userRepo.findByAppUserEmail(body.email)
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials")

        if (!passwordEncoder.matches(body.password, user.password)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials")
        }

        val token = jwtUtil.generate(user.appUserEmail)
        val cookie = Cookie("jwt", token).apply {
            isHttpOnly = true
            secure = configUtil.secured // true in production with HTTPS
            path = "/"
            maxAge = jwtUtil.expirationSeconds.toInt()
            setAttribute("SameSite", configUtil.sameSiteValue)
        }
        response.addCookie(cookie)

        val fullName = listOfNotNull(user.firstName, user.lastName)
            .joinToString(" ")
            .ifEmpty { user.appUserEmail }

        return LoginResponse(message = "Welcome $fullName", fullName = fullName)
    }

    /* ---------------------  SIGN-UP  --------------------- */
    @PostMapping("/signup", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun signup(
        @RequestParam("email") @Email email: String,
        @RequestParam("password") @Size(min = 8) password: String,
        @RequestParam("firstName") firstName: String? = null,
        @RequestParam("lastName") lastName: String? = null,
        @RequestParam("phoneNumber") phoneNumber: String? = null,
        @RequestParam("profilePicture") profilePicture: MultipartFile? = null,
        response: HttpServletResponse
    ): SignupResponse {

        if (userRepo.findByAppUserEmail(email) != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Email already registered")
        }

        val encodedPassword = passwordEncoder.encode(password)

        // --- optional picture upload (fail-safe) ---
        val profilePictureUrl = profilePicture?.takeIf { !it.isEmpty }?.let {
            runCatching { cloudinaryService.uploadProfileImage(it) }
                .onFailure { /* log only */ }
                .getOrNull()
        }

        val newUser = userRepo.save(
            User.createNewUser(
                email = email,
                rawPassword = encodedPassword,
                firstName = firstName,
                lastName = lastName,
                phoneNumber = phoneNumber,
                profilePictureUrl = profilePictureUrl
            )
        )

        val token = jwtUtil.generate(newUser.appUserEmail)
        val cookie = Cookie("jwt", token).apply {
            isHttpOnly = true
            secure = configUtil.secured
            path = "/"
            maxAge = jwtUtil.expirationSeconds.toInt()
            setAttribute("SameSite", configUtil.sameSiteValue)
        }
        response.addCookie(cookie)

        val fullName = listOfNotNull(newUser.firstName, newUser.lastName)
            .joinToString(" ")
            .ifEmpty { newUser.appUserEmail }

        return SignupResponse(
            message = "Account created successfully",
            fullName = fullName
        )
    }

    /* ---------------------  LOGOUT  --------------------- */
    @PostMapping("/logout")
    fun logout(response: HttpServletResponse): MessageResponse {
        val cookie = Cookie("jwt", null).apply {
            isHttpOnly = true
            secure = configUtil.secured
            path = "/"
            maxAge = 0
            setAttribute("SameSite", configUtil.sameSiteValue)
        }
        response.addCookie(cookie)
        return MessageResponse("Logged out")
    }

    /* ---------------------  CURRENT USER  --------------------- */
    @GetMapping("/me")
    fun me(): UserDto {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication == null || !authentication.isAuthenticated) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required")
        }

        val email = authentication.name
        if (email.isNullOrBlank()) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid authentication token")
        }

        val user = userRepo.findByAppUserEmail(email)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")

        val fullName = listOfNotNull(user.firstName, user.lastName)
            .joinToString(" ")
            .ifEmpty { email }

        return UserDto(
            email = email,
            firstName = user.firstName,
            lastName = user.lastName,
            phoneNumber = user.phoneNumber,
            profilePictureUrl = user.profilePictureUrl,
            fullName = fullName
        )
    }
}