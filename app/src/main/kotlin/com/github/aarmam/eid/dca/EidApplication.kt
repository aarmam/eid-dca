package com.github.aarmam.eid.dca

import android.annotation.SuppressLint
import android.app.Application
import android.graphics.BitmapFactory
import androidx.credentials.DigitalCredential
import androidx.credentials.ExperimentalDigitalCredentialApi
import androidx.credentials.registry.digitalcredentials.mdoc.MdocEntry
import androidx.credentials.registry.digitalcredentials.mdoc.MdocField
import androidx.credentials.registry.digitalcredentials.openid4vp.OpenId4VpRegistry
import androidx.credentials.registry.provider.ClearCredentialRegistryRequest
import androidx.credentials.registry.provider.ClearCredentialRegistryRequest.PerTypeConfig
import androidx.credentials.registry.provider.RegistryManager
import androidx.credentials.registry.provider.digitalcredentials.DigitalCredentialEntry
import androidx.credentials.registry.provider.digitalcredentials.VerificationEntryDisplayProperties
import androidx.credentials.registry.provider.digitalcredentials.VerificationFieldDisplayProperties
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.security.Security

@HiltAndroidApp
class EidApplication : Application() {
    private lateinit var registryManager: RegistryManager
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        setupBouncyCastle()
        setupCredentialManager()
    }

    @SuppressLint("RestrictedApi")
    @OptIn(ExperimentalDigitalCredentialApi::class)
    private fun setupCredentialManager() {
        registryManager = RegistryManager.create(this)
        val credentialRegistry = createCredentialRegistry()

        applicationScope.launch {
            registryManager.clearCredentialRegistry(
                ClearCredentialRegistryRequest(
                    deletePerTypeConfig =
                        PerTypeConfig(
                            isDeleteAll = true,
                            type = DigitalCredential.TYPE_DIGITAL_CREDENTIAL,
                            registryIds = listOf(),
                        )
                )
            )
            registryManager.registerCredentials(credentialRegistry)
        }
    }

    private fun createCredentialRegistry(): OpenId4VpRegistry {
        val credentialEntries: MutableList<DigitalCredentialEntry> = mutableListOf()
        val mdocFields = mutableListOf<MdocField>()
        mdocFields.add(
            MdocField(
                namespace = "eu.europa.ec.eudi.eid.1",
                identifier = "family_name",
                fieldValue = null,
                fieldDisplayPropertySet = setOf(
                    VerificationFieldDisplayProperties(
                        displayName = "Family name"
                    )
                )
            )
        )
        mdocFields.add(
            MdocField(
                namespace = "eu.europa.ec.eudi.eid.1",
                identifier = "last_name",
                fieldValue = null,
                fieldDisplayPropertySet = setOf(
                    VerificationFieldDisplayProperties(
                        displayName = "Last name",
                    )
                )
            )
        )
        mdocFields.add(
            MdocField(
                namespace = "eu.europa.ec.eudi.eid.1",
                identifier = "id_code",
                fieldValue = null,
                fieldDisplayPropertySet = setOf(
                    VerificationFieldDisplayProperties(
                        displayName = "National ID code",
                    )
                )
            )
        )

        val logo = kotlin.io.encoding.Base64.decode(
            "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"
        )
        credentialEntries.add(
            MdocEntry(
                docType = "eu.europa.ec.eudi.eid.1",
                fields = mdocFields,
                entryDisplayPropertySet = setOf(
                    VerificationEntryDisplayProperties(
                        title = "Estonian eID" as CharSequence,
                        subtitle = "Digital Identity Card" as CharSequence,
                        explainer = "Use this credential to prove your identity online." as CharSequence,
                        warning = "Only share this credential with trusted parties." as CharSequence,
                        icon = BitmapFactory.decodeByteArray(logo, 0, logo.size)
                    )
                ),
                id = "eidSigningCredential",
            )
        )

        return OpenId4VpRegistry(
            credentialEntries = credentialEntries,
            inlineIssuanceEntries = emptyList(),
            id = "openid4vp1.0"
        )
    }

    private fun setupBouncyCastle() {
        Security.removeProvider(BouncyCastleProvider.PROVIDER_NAME)
        Security.addProvider(BouncyCastleProvider())
    }
}