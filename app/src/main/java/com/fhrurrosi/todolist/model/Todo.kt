package com.fhrurrosi.todolist.model

import com.google.firebase.firestore.DocumentId
import java.util.Date

data class Todo(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val deadline: Date = Date(),
    val completed: Boolean = false,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
)
