package com.garasioutdoor.campingsewa

import android.content.Intent
import android.database.Cursor
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var dbHelper: DatabaseHelper
    private lateinit var etNama: EditText
    private lateinit var etNoHp: EditText
    private lateinit var etDurasi: EditText
    private lateinit var spinnerGear: Spinner
    private lateinit var btnSewa: Button
    private lateinit var btnGoToAdmin: Button
    private lateinit var listTransaksiContainer: LinearLayout

    private val listGearNames = ArrayList<String>()
    private val listGearIds = ArrayList<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)

        // Inisialisasi UI View dari layout XML
        etNama = findViewById(R.id.etNama)
        etNoHp = findViewById(R.id.etNoHp)
        etDurasi = findViewById(R.id.etDurasi)
        spinnerGear = findViewById(R.id.spinnerGear)
        btnSewa = findViewById(R.id.btnSewa)
        btnGoToAdmin = findViewById(R.id.btnGoToAdmin)
        listTransaksiContainer = findViewById(R.id.listTransaksiContainer)

        // Load data dropdown barang camping dari database SQLite
        loadGearSpinnerData()

        // Tampilkan riwayat sisa transaksi pelanggan
        loadTransaksiPelanggan()

        // Event Klik: Booking Alat Camping (SQLite CRUD - Create)
        btnSewa.setOnClickListener {
            prosesSewaAlat()
        }

        // Event Klik: Navigasi Menggunakan Intent ke Admin Panel (Kriteria 4)
        btnGoToAdmin.setOnClickListener {
            val intent = Intent(this, AdminActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        // Segarkan data dropdown spinner dan list transaksi jika ada perubahan data inventaris dari Admin
        loadGearSpinnerData()
        loadTransaksiPelanggan()
    }

    // Membaca data barang camping dari SQLite untuk dimasukkan ke Spinner dropdown
    private fun loadGearSpinnerData() {
        listGearNames.clear()
        listGearIds.clear()

        val cursor: Cursor = dbHelper.getAllGears()
        if (cursor.moveToFirst()) {
            do {
                val id = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_GEAR_ID))
                val nama = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_GEAR_NAMA))
                val harga = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_GEAR_HARGA))

                listGearNames.add("$nama - Rp $harga/Hari")
                listGearIds.add(id)
            } while (cursor.moveToNext())
        }
        cursor.close()

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, listGearNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerGear.adapter = adapter
    }

    // Memproses data inputan sewa pelanggan
    private fun prosesSewaAlat() {
        val nama = etNama.text.toString().trim()
        val noHp = etNoHp.text.toString().trim()
        val durasiStr = etDurasi.text.toString().trim()

        // Validasi input form kosong
        if (nama.isEmpty() || noHp.isEmpty() || durasiStr.isEmpty()) {
            Toast.makeText(this, "Silakan lengkapi seluruh data Anda!", Toast.LENGTH_SHORT).show()
            return
        }

        if (listGearIds.isEmpty()) {
            Toast.makeText(this, "Tidak ada stok alat camping yang tersedia saat ini!", Toast.LENGTH_SHORT).show()
            return
        }

        val durasi = durasiStr.toInt()
        val selectedIndex = spinnerGear.selectedItemPosition
        val gearId = listGearIds[selectedIndex]
        val namaBarang = listGearNames[selectedIndex]

        // Hitung total biaya sewa secara otomatis berdasarkan durasi
        val hargaPerHari = dbHelper.getGearPrice(gearId)
        val totalBiaya = hargaPerHari * durasi

        // Implementasi Custom Dialog Konfirmasi sebelum memesan (Kriteria 5)
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Konfirmasi Booking - Garasi Outdoor")
        builder.setMessage(
            "Apakah data pesanan Anda sudah benar?\n\n" +
                    "Nama Penyewa: $nama\n" +
                    "Barang: $namaBarang\n" +
                    "Durasi: $durasi Hari\n" +
                    "Total Pembayaran: Rp $totalBiaya"
        )
        builder.setPositiveButton("Ya, Booking") { dialog, _ ->
            // Simpan transaksi baru ke SQLite database (Kriteria 6 & 7)
            val result = dbHelper.insertRental(nama, noHp, gearId, durasi, totalBiaya)
            if (result != -1L) {
                Toast.makeText(this, "Booking berhasil! Silakan ambil alat ke toko.", Toast.LENGTH_LONG).show()
                // Reset form input agar kembali bersih
                etNama.text.clear()
                etNoHp.text.clear()
                etDurasi.setText("1")
                // Perbarui daftar list transaksi aktif
                loadTransaksiPelanggan()
            } else {
                Toast.makeText(this, "Gagal memproses booking. Coba lagi!", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }
        builder.setNegativeButton("Batal") { dialog, _ ->
            dialog.dismiss()
        }
        builder.create().show()
    }

    // Membaca transaksi penyewa dan menampilkannya pada halaman utama
    private fun loadTransaksiPelanggan() {
        listTransaksiContainer.removeAllViews()
        val cursor: Cursor = dbHelper.getAllRentals()
// Fungsi perulangan untuk membaca data transaksi dari SQLite
        if (cursor.moveToFirst()) {
            do {
                val namaPenyewa = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_NAMA_PENYEWA))
                val namaBarang = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_GEAR_NAMA))
                val durasi = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_DURASI))
                val totalBiaya = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_TOTAL_BIAYA))
                val denda = cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_DENDA))
                val status = cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.KEY_RENTAL_STATUS))

                // Menggunakan layout bawaan Android simple_list_item_2 secara dinamis
                val itemView = layoutInflater.inflate(android.R.layout.simple_list_item_2, null)
                val text1 = itemView.findViewById<TextView>(android.R.id.text1)
                val text2 = itemView.findViewById<TextView>(android.R.id.text2)

                text1.text = "$namaPenyewa | $namaBarang ($durasi Hari)"
                text1.textSize = 15f
                text1.setTextColor(ContextCompat.getColor(this, android.R.color.black))

                text2.text = "Biaya: Rp $totalBiaya | Denda: Rp $denda\nStatus: $status"
                text2.textSize = 12f

                itemView.setPadding(16, 16, 16, 16)
                listTransaksiContainer.addView(itemView)

                // Garis pembatas tipis antar item list
                val line = View(this)
                line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                line.setBackgroundColor(ContextCompat.getColor(this, android.R.color.darker_gray))
                listTransaksiContainer.addView(line)

            } while (cursor.moveToNext())
        } else {
            val emptyTextView = TextView(this)
            emptyTextView.text = "Belum ada transaksi rental saat ini."
            emptyTextView.setPadding(0, 16, 0, 0)
            listTransaksiContainer.addView(emptyTextView)
        }
        cursor.close()
    }
}