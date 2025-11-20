package com.armin.alumiapp.productos

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityProductosBinding

class ProductosActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProductosBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProductosBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso al módulo
        if (!Permisos.puedeAccederProductos(miRol)) {
            Toast.makeText(this, "❌ No tienes acceso a este módulo", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarVisibilidadBotones()
        configurarBotones()
    }

    private fun configurarVisibilidadBotones() {
        // Botón Registrar Producto: Solo Admin, Gerente y Encargado de Almacén
        if (Permisos.puedeCrearProductos(miRol)) {
            binding.btnRegistrarProducto.visibility = View.VISIBLE
        } else {
            binding.btnRegistrarProducto.visibility = View.GONE
        }

        // Botón Ver Productos: Todos los que tienen acceso al módulo
        binding.btnVerProductos.visibility = View.VISIBLE

        // Botón Productos Destacados: SOLO Admin y Gerente
        binding.btnProductosDestacados.visibility = if (Permisos.puedeAprobarProductos(miRol)) {
            View.VISIBLE
        } else {
            View.GONE
        }
    }

    private fun configurarBotones() {
        // Botón Registrar Producto
        binding.btnRegistrarProducto.setOnClickListener {
            if (Permisos.puedeCrearProductos(miRol)) {
                val intent = Intent(this, RegistrarProductoActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this,
                    "❌ No tienes permiso para registrar productos",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Botón Ver Productos
        binding.btnVerProductos.setOnClickListener {
            if (Permisos.puedeVerListaProductos(miRol)) {
                val intent = Intent(this, ListaProductosActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(
                    this,
                    "❌ No tienes permiso para ver productos",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        // Botón Productos Destacados - SOLO ADMINISTRADOR Y GERENTE
        binding.btnProductosDestacados.setOnClickListener {
            // Verificar permiso: Solo Admin y Gerente
            if (Permisos.puedeAprobarProductos(miRol)) {
                val intent = Intent(this, ProductosDestacadosActivity::class.java)
                startActivity(intent)
            } else {
                // Mensaje específico según el rol
                val mensaje = when (miRol) {
                    Permisos.ENCARGADO_ALMACEN -> """
                        ❌ Acceso Restringido
                        
                        Solo Administradores y Gerentes pueden gestionar productos destacados.
                        
                        Como Encargado de Almacén no tienes acceso a esta función.
                    """.trimIndent()

                    Permisos.CAJERO -> """
                        ❌ Acceso Restringido
                        
                        Esta función está disponible solo para:
                        👑 Administrador
                        📊 Gerente
                    """.trimIndent()

                    else -> """
                        ❌ Acceso Restringido
                        
                        No tienes permisos para gestionar productos destacados.
                    """.trimIndent()
                }

                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
            }
        }

        // Botón Volver
        binding.btnVolver.setOnClickListener {
            finish()
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }
}