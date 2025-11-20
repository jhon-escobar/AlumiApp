package com.armin.alumiapp.usuarios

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
import com.armin.alumiapp.databinding.ActivityListaUsuariosBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ListaUsuariosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListaUsuariosBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var adapter: UsuariosAdapter
    private var listaUsuarios = mutableListOf<Usuario>()
    private var listaUsuariosFiltrada = mutableListOf<Usuario>()
    private var miRol: String = ""
    private var miUsuarioId: Int = 0

    private val editarUsuarioLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            cargarUsuarios()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityListaUsuariosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""
        miUsuarioId = sharedPreferences.getInt("id_usuario", 0)

        // Verificar permiso para ver lista
        if (!Permisos.puedeVerListaUsuarios(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para ver usuarios", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarRecyclerView()
        configurarBuscador()
        cargarUsuarios()

        binding.btnVolver.setOnClickListener { finish() }
        binding.btnRecargar.setOnClickListener { cargarUsuarios() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    private fun configurarRecyclerView() {
        adapter = UsuariosAdapter(
            listaUsuariosFiltrada,
            onEditClick = { usuario -> verificarPermisoYEditar(usuario) },
            onDeleteClick = { usuario -> verificarPermisoYEliminar(usuario) },
            puedeEditar = Permisos.puedeEditarUsuarios(miRol),
            puedeEliminar = Permisos.puedeEliminarUsuarios(miRol),
            miUsuarioId = miUsuarioId
        )

        binding.recyclerUsuarios.layoutManager = LinearLayoutManager(this)
        binding.recyclerUsuarios.adapter = adapter
    }

    private fun configurarBuscador() {
        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                filtrarUsuarios(s.toString())
            }
        })
    }

    private fun filtrarUsuarios(query: String) {
        listaUsuariosFiltrada.clear()

        if (query.isEmpty()) {
            listaUsuariosFiltrada.addAll(listaUsuarios)
        } else {
            val queryLower = query.lowercase()
            listaUsuariosFiltrada.addAll(
                listaUsuarios.filter { usuario ->
                    usuario.nombreCompleto.lowercase().contains(queryLower) ||
                            usuario.email.lowercase().contains(queryLower) ||
                            usuario.telefono.contains(queryLower) ||
                            usuario.username.lowercase().contains(queryLower) ||
                            usuario.direccion.lowercase().contains(queryLower) ||
                            usuario.tipoUsuario.lowercase().contains(queryLower)
                }
            )
        }

        adapter.notifyDataSetChanged()
        actualizarContador()
    }

    private fun cargarUsuarios() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerUsuarios.visibility = View.GONE
        binding.tvNoUsuarios.visibility = View.GONE
        binding.etBuscar.text?.clear()

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                if (token.isEmpty()) {
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        Toast.makeText(this, "❌ Sesión no válida", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    return@execute
                }

                val response = ApiHelper.realizarPeticionGETConToken("/api/usuarios", token)

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val usuariosArray = jsonResponse.optJSONArray("usuarios") ?: JSONArray()

                                listaUsuarios.clear()

                                for (i in 0 until usuariosArray.length()) {
                                    val usuarioObj = usuariosArray.getJSONObject(i)

                                    // Obtener foto de perfil (puede ser null)
                                    val fotoPerfil = usuarioObj.optString("foto_perfil", null)

                                    val usuario = Usuario(
                                        id = usuarioObj.optInt("id_usuario", 0),
                                        username = usuarioObj.optString("username", ""),
                                        nombreCompleto = usuarioObj.optString("nombre_completo", ""),
                                        email = usuarioObj.optString("email", ""),
                                        telefono = usuarioObj.optString("telefono", ""),
                                        direccion = usuarioObj.optString("direccion", "Sin dirección"),
                                        tipoUsuario = usuarioObj.optString("tipo_usuario", "sin_rol"),
                                        fotoPerfil = if (fotoPerfil.isNullOrEmpty() || fotoPerfil == "null") null else fotoPerfil
                                    )

                                    // Filtrar según rol
                                    when (miRol) {
                                        Permisos.ADMINISTRADOR, Permisos.GERENTE -> {
                                            // Admin y Gerente ven todos
                                            listaUsuarios.add(usuario)
                                        }
                                        Permisos.CAJERO, Permisos.ENCARGADO_ALMACEN -> {
                                            // Cajero y Encargado ven todos excepto repartidores
                                            if (usuario.tipoUsuario != Permisos.REPARTIDOR) {
                                                listaUsuarios.add(usuario)
                                            }
                                        }
                                        Permisos.CLIENTE_MINORISTA, Permisos.CLIENTE_MAYORISTA -> {
                                            // Clientes solo ven su propio perfil
                                            if (usuario.id == miUsuarioId) {
                                                listaUsuarios.add(usuario)
                                            }
                                        }
                                    }
                                }

                                listaUsuariosFiltrada.clear()
                                listaUsuariosFiltrada.addAll(listaUsuarios)
                                adapter.notifyDataSetChanged()

                                if (listaUsuarios.isEmpty()) {
                                    binding.tvNoUsuarios.visibility = View.VISIBLE
                                } else {
                                    binding.recyclerUsuarios.visibility = View.VISIBLE
                                }

                                actualizarContador()
                                Toast.makeText(this, "✅ Usuarios cargados", Toast.LENGTH_SHORT).show()
                            } else {
                                val message = jsonResponse.optString("message", "Error al cargar usuarios")
                                Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                                binding.tvNoUsuarios.visibility = View.VISIBLE
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "❌ Error al procesar datos: ${e.message}", Toast.LENGTH_LONG).show()
                            binding.tvNoUsuarios.visibility = View.VISIBLE
                        }
                    } else {
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_LONG).show()
                        binding.tvNoUsuarios.visibility = View.VISIBLE
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.tvNoUsuarios.visibility = View.VISIBLE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun actualizarContador() {
        val total = listaUsuarios.size
        val mostrados = listaUsuariosFiltrada.size
        val texto = "Mostrando $mostrados de $total usuarios"
        binding.tvContador.text = texto
    }

    private fun verificarPermisoYEditar(usuario: Usuario) {
        // Todos pueden editar su propio perfil
        if (usuario.id == miUsuarioId) {
            abrirEditarUsuario(usuario)
            return
        }

        // Solo Admin puede editar otros usuarios
        if (Permisos.puedeEditarUsuarios(miRol)) {
            abrirEditarUsuario(usuario)
        } else {
            Toast.makeText(
                this,
                "❌ No tienes permiso para editar otros usuarios",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun abrirEditarUsuario(usuario: Usuario) {
        val intent = Intent(this, EditarUsuarioActivity::class.java).apply {
            putExtra("usuario_id", usuario.id)
            putExtra("usuario_nombre", usuario.nombreCompleto)
            putExtra("usuario_email", usuario.email)
            putExtra("usuario_telefono", usuario.telefono)
            putExtra("usuario_direccion", usuario.direccion)
            putExtra("usuario_tipo", usuario.tipoUsuario)
            putExtra("usuario_foto", usuario.fotoPerfil)
        }
        editarUsuarioLauncher.launch(intent)
    }

    private fun verificarPermisoYEliminar(usuario: Usuario) {
        // No se puede eliminar a sí mismo
        if (usuario.id == miUsuarioId) {
            Toast.makeText(
                this,
                "❌ No puedes eliminar tu propio perfil",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (Permisos.puedeEliminarUsuarios(miRol)) {
            mostrarDialogoEliminar(usuario)
        } else {
            Toast.makeText(
                this,
                "❌ No tienes permiso para eliminar usuarios",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun mostrarDialogoEliminar(usuario: Usuario) {
        val rolNombre = Permisos.obtenerNombreRol(usuario.tipoUsuario)

        AlertDialog.Builder(this).apply {
            setTitle("⚠️ Eliminar Usuario")
            setMessage("""
                ¿Estás seguro de eliminar a:
                
                👤 ${usuario.nombreCompleto}
                📧 ${usuario.email}
                📱 ${usuario.telefono}
                🔑 Rol: $rolNombre
                
                ⚠️ ADVERTENCIA:
                Esta acción NO se puede deshacer.
                
                Se eliminarán todos los datos asociados a este usuario.
            """.trimIndent())
            setPositiveButton("Eliminar") { dialog, _ ->
                eliminarUsuario(usuario)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    private fun eliminarUsuario(usuario: Usuario) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionDELETEConToken(
                    "/api/usuarios/${usuario.id}",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val message = response.optString("message", "")

                        if (success) {
                            Toast.makeText(
                                this,
                                "✅ Usuario eliminado exitosamente",
                                Toast.LENGTH_SHORT
                            ).show()
                            cargarUsuarios()
                        } else {
                            Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "❌ Error al eliminar usuario",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(
                        this,
                        "❌ Error: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}

data class Usuario(
    val id: Int,
    val username: String,
    val nombreCompleto: String,
    val email: String,
    val telefono: String,
    val direccion: String,
    val tipoUsuario: String,
    val fotoPerfil: String? = null
)