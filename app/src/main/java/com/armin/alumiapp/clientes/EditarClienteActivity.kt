package com.armin.alumiapp.clientes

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
import com.armin.alumiapp.databinding.ActivityEditarClienteBinding
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.util.concurrent.Executors

class EditarClienteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarClienteBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var clienteId: Int = 0
    private var miUsuarioId: Int = 0
    private var miRol: String = ""
    private var cambioPassword: Boolean = false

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

        binding = ActivityEditarClienteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Obtener datos del usuario logueado
        miUsuarioId = sharedPreferences.getInt("id_usuario", 0)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Obtener datos del cliente del Intent
        clienteId = intent.getIntExtra("cliente_id", 0)
        val nombreCompleto = intent.getStringExtra("cliente_nombre") ?: ""
        val email = intent.getStringExtra("cliente_email") ?: ""
        val telefono = intent.getStringExtra("cliente_telefono") ?: ""
        val direccion = intent.getStringExtra("cliente_direccion") ?: ""
        val tipoUsuario = intent.getStringExtra("cliente_tipo") ?: Permisos.CLIENTE_MINORISTA
        fotoURLOriginal = intent.getStringExtra("cliente_foto")

        if (clienteId == 0) {
            Toast.makeText(this, "❌ Cliente no válido", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Verificar permisos
        val esPropioPerfil = clienteId == miUsuarioId
        val tienePermisoEditar = Permisos.puedeEditarClientes(miRol)

        if (!esPropioPerfil && !tienePermisoEditar) {
            Toast.makeText(this, "❌ No tienes permiso para editar este cliente", Toast.LENGTH_LONG).show()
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

        // Cargar foto si existe
        cargarFotoExistente()

        // Configurar Spinner y visibilidad
        configurarSpinnerTipo(tipoUsuario)
        configurarVisibilidadCampos()
        configurarBotonesFoto()
        configurarBotones()
    }

    /**
     * Cargar foto existente desde URL
     */
    private fun cargarFotoExistente() {
        if (!fotoURLOriginal.isNullOrEmpty() && fotoURLOriginal != "null" && fotoURLOriginal != "null.png") {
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
                            binding.btnQuitarFoto.visibility = View.GONE
                        }
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
                        binding.btnQuitarFoto.visibility = View.GONE
                        tieneFotoOriginal = false
                    }
                }
            }
        } else {
            binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
            binding.btnQuitarFoto.visibility = View.GONE
            tieneFotoOriginal = false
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
            "📷 Tomar Foto",
            "🖼️ Seleccionar de Galería",
            "❌ Cancelar"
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
                Toast.makeText(this, "⚠️ Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            tomarFotoLauncher.launch(intent)
        } else {
            Toast.makeText(this, "❌ No se puede acceder a la cámara", Toast.LENGTH_SHORT).show()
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
                Toast.makeText(this, "❌ Error al cargar imagen", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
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
                "✅ Foto actualizada desde $origen\nTamaño: ~${tamanioKB}KB",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(this, "❌ Error al procesar imagen: ${e.message}", Toast.LENGTH_SHORT).show()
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
        Toast.makeText(this, "📷 Foto removida", Toast.LENGTH_SHORT).show()
    }

    private fun configurarVisibilidadCampos() {
        // Solo Administrador y Cajero pueden cambiar tipo de cliente
        if (miRol == Permisos.ADMINISTRADOR || miRol == Permisos.CAJERO) {
            binding.labelTipo.visibility = View.VISIBLE
            binding.spinnerTipo.visibility = View.VISIBLE
        } else {
            binding.labelTipo.visibility = View.GONE
            binding.spinnerTipo.visibility = View.GONE
        }
    }

    // En la función configurarSpinner

    private fun configurarSpinnerTipo(tipoActual: String) {
        val tipos = arrayOf("Minorista", "Mayorista")

        // Usar layout personalizado
        val adapter = ArrayAdapter(this, R.layout.spinner_item_custom, tipos)
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_custom)
        binding.spinnerTipo.adapter = adapter

        val posicion = when (tipoActual.lowercase()) {
            Permisos.CLIENTE_MAYORISTA, "cliente_mayorista" -> 1
            else -> 0
        }
        binding.spinnerTipo.setSelection(posicion)
    }

    private fun configurarBotones() {
        binding.btnActualizar.setOnClickListener {
            actualizarCliente()
        }

        binding.btnCancelar.setOnClickListener {
            finish()
        }
    }

    private fun actualizarCliente() {
        val nombre = binding.editNombre.text.toString().trim()
        val apellido = binding.editApellido.text.toString().trim()
        val email = binding.editEmail.text.toString().trim()
        val telefono = binding.editTelefono.text.toString().trim()
        val direccion = binding.editDireccion.text.toString().trim()
        val nuevaPassword = binding.editPassword.text.toString()
        val confirmarPassword = binding.editPasswordConfirm.text.toString()

        // Validaciones
        if (nombre.isEmpty() || apellido.isEmpty()) {
            Toast.makeText(this, "❌ Nombre y apellido son obligatorios", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "❌ Email inválido", Toast.LENGTH_SHORT).show()
            return
        }

        if (telefono.isEmpty()) {
            Toast.makeText(this, "❌ Teléfono es obligatorio", Toast.LENGTH_SHORT).show()
            return
        }

        // Validar contraseña si se está cambiando
        cambioPassword = false
        if (nuevaPassword.isNotEmpty()) {
            if (nuevaPassword.length < 6) {
                Toast.makeText(this, "❌ La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
                return
            }
            if (nuevaPassword != confirmarPassword) {
                Toast.makeText(this, "❌ Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
                return
            }
            cambioPassword = true
        }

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

                // Solo incluir tipo si es Administrador o Cajero
                if (miRol == Permisos.ADMINISTRADOR || miRol == Permisos.CAJERO) {
                    val tipoSeleccionado = binding.spinnerTipo.selectedItemPosition
                    val tipoUsuario = if (tipoSeleccionado == 1) {
                        Permisos.CLIENTE_MAYORISTA
                    } else {
                        Permisos.CLIENTE_MINORISTA
                    }
                    datos["tipo_usuario"] = tipoUsuario
                }

                // Solo incluir password si se está cambiando
                if (cambioPassword) {
                    datos["password"] = nuevaPassword
                }

                // Manejar foto de perfil
                if (quitarFotoExistente) {
                    datos["eliminar_foto"] = "true"
                } else if (fotoBase64 != null) {
                    datos["foto_perfil"] = fotoBase64!!
                }

                android.util.Log.d("EditarCliente", "Enviando datos: $datos")

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/clientes/$clienteId",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnActualizar.isEnabled = true

                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val message = response.optString("message", "")

                        android.util.Log.d("EditarCliente", "Respuesta - Success: $success, Message: $message")

                        if (success) {
                            Toast.makeText(this, "✅ Perfil actualizado exitosamente", Toast.LENGTH_SHORT).show()

                            // 🔥 IMPORTANTE: Obtener la nueva URL de la foto desde la respuesta
                            val nuevaFotoURL = response.optString("foto_perfil", null)

                            android.util.Log.d("EditarCliente", "Nueva foto URL: $nuevaFotoURL")

                            // Si es su propio perfil, actualizar SharedPreferences
                            if (clienteId == miUsuarioId) {
                                val editor = sharedPreferences.edit()
                                editor.putString("nombre_completo", "$nombre $apellido")
                                editor.putString("email", email)
                                editor.putString("telefono", telefono)
                                editor.putString("direccion", direccion)

                                // 🔥 GUARDAR LA NUEVA URL DE LA FOTO
                                if (nuevaFotoURL != null && nuevaFotoURL != "null") {
                                    editor.putString("foto_perfil", nuevaFotoURL)
                                    android.util.Log.d("EditarCliente", "SharedPreferences actualizado con nueva foto")
                                } else if (quitarFotoExistente) {
                                    editor.remove("foto_perfil")
                                    android.util.Log.d("EditarCliente", "Foto eliminada de SharedPreferences")
                                }

                                editor.apply()
                            }

                            // Si cambió la contraseña, cerrar sesión
                            if (cambioPassword && clienteId == miUsuarioId) {
                                Toast.makeText(
                                    this,
                                    "⚠️ Contraseña cambiada. Debes iniciar sesión nuevamente",
                                    Toast.LENGTH_LONG
                                ).show()

                                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                    cerrarSesionYRedireccionar()
                                }, 2000)
                            } else {
                                setResult(RESULT_OK)
                                finish()
                            }
                        } else {
                            Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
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
                    android.util.Log.e("EditarCliente", "Error al actualizar", e)
                }
            }
        }
    }

    private fun cerrarSesionYRedireccionar() {
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()

        irALogin()
    }

    private fun irALogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}