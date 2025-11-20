package com.armin.alumiapp.clientes

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityListaClientesBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ListaClientesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListaClientesBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var adapter: ClientesAdapter
    private var listaClientes = mutableListOf<Cliente>()
    private var listaClientesFiltrada = mutableListOf<Cliente>()
    private var miRol: String = ""
    private var miUsuarioId: Int = 0

    private val editarClienteLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            cargarClientes()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityListaClientesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""
        miUsuarioId = sharedPreferences.getInt("id_usuario", 0)

        // Verificar permiso para ver lista
        if (!Permisos.puedeVerListaClientes(miRol)) {
            Toast.makeText(this, "No tienes permiso para ver clientes", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarRecyclerView()
        configurarBuscador()
        cargarClientes()

        binding.btnVolver.setOnClickListener { finish() }
        binding.btnRecargar.setOnClickListener { cargarClientes() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun configurarRecyclerView() {
        adapter = ClientesAdapter(
            listaClientesFiltrada,
            onEditClick = { cliente -> verificarPermisoYEditar(cliente) },
            onDeleteClick = { cliente -> verificarPermisoYEliminar(cliente) },
            puedeEditar = Permisos.puedeEditarClientes(miRol),
            puedeEliminar = Permisos.puedeEliminarClientes(miRol),
            miUsuarioId = miUsuarioId,
            esCliente = Permisos.esCliente(miRol)
        )

        binding.recyclerClientes.layoutManager = LinearLayoutManager(this)
        binding.recyclerClientes.adapter = adapter
    }

    private fun configurarBuscador() {
        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                filtrarClientes(s.toString())
            }
        })
    }

    private fun filtrarClientes(query: String) {
        listaClientesFiltrada.clear()

        if (query.isEmpty()) {
            listaClientesFiltrada.addAll(listaClientes)
        } else {
            val queryLower = query.lowercase()
            listaClientesFiltrada.addAll(
                listaClientes.filter { cliente ->
                    cliente.nombreCompleto.lowercase().contains(queryLower) ||
                            cliente.email.lowercase().contains(queryLower) ||
                            cliente.telefono.contains(queryLower) ||
                            cliente.username.lowercase().contains(queryLower) ||
                            cliente.direccion.lowercase().contains(queryLower)
                }
            )
        }

        adapter.notifyDataSetChanged()
        actualizarContador()
    }

    private fun cargarClientes() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerClientes.visibility = View.GONE
        binding.tvNoClientes.visibility = View.GONE
        binding.etBuscar.text?.clear()

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                if (token.isEmpty()) {
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "Error: Sesión no válida", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    return@execute
                }

                val response = ApiHelper.realizarPeticionGETConToken("/api/clientes", token)

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val clientesArray = jsonResponse.optJSONArray("clientes") ?: JSONArray()

                                listaClientes.clear()

                                for (i in 0 until clientesArray.length()) {
                                    val clienteObj = clientesArray.getJSONObject(i)
                                    val cliente = Cliente(
                                        id = clienteObj.optInt("id_usuario", 0),
                                        username = clienteObj.optString("username", ""),
                                        nombreCompleto = clienteObj.optString("nombre_completo", ""),
                                        email = clienteObj.optString("email", ""),
                                        telefono = clienteObj.optString("telefono", ""),
                                        direccion = clienteObj.optString("direccion", "Sin dirección"),
                                        tipoUsuario = clienteObj.optString("tipo_usuario", ""),
                                        fotoPerfil = clienteObj.optString("foto_perfil", null),
                                    )

                                    // Si es cliente, solo mostrar su propio perfil
                                    if (Permisos.esCliente(miRol) || miRol == Permisos.ENCARGADO_ALMACEN) {
                                        if (cliente.id == miUsuarioId) {
                                            listaClientes.add(cliente)
                                        }
                                    } else {
                                        // Admin, Gerente, Cajero ven todos
                                        listaClientes.add(cliente)
                                    }
                                }

                                listaClientesFiltrada.clear()
                                listaClientesFiltrada.addAll(listaClientes)
                                adapter.notifyDataSetChanged()

                                if (listaClientes.isEmpty()) {
                                    binding.tvNoClientes.visibility = View.VISIBLE
                                } else {
                                    binding.recyclerClientes.visibility = View.VISIBLE
                                }

                                actualizarContador()
                                Toast.makeText(this, "Clientes cargados", Toast.LENGTH_SHORT).show()
                            } else {
                                val message = jsonResponse.optString("message", "Error al cargar clientes")
                                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                                binding.tvNoClientes.visibility = View.VISIBLE
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "Error al procesar datos", Toast.LENGTH_LONG).show()
                            binding.tvNoClientes.visibility = View.VISIBLE
                        }
                    } else {
                        Toast.makeText(this, "Error de conexión", Toast.LENGTH_LONG).show()
                        binding.tvNoClientes.visibility = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.tvNoClientes.visibility = View.VISIBLE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun actualizarContador() {
        val total = listaClientes.size
        val mostrados = listaClientesFiltrada.size
        val texto = "Mostrando $mostrados de $total clientes"
        binding.tvContador.text = texto
    }

    private fun verificarPermisoYEditar(cliente: Cliente) {
        // Si es su propio perfil, puede editar
        if (cliente.id == miUsuarioId && Permisos.puedeEditarPropioPerfil(miRol)) {
            abrirEditarCliente(cliente)
            return
        }

        // Si tiene permiso general para editar clientes
        if (Permisos.puedeEditarClientes(miRol)) {
            abrirEditarCliente(cliente)
        } else {
            Toast.makeText(this, "No tienes permiso para editar este cliente", Toast.LENGTH_SHORT).show()
        }
    }

    private fun abrirEditarCliente(cliente: Cliente) {
        val intent = Intent(this, EditarClienteActivity::class.java).apply {
            putExtra("cliente_id", cliente.id)
            putExtra("cliente_nombre", cliente.nombreCompleto)
            putExtra("cliente_email", cliente.email)
            putExtra("cliente_telefono", cliente.telefono)
            putExtra("cliente_direccion", cliente.direccion)
            putExtra("cliente_tipo", cliente.tipoUsuario)
            putExtra("cliente_foto", cliente.fotoPerfil)
        }
        editarClienteLauncher.launch(intent)
    }

    private fun verificarPermisoYEliminar(cliente: Cliente) {
        // No se puede eliminar a sí mismo
        if (cliente.id == miUsuarioId) {
            Toast.makeText(this, "No puedes eliminar tu propio perfil", Toast.LENGTH_SHORT).show()
            return
        }

        if (Permisos.puedeEliminarClientes(miRol)) {
            mostrarDialogoEliminar(cliente)
        } else {
            Toast.makeText(this, "No tienes permiso para eliminar clientes", Toast.LENGTH_SHORT).show()
        }
    }

    private fun mostrarDialogoEliminar(cliente: Cliente) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Cliente")
            .setMessage("¿Estás seguro de eliminar a ${cliente.nombreCompleto}?\n\nEsta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { dialog, _ ->
                eliminarCliente(cliente)
                dialog.dismiss()
            }
            .setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
            .show()
    }

    private fun eliminarCliente(cliente: Cliente) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionDELETEConToken(
                    "/api/clientes/${cliente.id}",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val message = response.optString("message", "")

                        if (success) {
                            Toast.makeText(this, "✓ Cliente eliminado", Toast.LENGTH_SHORT).show()
                            cargarClientes()
                        } else {
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(this, "Error al eliminar cliente", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}

data class Cliente(
    val id: Int,
    val username: String,
    val nombreCompleto: String,
    val email: String,
    val telefono: String,
    val direccion: String,
    val tipoUsuario: String,
    val fotoPerfil: String? = null  // AGREGAR ESTA LÍNEA
)