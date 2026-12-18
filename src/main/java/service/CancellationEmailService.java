
package service;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;

@Service
public class CancellationEmailService {

    private final JavaMailSender mailSender;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    @Value("${shms.email.test-recipient}")
    private String testRecipient;

    @Value("${shms.email.otp-expiration-minutes:10}")
    private int expirationMinutes;

    @Value("${shms.email.otp-max-attempts:5}")
    private int maxAttempts;

    @Value("${shms.email.otp-resend-cooldown-seconds:60}")
    private int resendCooldownSeconds;

    private static final String OTP_HASH = "cancelOtpHash";
    private static final String OTP_EXPIRY = "cancelOtpExpiry";
    private static final String OTP_ATTEMPTS = "cancelOtpAttempts";
    private static final String LAST_SENT = "cancelOtpLastSent";

    private static final String VERIFIED_EMAIL = "cancelVerifiedEmail";
    private static final String VERIFIED_EXPIRY = "cancelVerifiedExpiry";

    public CancellationEmailService(
            JavaMailSender mailSender,
            PasswordEncoder passwordEncoder
    ) {
        this.mailSender = mailSender;
        this.passwordEncoder = passwordEncoder;
    }

    // Send a verification code to the configured test email only
    public boolean sendVerificationCode(
            String email,
            HttpSession session
    ) {

        if (email == null || testRecipient == null) {
            return false;
        }

        String normalizedEmail = normalizeEmail(email);

        if (!normalizedEmail.equals(normalizeEmail(testRecipient))) {
            return false;
        }

        // Check resend cooldown
        Long lastSent = (Long) session.getAttribute(LAST_SENT);

        if (lastSent != null) {
            long secondsPassed =
                    Instant.now().getEpochSecond() - lastSent;

            if (secondsPassed < resendCooldownSeconds) {
                return false;
            }
        }

        // Generate a six-digit OTP
        String code = String.format(
                "%06d",
                random.nextInt(1_000_000)
        );

        // Prepare email
        SimpleMailMessage message = new SimpleMailMessage();

        message.setTo(testRecipient);
        message.setSubject(
                "The Grand SHMS - Cancellation Verification"
        );

        message.setText(
                "Hello,\n\n" +
                        "Your booking cancellation verification code is: "
                        + code + "\n\n" +
                        "This code expires in " + expirationMinutes
                        + " minutes.\n\n" +
                        "If you did not request this code, you can ignore this email.\n\n" +
                        "The Grand SHMS"
        );

        // Send the email before storing the OTP
        mailSender.send(message);

        // Store only the hashed code
        session.setAttribute(
                OTP_HASH,
                passwordEncoder.encode(code)
        );

        session.setAttribute(
                OTP_EXPIRY,
                Instant.now().plusSeconds(
                        expirationMinutes * 60L
                ).getEpochSecond()
        );

        session.setAttribute(OTP_ATTEMPTS, 0);

        session.setAttribute(
                LAST_SENT,
                Instant.now().getEpochSecond()
        );

        // Invalidate previous email verification
        clearVerifiedEmail(session);

        return true;
    }

    // Verify the submitted OTP
    public boolean verifyCode(
            String code,
            HttpSession session
    ) {

        if (code == null || code.isBlank()) {
            return false;
        }

        String storedHash =
                (String) session.getAttribute(OTP_HASH);

        Long expiry =
                (Long) session.getAttribute(OTP_EXPIRY);

        if (storedHash == null || expiry == null) {
            return false;
        }

        // Check expiration
        if (Instant.now().getEpochSecond() > expiry) {
            clearOtp(session);
            return false;
        }

        Integer attempts =
                (Integer) session.getAttribute(OTP_ATTEMPTS);

        if (attempts == null) {
            attempts = 0;
        }

        // Check maximum attempts
        if (attempts >= maxAttempts) {
            clearOtp(session);
            return false;
        }

        // Compare entered code with stored hash
        if (!passwordEncoder.matches(code.trim(), storedHash)) {

            attempts++;

            session.setAttribute(
                    OTP_ATTEMPTS,
                    attempts
            );

            if (attempts >= maxAttempts) {
                clearOtp(session);
            }

            return false;
        }

        // OTP is correct: verify the configured email
        session.setAttribute(
                VERIFIED_EMAIL,
                normalizeEmail(testRecipient)
        );

        session.setAttribute(
                VERIFIED_EXPIRY,
                Instant.now().plusSeconds(
                        expirationMinutes * 60L
                ).getEpochSecond()
        );

        clearOtp(session);

        return true;
    }

    // Check whether email verification is still valid
    public boolean isEmailVerified(HttpSession session) {

        String email =
                (String) session.getAttribute(VERIFIED_EMAIL);

        Long expiry =
                (Long) session.getAttribute(VERIFIED_EXPIRY);

        if (email == null || expiry == null) {
            return false;
        }

        if (Instant.now().getEpochSecond() > expiry) {
            clearVerifiedEmail(session);
            return false;
        }

        return true;
    }

    // Get verified email from the current session
    public String getVerifiedEmail(HttpSession session) {

        if (!isEmailVerified(session)) {
            return null;
        }

        return (String) session.getAttribute(VERIFIED_EMAIL);
    }

    // Clear verified email after cancellation
    public void clearVerifiedEmail(HttpSession session) {

        session.removeAttribute(VERIFIED_EMAIL);
        session.removeAttribute(VERIFIED_EXPIRY);
    }

    // Remove OTP data
    private void clearOtp(HttpSession session) {

        session.removeAttribute(OTP_HASH);
        session.removeAttribute(OTP_EXPIRY);
        session.removeAttribute(OTP_ATTEMPTS);
    }

    // Normalize email address
    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }
}
