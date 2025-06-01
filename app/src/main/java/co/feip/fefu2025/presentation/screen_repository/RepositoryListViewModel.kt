package co.feip.fefu2025.presentation.screen_repository

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.feip.fefu2025.domain.entities.Repository
import co.feip.fefu2025.domain.use_cases.GetRepositoriesUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class RepositoryListViewModel(
    private val useCase: GetRepositoriesUseCase,
) : ViewModel() {

    private val _repositories = MutableStateFlow<List<Repository>>(emptyList())
    val repositories: StateFlow<List<Repository>> get() = _repositories

    private val _starred = MutableStateFlow<List<Repository>>(emptyList())
    val starred: StateFlow<List<Repository>> get() = _starred

    private val _isLoadingMain = MutableStateFlow(true)
    val isLoadingMain: StateFlow<Boolean> get() = _isLoadingMain

    private val _errorMessageMain = MutableStateFlow<String?>(null)
    val errorMessageMain: StateFlow<String?> get() = _errorMessageMain

    private val _searchQuery = MutableStateFlow("")

    private val _searchResults = MutableStateFlow<List<Repository>>(emptyList())

    private val _isSearching = MutableStateFlow(false)

    private val _errorEvent = MutableSharedFlow<String>()
    val errorEvent = _errorEvent.asSharedFlow()

    private var isFirstMainLoad = true

    init {
        loadRepositories()
        viewModelScope.launch {
            _searchQuery
                .debounce(300)
                .distinctUntilChanged()
                .flatMapLatest { query ->
                    flow {
                        if (query.isBlank()) {
                            emit(emptyList())
                            return@flow
                        }
                        _isSearching.value = true
                        delay(500)
                        val filtered = _repositories.value.filter {
                            it.username.contains(query, ignoreCase = true)
                        }
                        emit(filtered)
                    }
                }
                .catch { e ->
                    _errorEvent.emit(e.message ?: "Неизвестная ошибка при поиске")
                }
                .collect { results ->
                    _searchResults.value = results
                    _isSearching.value = false
                }
        }
    }


    fun loadRepositories() {
        viewModelScope.launch {
            _isLoadingMain.value = true
            _errorMessageMain.value = null

            try {
                if (isFirstMainLoad) {
                    isFirstMainLoad = false
                    throw Exception("Ошибка загрузки главного экрана")
                }
                _repositories.value = useCase.getAll()
                _starred.value = useCase.getStarred()
            } catch (e: Exception) {
                _errorMessageMain.value = e.message
            } finally {
                _isLoadingMain.value = false
            }
        }
    }

    fun retryMainLoad() {
        loadRepositories()
    }
}
