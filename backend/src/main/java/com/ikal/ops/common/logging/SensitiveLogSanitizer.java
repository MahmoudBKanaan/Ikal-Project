package com.ikal.ops.common.logging;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Redacts authentication secrets from any dynamic text that is approved for application logging. */
public final class SensitiveLogSanitizer {

    public static final String REDACTED = "[REDACTED]";

    private static final Pattern JSON_PASSWORD = Pattern.compile(
            "(?i)(\\\"(?:password|passwd|pwd|passcode)\\\"\\s*:\\s*\\\")[^\\\"]*(\\\")");
    private static final Pattern LABELED_PASSWORD = Pattern.compile(
            "(?i)((?:password|passwd|pwd|passcode)\\s*[=:]\\s*)[^\\s,;&}]+");
    private static final Pattern JSON_OTP = Pattern.compile(
            "(?i)(\\\"(?:otp|otpValue|otpCode|verificationCode)\\\"\\s*:\\s*\\\")[^\\\"]*(\\\")");
    private static final Pattern LABELED_OTP = Pattern.compile(
            "(?i)((?:otp|otpValue|otpCode|verificationCode)\\s*[=:]\\s*)[^\\s,;&}]+");
    private static final Pattern OTP_QUERY_PARAMETER = Pattern.compile(
            "(?i)([?&](?:otp|otp_value|otp_code|verification_code)=)[^&#\\s]*");
    private static final Pattern JSON_TOKEN = Pattern.compile(
            "(?i)(\\\"(?:token|accessToken|refreshToken|idToken|resetToken|passwordResetToken|paymentToken)\\\""
                    + "\\s*:\\s*\\\")[^\\\"]*(\\\")");
    private static final Pattern LABELED_TOKEN = Pattern.compile(
            "(?i)((?:token|accessToken|refreshToken|idToken|resetToken|passwordResetToken|paymentToken)"
                    + "\\s*[=:]\\s*)[^\\s,;&}]+");
    private static final Pattern AUTHORIZATION_VALUE = Pattern.compile(
            "(?i)((?:authorization|proxy-authorization)\\s*[=:]\\s*(?:bearer\\s+)?)"
                    + "[^\\s,;&}]+");
    private static final Pattern BEARER_TOKEN = Pattern.compile("(?i)(\\bbearer\\s+)[^\\s,;&}]+");
    private static final Pattern TOKEN_QUERY_PARAMETER = Pattern.compile(
            "(?i)([?&](?:token|access_token|refresh_token|id_token|reset_token|payment_token)=)[^&#\\s]*");
    private static final Pattern JWT_COMPACT_VALUE = Pattern.compile(
            "(?<![A-Za-z0-9_-])[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+"
                    + "(?![A-Za-z0-9_-])");
    private static final Pattern JSON_PAYMENT_SECRET = Pattern.compile(
            "(?i)(\\\"(?:cardNumber|card_number|pan|primaryAccountNumber|cvv|cvc|securityCode|"
                    + "cardSecurityCode|trackData|magneticStripe|pinBlock|cryptogram|cardExpiry|expiryDate)"
                    + "\\\"\\s*:\\s*\\\")[^\\\"]*(\\\")");
    private static final Pattern LABELED_PAYMENT_SECRET = Pattern.compile(
            "(?i)((?:cardNumber|card_number|pan|primaryAccountNumber|cvv|cvc|securityCode|"
                    + "cardSecurityCode|trackData|magneticStripe|pinBlock|cryptogram|cardExpiry|expiryDate)"
                    + "\\s*[=:]\\s*)[^\\s,;&}]+");
    private static final Pattern PAYMENT_QUERY_PARAMETER = Pattern.compile(
            "(?i)([?&](?:card_number|pan|cvv|cvc|security_code|card_expiry)=)[^&#\\s]*");
    private static final Pattern POSSIBLE_PAN = Pattern.compile(
            "(?<!\\d)(?:\\d[ -]?){12,18}\\d(?!\\d)");
    private static final Pattern JSON_CV_CONTENT = Pattern.compile(
            "(?i)(\\\"(?:cv|cvContent|cvText|cvBody|cvPayload|resume|resumeContent|resumeText|"
                    + "resumeBody|resumePayload|curriculumVitae|coverLetter|coverLetterContent|"
                    + "documentContent|documentBody|documentPayload|documentBytes|fileContent|fileBytes|"
                    + "attachmentContent|attachmentData|binaryContent|extractedText|ocrText|base64Content|"
                    + "passportScan|nationalIdScan|iqamaScan|contractContent|certificateContent)"
                    + "\\\"\\s*:\\s*\\\")"
                    + "(?:\\\\.|[^\\\"\\\\])*(\\\")");
    private static final Pattern LABELED_CV_CONTENT = Pattern.compile(
            "(?i)((?:cv|cvContent|cvText|cvBody|cvPayload|resume|resumeContent|resumeText|"
                    + "resumeBody|resumePayload|curriculumVitae|coverLetter|coverLetterContent|"
                    + "documentContent|documentBody|documentPayload|documentBytes|fileContent|fileBytes|"
                    + "attachmentContent|attachmentData|binaryContent|extractedText|ocrText|base64Content|"
                    + "passportScan|nationalIdScan|iqamaScan|contractContent|certificateContent)"
                    + "\\s*[=:]\\s*)"
                    + "[^,;}\\r\\n]+");
    private static final Pattern CV_QUERY_PARAMETER = Pattern.compile(
            "(?i)([?&](?:cv|cv_content|resume|resume_content|cover_letter|document_content|"
                    + "document_payload|attachment_content|file_content|ocr_text|scan_content)=)"
                    + "[^&#\\s]*");
    private static final Pattern CREDENTIAL_URI = Pattern.compile(
            "(?i)((?:[a-z][a-z0-9+.-]*:)+//[^:/\\s]+:)[^@/\\s]+(@)");

