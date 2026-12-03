package com.portofolio.mediagrabber.ui.updater

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.portofolio.mediagrabber.core.result.Resource
import com.portofolio.mediagrabber.core.updater.AppUpdateManager
import com.portofolio.mediagrabber.di.AppContainer
import com.portofolio.mediagrabber.domain.model.AppUpdateInfo
import com.portofolio.mediagrabber.domain.usecase.CheckAppUpdateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUpdateUiState(
    val updateInfo: AppUpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isUpdatingApp: Boolean = false,
    val updateProgress: Int = 0,
    val errorMessage: String? = null
)

class AppUpdateViewModel(
    application: Application,
    private val checkAppUpdateUseCase: CheckAppUpdateUseCase,
    private val appUpdateManager: AppUpdateManager
) : AndroidViewModel(application) {

    private constructor(
        application: Application,
        container: AppContainer
    ) : this(
        application = application,
        checkAppUpdateUseCase = container.checkAppUpdateUseCase,
        appUpdateManager = container.appUpdateManager
    )

    constructor(application: Application) : this(
        application = application,
        container = AppContainer(application)
    )

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as Application
                AppUpdateViewModel(app)
            }
        }
    }

    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    init {
        checkForUpdate()
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            val result = checkAppUpdateUseCase()
            if (result is Resource.Success && result.data.isUpdateAvailable) {
                _uiState.update {
                    it.copy(
                        updateInfo = result.data,
                        showUpdateDialog = true
                    )
                }
            }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun startAppUpdate() {
        val downloadUrl = _uiState.value.updateInfo?.apkDownloadUrl ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingApp = true, updateProgress = 0, errorMessage = null) }
            val result = appUpdateManager.downloadAndInstallApk(
                downloadUrl = downloadUrl,
                onProgress = { progress ->
                    _uiState.update { it.copy(updateProgress = progress) }
                }
            )
            result.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isUpdatingApp = false,
                        errorMessage = error.localizedMessage
                    )
                }
            }
            _uiState.update { it.copy(isUpdatingApp = false, showUpdateDialog = false) }
        }
    }
}
