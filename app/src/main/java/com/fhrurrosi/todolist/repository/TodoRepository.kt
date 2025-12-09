package com.fhrurrosi.todolist.repository

import com.fhrurrosi.todolist.model.Todo
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.tasks.await
import java.util.Date

class TodoRepository {

    private val db = FirebaseFirestore.getInstance()
    private val todosCollection = db.collection("todos")
    suspend fun addTodo(todo: Todo): Result<Unit> = try {
        val docRef = todosCollection.document()
        val todoWithId = todo.copy(id = docRef.id, createdAt = Date(), updatedAt = Date())
        docRef.set(todoWithId).await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateTodo(todo: Todo): Result<Unit> = try {
        todosCollection.document(todo.id)
            .set(todo)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleComplete(todoId: String, completed: Boolean): Result<Unit> = try {
        todosCollection.document(todoId)
            .update("completed", completed, "updatedAt", Date())
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteTodo(todoId: String): Result<Unit> = try {
        todosCollection.document(todoId).delete().await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun getTodos(): Result<List<Todo>> = try {
        val snapshot = todosCollection.get().await()
        val todos = snapshot.documents.mapNotNull { it.toObject(Todo::class.java) }
        Result.success(todos)
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun listenTodos(
        onDataChanged: (List<Todo>) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        return todosCollection.addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                val todos = snapshot.documents.mapNotNull { it.toObject(Todo::class.java) }
                // Sort completed ke bawah
                val sortedTodos = todos.sortedWith(compareBy { it.completed })
                onDataChanged(sortedTodos)
            }
        }
    }
}
