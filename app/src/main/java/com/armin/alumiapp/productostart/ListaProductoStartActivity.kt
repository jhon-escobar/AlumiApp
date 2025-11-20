package com.armin.alumiapp.productostart

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.databinding.ActivityListaProductoStartBinding
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import androidx.recyclerview.widget.RecyclerView

class ListaProductoStartActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListaProductoStartBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var productosAdapter: ProductoStartAdapter

    private var listaProductosCompleta = mutableListOf<ProductoStart>()
    private var listaProductosFiltrada = mutableListOf<ProductoStart>()
    private var filtroActual = "todos"
    private var categoriaSeleccionada = ""
    private var listaCategorias = mutableListOf<String>()

    // Usuario logueado
    private var usuarioLogueado = false
    private var idUsuario = 0
    private var tipoCliente = ""
    private var descuentoPorcentaje = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityListaProductoStartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)

        // Verificar usuario logueado
        val token = sharedPreferences.getString("token", "") ?: ""
        usuarioLogueado = token.isNotEmpty()
        idUsuario = sharedPreferences.getInt("id_usuario", 0)
        tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""

        // Calcular descuento según tipo de cliente
        descuentoPorcentaje = when (tipoCliente) {
            "mayorista" -> 15.0
            "minorista" -> 5.0
            else -> 0.0
        }

        configurarRecyclerView()
        configurarBuscador()
        configurarFiltros()
        configurarBotones()
        cargarProductos()
    }

    private fun configurarRecyclerView() {
        productosAdapter = ProductoStartAdapter(
            listaProductosFiltrada,
            usuarioLogueado,
            descuentoPorcentaje, // ✅ PARÁMETRO AGREGADO
            onVerMasClick = { producto -> mostrarDetallesProducto(producto) },
            onAgregarCarritoClick = { producto -> agregarAlCarrito(producto) }
        )

        binding.recyclerProductos.apply {
            layoutManager = GridLayoutManager(this@ListaProductoStartActivity, 2)
            adapter = productosAdapter

            addItemDecoration(object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: android.graphics.Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    outRect.set(2, 2, 2, 2) // Espaciado de 2dp
                }
            })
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
        binding.btnFiltroTodos.setOnClickListener {
            aplicarFiltro("todos")
            actualizarEstadoBotonesFiltro("todos")
        }

        binding.btnFiltroCategoria.setOnClickListener {
            mostrarDialogoCategorias()
        }
    }

    private fun mostrarDialogoCategorias() {
        if (listaCategorias.isEmpty()) {
            Toast.makeText(this, "⚠️ No hay categorías disponibles", Toast.LENGTH_SHORT).show()
            return
        }

        val opciones = listaCategorias.toTypedArray()

        AlertDialog.Builder(this).apply {
            setTitle("🏷️ Seleccionar Categoría")
            setItems(opciones) { dialog, which ->
                categoriaSeleccionada = listaCategorias[which]
                aplicarFiltro("categoria")
                actualizarEstadoBotonesFiltro("categoria")
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun actualizarEstadoBotonesFiltro(filtroSeleccionado: String) {
        binding.btnFiltroTodos.backgroundTintList =
            getColorStateList(android.R.color.transparent)
        binding.btnFiltroCategoria.backgroundTintList =
            getColorStateList(android.R.color.transparent)

        when (filtroSeleccionado) {
            "todos" -> binding.btnFiltroTodos.backgroundTintList =
                getColorStateList(com.armin.alumiapp.R.color.purple)
            "categoria" -> {
                binding.btnFiltroCategoria.backgroundTintList =
                    getColorStateList(com.armin.alumiapp.R.color.purple)
                binding.btnFiltroCategoria.text = "🏷️ $categoriaSeleccionada"
            }
        }
    }

    private fun aplicarFiltro(filtro: String) {
        filtroActual = filtro
        listaProductosFiltrada.clear()

        when (filtro) {
            "todos" -> {
                listaProductosFiltrada.addAll(listaProductosCompleta)
                binding.btnFiltroCategoria.text = "🏷️ CATEGORÍA"
            }
            "categoria" -> {
                listaProductosFiltrada.addAll(
                    listaProductosCompleta.filter {
                        it.categoria.equals(categoriaSeleccionada, ignoreCase = true)
                    }
                )
            }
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
        val productosFiltradosPorCategoria = if (filtroActual == "todos") {
            listaProductosCompleta
        } else {
            listaProductosCompleta.filter {
                it.categoria.equals(categoriaSeleccionada, ignoreCase = true)
            }
        }

        listaProductosFiltrada.addAll(
            productosFiltradosPorCategoria.filter {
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
                // Cargar solo productos APROBADOS (endpoint público)
                val response = ApiHelper.realizarPeticionGET("/api/productos/aprobados")

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()
                                listaProductosCompleta.clear()
                                listaCategorias.clear()

                                val categoriasSet = mutableSetOf<String>()

                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)

                                    val categoria = prod.optString("categoria", "")
                                    if (categoria.isNotEmpty()) {
                                        categoriasSet.add(categoria)
                                    }

                                    val precioOriginal = prod.optDouble("precio", 0.0)

                                    // Calcular precio con descuento
                                    val precioConDescuento = if (usuarioLogueado && descuentoPorcentaje > 0) {
                                        precioOriginal - (precioOriginal * descuentoPorcentaje / 100)
                                    } else {
                                        precioOriginal
                                    }

                                    listaProductosCompleta.add(
                                        ProductoStart(
                                            idProducto = prod.optInt("id_producto", 0),
                                            categoria = categoria,
                                            nombreProducto = prod.optString("nombre_producto", ""),
                                            codigoPerfil = prod.optString("codigo_perfil", ""),
                                            ladoA = prod.optString("lado_a", ""),
                                            ladoB = prod.optString("lado_b", ""),
                                            ladoC = prod.optString("lado_c", ""),
                                            ladoD = prod.optString("lado_d", ""),
                                            precioOriginal = precioOriginal,
                                            precioConDescuento = precioConDescuento,
                                            descuento = descuentoPorcentaje.toInt(),
                                            stock = prod.optInt("stock", 0),
                                            descripcion = prod.optString("descripcion", ""),
                                            fotoProducto = prod.optString("foto_producto", null)
                                        )
                                    )
                                }

                                listaCategorias.addAll(categoriasSet.sorted())
                                aplicarFiltro(filtroActual)

                                android.util.Log.d("ListaProductoStart",
                                    "✅ Productos cargados: ${listaProductosCompleta.size}")
                            } else {
                                val message = jsonResponse.optString("message", "Error desconocido")
                                Toast.makeText(this, "⚠️ $message", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this, "❌ Error al procesar datos", Toast.LENGTH_SHORT).show()
                            android.util.Log.e("ListaProductoStart", "Error: ${e.message}", e)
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
                    android.util.Log.e("ListaProductoStart", "Excepción: ${e.message}", e)
                }
            }
        }
    }

    private fun mostrarOcultarVistas() {
        if (listaProductosFiltrada.isEmpty()) {
            binding.recyclerProductos.visibility = View.GONE
            binding.tvNoProductos.visibility = View.VISIBLE
            binding.tvNoProductos.text = when (filtroActual) {
                "categoria" -> "🏷️ No hay productos en esta categoría"
                else -> "📦 No hay productos disponibles"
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

    private fun mostrarDetallesProducto(producto: ProductoStart) {
        val medidas = buildString {
            append("${producto.ladoA} × ${producto.ladoB}")
            if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
            if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
            append(" mm")
        }

        val precioTexto = if (usuarioLogueado && producto.descuento > 0) {
            "💰 Precio original: Bs. ${String.format("%.2f", producto.precioOriginal)}\n" +
                    "🎉 Con descuento (${producto.descuento}%): Bs. ${String.format("%.2f", producto.precioConDescuento)}"
        } else {
            "💰 Precio: Bs. ${String.format("%.2f", producto.precioOriginal)}"
        }

        val mensaje = buildString {
            append("📦 DETALLES DEL PRODUCTO\n\n")
            append("📝 Nombre: ${producto.nombreProducto}\n")
            append("🔢 Código: ${producto.codigoPerfil}\n")
            append("📂 Categoría: ${producto.categoria}\n")
            append("📏 Medidas: $medidas\n")
            append("$precioTexto\n")
            append("📊 Stock: ${producto.stock} unidades\n")

            if (producto.descripcion.isNotEmpty()) {
                append("\n📄 Descripción:\n${producto.descripcion}")
            }

            if (usuarioLogueado && producto.descuento > 0) {
                append("\n\n✨ ¡Descuento especial para usuarios registrados!")
            }
        }

        AlertDialog.Builder(this).apply {
            setTitle("📦 ${producto.nombreProducto}")
            setMessage(mensaje)
            setPositiveButton("Cerrar") { dialog, _ -> dialog.dismiss() }

            if (usuarioLogueado) {
                setNeutralButton("🛒 Agregar al Carrito") { dialog, _ ->
                    agregarAlCarrito(producto)
                    dialog.dismiss()
                }
            }

            create()
            show()
        }
    }

    private fun agregarAlCarrito(producto: ProductoStart) {
        if (!usuarioLogueado) {
            AlertDialog.Builder(this).apply {
                setTitle("🔒 Iniciar Sesión")
                setMessage("Debes iniciar sesión para agregar productos al carrito.\n\n¿Deseas ir a la pantalla de inicio de sesión?")
                setPositiveButton("Sí") { dialog, _ ->
                    val intent = Intent(this@ListaProductoStartActivity,
                        Class.forName("com.armin.alumiapp.app.LoginActivity"))
                    startActivity(intent)
                    dialog.dismiss()
                }
                setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
                create()
                show()
            }
            return
        }

        // Mostrar diálogo de cantidad
        val input = android.widget.EditText(this)
        input.hint = "Cantidad"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.setText("1")

        AlertDialog.Builder(this).apply {
            setTitle("🛒 Agregar al Carrito")
            setMessage("${producto.nombreProducto}\nPrecio: Bs. ${String.format("%.2f", producto.precioConDescuento)}\n\nIngresa la cantidad:")
            setView(input)
            setPositiveButton("Agregar") { dialog, _ ->
                val cantidad = input.text.toString().toIntOrNull() ?: 1
                if (cantidad > 0 && cantidad <= producto.stock) {
                    realizarAgregarCarrito(producto, cantidad)
                } else if (cantidad > producto.stock) {
                    Toast.makeText(
                        this@ListaProductoStartActivity,
                        "⚠️ Stock insuficiente (disponible: ${producto.stock})",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this@ListaProductoStartActivity,
                        "⚠️ Cantidad inválida",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun realizarAgregarCarrito(producto: ProductoStart, cantidad: Int) {
        binding.progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                // ✅ CORRECCIÓN: Solo enviar id_producto y cantidad
                // NO enviar precio_unitario ni id_usuario (el backend lo obtiene del token)
                val datos = mapOf(
                    "id_producto" to producto.idProducto.toString(),
                    "cantidad" to cantidad.toString()
                )

                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/carrito/agregar",
                    datos,
                    token
                )

                runOnUiThread {
                    binding.progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        val mensaje = response.optString("message", "Producto agregado al carrito")
                        Toast.makeText(
                            this,
                            "✅ $mensaje ($cantidad unidad${if(cantidad>1) "es" else ""})",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        val message = response?.optString("message", "Error desconocido")
                            ?: "Error de conexión"
                        Toast.makeText(this, "❌ $message", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                    android.util.Log.e("ListaProductoStart", "Error agregar carrito: ${e.message}", e)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val token = sharedPreferences.getString("token", "") ?: ""
        val nuevoEstadoLogin = token.isNotEmpty()

        if (nuevoEstadoLogin != usuarioLogueado) {
            usuarioLogueado = nuevoEstadoLogin
            idUsuario = sharedPreferences.getInt("id_usuario", 0)
            tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""
            descuentoPorcentaje = when (tipoCliente) {
                "mayorista" -> 15.0
                "minorista" -> 5.0
                else -> 0.0
            }
            cargarProductos()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}

// Data class para ProductoStart
data class ProductoStart(
    val idProducto: Int,
    val categoria: String,
    val nombreProducto: String,
    val codigoPerfil: String,
    val ladoA: String,
    val ladoB: String,
    val ladoC: String,
    val ladoD: String,
    val precioOriginal: Double,
    val precioConDescuento: Double,
    val descuento: Int,
    val stock: Int,
    val descripcion: String,
    val fotoProducto: String?
)