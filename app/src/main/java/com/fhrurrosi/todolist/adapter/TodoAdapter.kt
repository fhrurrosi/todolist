package com.fhrurrosi.todolist.adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fhrurrosi.todolist.databinding.ItemTodoBinding
import com.fhrurrosi.todolist.model.Todo
import java.text.SimpleDateFormat
import java.util.Locale

class TodoAdapter(
    private val onItemClick: (Todo) -> Unit,
    private val onCheckClick: (Todo) -> Unit,
    private val onDeleteClick: (Todo) -> Unit
) : ListAdapter<Todo, TodoAdapter.TodoViewHolder>(TodoDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TodoViewHolder {
        val binding = ItemTodoBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return TodoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TodoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class TodoViewHolder(
        private val binding: ItemTodoBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(todo: Todo) {
            binding.apply {
                tvTitle.text = todo.title
                tvDescription.text = todo.description

                val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                tvDeadline.text = "Deadline: ${dateFormat.format(todo.deadline)}"

                checkboxComplete.isChecked = todo.completed

                if (todo.completed) {
                    tvTitle.paintFlags = tvTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                    tvTitle.alpha = 0.5f
                    tvDescription.alpha = 0.5f
                    tvDeadline.alpha = 0.5f
                } else {
                    tvTitle.paintFlags = tvTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
                    tvTitle.alpha = 1f
                    tvDescription.alpha = 1f
                    tvDeadline.alpha = 1f
                }


                // Click listeners
                root.setOnClickListener { onItemClick(todo) }
                checkboxComplete.setOnClickListener { onCheckClick(todo) }
                btnDelete.setOnClickListener { onDeleteClick(todo) }
            }
        }
    }

    class TodoDiffCallback : DiffUtil.ItemCallback<Todo>() {
        override fun areItemsTheSame(oldItem: Todo, newItem: Todo): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Todo, newItem: Todo): Boolean {
            return oldItem == newItem
        }
    }
}