package com.example.data.db

import androidx.room.*
import com.example.data.model.ParsedClassEntity
import com.example.data.model.ParsedMethodEntity
import com.example.data.model.ProjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Insert
    suspend fun insertProject(project: ProjectEntity): Long

    @Delete
    suspend fun deleteProject(project: ProjectEntity)
}

@Dao
interface ParserDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClasses(classes: List<ParsedClassEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMethods(methods: List<ParsedMethodEntity>)

    @Query("SELECT * FROM parsed_classes WHERE projectId = :projectId")
    fun getClassesForProject(projectId: Long): Flow<List<ParsedClassEntity>>

    @Query("SELECT * FROM parsed_classes WHERE projectId = :projectId AND name LIKE '%' || :query || '%'")
    fun searchClasses(projectId: Long, query: String): Flow<List<ParsedClassEntity>>

    @Query("SELECT * FROM parsed_methods WHERE classId = :classId")
    fun getMethodsForClass(classId: Long): Flow<List<ParsedMethodEntity>>
}
