package com.armin.alumiapp.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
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
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class StartActivity : BaseNavigationActivity() {

    private lateinit var etBuscar: EditText

    // ===== Variables para productos destacados =====
    private lateinit var recyclerProductos: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoProductos: TextView
    private lateinit var tvTituloSeccion: TextView
    private lateinit var productosAdapter: ProductosStartAdapter
    private var listaProductosDestacados = mutableListOf<ProductoStart>()
    private var listaProductosFiltrados = mutableListOf<ProductoStart>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_start)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ✅ CONFIGURAR NAVEGACIÓN (heredado de BaseNavigationActivity)
        setupNavigation("INICIO")

        initializeViews()
        configurarRecyclerProductos()
        configurarBuscador()
        cargarProductosDestacados()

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
    }

    private fun initializeViews() {
        etBuscar = findViewById(R.id.etBuscar)
        recyclerProductos = findViewById(R.id.recyclerProductos)
        progressBar = findViewById(R.id.progressBar)
        tvNoProductos = findViewById(R.id.tvNoProductos)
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

    // ===== FUNCIÓN: FILTRAR PRODUCTOS (IGUAL QUE ProductoStartActivity) =====
    private fun filtrarProductos(query: String) {
        listaProductosFiltrados.clear()

        if (query.isEmpty()) {
            listaProductosFiltrados.addAll(listaProductosDestacados)
        } else {
            listaProductosFiltrados.addAll(
                listaProductosDestacados.filter { producto ->
                    producto.nombreProducto.lowercase().contains(query) ||
                            producto.codigoPerfil.lowercase().contains(query) ||
                            producto.categoria.lowercase().contains(query)
                }
            )
        }

        // ✅ USAR notifyDataSetChanged() en lugar de actualizarLista()
        productosAdapter.notifyDataSetChanged()

        if (listaProductosFiltrados.isEmpty()) {
            recyclerProductos.visibility = View.GONE
            tvNoProductos.visibility = View.VISIBLE
            tvNoProductos.text = "🔍 No se encontraron productos\ncon el término: \"$query\""
        } else {
            recyclerProductos.visibility = View.VISIBLE
            tvNoProductos.visibility = View.GONE
        }
    }

    private fun configurarRecyclerProductos() {
        val isLoggedIn = isUserLoggedIn()
        val tipoCliente = sharedPreferences.getString("tipo_cliente", "")?.lowercase() ?: ""

        val descuento = when (tipoCliente) {
            "mayorista" -> 15.0
            "minorista" -> 5.0
            else -> 0.0
        }

        // ✅ CAMBIAR: Pasar listaProductosFiltrados directamente
        productosAdapter = ProductosStartAdapter(
            listaProductos = listaProductosFiltrados,
            onVerMasClick = { producto -> mostrarDetallesProducto(producto) },
            onAgregarCarritoClick = { producto -> agregarAlCarrito(producto) },
            isUserLoggedIn = isLoggedIn,
            tipoCliente = tipoCliente,
            descuentoPorcentaje = descuento
        )

        recyclerProductos.apply {
            layoutManager = GridLayoutManager(this@StartActivity, 2)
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

    private fun cargarProductosDestacados() {
        progressBar.visibility = View.VISIBLE
        recyclerProductos.visibility = View.GONE
        tvNoProductos.visibility = View.GONE
        tvTituloSeccion.text = "📦 PRODUCTOS DESTACADOS"

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/destacados/detalles",
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val productosArray = jsonResponse.optJSONArray("productos") ?: JSONArray()
                                listaProductosDestacados.clear()

                                for (i in 0 until productosArray.length()) {
                                    val prod = productosArray.getJSONObject(i)

                                    listaProductosDestacados.add(
                                        ProductoStart(
                                            idProducto = prod.optInt("id_producto", 0),
                                            nombreProducto = prod.optString("nombre_producto", ""),
                                            codigoPerfil = prod.optString("codigo_perfil", ""),
                                            precio = prod.optDouble("precio", 0.0),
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
                                listaProductosFiltrados.addAll(listaProductosDestacados)

                                if (listaProductosDestacados.isNotEmpty()) {
                                    productosAdapter.notifyDataSetChanged()
                                    recyclerProductos.visibility = View.VISIBLE
                                } else {
                                    tvNoProductos.visibility = View.VISIBLE
                                    tvNoProductos.text = "📦 No hay productos destacados\n\nConfigúralos desde el panel de administración"
                                }
                            } else {
                                tvNoProductos.visibility = View.VISIBLE
                                tvNoProductos.text = "📦 No hay productos destacados\n\nConfigúralos desde el panel de administración"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("StartActivity", "Error: ${e.message}")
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
        // Verificar si el usuario está logueado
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
                // El backend obtiene id_usuario del token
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
                    android.util.Log.e("StartActivity", "Error agregar carrito: ${e.message}", e)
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
            val precioOriginal = producto.precio
            val precioConDescuento = precioOriginal - (precioOriginal * descuento / 100)
            "💰 Precio original: Bs. ${String.format("%.2f", precioOriginal)}\n" +
                    "💰 Precio con descuento: Bs. ${String.format("%.2f", precioConDescuento)} (-${descuento.toInt()}%)"
        } else {
            "💰 Precio: Bs. ${String.format("%.2f", producto.precio)}"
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