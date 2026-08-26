package com.ikal.luqma.passwordmanager

import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.CreateCredentialNoCreateOptionException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.functions.Coroutine
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class LuqmaPasswordManagerModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("LuqmaPasswordManager")

    AsyncFunction("savePassword") Coroutine { identifier: String, password: String ->
      if (identifier.isBlank() || password.isEmpty()) {
        throw InvalidPasswordCredentialException()
      }
      val activity = appContext.currentActivity ?: throw Exceptions.MissingActivity()
      val credentialManager = CredentialManager.create(activity)
      try {
        credentialManager.createCredential(
          activity,
          CreatePasswordRequest(id = identifier.trim(), password = password)
        )
        return@Coroutine "saved"
      } catch (_: CreateCredentialCancellationException) {
        return@Coroutine "cancelled"
      } catch (_: CreateCredentialNoCreateOptionException) {
        return@Coroutine "unavailable"
      } catch (error: CreateCredentialException) {
        throw PasswordCredentialSaveException(error)
      }
    }

    AsyncFunction("getPassword") Coroutine { ->
      val activity = appContext.currentActivity ?: throw Exceptions.MissingActivity()
      val credentialManager = CredentialManager.create(activity)
      val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetPasswordOption())
        .build()
      try {
        val credential = credentialManager.getCredential(activity, request).credential
        if (credential !is PasswordCredential) return@Coroutine null
        return@Coroutine mapOf(
          "identifier" to credential.id,
          "password" to credential.password
        )
      } catch (_: NoCredentialException) {
        return@Coroutine null
      } catch (_: GetCredentialCancellationException) {
        return@Coroutine null
      } catch (error: GetCredentialException) {
        throw PasswordCredentialReadException(error)
      }
    }
  }
}

private class InvalidPasswordCredentialException :
  CodedException("A non-blank identifier and password are required")

private class PasswordCredentialSaveException(cause: Throwable) :
  CodedException("The password manager could not save this credential", cause)

private class PasswordCredentialReadException(cause: Throwable) :
  CodedException("The password manager could not retrieve credentials", cause)
