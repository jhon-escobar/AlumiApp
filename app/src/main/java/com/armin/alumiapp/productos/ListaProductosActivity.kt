package com.armin.alumiapp.productos

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityListaProductosBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ListaProductosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListaProductosBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var productosAdapter: ProductosAdapter

    private var miRol: String = ""
    private var listaProductosCompleta = mutableListOf<Producto>()
    private var listaProductosFiltrada = mutableListOf<Producto>()
    private var filtroActual = "todos" // todos, aprobados, pendientes, rechazados

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityListaProductosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso
        if (!Permisos.puedeVerListaProductos(miRol)) {
            Toast.makeText(this, "❌ No tienes acceso a esta sección", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarRecyclerView()
        configurarBuscador()
        configurarFiltros()
        configurarBotones()
        cargarProductos()
    }

    private fun configurarRecyclerView() {
        productosAdapter = ProductosAdapter(
            listaProductosFiltrada,
            miRol,
            onVerDetallesClick = { producto -> mostrarDetallesProducto(producto) },
            onEditarClick = { producto -> editarProducto(producto) },
            onAprobarClick = { producto -> aprobarProducto(producto) },
            onRechazarClick = { producto -> rechazarProducto(producto) },
            onEliminarClick = { producto -> eliminarProducto(producto) }
        )

        binding.recyclerProductos.apply {
            layoutManager = LinearLayoutManager(this@ListaProductosActivity)
            adapter = productosAdapter
        }
    }

    private fun configurarBuscador() {
        binding.etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filtrarProductos(s.toString())
            }
        })
    }

    private fun configurarFiltros() {
        // Botón Todos
        binding.btnFiltroTodos.setOnClickListener {
            aplicarFiltro("todos")
            actualizarEstadoBotonesFiltro("todos")
        }

        // Botón Aprobados
        binding.btnFiltroAprobados.setOnClickListener {
            aplicarFiltro("aprobado")
            actualizarEstadoBotonesFiltro("aprobado")
        }

        // Botón Pendientes
        binding.btnFiltroPendientes.setOnClickListener {
            aplicarFiltro("pendiente")
            actualizarEstadoBotonesFiltro("pendiente")
        }

        // Botón Rechazados
        binding.btnFiltroRechazados.setOnClickListener {
            aplicarFiltro("rechazado")
            actualizarEstadoBotonesFiltro("rechazado")
        }
    }

    private fun actualizarEstadoBotonesFiltro(filtroSeleccionado: String) {
        // Resetear todos los botones
        binding.btnFiltroTodos.backgroundTintList =
            getColorStateList(android.R.color.transparent)
        binding.btnFiltroAprobados.backgroundTintList =
            getColorStateList(android.R.color.transparent)
        binding.btnFiltroPendientes.backgroundTintList =
            getColorStateList(android.R.color.transparent)
        binding.btnFiltroRechazados.backgroundTintList =
            getColorStateList(android.R.color.transparent)

        // Aplicar color al botón seleccionado
        when (filtroSeleccionado) {
            "todos" -> binding.btnFiltroTodos.backgroundTintList =
                getColorStateList(R.color.purple)
            "aprobado" -> binding.btnFiltroAprobados.backgroundTintList =
                getColorStateList(R.color.purple)
            "pendiente" -> binding.btnFiltroPendientes.backgroundTintList =
                getColorStateList(R.color.purple)
            "rechazado" -> binding.btnFiltroRechazados.backgroundTintList =
                getColorStateList(R.color.purple)
        }
    }

    private fun aplicarFiltro(filtro: String) {
        filtroActual = filtro
        listaProductosFiltrada.clear()

        when (filtro) {
            "todos" -> listaProductosFiltrada.addAll(listaProductosCompleta)
            else -> listaProductosFiltrada.addAll(
                listaProductosCompleta.filter { it.estadoAprobacion.lowercase() == filtro }
            )
        }

        productosAdapter.notifyDataSetChanged()
        actualizarContador()
        mostrarOcultarVistas()
    }

    private fun filtrarProductos(query: String) {
        listaProductosFiltrada.clear()

        if (query.isEmpty()) {
            aplicarFiltro(filtroActual)
            return
        }

        val queryLower = query.lowercase()
        val productosFiltradosPorEstado = if (filtroActual == "todos") {
            listaProductosCompleta
        } else {
            listaProductosCompleta.filter { it.estadoAprobacion.lowercase() == filtroActual }
        }

        listaProductosFiltrada.addAll(
            productosFiltradosPorEstado.filter {
                it.nombreProducto.lowercase().contains(queryLower) ||
                        it.codigoPerfil.lowercase().contains(queryLower) ||
                        it.categoria.lowercase().contains(queryLower)
            }
        )

        productosAdapter.notifyDataSetChanged()
        actualizarContador()
        mostrarOcultarVistas()
    }

    private fun configurarBotones() {
        binding.btnRecargar.setOnClickListener {
            cargarProductos()
        }

        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    private fun cargarProductos() {
        binding.progressBar.visibility = View.VISIBLE
        binding.recyclerProductos.visibility = View.GONE
        binding.tvNoProductos.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/listar",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()
                                listaProductosCompleta.clear()

                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)

                                    listaProductosCompleta.add(
                                        Producto(
                                            idProducto = prod.optInt("id_producto", 0),
                                            categoria = prod.optString("categoria", ""),
                                            nombreProducto = prod.optString("nombre_producto", ""),
                                            codigoPerfil = prod.optString("codigo_perfil", ""),
                                            ladoA = prod.optString("lado_a", ""),
                                            ladoB = prod.optString("lado_b", ""),
                                            ladoC = prod.optString("lado_c", ""),
                                            ladoD = prod.optString("lado_d", ""),
                                            precio = prod.optDouble("precio", 0.0),
                                            stock = prod.optInt("stock", 0),
                                            descripcion = prod.optString("descripcion", ""),
                                            fotoProducto = prod.optString("foto_producto", null),
                                            estadoAprobacion = prod.optString("estado_aprobacion", "pendiente"),
                                            motivoRechazo = prod.optString("motivo_rechazo", null),
                                            idUsuarioRegistro = prod.optInt("id_usuario_registro", 0),
                                            nombreUsuarioRegistro = prod.optString("nombre_usuario_registro", ""),
                                            fechaRegistro = prod.optString("fecha_registro", ""),
                                            comentarioEdicion = prod.optString("comentario_edicion", null)
                                        )
                                    )
                                }

                                aplicarFiltro(filtroActual)
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "❌ Error al procesar datos", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "❌ Error de conexión", Toast.LENGTH_SHORT).show()
                    }

                    mostrarOcultarVistas()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun mostrarOcultarVistas() {
        if (listaProductosFiltrada.isEmpty()) {
            binding.recyclerProductos.visibility = View.GONE
            binding.tvNoProductos.visibility = View.VISIBLE
            binding.tvNoProductos.text = when (filtroActual) {
                "aprobado" -> "✅ No hay productos aprobados"
                "pendiente" -> "⏳ No hay productos pendientes"
                "rechazado" -> "❌ No hay productos rechazados"
                else -> "📦 No hay productos registrados"
            }
        } else {
            binding.recyclerProductos.visibility = View.VISIBLE
            binding.tvNoProductos.visibility = View.GONE
        }
        actualizarContador()
    }

    private fun actualizarContador() {
        val total = listaProductosCompleta.size
        val mostrados = listaProductosFiltrada.size
        binding.tvContador.text = "Mostrando $mostrados de $total productos"
    }

    private fun mostrarDetallesProducto(producto: Producto) {
        val medidas = buildString {
            append("${producto.ladoA} × ${producto.ladoB}")
            if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
            if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
            append(" mm")
        }

        val estadoEmoji = when (producto.estadoAprobacion.lowercase()) {
            "aprobado" -> "✅"
            "pendiente" -> "⏳"
            "rechazado" -> "❌"
            else -> "❓"
        }

        val mensaje = buildString {
            append("📦 DETALLES DEL PRODUCTO\n\n")
            append("📝 Nombre: ${producto.nombreProducto}\n")
            append("🔢 Código: ${producto.codigoPerfil}\n")
            append("📂 Categoría: ${producto.categoria}\n")
            append("📏 Medidas: $medidas\n")
            append("💰 Precio: Bs. ${producto.precio}\n")
            append("📊 Stock: ${producto.stock} unidades\n")

            if (producto.descripcion.isNotEmpty()) {
                append("📄 Descripción: ${producto.descripcion}\n")
            }

            append("\n$estadoEmoji Estado: ${producto.estadoAprobacion.uppercase()}\n")

            if (producto.estadoAprobacion.lowercase() == "rechazado" &&
                !producto.motivoRechazo.isNullOrEmpty()) {
                append("⚠️ Motivo rechazo: ${producto.motivoRechazo}\n")
            }

            if (!producto.comentarioEdicion.isNullOrEmpty()) {
                append("\n📝 Comentario de edición:\n${producto.comentarioEdicion}\n")
            }

            append("\n👤 Registrado por: ${producto.nombreUsuarioRegistro}\n")
            append("📅 Fecha: ${producto.fechaRegistro}")
        }

        AlertDialog.Builder(this).apply {
            setTitle("📦 Detalles del Producto")
            setMessage(mensaje)
            setPositiveButton("Aceptar") { dialog, _ -> dialog.dismiss() }

            // Mostrar botón de editar solo si tiene permisos
            if (Permisos.puedeEditarProductos(miRol)) {
                setNeutralButton("✏️ Editar") { dialog, _ ->
                    editarProducto(producto)
                    dialog.dismiss()
                }
            }

            create()
            show()
        }
    }

    private fun editarProducto(producto: Producto) {
        if (!Permisos.puedeEditarProductos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para editar productos", Toast.LENGTH_SHORT).show()
            return
        }

        val intent = Intent(this, EditarProductoActivity::class.java).apply {
            putExtra("id_producto", producto.idProducto)
            putExtra("categoria", producto.categoria)
            putExtra("nombre_producto", producto.nombreProducto)
            putExtra("codigo_perfil", producto.codigoPerfil)
            putExtra("lado_a", producto.ladoA)
            putExtra("lado_b", producto.ladoB)
            putExtra("lado_c", producto.ladoC)
            putExtra("lado_d", producto.ladoD)
            putExtra("precio", producto.precio)
            putExtra("stock", producto.stock)
            putExtra("descripcion", producto.descripcion)
            putExtra("foto_producto", producto.fotoProducto)
            putExtra("estado_aprobacion", producto.estadoAprobacion)
        }
        startActivity(intent)
    }

    private fun aprobarProducto(producto: Producto) {
        if (!Permisos.puedeAprobarProductos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para aprobar productos", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this).apply {
            setTitle("✅ Aprobar Producto")
            setMessage("¿Confirmar la aprobación del producto?\n\n📝 ${producto.nombreProducto}\n🔢 ${producto.codigoPerfil}\n\nEste producto estará disponible en el catálogo.")
            setPositiveButton("Aprobar") { dialog, _ ->
                realizarAprobacion(producto.idProducto)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarAprobacion(idProducto: Int) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf(
                    "id_producto" to idProducto.toString(),
                    "accion" to "aprobar"
                )

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/productos/aprobar-rechazar",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "✅ Producto aprobado exitosamente", Toast.LENGTH_SHORT).show()
                        cargarProductos()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun rechazarProducto(producto: Producto) {
        if (!Permisos.puedeAprobarProductos(miRol)) {
            Toast.makeText(this, "❌ No tienes permiso para rechazar productos", Toast.LENGTH_SHORT).show()
            return
        }

        val input = android.widget.EditText(this)
        input.hint = "Motivo del rechazo"
        input.inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.minLines = 3

        AlertDialog.Builder(this).apply {
            setTitle("❌ Rechazar Producto")
            setMessage("Producto: ${producto.nombreProducto}\n\nIndica el motivo del rechazo:")
            setView(input)
            setPositiveButton("Rechazar") { dialog, _ ->
                val motivo = input.text.toString().trim()
                if (motivo.isNotEmpty()) {
                    realizarRechazo(producto.idProducto, motivo)
                } else {
                    Toast.makeText(this@ListaProductosActivity, "⚠️ Debes indicar un motivo", Toast.LENGTH_SHORT).show()
                }
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarRechazo(idProducto: Int, motivo: String) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val datos = mapOf(
                    "id_producto" to idProducto.toString(),
                    "accion" to "rechazar",
                    "motivo_rechazo" to motivo
                )

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/productos/aprobar-rechazar",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "❌ Producto rechazado", Toast.LENGTH_SHORT).show()
                        cargarProductos()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun eliminarProducto(producto: Producto) {
        if (!Permisos.puedeEliminarProductos(miRol)) {
            Toast.makeText(this, "❌ Solo el Administrador puede eliminar productos", Toast.LENGTH_LONG).show()
            return
        }

        AlertDialog.Builder(this).apply {
            setTitle("⚠️ ELIMINAR PRODUCTO")
            setMessage("¿Estás SEGURO de eliminar este producto?\n\n📝 ${producto.nombreProducto}\n🔢 ${producto.codigoPerfil}\n\n⚠️ Esta acción NO se puede deshacer.")
            setPositiveButton("Eliminar") { dialog, _ ->
                realizarEliminacion(producto.idProducto)
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarEliminacion(idProducto: Int) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionDELETEConToken(
                    "/api/productos/eliminar/$idProducto",
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "🗑️ Producto eliminado", Toast.LENGTH_SHORT).show()
                        cargarProductos()
                    } else {
                        val message = response?.optString("message", "Error desconocido") ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        cargarProductos()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}

// Data class para Producto
data class Producto(
    val idProducto: Int,
    val categoria: String,
    val nombreProducto: String,
    val codigoPerfil: String,
    val ladoA: String,
    val ladoB: String,
    val ladoC: String,
    val ladoD: String,
    val precio: Double,
    val stock: Int,
    val descripcion: String,
    val fotoProducto: String?,
    val estadoAprobacion: String,
    val motivoRechazo: String?,
    val idUsuarioRegistro: Int,
    val nombreUsuarioRegistro: String,
    val fechaRegistro: String,
    val comentarioEdicion: String?
)