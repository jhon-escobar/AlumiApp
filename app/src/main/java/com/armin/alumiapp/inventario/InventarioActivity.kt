package com.armin.alumiapp.inventario

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.armin.alumiapp.R
import com.armin.alumiapp.app.ApiHelper
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityInventarioBinding
import com.armin.alumiapp.productos.EditarProductoActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class InventarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInventarioBinding
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var inventarioAdapter: InventarioAdapter

    private var miRol: String = ""
    private var listaProductosCompleta = mutableListOf<ProductoInventario>()
    private var listaProductosFiltrada = mutableListOf<ProductoInventario>()
    private var listaCategorias = mutableListOf<String>()

    private var filtroActual = "todos" // todos, stock_bajo, categoria
    private var categoriaSeleccionada = ""
    private var limiteStockBajo = 20

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityInventarioBinding.inflate(layoutInflater)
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
        cargarCategorias()
        cargarProductos()
    }

    private fun configurarRecyclerView() {
        inventarioAdapter = InventarioAdapter(
            listaProductosFiltrada,
            miRol,
            onEditarClick = { producto -> editarProducto(producto) },
            onVerDetallesClick = { producto -> mostrarDetallesProducto(producto) }
        )

        binding.recyclerProductos.apply {
            layoutManager = LinearLayoutManager(this@InventarioActivity)
            adapter = inventarioAdapter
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

        // Botón Stock Bajo
        binding.btnFiltroAprobados.setOnClickListener {
            mostrarDialogoStockBajo()
        }

        // Botón Categoría
        binding.btnFiltroPendientes.setOnClickListener {
            mostrarDialogoCategorias()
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

        // Aplicar color al botón seleccionado
        when (filtroSeleccionado) {
            "todos" -> {
                binding.btnFiltroTodos.backgroundTintList = getColorStateList(R.color.purple)
            }
            "stock_bajo" -> {
                binding.btnFiltroAprobados.backgroundTintList = getColorStateList(R.color.purple)
            }
            "categoria" -> {
                binding.btnFiltroPendientes.backgroundTintList = getColorStateList(R.color.purple)
            }
        }
    }

    private fun mostrarDialogoStockBajo() {
        val input = android.widget.EditText(this)
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.setText(limiteStockBajo.toString())
        input.hint = "Ej: 20"

        AlertDialog.Builder(this).apply {
            setTitle("📊 Filtrar por Stock Bajo")
            setMessage("Ingresa el límite de stock para mostrar productos con stock menor o igual a este valor:")
            setView(input)
            setPositiveButton("Aplicar") { dialog, _ ->
                val limite = input.text.toString().toIntOrNull()
                if (limite != null && limite > 0) {
                    limiteStockBajo = limite
                    aplicarFiltro("stock_bajo")
                    actualizarEstadoBotonesFiltro("stock_bajo")

                    // Actualizar texto del botón
                    binding.btnFiltroAprobados.text = "📊 Stock ≤ $limiteStockBajo"
                } else {
                    Toast.makeText(
                        this@InventarioActivity,
                        "⚠️ Ingresa un número válido mayor a 0",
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

    private fun mostrarDialogoCategorias() {
        if (listaCategorias.isEmpty()) {
            Toast.makeText(this, "⚠️ No hay categorías disponibles", Toast.LENGTH_SHORT).show()
            return
        }

        val categorias = listaCategorias.toTypedArray()

        AlertDialog.Builder(this).apply {
            setTitle("📦 Seleccionar Categoría")
            setItems(categorias) { dialog, which ->
                categoriaSeleccionada = categorias[which]
                aplicarFiltro("categoria")
                actualizarEstadoBotonesFiltro("categoria")

                // Actualizar texto del botón
                binding.btnFiltroPendientes.text = "📦 ${categoriaSeleccionada}"

                dialog.dismiss()
            }
            setNegativeButton("Cancelar") { dialog, _ -> dialog.dismiss() }
            create()
            show()
        }
    }

    private fun aplicarFiltro(filtro: String) {
        filtroActual = filtro
        listaProductosFiltrada.clear()

        when (filtro) {
            "todos" -> {
                // Solo productos aprobados
                listaProductosFiltrada.addAll(
                    listaProductosCompleta.filter {
                        it.estadoAprobacion.lowercase() == "aprobado"
                    }
                )
            }
            "stock_bajo" -> {
                // Productos aprobados con stock bajo
                listaProductosFiltrada.addAll(
                    listaProductosCompleta.filter {
                        it.estadoAprobacion.lowercase() == "aprobado" &&
                                it.stock <= limiteStockBajo
                    }
                )
            }
            "categoria" -> {
                // Productos aprobados de la categoría seleccionada
                listaProductosFiltrada.addAll(
                    listaProductosCompleta.filter {
                        it.estadoAprobacion.lowercase() == "aprobado" &&
                                it.categoria == categoriaSeleccionada
                    }
                )
            }
        }

        inventarioAdapter.notifyDataSetChanged()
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

        // Primero aplicar el filtro actual
        val productosFiltradosPorEstado = when (filtroActual) {
            "todos" -> listaProductosCompleta.filter {
                it.estadoAprobacion.lowercase() == "aprobado"
            }
            "stock_bajo" -> listaProductosCompleta.filter {
                it.estadoAprobacion.lowercase() == "aprobado" &&
                        it.stock <= limiteStockBajo
            }
            "categoria" -> listaProductosCompleta.filter {
                it.estadoAprobacion.lowercase() == "aprobado" &&
                        it.categoria == categoriaSeleccionada
            }
            else -> listaProductosCompleta
        }

        // Luego aplicar búsqueda por texto
        listaProductosFiltrada.addAll(
            productosFiltradosPorEstado.filter {
                it.nombreProducto.lowercase().contains(queryLower) ||
                        it.codigoPerfil.lowercase().contains(queryLower) ||
                        it.categoria.lowercase().contains(queryLower)
            }
        )

        inventarioAdapter.notifyDataSetChanged()
        actualizarContador()
        mostrarOcultarVistas()
    }

    private fun configurarBotones() {
        binding.btnRecargar.setOnClickListener {
            // Resetear filtros
            filtroActual = "todos"
            categoriaSeleccionada = ""
            limiteStockBajo = 20
            binding.btnFiltroAprobados.text = "📊 STOCK BAJO"
            binding.btnFiltroPendientes.text = "📦 CATEGORIA"
            binding.etBuscar.text?.clear()

            cargarCategorias()
            cargarProductos()
        }

        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    private fun cargarCategorias() {
        Executors.newSingleThreadExecutor().execute {
            try {
                val token = sharedPreferences.getString("token", "") ?: ""
                val response = ApiHelper.realizarPeticionGETConToken(
                    "/api/productos/categorias",
                    token
                )

                runOnUiThread {
                    if (response != null) {
                        try {
                            val jsonCategorias = JSONObject(response)
                            val categoriasArray = jsonCategorias.optJSONArray("categorias") ?: JSONArray()

                            listaCategorias.clear()

                            for (i in 0 until categoriasArray.length()) {
                                val categoria = categoriasArray.getString(i)
                                if (categoria.isNotEmpty()) {
                                    listaCategorias.add(categoria)
                                }
                            }
                        } catch (e: Exception) {
                            // Error silencioso, no es crítico
                        }
                    }
                }
            } catch (e: Exception) {
                // Error silencioso
            }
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
                                        ProductoInventario(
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
                                            estadoAprobacion = prod.optString("estado_aprobacion", "pendiente")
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
                "stock_bajo" -> "📊 No hay productos con stock ≤ $limiteStockBajo"
                "categoria" -> "📦 No hay productos en la categoría: $categoriaSeleccionada"
                else -> "📦 No hay productos en inventario"
            }
        } else {
            binding.recyclerProductos.visibility = View.VISIBLE
            binding.tvNoProductos.visibility = View.GONE
        }
        actualizarContador()
    }

    private fun actualizarContador() {
        val total = listaProductosCompleta.filter {
            it.estadoAprobacion.lowercase() == "aprobado"
        }.size
        val mostrados = listaProductosFiltrada.size
        binding.tvContador.text = "Mostrando $mostrados de $total productos"
    }

    private fun mostrarDetallesProducto(producto: ProductoInventario) {
        val medidas = buildString {
            append("${producto.ladoA} × ${producto.ladoB}")
            if (producto.ladoC.isNotEmpty()) append(" × ${producto.ladoC}")
            if (producto.ladoD.isNotEmpty()) append(" × ${producto.ladoD}")
            append(" mm")
        }

        val estadoStock = when {
            producto.stock == 0 -> "🔴 SIN STOCK"
            producto.stock <= 10 -> "🟠 STOCK CRÍTICO"
            producto.stock <= 20 -> "🟡 STOCK BAJO"
            else -> "🟢 STOCK DISPONIBLE"
        }

        val mensaje = buildString {
            append("📦 DETALLES DEL PRODUCTO\n\n")
            append("📝 Nombre: ${producto.nombreProducto}\n")
            append("🔢 Código: ${producto.codigoPerfil}\n")
            append("📂 Categoría: ${producto.categoria}\n")
            append("📏 Medidas: $medidas\n")
            append("💰 Precio: Bs. ${String.format("%.2f", producto.precio)}\n")
            append("📊 Stock: ${producto.stock} unidades\n")
            append("$estadoStock\n")

            if (producto.descripcion.isNotEmpty()) {
                append("\n📄 Descripción:\n${producto.descripcion}")
            }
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

    private fun editarProducto(producto: ProductoInventario) {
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

    override fun onResume() {
        super.onResume()
        cargarProductos()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}

// Data class para ProductoInventario
data class ProductoInventario(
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
    val estadoAprobacion: String
)
