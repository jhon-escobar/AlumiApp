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
import com.armin.alumiapp.databinding.ActivityRegistrarClienteBinding
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.Executors

class RegistrarClienteActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrarClienteBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""
    private var esRegistroPublico: Boolean = false // Viene desde Login (sin autenticación)

    // Variables para manejar la foto
    private var fotoSeleccionada: Bitmap? = null
    private var fotoBase64: String? = null

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
        const val EXTRA_REGISTRO_PUBLICO = "registro_publico"
    }

    // Launcher para seleccionar imagen de GALERÍA
    private val seleccionarImagenLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            procesarImagenDesdeGaleria(it)
        }
    }

    // Launcher para tomar FOTO con cámara
    private val tomarFotoLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val imageBitmap = result.data?.extras?.get("data") as? Bitmap
            imageBitmap?.let {
                procesarImagenDesdeCamara(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityRegistrarClienteBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Verificar si es registro público (desde Login) o desde Panel (con autenticación)
        esRegistroPublico = intent.getBooleanExtra(EXTRA_REGISTRO_PUBLICO, false)

        android.util.Log.d("RegistrarCliente", "Es registro público: $esRegistroPublico")

        if (esRegistroPublico) {
            // Registro público desde Login: No requiere autenticación
            configurarModoRegistroPublico()
        } else {
            // Registro desde Panel: Requiere autenticación y permisos
            miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

            // Verificar permiso para crear clientes
            if (!Permisos.puedeCrearClientes(miRol)) {
                Toast.makeText(this, "No tienes permiso para registrar clientes", Toast.LENGTH_LONG).show()
                finish()
                return
            }

            configurarModoRegistroInterno()
        }

        configurarBotonesFoto()
        configurarBotones()
    }

    private fun configurarModoRegistroPublico() {
        // Mostrar botón "Volver al Login"
        binding.btnVolverLogin.visibility = View.VISIBLE

        // Cambiar título
        binding.RText.text = "Crear Cuenta"
        binding.rText.text = "Regístrate como cliente"

        android.util.Log.d("RegistrarCliente", "Modo: Registro Público (Cliente)")
    }

    private fun configurarModoRegistroInterno() {
        // Ocultar botón "Volver al Login"
        binding.btnVolverLogin.visibility = View.GONE

        // Mantener título original
        binding.RText.text = "Registrar Cliente"
        binding.rText.text = "Completar todos los datos"

        android.util.Log.d("RegistrarCliente", "Modo: Registro Interno (Admin/Gerente/Cajero)")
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
            setTitle("Foto de Perfil")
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
                Toast.makeText(this, "Error al cargar la imagen", Toast.LENGTH_SHORT).show()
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

            binding.imgPreviewFoto.setImageBitmap(bitmapRedimensionado)
            binding.btnQuitarFoto.visibility = View.VISIBLE

            val tamanioKB = fotoBase64!!.length / 1024
            Toast.makeText(
                this,
                "Foto cargada desde $origen\nTamaño: ~${tamanioKB}KB",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Error al procesar imagen: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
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
        binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
        binding.btnQuitarFoto.visibility = View.GONE
        Toast.makeText(this, "Foto removida", Toast.LENGTH_SHORT).show()
    }

    private fun configurarBotones() {
        // Botón Registrar
        binding.registButton.setOnClickListener {
            registrarCliente()
        }

        // Botón Volver al Login (solo visible en modo público)
        binding.btnVolverLogin.setOnClickListener {
            volverAlLogin()
        }
    }

    private fun registrarCliente() {
        val nombre = binding.registerUsername.text.toString().trim()
        val apellido = binding.registerLastName.text.toString().trim()
        val email = binding.registerEmail.text.toString().trim()
        val telefono = binding.registerPhone.text.toString().trim()
        val direccion = binding.registerAddress.text.toString().trim()
        val password = binding.registerPassword.text.toString()
        val passwordConfirm = binding.registerPasswordConfirm.text.toString()

        // Validaciones
        if (nombre.isEmpty()) {
            Toast.makeText(this, "Ingresa el nombre", Toast.LENGTH_SHORT).show()
            return
        }

        if (apellido.isEmpty()) {
            Toast.makeText(this, "Ingresa el apellido", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Ingresa un email válido", Toast.LENGTH_SHORT).show()
            return
        }

        if (telefono.isEmpty()) {
            Toast.makeText(this, "Ingresa el teléfono", Toast.LENGTH_SHORT).show()
            return
        }

        if (direccion.isEmpty()) {
            Toast.makeText(this, "Ingresa la dirección", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty() || password.length < 6) {
            Toast.makeText(this, "La contraseña debe tener al menos 6 caracteres", Toast.LENGTH_SHORT).show()
            return
        }

        if (password != passwordConfirm) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.registButton.isEnabled = false

        Executors.newSingleThreadExecutor().execute {
            if (esRegistroPublico) {
                realizarRegistroPublico(nombre, apellido, email, telefono, direccion, password)
            } else {
                realizarRegistroInterno(nombre, apellido, email, telefono, direccion, password)
            }
        }
    }

    /**
     * Registro PÚBLICO desde Login (sin token)
     * Usa el endpoint /api/auth/register
     */
    private fun realizarRegistroPublico(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String
    ) {
        try {
            val username = nombre.lowercase().replace(" ", "")

            val datos = mutableMapOf(
                "username" to username,
                "email" to email,
                "password" to password,
                "nombre_completo" to "$nombre $apellido",
                "telefono" to telefono,
                "direccion" to direccion,
                "tipo_usuario" to Permisos.CLIENTE_MINORISTA
            )

            // Agregar foto si existe
            if (fotoBase64 != null) {
                datos["foto_perfil"] = fotoBase64!!
            }

            android.util.Log.d("RegistrarCliente", "Registro público - Endpoint: /api/auth/register")

            // Endpoint público (sin token)
            val response = ApiHelper.realizarPeticionPOST("/api/auth/register", datos)

            runOnUiThread {
                binding.progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true

                if (response != null) {
                    val success = response.optBoolean("success", false)
                    val message = response.optString("message", "Error desconocido")

                    android.util.Log.d("RegistrarCliente", "Respuesta - Success: $success, Message: $message")

                    if (success) {
                        Toast.makeText(
                            this,
                            "✅ Cuenta creada exitosamente\n\nPuedes iniciar sesión con:\nUsuario: $username",
                            Toast.LENGTH_LONG
                        ).show()

                        // Esperar 2 segundos y redirigir a Login
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            volverAlLogin()
                        }, 2000)
                    } else {
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(
                        this,
                        "❌ Error de conexión. Verifica tu conexión a internet",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (e: Exception) {
            runOnUiThread {
                binding.progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true
                Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    /**
     * Registro INTERNO desde Panel (con token)
     * Usa el endpoint /api/clientes/registrar
     */
    private fun realizarRegistroInterno(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String
    ) {
        try {
            val token = sharedPreferences.getString("token", "") ?: ""

            if (token.isEmpty()) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.registButton.isEnabled = true
                    Toast.makeText(this, "❌ Error: Sesión no válida", Toast.LENGTH_LONG).show()
                }
                return
            }

            val username = nombre.lowercase().replace(" ", "")

            val datos = mutableMapOf(
                "username" to username,
                "email" to email,
                "password" to password,
                "nombre_completo" to "$nombre $apellido",
                "telefono" to telefono,
                "direccion" to direccion,
                "tipo_usuario" to Permisos.CLIENTE_MINORISTA
            )

            // Agregar foto si existe
            if (fotoBase64 != null) {
                datos["foto_perfil"] = fotoBase64!!
            }

            android.util.Log.d("RegistrarCliente", "Registro interno - Endpoint: /api/clientes/registrar")

            // Endpoint con autenticación
            val response = ApiHelper.realizarPeticionPOSTConToken(
                "/api/clientes/registrar",
                datos,
                token
            )

            runOnUiThread {
                binding.progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true

                if (response != null) {
                    val success = response.optBoolean("success", false)
                    val message = response.optString("message", "Error desconocido")

                    if (success) {
                        Toast.makeText(
                            this,
                            "✅ Cliente registrado exitosamente",
                            Toast.LENGTH_SHORT
                        ).show()

                        limpiarCampos()

                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            finish()
                        }, 1500)
                    } else {
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                } else {
                    Toast.makeText(
                        this,
                        "❌ Error de conexión. Verifica tu conexión a internet",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        } catch (e: Exception) {
            runOnUiThread {
                binding.progressBar.visibility = View.GONE
                binding.registButton.isEnabled = true
                Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun limpiarCampos() {
        binding.registerUsername.text.clear()
        binding.registerLastName.text.clear()
        binding.registerEmail.text.clear()
        binding.registerPhone.text.clear()
        binding.registerAddress.text.clear()
        binding.registerPassword.text.clear()
        binding.registerPasswordConfirm.text.clear()
        quitarFoto()
    }

    private fun volverAlLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        if (esRegistroPublico) {
            volverAlLogin()
        } else {
            finish()
        }
    }
}