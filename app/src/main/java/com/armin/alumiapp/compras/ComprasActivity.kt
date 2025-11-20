package com.armin.alumiapp.compras

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.armin.alumiapp.R

import android.content.Intent
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog

import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.BaseNavigationActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class ComprasActivity : BaseNavigationActivity() {

    private lateinit var etBuscar: EditText
    private lateinit var btnFiltroCarritoCompras: Button
    private lateinit var btnFiltroCompras: Button
    private lateinit var recyclerCompras: RecyclerView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoCompras: TextView
    private lateinit var tvTituloSeccion: TextView
    private lateinit var layoutTotalPago: LinearLayout
    private lateinit var tvTotalPagar: TextView
    private lateinit var btnRealizarPago: Button

    private var modoActual = "CARRITO" // CARRITO o COMPRAS
    private var listaCarritoCompleta = mutableListOf<ItemCarrito>()
    private var listaComprasCompleta = mutableListOf<ItemCompra>()
    private var listaFiltrada = mutableListOf<Any>()

    private lateinit var carritoAdapter: CarritoStartAdapter
    private lateinit var comprasAdapter: ComprasStartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_compras)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ✅ CONFIGURAR NAVEGACIÓN
        setupNavigation("COMPRAS")

        initializeViews()
        configurarFiltros()
        configurarBuscador()
        configurarRecyclerView()
        configurarBotonPago()

        // Cargar datos iniciales
        cargarCarrito()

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

        // Recargar según el modo actual
        when (modoActual) {
            "CARRITO" -> cargarCarrito()
            "COMPRAS" -> cargarCompras()
        }
    }

    private fun initializeViews() {
        etBuscar = findViewById(R.id.etBuscar)
        btnFiltroCarritoCompras = findViewById(R.id.btnFiltroCarritoCompras)
        btnFiltroCompras = findViewById(R.id.btnFiltroCompras)
        recyclerCompras = findViewById(R.id.recyclerCompras)
        progressBar = findViewById(R.id.progressBar)
        tvNoCompras = findViewById(R.id.tvNoCompras)
        tvTituloSeccion = findViewById(R.id.tvTituloSeccion)
        layoutTotalPago = findViewById(R.id.layoutTotalPago)
        tvTotalPagar = findViewById(R.id.tvTotalPagar)
        btnRealizarPago = findViewById(R.id.btnRealizarPago)
    }

    private fun configurarFiltros() {
        btnFiltroCarritoCompras.setOnClickListener {
            cambiarModo("CARRITO")
        }

        btnFiltroCompras.setOnClickListener {
            cambiarModo("COMPRAS")
        }
    }

    private fun cambiarModo(nuevoModo: String) {
        if (modoActual == nuevoModo) return

        modoActual = nuevoModo
        actualizarEstadoFiltros()

        when (nuevoModo) {
            "CARRITO" -> {
                tvTituloSeccion.text = "🛒 MI CARRITO"
                layoutTotalPago.visibility = View.VISIBLE
                cargarCarrito()
            }
            "COMPRAS" -> {
                tvTituloSeccion.text = "📦 MIS COMPRAS"
                layoutTotalPago.visibility = View.GONE
                cargarCompras()
            }
        }
    }

    private fun actualizarEstadoFiltros() {
        if (modoActual == "CARRITO") {
            btnFiltroCarritoCompras.backgroundTintList = getColorStateList(R.color.purple)
            btnFiltroCompras.backgroundTintList = getColorStateList(android.R.color.transparent)
        } else {
            btnFiltroCarritoCompras.backgroundTintList = getColorStateList(android.R.color.transparent)
            btnFiltroCompras.backgroundTintList = getColorStateList(R.color.purple)
        }
    }

    private fun configurarBuscador() {
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filtrarDatos(s.toString().trim().lowercase())
            }
        })
    }

    private fun filtrarDatos(query: String) {
        listaFiltrada.clear()

        if (query.isEmpty()) {
            if (modoActual == "CARRITO") {
                listaFiltrada.addAll(listaCarritoCompleta)
            } else {
                listaFiltrada.addAll(listaComprasCompleta)
            }
        } else {
            if (modoActual == "CARRITO") {
                listaFiltrada.addAll(
                    listaCarritoCompleta.filter { item ->
                        item.nombreProducto.lowercase().contains(query) ||
                                item.codigoPerfil.lowercase().contains(query) ||
                                item.categoria.lowercase().contains(query)
                    }
                )
            } else {
                listaFiltrada.addAll(
                    listaComprasCompleta.filter { item ->
                        item.codigoCompra.lowercase().contains(query) ||
                                item.fechaCompra.lowercase().contains(query)
                    }
                )
            }
        }

        actualizarAdapter()
        mostrarOcultarVistas()
    }

    private fun configurarRecyclerView() {
        recyclerCompras.layoutManager = LinearLayoutManager(this)

        // Adapter del carrito
        carritoAdapter = CarritoStartAdapter(
            listaCarrito = listaFiltrada as MutableList<Any>,
            onEliminarClick = { item -> eliminarDelCarrito(item as ItemCarrito) },
            onCantidadChange = { item, nuevaCantidad ->
                actualizarCantidadCarrito(item as ItemCarrito, nuevaCantidad)
            },
            onAgregarCompraClick = { item -> comprarItem(item as ItemCarrito) }
        )

        // Adapter de compras
        comprasAdapter = ComprasStartAdapter(
            listaCompras = listaFiltrada as MutableList<Any>,
            onVerDetallesClick = { compra -> verDetallesCompra(compra as ItemCompra) }
        )

        // Por defecto mostrar carrito
        recyclerCompras.adapter = carritoAdapter
    }

    private fun actualizarAdapter() {
        if (modoActual == "CARRITO") {
            recyclerCompras.adapter = carritoAdapter
            carritoAdapter.notifyDataSetChanged()
        } else {
            recyclerCompras.adapter = comprasAdapter
            comprasAdapter.notifyDataSetChanged()
        }
    }

    private fun configurarBotonPago() {
        btnRealizarPago.setOnClickListener {
            if (listaCarritoCompleta.isEmpty()) {
                Toast.makeText(this, "Tu carrito está vacío", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val intent = Intent(this, PagoStartActivity::class.java)
            startActivity(intent)
        }
    }

    // ==================== CARGAR CARRITO ====================
    private fun cargarCarrito() {
        progressBar.visibility = View.VISIBLE
        recyclerCompras.visibility = View.GONE
        tvNoCompras.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/carrito",
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val itemsArray = jsonResponse.optJSONArray("items") ?: JSONArray()
                                val total = jsonResponse.optDouble("total", 0.0)

                                listaCarritoCompleta.clear()

                                for (i in 0 until itemsArray.length()) {
                                    val item = itemsArray.getJSONObject(i)

                                    listaCarritoCompleta.add(
                                        ItemCarrito(
                                            idCarrito = item.optInt("id_carrito", 0),
                                            idProducto = item.optInt("id_producto", 0),
                                            nombreProducto = item.optString("nombre_producto", ""),
                                            codigoPerfil = item.optString("codigo_perfil", ""),
                                            categoria = item.optString("categoria", ""),
                                            ladoA = item.optString("lado_a", ""),
                                            ladoB = item.optString("lado_b", ""),
                                            ladoC = item.optString("lado_c", ""),
                                            ladoD = item.optString("lado_d", ""),
                                            cantidad = item.optInt("cantidad", 1),
                                            precioUnitario = item.optDouble("precio_unitario", 0.0),
                                            stockDisponible = item.optInt("stock_disponible", 0),
                                            fotoProducto = item.optString("foto_producto", null),
                                            fechaAgregado = item.optString("fecha_agregado", "")
                                        )
                                    )
                                }

                                listaFiltrada.clear()
                                listaFiltrada.addAll(listaCarritoCompleta)

                                tvTotalPagar.text = String.format("%.2f", total)

                                actualizarAdapter()
                            } else {
                                tvNoCompras.text = "🛒 Tu carrito está vacío"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ComprasActivity", "Error: ${e.message}")
                            tvNoCompras.text = "❌ Error al cargar carrito"
                        }
                    } else {
                        tvNoCompras.text = "❌ Error de conexión"
                    }

                    mostrarOcultarVistas()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvNoCompras.visibility = View.VISIBLE
                    tvNoCompras.text = "❌ Error al cargar carrito"
                }
            }
        }
    }

    // ==================== CARGAR COMPRAS ====================
    private fun cargarCompras() {
        progressBar.visibility = View.VISIBLE
        recyclerCompras.visibility = View.GONE
        tvNoCompras.visibility = View.GONE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/compras/mis-compras",
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null) {
                        try {
                            val jsonResponse = JSONObject(response)
                            val success = jsonResponse.optBoolean("success", false)

                            if (success) {
                                val comprasArray = jsonResponse.optJSONArray("compras") ?: JSONArray()

                                listaComprasCompleta.clear()

                                for (i in 0 until comprasArray.length()) {
                                    val compra = comprasArray.getJSONObject(i)

                                    listaComprasCompleta.add(
                                        ItemCompra(
                                            idCompra = compra.optInt("id_compra", 0),
                                            codigoCompra = compra.optString("codigo_compra", ""),
                                            fechaCompra = compra.optString("fecha_compra", ""),
                                            totalProductos = compra.optInt("total_productos", 0),
                                            total = compra.optDouble("total", 0.0),
                                            metodoPago = compra.optString("metodo_pago", ""),
                                            estadoPago = compra.optString("estado_pago", "PENDIENTE")
                                        )
                                    )
                                }

                                listaFiltrada.clear()
                                listaFiltrada.addAll(listaComprasCompleta)

                                actualizarAdapter()
                            } else {
                                tvNoCompras.text = "📦 Aún no tienes compras"
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("ComprasActivity", "Error: ${e.message}")
                            tvNoCompras.text = "❌ Error al cargar compras"
                        }
                    } else {
                        tvNoCompras.text = "❌ Error de conexión"
                    }

                    mostrarOcultarVistas()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    tvNoCompras.visibility = View.VISIBLE
                    tvNoCompras.text = "❌ Error al cargar compras"
                }
            }
        }
    }

    private fun mostrarOcultarVistas() {
        if (listaFiltrada.isEmpty()) {
            recyclerCompras.visibility = View.GONE
            tvNoCompras.visibility = View.VISIBLE
        } else {
            recyclerCompras.visibility = View.VISIBLE
            tvNoCompras.visibility = View.GONE
        }
    }

    // ==================== ACCIONES DEL CARRITO ====================

    private fun eliminarDelCarrito(item: ItemCarrito) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar Producto")
            .setMessage("¿Eliminar ${item.nombreProducto} del carrito?")
            .setPositiveButton("Sí") { dialog, _ ->
                realizarEliminacion(item)
                dialog.dismiss()
            }
            .setNegativeButton("No") { dialog, _ -> dialog.dismiss() }
            .create()
            .show()
    }

    private fun realizarEliminacion(item: ItemCarrito) {
        progressBar.visibility = View.VISIBLE

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val response = ApiHelper.realizarPeticionDELETEConToken(
                    "/api/carrito/eliminar/${item.idCarrito}",
                    token
                )

                runOnUiThread {
                    progressBar.visibility = View.GONE

                    if (response != null && response.optBoolean("success", false)) {
                        Toast.makeText(this, "✓ Producto eliminado", Toast.LENGTH_SHORT).show()
                        cargarCarrito()
                    } else {
                        Toast.makeText(this, "❌ Error al eliminar", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun actualizarCantidadCarrito(item: ItemCarrito, nuevaCantidad: Int) {
        if (nuevaCantidad <= 0 || nuevaCantidad > item.stockDisponible) {
            Toast.makeText(this, "Cantidad inválida", Toast.LENGTH_SHORT).show()
            return
        }

        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""

                val datos = mapOf("cantidad" to nuevaCantidad.toString())

                val response = ApiHelper.realizarPeticionPUTConToken(
                    "/api/carrito/actualizar/${item.idCarrito}",
                    datos,
                    token
                )

                runOnUiThread {
                    if (response != null && response.optBoolean("success", false)) {
                        cargarCarrito()
                    } else {
                        Toast.makeText(this, "❌ Error al actualizar", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun comprarItem(item: ItemCarrito) {
        // Por ahora solo mostrar mensaje
        Toast.makeText(
            this,
            "Funcionalidad de compra individual próximamente",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun verDetallesCompra(compra: ItemCompra) {
        val intent = Intent(this, DetalleCompraActivity::class.java)
        intent.putExtra("id_compra", compra.idCompra)
        intent.putExtra("codigo_compra", compra.codigoCompra)
        startActivity(intent)
    }
}

// ==================== DATA CLASSES ====================

data class ItemCarrito(
    val idCarrito: Int,
    val idProducto: Int,
    val nombreProducto: String,
    val codigoPerfil: String,
    val categoria: String,
    val ladoA: String,
    val ladoB: String,
    val ladoC: String,
    val ladoD: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val stockDisponible: Int,
    val fotoProducto: String?,
    val fechaAgregado: String
)

data class ItemCompra(
    val idCompra: Int,
    val codigoCompra: String,
    val fechaCompra: String,
    val totalProductos: Int,
    val total: Double,
    val metodoPago: String,
    val estadoPago: String
)