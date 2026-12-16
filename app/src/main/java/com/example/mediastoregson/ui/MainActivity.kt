package com.example.mediastoregson.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mediastoregson.R
import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var adapter: UserAdapter

    private val viewModel: UserViewModel by viewModels {
        UserViewModelFactory(UserRepository(applicationContext))
    }

    private val createDocumentLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let {
                viewModel.exportToUri(it)
                Toast.makeText(this, "Data berhasil diexport!", Toast.LENGTH_SHORT).show()
            }
        }

    private val getContentLauncher =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                viewModel.importFromUri(it)
                Toast.makeText(this, "Data berhasil diimport!", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
        observeViewModel()

        viewModel.loadUsers()
    }

    private fun setupRecyclerView() {
        adapter = UserAdapter(
            onEdit = { user ->
                binding.etId.setText(user.id)
                binding.etName.setText(user.name)
                binding.etEmail.setText(user.email)
                binding.btnAdd.setText(R.string.update)
            },
            onDelete = { user ->
                AlertDialog.Builder(this)
                    .setTitle("Hapus Data")
                    .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}?")
                    .setNegativeButton("Batal", null)
                    .setPositiveButton("Ya") { _, _ ->
                        viewModel.deleteUser(user)
                        Snackbar.make(binding.root, "Data berhasil dihapus", Snackbar.LENGTH_LONG)
                            .setAction("UNDO") {
                                viewModel.undoDelete()
                            }
                            .show()
                    }
                    .show()
            }
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnAdd.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val id = binding.etId.text.toString().trim()

            if (name.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Nama dan Email wajib diisi!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = if (id.isNotEmpty()) {
                User(id = id, name = name, email = email)
            } else {
                User(name = name, email = email)
            }

            viewModel.addOrUpdate(user)
            clearForm()
            Toast.makeText(this, "Data berhasil disimpan!", Toast.LENGTH_SHORT).show()
        }

        binding.btnExport.setOnClickListener {
            createDocumentLauncher.launch("user.json")
        }

        binding.btnImport.setOnClickListener {
            getContentLauncher.launch("application/json")
        }
    }

    private fun observeViewModel() {
        viewModel.users.observe(this) { users ->
            adapter.submitList(users)
        }
    }

    private fun clearForm() {
        binding.etId.setText("")
        binding.etName.setText("")
        binding.etEmail.setText("")
        binding.btnAdd.setText(R.string.add)
    }
}
