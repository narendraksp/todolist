package com.myplanning.todolist.data

import android.content.Context
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Room
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Generic base DAO. Every model-specific DAO in your project extends this
 * so DatabaseManager can perform generic insert/update/delete on any table.
 */
interface BaseDao<T> {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: T): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<T>)

    @Upsert
    suspend fun upsert(item: T)

    @Update
    suspend fun update(item: T): Int

    @Delete
    suspend fun delete(item: T): Int
}

/**
 * Single generic DatabaseManager for the entire project.
 */
object DatabaseManager {

    private const val DATABASE_NAME = "app_database.db"

    @Volatile
    private var database: TodoDatabase? = null

    /**
     * Call once in Application.onCreate() or MainActivity.onCreate().
     */
    fun init(context: Context) {
        if (database == null) {
            synchronized(this) {
                if (database == null) {
                    database = Room.databaseBuilder(
                        context.applicationContext,
                        TodoDatabase::class.java,
                        DATABASE_NAME
                    )
                        .fallbackToDestructiveMigration()
                        .build()
                }
            }
        }
    }

    private fun requireDb(): TodoDatabase {
        return database ?: throw IllegalStateException(
            "DatabaseManager is not initialized. Call DatabaseManager.init(context) first."
        )
    }

    // Expose DAOs here as you add more tables
    val todoDao: TodoDao
        get() = requireDb().todoDao()

    // --- GENERIC CREATE ---
    suspend fun <T> insert(dao: BaseDao<T>, item: T): Long = withContext(Dispatchers.IO) {
        dao.insert(item)
    }

    suspend fun <T> insertAll(dao: BaseDao<T>, items: List<T>) = withContext(Dispatchers.IO) {
        dao.insertAll(items)
    }

    suspend fun <T> upsert(dao: BaseDao<T>, item: T) = withContext(Dispatchers.IO) {
        dao.upsert(item)
    }

    // --- GENERIC UPDATE ---
    suspend fun <T> update(dao: BaseDao<T>, item: T): Int = withContext(Dispatchers.IO) {
        dao.update(item)
    }

    // --- GENERIC DELETE ---
    suspend fun <T> delete(dao: BaseDao<T>, item: T): Int = withContext(Dispatchers.IO) {
        dao.delete(item)
    }

    // --- GENERIC FETCH / CUSTOM QUERY ---
    suspend fun <R> fetch(query: suspend () -> R): R = withContext(Dispatchers.IO) {
        query()
    }

    // --- GENERIC REACTIVE OBSERVE ---
    fun <R> observe(query: () -> Flow<R>): Flow<R> {
        return query()
    }
}