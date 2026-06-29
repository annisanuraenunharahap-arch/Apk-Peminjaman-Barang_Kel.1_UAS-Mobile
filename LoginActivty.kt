package com.garasioutdoor.campingsewa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val btnMasukPelanggan = findViewById<Button>(R.id.btnMasukPelanggan)
        val btnMasukAdmin = findViewById<Button>(R.id.btnMasukAdmin)

        // Tombol Pelanggan diklik -> Berpindah ke MainActivity (Form Sewa)
        btnMasukPelanggan.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
        }

        // Tombol Admin diklik -> Berpindah ke AdminActivity (Panel Admin)
        btnMasukAdmin.setOnClickListener {
            val intent = Intent(this, AdminActivity::class.java)
            startActivity(intent)
        }
    }
}