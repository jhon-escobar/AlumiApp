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
import com.armin.alumiapp.databinding.ActivityEditarProductoBinding
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import java.util.concurrent.Executors

class EditarProductoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditarProductoBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""
    private var idProducto: Int = 0
    private var estadoAprobacionOriginal: String = ""
    private var precioOriginal: Double = 0.0

    // Variables para foto
    private var fotoSeleccionada: Bitmap? = null
    private var fotoBase64: String? = null
    private var fotoOriginal: String? = null
    private var cambioFoto: Boolean = false

    // Listas dinámicas
    private var listaCategorias = mutableListOf<String>()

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

        binding = ActivityEditarProductoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar permiso para editar productos
        if (!Permisos.puedeEditarProductos(miRol)) {
            Toast.makeText(
                this,
                "❌ No tienes permiso para editar productos",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        cargarDatosProducto()
        cargarCategorias()
        configurarBotonesFoto()
        configurarBotones()
    }

    private fun cargarDatosProducto() {
        // Obtener datos del intent
        idProducto = intent.getIntExtra("id_producto", 0)
        val categoria = intent.getStringExtra("categoria") ?: ""
        val nombreProducto = intent.getStringExtra("nombre_producto") ?: ""
        val codigoPerfil = intent.getStringExtra("codigo_perfil") ?: ""
        val ladoA = intent.getStringExtra("lado_a") ?: ""
        val ladoB = intent.getStringExtra("lado_b") ?: ""
        val ladoC = intent.getStringExtra("lado_c") ?: ""
        val ladoD = intent.getStringExtra("lado_d") ?: ""
        val precio = intent.getDoubleExtra("precio", 0.0)
        val stock = intent.getIntExtra("stock", 0)
        val descripcion = intent.getStringExtra("descripcion") ?: ""
        fotoOriginal = intent.getStringExtra("foto_producto")
        estadoAprobacionOriginal = intent.getStringExtra("estado_aprobacion") ?: "pendiente"

        // Guardar precio original para comparar
        precioOriginal = precio

        // Cargar datos en los campos
        binding.etNombreProducto.setText(nombreProducto)
        binding.etCodigoPerfil.setText(codigoPerfil)
        binding.etLadoA.setText(ladoA)
        binding.etLadoB.setText(ladoB)
        binding.etLadoC.setText(ladoC)
        binding.etLadoD.setText(ladoD)
        binding.etPrecio.setText(precio.toString())
        binding.etStock.setText(stock.toString())
        binding.etDescripcion.setText(descripcion)

        // Cargar foto si existe URL o Base64
        if (!fotoOriginal.isNullOrEmpty()) {
            if (fotoOriginal!!.startsWith("http", true)) {
                cargarImagenDesdeURL(fotoOriginal!!, binding.imgPreviewProducto)
            } else {
                try {
                    val imageBytes = Base64.decode(fotoOriginal, Base64.DEFAULT)
                    val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                    binding.imgPreviewProducto.setImageBitmap(bitmap)
                    binding.btnQuitarFoto.visibility = View.VISIBLE
                } catch (e: Exception) {
                    binding.imgPreviewProducto.setImageResource(R.drawable.combined_background)
                }
            }
        } else {
            binding.imgPreviewProducto.setImageResource(R.drawable.combined_background)
        }
    }

    //  carga imagen desde una URL
    private fun cargarImagenDesdeURL(url: String, imageView: android.widget.ImageView) {
        imageView.setImageResource(R.drawable.combined_background)
        imageView.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE

        Executors.newSingleThreadExecutor().execute {
            try {
                val imageUrl = URL(url)
                val connection = imageUrl.openConnection()
                connection.connectTimeout = 5000
                connection.readTimeout = 5000
                connection.connect()

                val inputStream = connection.getInputStream()
                val bitmap = BitmapFactory.decodeStream(inputStream)
                inputStream.close()

                runOnUiThread {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap)
                        imageView.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                        binding.btnQuitarFoto.visibility = View.VISIBLE
                    } else {
                        imageView.setImageResource(R.drawable.combined_background)
                        imageView.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    imageView.setImageResource(R.drawable.combined_background)
                    imageView.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                }
            }
        }
    }

    private fun cargarCategorias() {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/categorias",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val json = JSONObject(response)
                            val categoriasArray = json.optJSONArray("categorias") ?: JSONArray()

                            listaCategorias.clear()
                            listaCategorias.add("+ Agregar nueva categoría")

                            for (i in 0 until categoriasArray.length()) {
                                val categoria = categoriasArray.getString(i)
                                if (categoria.isNotEmpty()) {
                                    listaCategorias.add(categoria)
                                }
                            }

                            configurarSpinnerCategorias()

                            // Seleccionar la categoría actual
                            val categoriaActual = intent.getStringExtra("categoria") ?: ""
                            val posicion = listaCategorias.indexOf(categoriaActual)
                            if (posicion > 0) {
                                binding.spinnerPerfil.setSelection(posicion)
                            }
                        } catch (e: Exception) {
                            Toast.makeText(
                                this,
                                "⚠️ Error al cargar categorías",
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
                        "❌ Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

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
                    mostrarDialogoNuevaCategoria()
                }
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
        }
    }

    private fun mostrarDialogoNuevaCategoria() {
        val input = android.widget.EditText(this)
        input.hint = "Nombre de la categoría"

        AlertDialog.Builder(this).apply {
            setTitle("📦 Nueva Categoría")
            setMessage("Ingresa el nombre de la nueva categoría:")
            setView(input)
            setPositiveButton("Agregar") { dialog, _ ->
                val nuevaCategoria = input.text.toString().trim()
                if (nuevaCategoria.isNotEmpty()) {
                    agregarNuevaCategoria(nuevaCategoria)
                } else {
                    Toast.makeText(
                        this@EditarProductoActivity,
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
                        Toast.makeText(this, "✅ Categoría agregada", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "❌ Error al agregar categoría", Toast.LENGTH_SHORT).show()
                        binding.spinnerPerfil.setSelection(1)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    binding.spinnerPerfil.setSelection(1)
                }
            }
        }
    }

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
            val bitmapRedimensionado = redimensionarBitmap(bitmap, 800, 800)
            fotoSeleccionada = bitmapRedimensionado
            fotoBase64 = convertirBitmapABase64(bitmapRedimensionado)
            cambioFoto = true

            binding.imgPreviewProducto.setImageBitmap(bitmapRedimensionado)
            binding.imgPreviewProducto.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            binding.btnQuitarFoto.visibility = View.VISIBLE

            Toast.makeText(this, "✅ Foto actualizada desde $origen", Toast.LENGTH_SHORT).show()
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
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        val bytes = outputStream.toByteArray()
        return Base64.encodeToString(bytes, Base64.DEFAULT)
    }

    private fun quitarFoto() {
        fotoSeleccionada = null
        fotoBase64 = null
        cambioFoto = true
        binding.imgPreviewProducto.setImageResource(R.drawable.combined_background)
        binding.btnQuitarFoto.visibility = View.GONE
        Toast.makeText(this, "📷 Foto removida", Toast.LENGTH_SHORT).show()
    }

    private fun configurarBotones() {
        binding.btnGuardar.setOnClickListener {
            guardarCambios()
        }

        binding.btnCancelar.setOnClickListener {
            finish()
        }
    }

    private fun guardarCambios() {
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
        val precioTexto = binding.etPrecio.text.toString().trim()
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

        if (precioTexto.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el precio", Toast.LENGTH_SHORT).show()
            return
        }

        if (stock.isEmpty()) {
            Toast.makeText(this, "❌ Ingresa el stock", Toast.LENGTH_SHORT).show()
            return
        }

        val precioNuevo = precioTexto.toDoubleOrNull() ?: 0.0

        // Verificar si hubo cambios importantes
        val cambioPrecio = precioNuevo != precioOriginal
        val esEncargadoAlmacen = miRol == Permisos.ENCARGADO_ALMACEN
        val productoAprobado = estadoAprobacionOriginal.lowercase() == "aprobado"

        // Mostrar advertencia si es Encargado y cambia precio de producto aprobado
        if (esEncargadoAlmacen && cambioPrecio && productoAprobado) {
            mostrarDialogoAdvertenciaAprobacion(
                categoria, nombreProducto, codigoPerfil,
                ladoA, ladoB, ladoC, ladoD,
                precioTexto, stock, descripcion
            )
        } else {
            mostrarDialogoConfirmacion(
                categoria, nombreProducto, codigoPerfil,
                ladoA, ladoB, ladoC, ladoD,
                precioTexto, stock, descripcion
            )
        }
    }

    private fun mostrarDialogoAdvertenciaAprobacion(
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
        val mensaje = """
            ⚠️ ADVERTENCIA IMPORTANTE
            
            Como Encargado de Almacén, estás editando un producto APROBADO y cambiando su precio.
            
            💰 Precio anterior: Bs. $precioOriginal
            💰 Precio nuevo: Bs. $precio
            
            ⏳ El producto volverá a estado PENDIENTE y necesitará nueva aprobación de un Administrador o Gerente.
            
            ¿Deseas continuar?
        """.trimIndent()

        AlertDialog.Builder(this).apply {
            setTitle("⚠️ Cambio Requiere Aprobación")
            setMessage(mensaje)
            setPositiveButton("Sí, Continuar") { dialog, _ ->
                solicitarComentarioEdicion(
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
            ¿Confirmar cambios en el producto?
            
            📦 Categoría: $categoria
            📝 Nombre: $nombre
            🔢 Código: $codigo
            📏 Medidas: $medidas
            💰 Precio: Bs. $precio
            📊 Stock: $stock unidades
            ${if (descripcion.isNotEmpty()) "📄 Descripción: $descripcion" else ""}
            ${if (cambioFoto) "📷 Foto actualizada" else ""}
        """.trimIndent()

        AlertDialog.Builder(this).apply {
            setTitle("✅ Confirmar Edición")
            setMessage(mensaje)
            setPositiveButton("Guardar") { dialog, _ ->
                solicitarComentarioEdicion(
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

    private fun solicitarComentarioEdicion(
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
        val input = android.widget.EditText(this)
        input.hint = "Comentario de los cambios realizados (opcional)"
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.minLines = 3

        AlertDialog.Builder(this).apply {
            setTitle("📝 Comentario de Edición")
            setMessage("Puedes agregar un comentario explicando los cambios realizados:")
            setView(input)
            setPositiveButton("Guardar") { dialog, _ ->
                val comentario = input.text.toString().trim()
                realizarEdicion(
                    categoria, nombre, codigo,
                    ladoA, ladoB, ladoC, ladoD,
                    precio, stock, descripcion, comentario
                )
                dialog.dismiss()
            }
            setNegativeButton("Sin Comentario") { dialog, _ ->
                realizarEdicion(
                    categoria, nombre, codigo,
                    ladoA, ladoB, ladoC, ladoD,
                    precio, stock, descripcion, ""
                )
                dialog.dismiss()
            }
            create()
            show()
        }
    }

    private fun realizarEdicion(
        categoria: String,
        nombre: String,
        codigo: String,
        ladoA: String,
        ladoB: String,
        ladoC: String,
        ladoD: String,
        precio: String,
        stock: String,
        descripcion: String,
        comentario: String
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
                    "id_usuario_edicion" to idUsuario.toString()
                )

                // Agregar comentario si existe
                if (comentario.isNotEmpty()) {
                    datos["comentario_edicion"] = comentario
                }

                // Agregar foto si cambió
                if (cambioFoto) {
                    if (fotoBase64 != null) {
                        datos["foto_producto"] = fotoBase64!!
                    } else {
                        datos["foto_producto"] = "" // Quitar foto
                    }
                }

                // Determinar nuevo estado si es necesario
                val precioNuevo = precio.toDoubleOrNull() ?: 0.0
                val cambioPrecio = precioNuevo != precioOriginal
                val esEncargadoAlmacen = miRol == Permisos.ENCARGADO_ALMACEN
                val productoAprobado = estadoAprobacionOriginal.lowercase() == "aprobado"

                if (esEncargadoAlmacen && cambioPrecio && productoAprobado) {
                    datos["estado_aprobacion"] = "pendiente"
                }

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/productos/editar/$idProducto",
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
                            val mensajeExito = if (esEncargadoAlmacen && cambioPrecio && productoAprobado) {
                                """
                                    ✅ Producto editado exitosamente
                                    
                                    ⏳ Estado: PENDIENTE DE APROBACIÓN
                                    
                                    El producto requiere nueva aprobación debido a que se modificó el precio.
                                """.trimIndent()
                            } else {
                                "✅ Producto editado exitosamente"
                            }

                            AlertDialog.Builder(this).apply {
                                setTitle("✅ Edición Exitosa")
                                setMessage(mensajeExito)
                                setPositiveButton("Aceptar") { dialog, _ ->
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
                    Toast.makeText(
                        this,
                        "❌ Error al editar producto: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}
