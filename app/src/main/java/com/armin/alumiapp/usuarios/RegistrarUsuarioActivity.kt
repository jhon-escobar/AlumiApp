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
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityRegistrarUsuarioBinding
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.Executors

class RegistrarUsuarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrarUsuarioBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""
    private var rolesDisponibles: List<Pair<String, String>> = emptyList()

    // Variables para manejar la foto
    private var fotoSeleccionada: Bitmap? = null
    private var fotoBase64: String? = null

    companion object {
        private const val CAMERA_PERMISSION_CODE = 100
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

        binding = ActivityRegistrarUsuarioBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar permiso para crear usuarios
        if (!Permisos.puedeCrearUsuarios(miRol)) {
            Toast.makeText(
                this,
                "❌ No tienes permiso para registrar usuarios",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        configurarInterfazSegunRol()
        configurarBotonesFoto()
        configurarBotones()
    }

    /**
     * Configurar botones de foto
     */
    private fun configurarBotonesFoto() {
        binding.btnSeleccionarFoto.setOnClickListener {
            mostrarOpcionesFoto()
        }

        binding.btnQuitarFoto.setOnClickListener {
            quitarFoto()
        }
    }

    /**
     * Mostrar opciones para seleccionar o tomar foto
     */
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

    /**
     * Verificar permiso de cámara antes de tomarla
     */
    private fun verificarPermisoYTomarFoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            abrirCamara()
        } else {
            // Solicitar permiso
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_CODE
            )
        }
    }

    /**
     * Resultado de solicitud de permisos
     */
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
                Toast.makeText(
                    this,
                    "⚠️ Permiso de cámara denegado",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * Abrir cámara para tomar foto
     */
    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            tomarFotoLauncher.launch(intent)
        } else {
            Toast.makeText(
                this,
                "❌ No se puede acceder a la cámara",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Abrir GALERÍA para seleccionar imagen
     */
    private fun abrirGaleria() {
        seleccionarImagenLauncher.launch("image/*")
    }

    /**
     * Procesar imagen desde GALERÍA
     */
    private fun procesarImagenDesdeGaleria(uri: Uri) {
        try {
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap != null) {
                procesarYMostrarImagen(bitmap, "Galería")
            } else {
                Toast.makeText(
                    this,
                    "❌ Error al cargar la imagen",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "❌ Error: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Procesar imagen desde CÁMARA
     */
    private fun procesarImagenDesdeCamara(bitmap: Bitmap) {
        procesarYMostrarImagen(bitmap, "Cámara")
    }

    /**
     * Procesar y mostrar imagen (común para galería y cámara)
     */
    private fun procesarYMostrarImagen(bitmap: Bitmap, origen: String) {
        try {
            // Redimensionar imagen para optimizar
            val bitmapRedimensionado = redimensionarBitmap(bitmap, 500, 500)
            fotoSeleccionada = bitmapRedimensionado

            // Convertir a Base64
            fotoBase64 = convertirBitmapABase64(bitmapRedimensionado)

            // Mostrar preview
            binding.imgPreviewFoto.setImageBitmap(bitmapRedimensionado)
            binding.btnQuitarFoto.visibility = View.VISIBLE

            // Calcular tamaño aproximado
            val tamanioKB = fotoBase64!!.length / 1024

            Toast.makeText(
                this,
                "✅ Foto cargada desde $origen\nTamaño: ~${tamanioKB}KB",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "❌ Error al procesar imagen: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Redimensionar bitmap para optimizar tamaño
     */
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

    /**
     * Convertir Bitmap a Base64 (compresión JPEG al 80%)
     */
    private fun convertirBitmapABase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    /**
     * Quitar foto seleccionada
     */
    private fun quitarFoto() {
        fotoSeleccionada = null
        fotoBase64 = null
        binding.imgPreviewFoto.setImageResource(R.drawable.ic_baseline_person_24)
        binding.btnQuitarFoto.visibility = View.GONE
        Toast.makeText(this, "📷 Foto removida", Toast.LENGTH_SHORT).show()
    }

    /**
     * Configurar la interfaz según si puede asignar roles o no
     */
    private fun configurarInterfazSegunRol() {
        if (Permisos.puedeAsignarRoles(miRol)) {
            // ADMINISTRADOR: Puede asignar roles
            rolesDisponibles = Permisos.obtenerRolesDisponibles(miRol)
            configurarSpinnerRoles()
            binding.layoutRol.visibility = View.VISIBLE
            binding.tvInfoRol.visibility = View.GONE
        } else {
            // GERENTE: NO puede asignar roles
            binding.layoutRol.visibility = View.GONE
            binding.tvInfoRol.visibility = View.VISIBLE
            binding.tvInfoRol.text =
                """
                ℹ️ INFORMACIÓN IMPORTANTE
                
                Como Gerente, puedes registrar usuarios pero NO asignar roles.
                
                ⚠️ El usuario quedará registrado SIN ROL ASIGNADO.
                
                📋 Un Administrador deberá asignarle un rol antes de que pueda usar el sistema.
                
                💡 Esto es una medida de seguridad para evitar asignaciones no autorizadas de permisos.
                 """
                .trimIndent()
        }
    }

    /**
     * Configurar spinner de roles (solo para Admin)
     */
    private fun configurarSpinnerRoles() {
        val nombresRoles = rolesDisponibles.map { it.first }

        // Usar layout personalizado
        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item_custom,
            nombresRoles
        )
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_custom)
        binding.spinnerRol.adapter = adapter

        // Mostrar descripción del rol seleccionado
        binding.spinnerRol.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                mostrarDescripcionRol(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                binding.tvDescripcionRol.visibility = View.GONE
            }
        }

        // Botón de información
        binding.btnInfoRoles.setOnClickListener {
            mostrarInfoRoles()
        }

        // Mostrar descripción del primer rol por defecto
        mostrarDescripcionRol(0)
    }


    /**
     * Mostrar descripción del rol seleccionado
     */
    private fun mostrarDescripcionRol(posicion: Int) {
        if (posicion >= 0 && posicion < rolesDisponibles.size) {
            val rolClave = rolesDisponibles[posicion].second
            val descripcion = Permisos.obtenerDescripcionPermisos(rolClave)

            binding.tvDescripcionRol.text = "📋 Permisos:\n$descripcion"
            binding.tvDescripcionRol.visibility = View.VISIBLE

            // Mantener el estilo consistente - mismo fondo y color que EditarUsuario
            binding.tvDescripcionRol.background = resources.getDrawable(
                R.drawable.custom_edittext,
                null
            )

            // Mantener el color teal_200 para todos los roles
            binding.tvDescripcionRol.setTextColor(
                resources.getColor(R.color.teal_200, null)
            )
        }
    }

    private fun mostrarInfoRoles() {
        val rolesInfo = rolesDisponibles.joinToString("\n\n") { (nombre, clave) ->
            "🔹 $nombre:\n${Permisos.obtenerDescripcionPermisos(clave)}"
        }

        AlertDialog.Builder(this).apply {
            setTitle("ℹ️ Información de Roles")
            setMessage("""
                Como Administrador, puedes asignar cualquier rol:
                
                $rolesInfo
                
                ⚠️ IMPORTANTE:
                Solo tú puedes crear otros Administradores.
                Usa este poder con responsabilidad.
            """.trimIndent())
            setPositiveButton("Entendido") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun configurarBotones() {
        binding.registButton.setOnClickListener {
            registrarUsuario()
        }
    }

    private fun registrarUsuario() {
        val nombre = binding.registerUsername.text.toString().trim()
        val apellido = binding.registerLastName.text.toString().trim()
        val email = binding.registerEmail.text.toString().trim()
        val telefono = binding.registerPhone.text.toString().trim()
        val direccion = binding.registerAddress.text.toString().trim()
        val password = binding.registerPassword.text.toString()
        val passwordConfirm = binding.registerPasswordConfirm.text.toString()

        // Validaciones
        if (nombre.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el nombre del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        if (apellido.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el apellido del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "❌ Ingresa un email válido", Toast.LENGTH_SHORT).show()
            return
        }

        if (telefono.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el teléfono del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        if (direccion.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa la dirección del usuario", Toast.LENGTH_SHORT).show()
            return
        }

        if (password.isEmpty() || password.length < 6) {
            Toast.makeText(
                this,
                "❌ La contraseña debe tener al menos 6 caracteres",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (password != passwordConfirm) {
            Toast.makeText(this, "❌ Las contraseñas no coinciden", Toast.LENGTH_SHORT).show()
            return
        }

        // Validar selección de rol (solo para Admin)
        var rolSeleccionado: String? = null
        if (Permisos.puedeAsignarRoles(miRol)) {
            val posicion = binding.spinnerRol.selectedItemPosition
            rolSeleccionado = rolesDisponibles[posicion].second

            // Confirmar si está creando un Administrador
            if (rolSeleccionado == Permisos.ADMINISTRADOR) {
                mostrarDialogoConfirmacionAdmin(
                    nombre,
                    apellido,
                    email,
                    telefono,
                    direccion,
                    password,
                    rolSeleccionado
                )
                return
            }
        }

        // Confirmar registro
        if (Permisos.puedeAsignarRoles(miRol)) {
            // Admin: registra con rol
            realizarRegistro(nombre, apellido, email, telefono, direccion, password, rolSeleccionado)
        } else {
            // Gerente: registra sin rol (requiere confirmación)
            mostrarDialogoConfirmacionSinRol(nombre, apellido, email, telefono, direccion, password)
        }
    }

    /**
     * Diálogo de confirmación cuando Gerente registra sin rol
     */
    private fun mostrarDialogoConfirmacionSinRol(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String
    ) {
        AlertDialog.Builder(this).apply {
            setTitle("⚠️ Registrar sin Rol")
            setMessage("""
                Estás a punto de registrar a:
                
                👤 $nombre $apellido
                📧 $email
                📱 $telefono
                📍 $direccion
                ${if (fotoBase64 != null) "📷 Con foto de perfil" else ""}
                
                ⚠️ IMPORTANTE:
                Este usuario quedará SIN ROL ASIGNADO.
                
                ❌ No podrá ingresar al sistema hasta que un Administrador le asigne un rol.
                
                ¿Deseas continuar?
            """.trimIndent())
            setPositiveButton("Sí, Registrar") { dialog, _ ->
                realizarRegistro(nombre, apellido, email, telefono, direccion, password, null)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    /**
     * Diálogo de confirmación cuando Admin crea otro Admin
     */
    private fun mostrarDialogoConfirmacionAdmin(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String,
        rol: String
    ) {
        AlertDialog.Builder(this).apply {
            setTitle("👑 Crear Administrador")
            setMessage("""
                🚨 ADVERTENCIA DE SEGURIDAD 🚨
                
                Estás a punto de crear un nuevo ADMINISTRADOR:
                
                👤 $nombre $apellido
                📧 $email
                📱 $telefono
                📍 $direccion
                ${if (fotoBase64 != null) "📷 Con foto de perfil" else ""}
                
                ⚠️ Este usuario tendrá ACCESO COMPLETO al sistema:
                
                ✅ Crear, editar y eliminar usuarios
                ✅ Asignar cualquier rol (incluido Admin)
                ✅ Crear otros administradores
                ✅ Acceso total a todos los módulos
                ✅ Eliminar clientes y datos críticos
                
                ⚠️ Esta acción no se puede deshacer fácilmente.
                
                ¿Estás COMPLETAMENTE seguro?
            """.trimIndent())
            setPositiveButton("Sí, Crear Admin") { dialog, _ ->
                realizarRegistro(nombre, apellido, email, telefono, direccion, password, rol)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                dialog.dismiss()
            }
            setNeutralButton("Ver Permisos") { _, _ ->
                mostrarInfoRoles()
            }
            create()
            show()
        }
    }

    private fun realizarRegistro(
        nombre: String,
        apellido: String,
        email: String,
        telefono: String,
        direccion: String,
        password: String,
        rolSeleccionado: String?
    ) {
        binding.progressBar.visibility = View.VISIBLE
        binding.registButton.isEnabled = false

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                if (token.isEmpty()) {
                    runOnUiThread {
                        binding.progressBar.visibility = View.GONE
                        binding.registButton.isEnabled = true
                        Toast.makeText(
                            this,
                            "❌ Error: Sesión no válida",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    return@execute
                }

                // Username normalizado
                val username = nombre.lowercase().replace(" ", "")

                // Construir datos
                val datos = mutableMapOf(
                    "username" to username,
                    "email" to email,
                    "password" to password,
                    "nombre_completo" to "$nombre $apellido",
                    "telefono" to telefono,
                    "direccion" to direccion
                )

                // Agregar foto si existe
                if (fotoBase64 != null) {
                    datos["foto_perfil"] = fotoBase64!!
                }

                // Agregar tipo_usuario si hay rol asignado
                if (rolSeleccionado != null) {
                    datos["tipo_usuario"] = rolSeleccionado
                } else {
                    // Gerente registrando sin rol
                    datos["tipo_usuario"] = "sin_rol"
                }

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/usuarios/registrar",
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
                            val mensajeExito = if (rolSeleccionado != null) {
                                "✅ Usuario registrado exitosamente\n\n" +
                                        "👤 $nombre $apellido\n" +
                                        "Rol: ${Permisos.obtenerNombreRol(rolSeleccionado)}" +
                                        if (fotoBase64 != null) "\n📷 Con foto de perfil" else ""
                            } else {
                                "✅ Usuario registrado\n\n" +
                                        "👤 $nombre $apellido\n" +
                                        "⚠️ Sin rol asignado\n\n" +
                                        "Un Administrador debe asignarle un rol." +
                                        if (fotoBase64 != null) "\n📷 Con foto de perfil" else ""
                            }

                            Toast.makeText(
                                this,
                                mensajeExito,
                                Toast.LENGTH_LONG
                            ).show()

                            limpiarCampos()

                            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                                finish()
                            }, 2000)
                        } else {
                            Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "❌ Error de conexión",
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
        if (Permisos.puedeAsignarRoles(miRol)) {
            binding.spinnerRol.setSelection(0)
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}