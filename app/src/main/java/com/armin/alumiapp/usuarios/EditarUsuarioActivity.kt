package com.armin.alumiapp.usuarios

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.LoginActivity
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.app.StartActivity
import com.armin.alumiapp.databinding.ActivityEditarUsuarioBinding
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.util.concurrent.Executors

class EditarUsuarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarUsuarioBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var usuarioId: Int = 0
    private var miUsuarioId: Int = 0
    private var miRol: String = ""
    private var tipoUsuarioOriginal: String = ""

    // Variables para foto
    private var fotoSeleccionada: Bitmap? = null
    private var fotoBase64: String? = null
    private var fotoURLOriginal: String? = null
    private var tieneFotoOriginal: Boolean = false
    private var quitarFotoExistente: Boolean = false

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
    }

    // Launcher para galería
    private val seleccionarImagenLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { procesarImagenDesdeGaleria(it) }
    }

    // Launcher para cámara
    private val tomarFotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            imageBitmap?.let { procesarImagenDesdeCamara(it) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEditarUsuarioBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Obtener datos del usuario logueado
        miUsuarioId = sharedPreferences.getInt("id_usuario", 0)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Obtener datos del usuario a editar
        usuarioId = intent.getIntExtra("usuario_id", 0)
        val nombreCompleto = intent.getStringExtra("usuario_nombre") ?: ""
        val email = intent.getStringExtra("usuario_email") ?: ""
        val telefono = intent.getStringExtra("usuario_telefono") ?: ""
        val direccion = intent.getStringExtra("usuario_direccion") ?: ""
        tipoUsuarioOriginal = intent.getStringExtra("usuario_tipo") ?: ""
        fotoURLOriginal = intent.getStringExtra("usuario_foto")

        if (usuarioId == 0) {
            Toast.makeText(this, "Usuario no válido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Verificar permisos
        val esPropioPerfil = usuarioId == miUsuarioId
        val tienePermisoEditar = Permisos.puedeEditarUsuarios(miRol)

        if (!esPropioPerfil && !tienePermisoEditar) {
            Toast.makeText(
                this,
                "No tienes permiso para editar este usuario",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        // Separar nombre y apellido
        val partesNombre = nombreCompleto.split(" ", limit = 2)
        val nombre = partesNombre.getOrNull(0) ?: ""
        val apellido = partesNombre.getOrNull(1) ?: ""

        // Prellenar campos
        binding.editNombre.setText(nombre)
        binding.editApellido.setText(apellido)
        binding.editEmail.setText(email)
        binding.editTelefono.setText(telefono)
        binding.editDireccion.setText(direccion)

        // Cargar foto
        cargarFotoExistente()

        configurarVisibilidadCampos()
        configurarSpinnerRol()
        configurarBotonesFoto()
        configurarBotones()
    }

    /**
     * Cargar foto existente desde URL
     */
    private fun cargarFotoExistente() {
        if (!fotoURLOriginal.isNullOrEmpty() && fotoURLOriginal != "null") {
            tieneFotoOriginal = true
            binding.btnQuitarFoto.visibility = View.VISIBLE

            // Cargar imagen desde URL en segundo plano
            Executors.newSingleThreadExecutor().execute {
                try {
                    val url = URL(fotoURLOriginal)
                    val connection = url.openConnection()
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    val inputStream = connection.getInputStream()
                    val bitmap = BitmapFactory.decodeStream(inputStream)
                    inputStream.close()

                    runOnUiThread {
                        if (bitmap != null) {
                            binding.imgPreviewFoto.setImageBitmap(bitmap)
                            binding.imgPreviewFoto.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        } else {
                            binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
                    }
                }
            }
        } else {
            binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
            binding.btnQuitarFoto.visibility = View.GONE
        }
    }

    private fun configurarBotonesFoto() {
        binding.btnSeleccionarFoto.setOnClickListener {
            mostrarOpcionesFoto()
        }

        binding.btnQuitarFoto.setOnClickListener {
            quitarFoto()
        }
    }

    private fun mostrarOpcionesFoto() {
        val opciones = arrayOf(
            "Tomar Foto",
            "Seleccionar de Galería",
            "Cancelar"
        )

        AlertDialog.Builder(this).apply {
            setTitle("Cambiar Foto de Perfil")
            setItems(opciones) { dialog, which ->
                when (which) {
                    0 -> verificarPermisoYTomarFoto()
                    1 -> abrirGaleria()
                    2 -> dialog.dismiss()
                }
            }
            create()
            show()
        }
    }

    private fun verificarPermisoYTomarFoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            abrirCamara()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_CODE
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                abrirCamara()
            } else {
                Toast.makeText(this, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            tomarFotoLauncher.launch(intent)
        } else {
            Toast.makeText(this, "No se puede acceder a la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    private fun abrirGaleria() {
        seleccionarImagenLauncher.launch("image/*")
    }

    private fun procesarImagenDesdeGaleria(uri: Uri) {
        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                procesarYMostrarImagen(bitmap, "Galería")
            } else {
                Toast.makeText(this, "Error al cargar imagen", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun procesarImagenDesdeCamara(bitmap: Bitmap) {
        procesarYMostrarImagen(bitmap, "Cámara")
    }

    private fun procesarYMostrarImagen(bitmap: Bitmap, origen: String) {
        try {
            val bitmapRedimensionado = redimensionarBitmap(bitmap, 500, 500)
            fotoSeleccionada = bitmapRedimensionado
            fotoBase64 = convertirBitmapABase64(bitmapRedimensionado)
            quitarFotoExistente = false

            binding.imgPreviewFoto.setImageBitmap(bitmapRedimensionado)
            binding.imgPreviewFoto.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            binding.btnQuitarFoto.visibility = View.VISIBLE

            val tamanioKB = fotoBase64!!.length / 1024
            Toast.makeText(
                this,
                "Foto actualizada desde $origen\nTamaño: ~${tamanioKB}KB",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error al procesar imagen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun redimensionarBitmap(bitmap: Bitmap, maxWidth: Int, maxHeight: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val ratioBitmap = width.toFloat() / height.toFloat()
        val ratioMax = maxWidth.toFloat() / maxHeight.toFloat()

        var finalWidth = maxWidth
        var finalHeight = maxHeight

        if (ratioMax > ratioBitmap) {
            finalWidth = (maxHeight.toFloat() * ratioBitmap).toInt()
        } else {
            finalHeight = (maxWidth.toFloat() / ratioBitmap).toInt()
        }

        return Bitmap.createScaledBitmap(bitmap, finalWidth, finalHeight, true)
    }

    private fun convertirBitmapABase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    private fun quitarFoto() {
        fotoSeleccionada = null
        fotoBase64 = null
        quitarFotoExistente = true
        binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
        binding.imgPreviewFoto.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        binding.btnQuitarFoto.visibility = View.GONE
        Toast.makeText(this, "Foto removida", Toast.LENGTH_SHORT).show()
    }

    private fun configurarVisibilidadCampos() {
        val esPropioPerfil = usuarioId == miUsuarioId

        if (esPropioPerfil) {
            if (Permisos.puedeCambiarPropioRol(miRol)) {
                binding.layoutRol.visibility = View.VISIBLE
                binding.tvInfoRol.visibility = View.GONE
            } else {
                binding.layoutRol.visibility = View.GONE
                binding.tvInfoRol.visibility = View.VISIBLE
                binding.tvInfoRol.text = """
                    ℹ Editando tu perfil
                    
                    Puedes cambiar:
                    • Tu nombre y apellido
                    • Tu email y teléfono
                    • Tu dirección
                    • Tu contraseña
                    • Tu foto de perfil
                    
                    NO puedes cambiar:
                    • Tu rol actual: ${Permisos.obtenerNombreRol(tipoUsuarioOriginal)}
                    
                    Solo un Administrador puede cambiar tu rol.
                """.trimIndent()
            }
        } else {
            if (Permisos.puedeCambiarRoles(miRol)) {
                binding.layoutRol.visibility = View.VISIBLE
                binding.tvInfoRol.visibility = View.GONE
            } else {
                binding.layoutRol.visibility = View.GONE
                binding.tvInfoRol.visibility = View.GONE
            }
        }
    }

    private fun configurarSpinnerRol() {
        if (binding.layoutRol.visibility == View.VISIBLE) {
            val rolesDisponibles = Permisos.obtenerRolesDisponibles(miRol)
            val nombresRoles = rolesDisponibles.map { it.first }

            // Usar layout personalizado
            val adapter = ArrayAdapter(
                this,
                R.layout.spinner_item_custom,
                nombresRoles
            )
            adapter.setDropDownViewResource(R.layout.spinner_dropdown_custom)
            binding.spinnerRol.adapter = adapter

            val posicionActual = rolesDisponibles.indexOfFirst {
                it.second == tipoUsuarioOriginal
            }
            if (posicionActual >= 0) {
                binding.spinnerRol.setSelection(posicionActual)
            }

            binding.spinnerRol.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position >= 0 && position < rolesDisponibles.size) {
                        val rolClave = rolesDisponibles[position].second
                        val descripcion = Permisos.obtenerDescripcionPermisos(rolClave)
                        binding.tvDescripcionRol.text = "📋 Permisos:\n$descripcion"
                        binding.tvDescripcionRol.visibility = View.VISIBLE
                    }
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                    binding.tvDescripcionRol.visibility = View.GONE
                }
            }
        }
    }

    private fun configurarBotones() {
        binding.btnActualizar.setOnClickListener {
            actualizarUsuario()
        }

        binding.btnCancelar.setOnClickListener {
            finish()
        }
    }

    private fun actualizarUsuario() {
        val nombre = binding.editNombre.text.toString().trim()
        val apellido = binding.editApellido.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val telefono = binding.editTelefono.text.toString().trim()
        val direccion = binding.editDireccion.text.toString().trim()
        val nuevaPassword = binding.editPassword.text.toString()
        val confirmarPassword = binding.editPasswordConfirm.text.toString()

        if (nombre.isEmpty() || apellido.isEmpty()) {
            Toast.makeText(this, "Nombre y apellido son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email inválido", Toast.LENGTH_SHORT).show()
            return
        }

        if (telefono.isEmpty()) {
            Toast.makeText(this, "Teléfono es obligatorio", Toast.LENGTH_SHORT).show()
            return
        }

        if (nuevaPassword.isNotEmpty()) {
            if (nuevaPassword.length < 6) {
                Toast.makeText(
                    this,
                    "La contraseña debe tener al menos 6 caracteres",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            if (nuevaPassword != confirmarPassword) {
                Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                return
            }
        }

        var rolSeleccionado: String? = null
        if (binding.layoutRol.visibility == View.VISIBLE) {
            val rolesDisponibles = Permisos.obtenerRolesDisponibles(miRol)
            val posicion = binding.spinnerRol.selectedItemPosition
            rolSeleccionado = rolesDisponibles[posicion].second

            if (rolSeleccionado == Permisos.ADMINISTRADOR &&
                tipoUsuarioOriginal != Permisos.ADMINISTRADOR) {
                mostrarDialogoConfirmacionCambioAdmin(
                    nombre, apellido, email, telefono, direccion,
                    nuevaPassword, rolSeleccionado
                )
                return
            }
        }

        realizarActualizacion(nombre, apellido, email, telefono, direccion, nuevaPassword, rolSeleccionado)
    }

    private fun mostrarDialogoConfirmacionCambioAdmin(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String,
        rol: String
    ) {
        AlertDialog.Builder(this).apply {
            setTitle("Asignar Rol de Administrador")
            setMessage("""
                ADVERTENCIA DE SEGURIDAD
                
                Estás a punto de convertir a:
                $nombre $apellido
                
                En un ADMINISTRADOR.
                
                Tendrá ACCESO COMPLETO al sistema:
                • Crear y eliminar usuarios
                • Asignar cualquier rol
                • Crear otros administradores
                • Acceso a todos los módulos
                
                ¿Estás completamente seguro?
            """.trimIndent())
            setPositiveButton("Sí, Asignar") { dialog, _ ->
                realizarActualizacion(nombre, apellido, email, telefono, direccion, password, rol)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    private fun realizarActualizacion(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String,
        rolSeleccionado: String?
    ) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnActualizar.isEnabled = false

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val datos: MutableMap<String, String> = mutableMapOf(
                    "nombre_completo" to "$nombre $apellido",
                    "email" to email,
                    "telefono" to telefono,
                    "direccion" to direccion
                )

                if (rolSeleccionado != null) {
                    datos["tipo_usuario"] = rolSeleccionado
                }

                if (password.isNotEmpty()) {
                    datos["password"] = password
                }

                // Manejar foto de perfil
                if (quitarFotoExistente) {
                    datos["eliminar_foto"] = "true"
                } else if (fotoBase64 != null) {
                    datos["foto_perfil"] = fotoBase64!!
                }

                android.util.Log.d("EditarUsuario", "Enviando datos: $datos")

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/usuarios/$usuarioId",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnActualizar.isEnabled = true

                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val message = response.optString("message", "")

                        android.util.Log.d("EditarUsuario", "Respuesta - Success: $success, Message: $message")

                        if (success) {
                            val mensajeExito = if (rolSeleccionado != null) {
                                "✅ Usuario actualizado exitosamente\n" +
                                        "Nuevo rol: ${Permisos.obtenerNombreRol(rolSeleccionado)}"
                            } else {
                                "✅ Perfil actualizado exitosamente"
                            }

                            Toast.makeText(this, mensajeExito, Toast.LENGTH_SHORT).show()

                            // 🔥 IMPORTANTE: Obtener la nueva URL de la foto desde la respuesta
                            val nuevaFotoURL = response.optString("foto_perfil", null)

                            android.util.Log.d("EditarUsuario", "Nueva foto URL: $nuevaFotoURL")

                            // Si editó su propio perfil, actualizar SharedPreferences
                            if (usuarioId == miUsuarioId) {
                                val editor = sharedPreferences.edit()
                                editor.putString("nombre_completo", "$nombre $apellido")
                                editor.putString("email", email)
                                editor.putString("telefono", telefono)

                                if (rolSeleccionado != null) {
                                    editor.putString("nombre_rol", rolSeleccionado)
                                }

                                // 🔥 GUARDAR LA NUEVA URL DE LA FOTO
                                if (nuevaFotoURL != null && nuevaFotoURL != "null") {
                                    editor.putString("foto_perfil", nuevaFotoURL)
                                    android.util.Log.d("EditarUsuario", "SharedPreferences actualizado con nueva foto: $nuevaFotoURL")
                                } else if (quitarFotoExistente) {
                                    editor.remove("foto_perfil")
                                    android.util.Log.d("EditarUsuario", "Foto eliminada de SharedPreferences")
                                }

                                editor.apply()
                            }

                            setResult(RESULT_OK)
                            finish()
                        } else {
                            Toast.makeText(this, "❌ Error: $message", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnActualizar.isEnabled = true
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                    android.util.Log.e("EditarUsuario", "Error al actualizar", e)
                }
            }
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}