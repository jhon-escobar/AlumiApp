package com.armin.alumiapp.clientes

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.armin.alumiapp.app.Permisos
import com.armin.alumiapp.databinding.ActivityClientesBinding

class ClientesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityClientesBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var miRol: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityClientesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences("AluminApp", MODE_PRIVATE)
        miRol = sharedPreferences.getString("nombre_rol", "")?.lowercase() ?: ""

        // Verificar acceso al módulo
        if (!Permisos.puedeAccederClientes(miRol)) {
            Toast.makeText(this, "No tienes acceso a este módulo", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        configurarVisibilidadBotones()
        configurarBotones()
    }

    private fun configurarVisibilidadBotones() {
        // Botón Registrar Cliente: Solo Admin, Gerente y Cajero
        if (Permisos.puedeCrearClientes(miRol)) {
            binding.btnRegistrarCliente.visibility = View.VISIBLE
        } else {
            binding.btnRegistrarCliente.visibility = View.GONE
        }

        // Botón Ver Clientes: Todos los que tienen acceso
        binding.btnVerClientes.visibility = View.VISIBLE
    }

    private fun configurarBotones() {
        // Botón Registrar Cliente
        binding.btnRegistrarCliente.setOnClickListener {
            if (Permisos.puedeCrearClientes(miRol)) {
                val intent = Intent(this, RegistrarClienteActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "No tienes permiso para registrar clientes", Toast.LENGTH_SHORT).show()
            }
        }

        // Botón Ver Clientes
        binding.btnVerClientes.setOnClickListener {
            if (Permisos.puedeVerListaClientes(miRol)) {
                val intent = Intent(this, ListaClientesActivity::class.java)
                startActivity(intent)
            } else {
                Toast.makeText(this, "No tienes permiso para ver clientes", Toast.LENGTH_SHORT).show()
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