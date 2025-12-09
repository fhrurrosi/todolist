package com.fhrurrosi.todolist

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.fhrurrosi.todolist.adapter.TodoAdapter
import com.fhrurrosi.todolist.databinding.ActivityMainBinding
import com.fhrurrosi.todolist.databinding.DialogTodoBinding
import com.fhrurrosi.todolist.model.Todo
import com.fhrurrosi.todolist.repository.TodoRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: TodoAdapter
    private val repository = TodoRepository()
    private var selectedDate: Date? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupFab()
        setupRealtimeListener()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
    }

    private fun setupRecyclerView() {
        adapter = TodoAdapter(
            onItemClick = { todo -> showEditDialog(todo) },
            onCheckClick = { todo -> toggleComplete(todo) },
            onDeleteClick = { todo -> showDeleteConfirmation(todo) }
        )
        binding.rvTodos.layoutManager = LinearLayoutManager(this)
        binding.rvTodos.adapter = adapter
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            showAddDialog()
        }
    }

    private fun setupRealtimeListener() {
        repository.listenTodos(
            onDataChanged = { todos ->
                adapter.submitList(todos)
                updateEmptyState(todos.isEmpty())
            },
            onError = { e ->
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        binding.tvEmpty.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.rvTodos.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }

    private fun showAddDialog() {
        val dialogBinding = DialogTodoBinding.inflate(layoutInflater)
        selectedDate = null

        dialogBinding.etDeadline.setOnClickListener {
            showDatePicker { date ->
                selectedDate = date
                val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                dialogBinding.etDeadline.setText(dateFormat.format(date))
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Tambah Todo")
            .setView(dialogBinding.root)
            .setPositiveButton("Tambah") { _, _ ->
                val title = dialogBinding.etTitle.text.toString().trim()
                val description = dialogBinding.etDescription.text.toString().trim()
                val deadline = selectedDate

                if (validateInput(title, deadline)) {
                    addTodo(title, description, deadline!!)
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showEditDialog(todo: Todo) {
        val dialogBinding = DialogTodoBinding.inflate(layoutInflater)
        selectedDate = todo.deadline

        dialogBinding.etTitle.setText(todo.title)
        dialogBinding.etDescription.setText(todo.description)
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        dialogBinding.etDeadline.setText(dateFormat.format(todo.deadline))

        dialogBinding.etDeadline.setOnClickListener {
            showDatePicker { date ->
                selectedDate = date
                dialogBinding.etDeadline.setText(dateFormat.format(date))
            }
        }

        AlertDialog.Builder(this)
            .setTitle("Edit Todo")
            .setView(dialogBinding.root)
            .setPositiveButton("Update") { _, _ ->
                val title = dialogBinding.etTitle.text.toString().trim()
                val description = dialogBinding.etDescription.text.toString().trim()
                val deadline = selectedDate

                if (validateInput(title, deadline)) {
                    updateTodo(todo.copy(title = title, description = description, deadline = deadline!!))
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showDatePicker(onDateSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        val minCalendar = Calendar.getInstance()
        minCalendar.add(Calendar.DAY_OF_MONTH, 1)
        minCalendar.set(Calendar.HOUR_OF_DAY, 0)
        minCalendar.set(Calendar.MINUTE, 0)
        minCalendar.set(Calendar.SECOND, 0)
        minCalendar.set(Calendar.MILLISECOND, 0)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth, 0, 0, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                onDateSelected(calendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.datePicker.minDate = minCalendar.timeInMillis
        datePickerDialog.show()
    }

    private fun validateInput(title: String, deadline: Date?): Boolean {
        if (title.isEmpty()) {
            Toast.makeText(this, "Judul tidak boleh kosong", Toast.LENGTH_SHORT).show()
            return false
        }
        if (deadline == null) {
            Toast.makeText(this, "Pilih tanggal deadline", Toast.LENGTH_SHORT).show()
            return false
        }
        val today = Calendar.getInstance()
        today.set(Calendar.HOUR_OF_DAY, 23)
        today.set(Calendar.MINUTE, 59)
        today.set(Calendar.SECOND, 59)
        today.set(Calendar.MILLISECOND, 999)
        if (deadline.before(today.time)) {
            Toast.makeText(this, "Deadline harus setelah hari ini", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun addTodo(title: String, description: String, deadline: Date) {
        lifecycleScope.launch {
            val todo = Todo(title = title, description = description, deadline = deadline)
            repository.addTodo(todo).onFailure { e ->
                Toast.makeText(this@MainActivity, "Gagal menambahkan todo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateTodo(todo: Todo) {
        lifecycleScope.launch {
            repository.updateTodo(todo).onFailure { e ->
                Toast.makeText(this@MainActivity, "Gagal update todo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun toggleComplete(todo: Todo) {
        lifecycleScope.launch {
            repository.toggleComplete(todo.id, !todo.completed).onFailure { e ->
                Toast.makeText(this@MainActivity, "Gagal update status: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDeleteConfirmation(todo: Todo) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Todo")
            .setMessage("Yakin ingin menghapus '${todo.title}'?")
            .setPositiveButton("Hapus") { _, _ -> deleteTodo(todo) }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun deleteTodo(todo: Todo) {
        lifecycleScope.launch {
            repository.deleteTodo(todo.id).onFailure { e ->
                Toast.makeText(this@MainActivity, "Gagal menghapus todo: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
