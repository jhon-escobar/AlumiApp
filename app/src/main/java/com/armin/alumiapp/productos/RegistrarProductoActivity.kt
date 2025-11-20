package com.armin.alumiapp.productos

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
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityRegistrarProductoBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.concurrent.Executors

class RegistrarProductoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrarProductoBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""

    // Variables para foto
    private var fotoSeleccionada: Bitmap? = null
    private var fotoBase64: String? = null

    // Listas dinámicas
    private var listaCategorias = mutableListOf<String>()
    private var listaNombresProductos = mutableListOf<String>()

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

        binding = ActivityRegistrarProductoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar permiso para crear productos
        if (!Permisos.puedeCrearProductos(miRol)) {
            Toast.makeText(
                this,
                "❌ No tienes permiso para registrar productos",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        cargarCategoriasYNombres()
        configurarBotonesFoto()
        configurarBotones()
    }

    /**
     * Cargar categorías y nombres de productos desde la BD
     */
    private fun cargarCategoriasYNombres() {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // Cargar categorías
                val responseCategorias = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/categorias",
                    token
                )

                // Cargar nombres de productos
                val responseNombres = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/nombres",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    // Procesar categorías
                    if (responseCategorias != null) {
                        try {
                            val jsonCategorias = JSONObject(responseCategorias)
                            val categoriasArray = jsonCategorias.optJSONArray("categorias") ?: JSONArray()

                            listaCategorias.clear()
                            listaCategorias.add("+ Agregar nueva categoría")

                            for (i in 0 until categoriasArray.length()) {
                                val categoria = categoriasArray.getString(i)
                                if (categoria.isNotEmpty()) {
                                    listaCategorias.add(categoria)
                                }
                            }

                            configurarSpinnerCategorias()
                        } catch (e: Exception) {
                            Toast.makeText(
                                this,
                                "⚠️ Error al cargar categorías: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    // Procesar nombres de productos
                    if (responseNombres != null) {
                        try {
                            val jsonNombres = JSONObject(responseNombres)
                            val nombresArray = jsonNombres.optJSONArray("nombres") ?: JSONArray()

                            listaNombresProductos.clear()

                            for (i in 0 until nombresArray.length()) {
                                val nombre = nombresArray.getString(i)
                                if (nombre.isNotEmpty()) {
                                    listaNombresProductos.add(nombre)
                                }
                            }
                        } catch (e: Exception) {
                            Toast.makeText(
                                this,
                                "⚠️ Error al cargar nombres: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(
                        this,
                        "❌ Error de conexión: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    /**
     * Configurar spinner de categorías con autocompletado
     */
    private fun configurarSpinnerCategorias() {
        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item_custom,
            listaCategorias
        )
        adapter.setDropDownViewResource(R.layout.spinner_dropdown_custom)
        binding.spinnerPerfil.adapter = adapter

        binding.spinnerPerfil.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) {
                    // Agregar nueva categoría
                    mostrarDialogoNuevaCategoria()
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }

        // Configurar autocompletado para nombre del producto
        configurarAutocompletadoNombre()

        // Seleccionar la última categoría válida por defecto (si existe)
        if (listaCategorias.size > 1) {
            binding.spinnerPerfil.setSelection(1)
        }
    }

    /**
     * Configurar autocompletado para el nombre del producto
     */
    private fun configurarAutocompletadoNombre() {
        binding.etNombreProducto.setOnClickListener {
            if (listaNombresProductos.isNotEmpty()) {
                mostrarDialogoSeleccionarNombre()
            }
        }
    }

    /**
     * Diálogo para agregar nueva categoría
     */
    private fun mostrarDialogoNuevaCategoria() {
        val input = android.widget.EditText(this)
        input.hint = "Nombre de la categoría"

        AlertDialog.Builder(this).apply {
            setTitle("📦 Nueva Categoría")
            setMessage("Ingresa el nombre de la nueva categoría de perfil:")
            setView(input)
            setPositiveButton("Agregar") { dialog, _ ->
                val nuevaCategoria = input.text.toString().trim()
                if (nuevaCategoria.isNotEmpty()) {
                    agregarNuevaCategoria(nuevaCategoria)
                } else {
                    Toast.makeText(
                        this@RegistrarProductoActivity,
                        "❌ El nombre no puede estar vacío",
                        Toast.LENGTH_SHORT
                    ).show()
                    binding.spinnerPerfil.setSelection(1)
                }
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ ->
                binding.spinnerPerfil.setSelection(1)
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    /**
     * Agregar nueva categoría a la BD
     */
    private fun agregarNuevaCategoria(categoria: String) {
        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf("categoria" to categoria)

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/productos/categorias",
                    datos,
                    token
                )

                runOnUiThread {
                    if (response != null && response.optBoolean("success", false)) {
                        listaCategorias.add(categoria)
                        configurarSpinnerCategorias()
                        binding.spinnerPerfil.setSelection(listaCategorias.size - 1)
                        Toast.makeText(
                            this,
                            "✅ Categoría agregada",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            this,
                            "❌ Error al agregar categoría",
                            Toast.LENGTH_SHORT
                        ).show()
                        binding.spinnerPerfil.setSelection(1)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "❌ Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    binding.spinnerPerfil.setSelection(1)
                }
            }
        }
    }

    /**
     * Diálogo para seleccionar nombre existente o crear nuevo
     */
    private fun mostrarDialogoSeleccionarNombre() {
        val opciones = mutableListOf("+ Escribir nuevo nombre")
        opciones.addAll(listaNombresProductos)

        AlertDialog.Builder(this).apply {
            setTitle("📝 Seleccionar Nombre del Producto")
            setItems(opciones.toTypedArray()) { dialog, which ->
                if (which == 0) {
                    // Escribir nuevo
                    binding.etNombreProducto.setText("")
                    binding.etNombreProducto.isFocusableInTouchMode = true
                    binding.etNombreProducto.requestFocus()
                } else {
                    // Seleccionar existente
                    binding.etNombreProducto.setText(opciones[which])
                }
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    /**
     * Configurar botones de foto
     */
    private fun configurarBotonesFoto() {
        binding.btnTomarFoto.setOnClickListener {
            verificarPermisoYTomarFoto()
        }

        binding.btnSubirGaleria.setOnClickListener {
            abrirGaleria()
        }

        binding.seleccionarGaleria.setOnClickListener {
            abrirGaleria()
        }

        binding.btnQuitarFoto.setOnClickListener {
            quitarFoto()
        }
    }

    /**
     * Verificar permiso de cámara
     */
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

    /**
     * Abrir cámara
     */
    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            tomarFotoLauncher.launch(intent)
        } else {
            Toast.makeText(this, "❌ No se puede acceder a la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Abrir galería
     */
    private fun abrirGaleria() {
        seleccionarImagenLauncher.launch("image/*")
    }

    /**
     * Procesar imagen desde galería
     */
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

    /**
     * Procesar imagen desde cámara
     */
    private fun procesarImagenDesdeCamara(bitmap: Bitmap) {
        procesarYMostrarImagen(bitmap, "Cámara")
    }

    /**
     * Procesar y mostrar imagen
     */
    private fun procesarYMostrarImagen(bitmap: Bitmap, origen: String) {
        try {
            val bitmapRedimensionado = redimensionarBitmap(bitmap, 800, 800)
            fotoSeleccionada = bitmapRedimensionado
            fotoBase64 = convertirBitmapABase64(bitmapRedimensionado)

            binding.imgPreviewProducto.setImageBitmap(bitmapRedimensionado)
            binding.imgPreviewProducto.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            binding.btnQuitarFoto.visibility = View.VISIBLE

            val tamanioKB = fotoBase64!!.length / 1024
            Toast.makeText(
                this,
                "✅ Foto cargada desde $origen\nTamaño: ~${tamanioKB}KB",
                Toast.LENGTH_SHORT
            ).show()
        } catch (e: Exception) {
            Toast.makeText(this, "❌ Error al procesar imagen: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Redimensionar bitmap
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
     * Convertir Bitmap a Base64
     */
    private fun convertirBitmapABase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    /**
     * Quitar foto
     */
    private fun quitarFoto() {
        fotoSeleccionada = null
        fotoBase64 = null
        binding.imgPreviewProducto.setImageResource(R.drawable.combined_background)
        binding.btnQuitarFoto.visibility = View.GONE
        Toast.makeText(this, "📷 Foto removida", Toast.LENGTH_SHORT).show()
    }

    /**
     * Configurar botones
     */
    private fun configurarBotones() {
        binding.btnGuardar.setOnClickListener {
            registrarProducto()
        }

        binding.btnCancelar.setOnClickListener {
            finish()
        }
    }

    /**
     * Registrar producto
     */
    private fun registrarProducto() {
        // Obtener datos
        val categoria = if (binding.spinnerPerfil.selectedItemPosition > 0) {
            listaCategorias[binding.spinnerPerfil.selectedItemPosition]
        } else {
            Toast.makeText(this, "❌ Selecciona una categoría", Toast.LENGTH_SHORT).show()
            return
        }

        val nombreProducto = binding.etNombreProducto.text.toString().trim()
        val codigoPerfil = binding.etCodigoPerfil.text.toString().trim()
        val ladoA = binding.etLadoA.text.toString().trim()
        val ladoB = binding.etLadoB.text.toString().trim()
        val ladoC = binding.etLadoC.text.toString().trim()
        val ladoD = binding.etLadoD.text.toString().trim()
        val precio = binding.etPrecio.text.toString().trim()
        val stock = binding.etStock.text.toString().trim()
        val descripcion = binding.etDescripcion.text.toString().trim()

        // Validaciones
        if (nombreProducto.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el nombre del producto", Toast.LENGTH_SHORT).show()
            return
        }

        if (codigoPerfil.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el código del perfil", Toast.LENGTH_SHORT).show()
            return
        }

        if (ladoA.isEmpty() || ladoB.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa al menos los lados A y B", Toast.LENGTH_SHORT).show()
            return
        }

        if (precio.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el precio", Toast.LENGTH_SHORT).show()
            return
        }

        if (stock.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el stock", Toast.LENGTH_SHORT).show()
            return
        }

        // Mostrar confirmación
        mostrarDialogoConfirmacion(
            categoria, nombreProducto, codigoPerfil,
            ladoA, ladoB, ladoC, ladoD,
            precio, stock, descripcion
        )
    }

    /**
     * Diálogo de confirmación
     */
    private fun mostrarDialogoConfirmacion(
        categoria: String,
        nombre: String,
        codigo: String,
        ladoA: String,
        ladoB: String,
        ladoC: String,
        ladoD: String,
        precio: String,
        stock: String,
        descripcion: String
    ) {
        val medidas = buildString {
            append("$ladoA x $ladoB")
            if (ladoC.isNotEmpty()) append(" x $ladoC")
            if (ladoD.isNotEmpty()) append(" x $ladoD")
            append(" mm")
        }

        val mensaje = """
            ¿Confirmar registro del producto?
            
            📦 Categoría: $categoria
            📝 Nombre: $nombre
            🔢 Código: $codigo
            📏 Medidas: $medidas
            💰 Precio: Bs. $precio
            📊 Stock: $stock unidades
            ${if (descripcion.isNotEmpty()) "📄 Descripción: $descripcion" else ""}
            ${if (fotoBase64 != null) "📷 Con foto de producto" else "⚠️ Sin foto"}
            
            ⏳ El producto quedará PENDIENTE hasta que un Administrador o Gerente lo apruebe.
        """.trimIndent()

        AlertDialog.Builder(this).apply {
            setTitle("✅ Confirmar Registro")
            setMessage(mensaje)
            setPositiveButton("Registrar") { dialog, _ ->
                realizarRegistro(
                    categoria, nombre, codigo,
                    ladoA, ladoB, ladoC, ladoD,
                    precio, stock, descripcion
                )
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
     * Realizar registro del producto
     */
    private fun realizarRegistro(
        categoria: String,
        nombre: String,
        codigo: String,
        ladoA: String,
        ladoB: String,
        ladoC: String,
        ladoD: String,
        precio: String,
        stock: String,
        descripcion: String
    ) {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnGuardar.isEnabled = false

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val idUsuario = sharedPreferences.getInt("id_usuario", 0)

                // Construir datos
                val datos = mutableMapOf(
                    "categoria" to categoria,
                    "nombre_producto" to nombre,
                    "codigo_perfil" to codigo.uppercase(),
                    "lado_a" to ladoA,
                    "lado_b" to ladoB,
                    "lado_c" to ladoC,
                    "lado_d" to ladoD,
                    "precio" to precio,
                    "stock" to stock,
                    "descripcion" to descripcion,
                    "id_usuario_registro" to idUsuario.toString(),
                    "estado_aprobacion" to "pendiente" // IMPORTANTE: Estado pendiente
                )

                // Agregar foto si existe
                if (fotoBase64 != null) {
                    datos["foto_producto"] = fotoBase64!!
                }

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/productos/registrar",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnGuardar.isEnabled = true

                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val message = response.optString("message", "")

                        if (success) {
                            val mensajeExito = """
                                ✅ Producto registrado exitosamente
                                
                                📝 $nombre
                                🔢 Código: ${codigo.uppercase()}
                                
                                ⏳ Estado: PENDIENTE DE APROBACIÓN
                                
                                Un Administrador o Gerente debe aprobar el producto antes de que aparezca en el catálogo.
                            """.trimIndent()

                            AlertDialog.Builder(this).apply {
                                setTitle("✅ Registro Exitoso")
                                setMessage(mensajeExito)
                                setPositiveButton("Aceptar") { dialog, _ ->
                                    limpiarCampos()
                                    dialog.dismiss()
                                    finish()
                                }
                                setCancelable(false)
                                create()
                                show()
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
                    binding.btnGuardar.isEnabled = true
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Limpiar campos
     */
    private fun limpiarCampos() {
        binding.spinnerPerfil.setSelection(0)
        binding.etNombreProducto.text?.clear()
        binding.etCodigoPerfil.text?.clear()
        binding.etLadoA.text?.clear()
        binding.etLadoB.text?.clear()
        binding.etLadoC.text?.clear()
        binding.etLadoD.text?.clear()
        binding.etPrecio.text?.clear()
        binding.etStock.text?.clear()
        binding.etDescripcion.text?.clear()
        quitarFoto()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}