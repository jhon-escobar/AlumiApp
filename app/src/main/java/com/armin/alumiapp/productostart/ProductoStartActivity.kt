package com.armin.alumiapp.productostart

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.BaseNavigationActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ProductoStartActivity : BaseNavigationActivity() {

    private lateinit var etBuscar: EditText
    private lateinit var btnFiltroTodos: Button
    private lateinit var btnFiltroCategoria: Button

    // ===== Variables para productos =====
    private lateinit var recyclerProductos: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoProductos: TextView
    private lateinit var tvTituloSeccion: TextView
    private lateinit var productosAdapter: ProductoStartAdapter

    private var listaProductosCompleta = mutableListOf<ProductoStart>()
    private var listaProductosFiltrados = mutableListOf<ProductoStart>()
    private var categoriaSeleccionada: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_producto_start)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ✅ CONFIGURAR NAVEGACIÓN (heredado de BaseNavigationActivity)
        setupNavigation("PRODUCTOS")

        initializeViews()
        configurarRecyclerProductos()
        cargarProductosAprobados()
        configurarBuscador()
        configurarFiltros()

        // Manejar botón atrás
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                finish()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        checkLoginStatus()
        cargarProductosAprobados()
        configurarRecyclerProductos()
    }

    private fun initializeViews() {
        etBuscar = findViewById(R.id.etBuscar)
        btnFiltroTodos = findViewById(R.id.btnFiltroTodos)
        btnFiltroCategoria = findViewById(R.id.btnFiltroCategoria)

        recyclerProductos = findViewById(R.id.recyclerProctosStart)
        progressBar = findViewById(R.id.progressBar)
        tvNoProductos = findViewById(R.id.tvNoProctosStart)
        tvTituloSeccion = findViewById(R.id.tvTituloSeccion)
    }

    // ===== FUNCIÓN: CONFIGURAR BUSCADOR =====
    private fun configurarBuscador() {
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim().lowercase()
                filtrarProductos(query)
            }
        })
    }

    // ===== FUNCIÓN: CONFIGURAR FILTROS =====
    private fun configurarFiltros() {
        // Filtro: TODOS
        btnFiltroTodos.setOnClickListener {
            categoriaSeleccionada = null
            actualizarEstadoFiltros()
            aplicarFiltros()
        }

        // Filtro: CATEGORÍA
        btnFiltroCategoria.setOnClickListener {
            mostrarDialogoSeleccionCategoria()
        }
    }

    @Suppress("SetTextI18n")
    private fun actualizarEstadoFiltros() {
        if (categoriaSeleccionada == null) {
            // Todos seleccionado
            btnFiltroTodos.backgroundTintList = getColorStateList(R.color.purple)
            btnFiltroCategoria.backgroundTintList = getColorStateList(android.R.color.transparent)
            btnFiltroCategoria.text = "CATEGORÍA"
        } else {
            // Categoría seleccionada
            btnFiltroTodos.backgroundTintList = getColorStateList(android.R.color.transparent)
            btnFiltroCategoria.backgroundTintList = getColorStateList(R.color.purple)
            btnFiltroCategoria.text = categoriaSeleccionada?.uppercase() ?: "CATEGORÍA"
        }
    }

    private fun mostrarDialogoSeleccionCategoria() {
        // Obtener categorías únicas de los productos
        val categorias = listaProductosCompleta
            .map { it.categoria }
            .distinct()
            .sorted()
            .toTypedArray()

        if (categorias.isEmpty()) {
            Toast.makeText(this, "No hay categorías disponibles", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this).apply {
            setTitle("📂 Seleccionar Categoría")
            setItems(categorias) { dialog, which ->
                categoriaSeleccionada = categorias[which]
                actualizarEstadoFiltros()
                aplicarFiltros()
                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    // ===== FUNCIÓN: FILTRAR PRODUCTOS =====
    private fun filtrarProductos(query: String) {
        aplicarFiltros(query)
    }

    @Suppress("SetTextI18n")
    private fun aplicarFiltros(busqueda: String = etBuscar.text.toString().trim().lowercase()) {
        listaProductosFiltrados.clear()

        var productosFiltrados = listaProductosCompleta.asSequence()

        // Filtro por categoría
        if (categoriaSeleccionada != null) {
            productosFiltrados = productosFiltrados.filter {
                it.categoria.equals(categoriaSeleccionada, ignoreCase = true)
            }
        }

        // Filtro por búsqueda
        if (busqueda.isNotEmpty()) {
            productosFiltrados = productosFiltrados.filter { producto ->
                producto.nombreProducto.lowercase().contains(busqueda) ||
                        producto.codigoPerfil.lowercase().contains(busqueda) ||
                        producto.categoria.lowercase().contains(busqueda)
            }
        }

        listaProductosFiltrados.addAll(productosFiltrados.toList())
        productosAdapter.notifyDataSetChanged()

        // Actualizar visibilidad
        if (listaProductosFiltrados.isEmpty()) {
            recyclerProductos.visibility = View.GONE
            tvNoProductos.visibility = View.VISIBLE

            tvNoProductos.text = if (busqueda.isNotEmpty()) {
                "🔍 No se encontraron productos\ncon el término: \"$busqueda\""
            } else if (categoriaSeleccionada != null) {
                "📂 No hay productos en la categoría:\n\"$categoriaSeleccionada\""
            } else {
                "📦 No hay productos disponibles"
            }
        } else {
            recyclerProductos.visibility = View.VISIBLE
            tvNoProductos.visibility = View.GONE
        }
    }

    private fun configurarRecyclerProductos() {
        val isLoggedIn = isUserLoggedIn()
        val tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""

        val descuentoPorcentaje = when (tipoCliente) {
            "mayorista" -> 15.0
            "minorista" -> 5.0
            else -> 0.0
        }

        productosAdapter = ProductoStartAdapter(
            listaProductos = listaProductosFiltrados,
            usuarioLogueado = isLoggedIn,
            descuentoPorcentaje = descuentoPorcentaje,
            onVerMasClick = { producto -> mostrarDetallesProducto(producto) },
            onAgregarCarritoClick = { producto -> agregarAlCarrito(producto) }
        )

        recyclerProductos.apply {
            layoutManager = GridLayoutManager(this@ProductoStartActivity, 2)
            adapter = productosAdapter

            addItemDecoration(object : RecyclerView.ItemDecoration() {
                override fun getItemOffsets(
                    outRect: android.graphics.Rect,
                    view: View,
                    parent: RecyclerView,
                    state: RecyclerView.State
                ) {
                    outRect.set(0, 0, 0, 0)
                }
            })
        }
    }

    private fun cargarProductosAprobados() {
        progressBar.visibility = View.VISIBLE
        recyclerProductos.visibility = View.GONE
        tvNoProductos.visibility = View.GONE
        @Suppress("SetTextI18n")
        tvTituloSeccion.text = "📦 PRODUCTOS APROBADOS"

        Executors.newSingleThreadExecutor().execute {
            try {
                // Usar endpoint público sin token
                val response = ApiHelper.realizarPeticionGET("/api/productos/aprobados")

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()
                                listaProductosCompleta.clear()

                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)
                                    val precio = prod.optDouble("precio", 0.0)

                                    // Calcular descuento si el usuario está logueado
                                    val isLoggedIn = isUserLoggedIn()
                                    val tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""
                                    val descuento = when (tipoCliente) {
                                        "mayorista" -> 15.0
                                        "minorista" -> 5.0
                                        else -> 0.0
                                    }

                                    val precioConDescuento = if (isLoggedIn && descuento > 0) {
                                        precio - (precio * descuento / 100)
                                    } else {
                                        precio
                                    }

                                    listaProductosCompleta.add(
                                        ProductoStart(
                                            idProducto = prod.optInt("id_producto", 0),
                                            nombreProducto = prod.optString("nombre_producto", ""),
                                            codigoPerfil = prod.optString("codigo_perfil", ""),
                                            precioOriginal = precio,
                                            precioConDescuento = precioConDescuento,
                                            descuento = descuento.toInt(),
                                            stock = prod.optInt("stock", 0),
                                            fotoProducto = prod.optString("foto_producto", null),
                                            categoria = prod.optString("categoria", ""),
                                            ladoA = prod.optString("lado_a", ""),
                                            ladoB = prod.optString("lado_b", ""),
                                            ladoC = prod.optString("lado_c", ""),
                                            ladoD = prod.optString("lado_d", ""),
                                            descripcion = prod.optString("descripcion", "")
                                        )
                                    )
                                }

                                listaProductosFiltrados.clear()
                                listaProductosFiltrados.addAll(listaProductosCompleta)

                                if (listaProductosCompleta.isNotEmpty()) {
                                    productosAdapter.notifyDataSetChanged()
                                    recyclerProductos.visibility = View.VISIBLE
                                } else {
                                    tvNoProductos.visibility = View.VISIBLE
                                    tvNoProductos.text = "📦 No hay productos aprobados disponibles"
                                }
                            } else {
                                tvNoProductos.visibility = View.VISIBLE
                                tvNoProductos.text = "📦 No hay productos disponibles"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ProductoStartActivity", "Error: ${e.message}")
                            tvNoProductos.visibility = View.VISIBLE
                            tvNoProductos.text = "❌ Error al cargar productos"
                        }
                    } else {
                        tvNoProductos.visibility = View.VISIBLE
                        tvNoProductos.text = "❌ Error de conexión"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvNoProductos.visibility = View.VISIBLE
                    tvNoProductos.text = "❌ Error al cargar productos"
                }
            }
        }
    }

    private fun agregarAlCarrito(producto: ProductoStart) {
        if (!isUserLoggedIn()) {
            Toast.makeText(this, "Debes iniciar sesión para agregar al carrito", Toast.LENGTH_SHORT).show()
            return
        }

        val token = sharedPreferences.getString("token", "") ?: ""

        if (token.isEmpty()) {
            Toast.makeText(this, "Error: sesión inválida. Vuelve a iniciar sesión.", Toast.LENGTH_SHORT).show()
            return
        }

        // Ejecutar en segundo plano
        Executors.newSingleThreadExecutor().execute {
            try {
                // ✅ Solo enviar id_producto y cantidad
                val datos = mapOf(
                    "id_producto" to producto.idProducto.toString(),
                    "cantidad" to "1"
                )

                // Llamada al backend
                val response = ApiHelper.realizarPeticionPOSTConToken(
                    "/api/carrito/agregar",
                    datos,
                    token
                )

                // Volver al hilo principal
                runOnUiThread {
                    if (response != null) {
                        val success = response.optBoolean("success", false)
                        val mensaje = response.optString("message", "")

                        if (success) {
                            Toast.makeText(
                                this,
                                "🛒 ${producto.nombreProducto} agregado al carrito",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                this,
                                if (mensaje.isNotEmpty()) mensaje else "No se pudo agregar al carrito",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } else {
                        Toast.makeText(
                            this,
                            "❌ Error de conexión con el servidor",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    android.util.Log.e("ProductoStartActivity", "Error agregar carrito: ${e.message}", e)
                }
            }
        }
    }

    private fun mostrarDetallesProducto(producto: ProductoStart) {
        val medidas = buildString {
            append("${producto.ladoA} × ${producto.ladoB}")
            if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
            if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
            append(" mm")
        }

        val estadoStock = when {
            producto.stock == 0 -> "🔴 SIN STOCK"
            producto.stock <= 10 -> "🟠 STOCK BAJO"
            else -> "🟢 DISPONIBLE"
        }

        val isLoggedIn = isUserLoggedIn()
        val tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""
        val descuento = when (tipoCliente) {
            "mayorista" -> 15.0
            "minorista" -> 5.0
            else -> 0.0
        }

        val precioTexto = if (isLoggedIn && descuento > 0) {
            "💰 Precio original: Bs. ${String.format("%.2f", producto.precioOriginal)}\n" +
                    "💰 Precio con descuento: Bs. ${String.format("%.2f", producto.precioConDescuento)} (-${descuento.toInt()}%)"
        } else {
            "💰 Precio: Bs. ${String.format("%.2f", producto.precioOriginal)}"
        }

        val mensaje = buildString {
            append("📦 DETALLES DEL PRODUCTO\n\n")
            append("📝 ${producto.nombreProducto}\n")
            append("🔢 Código: ${producto.codigoPerfil}\n")
            append("📂 Categoría: ${producto.categoria}\n")
            append("📏 Medidas: $medidas\n")
            append("$precioTexto\n")
            append("📊 Stock: ${producto.stock} unidades\n")
            append("$estadoStock\n")

            if (producto.descripcion.isNotEmpty()) {
                append("\n📄 ${producto.descripcion}")
            }

            if (isLoggedIn && descuento > 0) {
                append("\n\n🎉 Descuento ${tipoCliente.uppercase()} aplicado")
            }
        }

        AlertDialog.Builder(this).apply {
            setTitle("📦 ${producto.nombreProducto}")
            setMessage(mensaje)
            setPositiveButton("Cerrar") { dialog, _ -> dialog.dismiss() }

            if (isLoggedIn) {
                setNeutralButton("🛒 Agregar al carrito") { dialog, _ ->
                    agregarAlCarrito(producto)
                    dialog.dismiss()
                }
            }

            create()
            show()
        }
    }
}