    private SensitiveLogSanitizer() {
    }

    public static String redactAuthenticationSecrets(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        String redacted = JSON_PASSWORD.matcher(value).replaceAll("$1" + REDACTED + "$2");
        redacted = LABELED_PASSWORD.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = JSON_OTP.matcher(redacted).replaceAll("$1" + REDACTED + "$2");
        redacted = LABELED_OTP.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = OTP_QUERY_PARAMETER.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = JSON_TOKEN.matcher(redacted).replaceAll("$1" + REDACTED + "$2");
        redacted = LABELED_TOKEN.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = AUTHORIZATION_VALUE.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = BEARER_TOKEN.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = TOKEN_QUERY_PARAMETER.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = JWT_COMPACT_VALUE.matcher(redacted).replaceAll(REDACTED);
        redacted = JSON_PAYMENT_SECRET.matcher(redacted).replaceAll("$1" + REDACTED + "$2");
        redacted = LABELED_PAYMENT_SECRET.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = PAYMENT_QUERY_PARAMETER.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = redactLikelyCardNumbers(redacted);
        redacted = JSON_CV_CONTENT.matcher(redacted).replaceAll("$1" + REDACTED + "$2");
        redacted = LABELED_CV_CONTENT.matcher(redacted).replaceAll("$1" + REDACTED);
        redacted = CV_QUERY_PARAMETER.matcher(redacted).replaceAll("$1" + REDACTED);
        return CREDENTIAL_URI.matcher(redacted).replaceAll("$1" + REDACTED + "$2");
    }

    private static String redactLikelyCardNumbers(String value) {
        Matcher matcher = POSSIBLE_PAN.matcher(value);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String digits = matcher.group().replace(" ", "").replace("-", "");
            String replacement = isLuhnValid(digits) ? "[REDACTED-PAN]" : matcher.group();
            matcher.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static boolean isLuhnValid(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int index = digits.length() - 1; index >= 0; index--) {
            int digit = digits.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) {
                    digit -= 9;
                }
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum % 10 == 0;
    }
}
