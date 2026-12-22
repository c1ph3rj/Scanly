package `in`.c1ph3rj.scanly.data.settings

import `in`.c1ph3rj.scanly.core.common.appString
import `in`.c1ph3rj.scanly.R
import android.content.Context
import android.os.Build
import android.content.Intent
import android.net.Uri
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.ScanlyError
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.domain.model.LicenseInfo
import `in`.c1ph3rj.scanly.domain.model.SettingsContent
import `in`.c1ph3rj.scanly.domain.model.ThemeMode
import `in`.c1ph3rj.scanly.domain.model.ExportDestination
import `in`.c1ph3rj.scanly.domain.model.DocumentCornerModel
import `in`.c1ph3rj.scanly.data.text.indra.IndraAvailability
import `in`.c1ph3rj.scanly.domain.model.OcrEngine
import `in`.c1ph3rj.scanly.domain.repository.SettingsRepository
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(
    name = "scanly_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

@Singleton
class DefaultSettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dispatchers: ScanlyDispatchers,
    private val indraAvailability: IndraAvailability = IndraAvailability(context),
) : SettingsRepository {

    /** Reads fall back to defaults when the preferences file cannot be read, instead of crashing. */
    private val safeData: Flow<Preferences>
        get() = context.settingsDataStore.data.catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    override fun observeLiveDetectionModel(): Flow<DocumentCornerModel> =
        safeData.map { DocumentCornerModel.fromStorage(it[liveDetectionModelKey]) }

    override suspend fun setLiveDetectionModel(model: DocumentCornerModel): ScanlyResult<Unit> =
        updateModelPreference(liveDetectionModelKey, model)

    override fun observePostProcessingModel(): Flow<DocumentCornerModel> =
        safeData.map { DocumentCornerModel.fromStorage(it[postProcessingModelKey]) }

    override suspend fun setPostProcessingModel(model: DocumentCornerModel): ScanlyResult<Unit> =
        updateModelPreference(postProcessingModelKey, model)

    override suspend fun getPostProcessingModel(): DocumentCornerModel =
        DocumentCornerModel.fromStorage(safeData.first()[postProcessingModelKey])

    override fun observeAutomaticModelSelection(): Flow<Boolean> =
        safeData.map { preferences ->
            preferences[automaticModelSelectionKey] ?: true
        }

    override suspend fun setAutomaticModelSelection(enabled: Boolean): ScanlyResult<Unit> =
        updateBooleanPreference(automaticModelSelectionKey, enabled)

    override suspend fun getAutomaticModelSelection(): Boolean =
        safeData.first()[automaticModelSelectionKey] ?: true

    override fun observeDocumentGateEnabled(): Flow<Boolean> =
        safeData.map { preferences ->
            preferences[documentGateEnabledKey] ?: true
        }

    override suspend fun setDocumentGateEnabled(enabled: Boolean): ScanlyResult<Unit> =
        updateBooleanPreference(documentGateEnabledKey, enabled)

    override suspend fun getDocumentGateEnabled(): Boolean =
        safeData.first()[documentGateEnabledKey] ?: true

    override fun observePageRestorationEnabled(): Flow<Boolean> =
        safeData.map { preferences -> preferences[pageRestorationEnabledKey] ?: false }

    override suspend fun setPageRestorationEnabled(enabled: Boolean): ScanlyResult<Unit> =
        updateBooleanPreference(pageRestorationEnabledKey, enabled)

    override suspend fun getPageRestorationEnabled(): Boolean =
        safeData.first()[pageRestorationEnabledKey] ?: false

    override fun observeStraightenTextEnabled(): Flow<Boolean> =
        safeData.map { preferences -> preferences[straightenTextEnabledKey] ?: true }

    override suspend fun setStraightenTextEnabled(enabled: Boolean): ScanlyResult<Unit> =
        updateBooleanPreference(straightenTextEnabledKey, enabled)

    override suspend fun getStraightenTextEnabled(): Boolean =
        safeData.first()[straightenTextEnabledKey] ?: true

    override fun observeOcrEngine(): Flow<OcrEngine> =
        safeData.map { preferences -> ocrEngineFromStorage(preferences[ocrEngineKey]) }

    override suspend fun setOcrEngine(engine: OcrEngine): ScanlyResult<Unit> =
        withContext(dispatchers.io) {
            runCatching {
                context.settingsDataStore.edit { it[ocrEngineKey] = engine.name }
            }.fold(
                onSuccess = { ScanlyResult.Success(Unit) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(throwable.message ?: appString(R.string.error_could_not_update_text_recognition_engine), throwable),
                    )
                },
            )
        }

    override suspend fun getOcrEngine(): OcrEngine =
        ocrEngineFromStorage(safeData.first()[ocrEngineKey])

    /**
     * The engine the user picked; until they pick one (or for an unknown value), the default:
     * Indra OCR when this build ships its models, ML Kit otherwise. ML Kit stays the fallback for
     * every page Indra can't read, so making Indra the default never leaves a page unread.
     */
    private fun ocrEngineFromStorage(value: String?): OcrEngine =
        OcrEngine.entries.firstOrNull { it.name == value } ?: indraAvailability.defaultEngine

    override fun observeExportDestination(): Flow<ExportDestination> =
        safeData.map { preferences ->
            val uri = preferences[exportTreeUriKey]
            val label = preferences[exportTreeLabelKey]
            if (uri.isNullOrBlank() || label.isNullOrBlank()) {
                ExportDestination.DefaultDownloadsScanly
            } else {
                ExportDestination.CustomTree(uriString = uri, displayName = label)
            }
        }

    override suspend fun setExportDestination(
        destination: ExportDestination.CustomTree,
    ): ScanlyResult<Unit> = updateExportDestination(destination)

    override suspend fun resetExportDestination(): ScanlyResult<Unit> =
        updateExportDestination(null)

    override fun observeThemeMode(): Flow<ThemeMode> =
        safeData.map { preferences ->
            ThemeMode.fromStorage(preferences[themeModeKey] ?: ThemeMode.SYSTEM.storageValue)
        }

    override suspend fun setThemeMode(themeMode: ThemeMode): ScanlyResult<Unit> =
        withContext(dispatchers.io) {
            runCatching {
                context.settingsDataStore.edit { preferences ->
                    preferences[themeModeKey] = themeMode.storageValue
                }
            }.fold(
                onSuccess = { ScanlyResult.Success(Unit) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(
                            message = throwable.message ?: appString(R.string.error_could_not_update_theme_mode),
                            cause = throwable,
                        ),
                    )
                },
            )
        }

    override fun observePureBlackEnabled(): Flow<Boolean> =
        safeData.map { preferences ->
            preferences[pureBlackEnabledKey] ?: false
        }

    override suspend fun setPureBlackEnabled(enabled: Boolean): ScanlyResult<Unit> =
        updateBooleanPreference(pureBlackEnabledKey, enabled)

    override fun observeOnboardingCompleted(): Flow<Boolean> =
        safeData.map { preferences ->
            preferences[onboardingCompletedKey] ?: false
        }

    override suspend fun completeOnboarding(): ScanlyResult<Unit> =
        withContext(dispatchers.io) {
            runCatching {
                context.settingsDataStore.edit { preferences ->
                    preferences[onboardingCompletedKey] = true
                }
            }.fold(
                onSuccess = { ScanlyResult.Success(Unit) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(
                            message = throwable.message ?: appString(R.string.error_could_not_finish_onboarding),
                            cause = throwable,
                        ),
                    )
                },
            )
        }

    override suspend fun loadSettingsContent(): ScanlyResult<SettingsContent> =
        withContext(dispatchers.io) {
            runCatching {
                SettingsContent(
                    licenses = readLicenses(),
                    developerWebsite = developerWebsite,
                    appVersionLabel = packageVersionLabel(),
                )
            }.fold(
                onSuccess = { content -> ScanlyResult.Success(content) },
                onFailure = { throwable ->
                    ScanlyResult.Failure(
                        ScanlyError(
                            message = throwable.message ?: appString(R.string.error_could_not_load_settings_content),
                            cause = throwable,
                        ),
                    )
                },
            )
        }

    private fun readLicenses(): List<LicenseInfo> {
        val jsonArray = JSONArray(readAsset(licensesAssetPath))
        return buildList {
            for (index in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(index)
                add(
                    LicenseInfo(
                        id = item.getString("id"),
                        name = item.getString("name"),
                        summary = item.getString("summary"),
                        license = item.getString("license"),
                        websiteUrl = item.optString("websiteUrl").takeIf { it.isNotBlank() },
                    ),
                )
            }
        }
    }

    private fun readAsset(path: String): String =
        context.assets.open(path).bufferedReader().use { it.readText() }

    private fun packageVersionLabel(): String {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return "v${packageInfo.versionName ?: "1.0"}"
    }

    private suspend fun updateExportDestination(
        destination: ExportDestination.CustomTree?,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        runCatching {
            val previousUri = safeData.first()[exportTreeUriKey]
            context.settingsDataStore.edit { preferences ->
                if (destination == null) {
                    preferences.remove(exportTreeUriKey)
                    preferences.remove(exportTreeLabelKey)
                } else {
                    preferences[exportTreeUriKey] = destination.uriString
                    preferences[exportTreeLabelKey] = destination.displayName
                }
            }
            if (!previousUri.isNullOrBlank() && previousUri != destination?.uriString) {
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(previousUri),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
            }
        }.fold(
            onSuccess = { ScanlyResult.Success(Unit) },
            onFailure = { throwable ->
                ScanlyResult.Failure(
                    ScanlyError(
                        message = throwable.message ?: appString(R.string.error_could_not_update_the_save_location),
                        cause = throwable,
                    ),
                )
            },
        )
    }

    private suspend fun updateModelPreference(
        key: androidx.datastore.preferences.core.Preferences.Key<String>,
        model: DocumentCornerModel,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        runCatching {
            context.settingsDataStore.edit { it[key] = model.storageValue }
        }.fold(
            onSuccess = { ScanlyResult.Success(Unit) },
            onFailure = { throwable ->
                ScanlyResult.Failure(ScanlyError(throwable.message ?: appString(R.string.error_could_not_update_model_selection), throwable))
            },
        )
    }

    private suspend fun updateBooleanPreference(
        key: androidx.datastore.preferences.core.Preferences.Key<Boolean>,
        enabled: Boolean,
    ): ScanlyResult<Unit> = withContext(dispatchers.io) {
        runCatching {
            context.settingsDataStore.edit { it[key] = enabled }
        }.fold(
            onSuccess = { ScanlyResult.Success(Unit) },
            onFailure = { throwable ->
                ScanlyResult.Failure(ScanlyError(throwable.message ?: appString(R.string.error_could_not_update_document_detection_settings), throwable))
            },
        )
    }

    private companion object {
        val themeModeKey = stringPreferencesKey("theme_mode")
        val pureBlackEnabledKey = booleanPreferencesKey("pure_black_enabled")
        val onboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
        val exportTreeUriKey = stringPreferencesKey("export_tree_uri")
        val exportTreeLabelKey = stringPreferencesKey("export_tree_label")
        val liveDetectionModelKey = stringPreferencesKey("live_detection_model")
        val postProcessingModelKey = stringPreferencesKey("post_processing_model")
        val automaticModelSelectionKey = booleanPreferencesKey("automatic_document_model_selection")
        val documentGateEnabledKey = booleanPreferencesKey("document_gate_enabled")
        val pageRestorationEnabledKey = booleanPreferencesKey("page_restoration_enabled")
        val straightenTextEnabledKey = booleanPreferencesKey("straighten_text_enabled")
        val ocrEngineKey = stringPreferencesKey("ocr_engine")
        const val licensesAssetPath = "settings/licenses.json"
        const val developerWebsite = ""
    }
}
