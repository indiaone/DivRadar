package `in`.divradar

import android.app.Application
import android.content.SharedPreferences
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScanViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = prefs(app)
    private val _picks = MutableStateFlow(load(app))
    val picks: StateFlow<List<Pick>> = _picks.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()
    private val _msg = MutableStateFlow("")
    val msg: StateFlow<String> = _msg.asStateFlow()
    private val _lastScan = MutableStateFlow(prefs.getString("at", "") ?: "")
    val lastScan: StateFlow<String> = _lastScan.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
        when (key) {
            "picks" -> _picks.value = load(getApplication())
            "at" -> _lastScan.value = sp.getString("at", "") ?: ""
        }
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun refresh() {
        if (_busy.value) return
        _busy.value = true
        _msg.value = ""
        viewModelScope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { scan(getApplication()) } }
            r.onSuccess {
                _picks.value = it
                _lastScan.value = prefs.getString("at", "") ?: ""
            }.onFailure {
                _msg.value = "Scan failed: ${it.message ?: it.javaClass.simpleName}"
            }
            _busy.value = false
        }
    }

    override fun onCleared() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        super.onCleared()
    }
}
