package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.ParsedClassEntity
import com.example.data.model.ProjectEntity
import com.example.parser.DumpParser
import com.example.patcher.BinaryPatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LuminaViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val parser = DumpParser(application, database)
    private val patcher = BinaryPatcher(application)

    val projects = database.projectDao().getAllProjects()

    private val _currentProject = MutableStateFlow<ProjectEntity?>(null)
    val currentProject: StateFlow<ProjectEntity?> = _currentProject
    
    private val _classes = MutableStateFlow<List<ParsedClassEntity>>(emptyList())
    val classes: StateFlow<List<ParsedClassEntity>> = _classes

    private val _parseProgress = MutableStateFlow("")
    val parseProgress: StateFlow<String> = _parseProgress

    fun createProject(name: String) {
        viewModelScope.launch {
            val project = ProjectEntity(name = name, dumpFilePath = null, binaryFilePath = null)
            val id = database.projectDao().insertProject(project)
            selectProject(project.copy(id = id))
        }
    }

    fun selectProject(project: ProjectEntity) {
        _currentProject.value = project
        loadClasses(project.id)
    }

    private fun loadClasses(projectId: Long) {
        viewModelScope.launch {
            database.parserDao().getClassesForProject(projectId).collect {
                _classes.value = it
            }
        }
    }

    fun parseDumpFile(uri: Uri) {
        val proj = _currentProject.value ?: return
        viewModelScope.launch {
            _parseProgress.value = "Starting parsing..."
            parser.parseDumpFile(proj.id, uri) { progress ->
                _parseProgress.value = progress
            }
        }
    }
    
    fun patchBinaryFile(uri: Uri, offset: String, payload: String) {
        viewModelScope.launch {
            _parseProgress.value = "Patching..."
            val result = patcher.patchBinary(uri, offset, payload)
            if (result.isSuccess) {
                _parseProgress.value = "Patch applied successfully!"
            } else {
                _parseProgress.value = "Patch failed: ${result.exceptionOrNull()?.message}"
            }
        }
    }
}
